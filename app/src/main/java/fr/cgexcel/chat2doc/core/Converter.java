/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Chef d'orchestre de la conversion, indépendant d'Android.
 *
 * <ol>
 *   <li>{@link #inspect} : repère le fichier de la discussion dans l'export et son nom ;</li>
 *   <li>{@link #prepare} : range les nouveaux médias dans l'archive, conserve le texte de l'export,
 *       fusionne tous les exports connus de la discussion, repère les liens ;</li>
 *   <li>{@link #finish} : écrit le document Word (et l'archive .zip en mode sans dossier).</li>
 * </ol>
 */
public final class Converter {

    public static final int SPLIT_NONE = 0, SPLIT_YEAR = 1, SPLIT_AUTO = 2;

    /** Réglages de la conversion. */
    public static final class Options {
        /** Plus grand côté des photos insérées dans le Word, en pixels (0 = taille d'origine). */
        public int imageMaxPx = 1280;
        /** Ordre des dates retenu quand le fichier ne permet pas de trancher (jour/mois à la française). */
        public boolean dayFirstByDefault = true;
        /** Nom de la discussion transmis par WhatsApp (objet du partage, nom du .zip...), s'il est connu. */
        public String titleHint;
        /** Produire l'archive .zip finale (mode sans dossier Chat2Doc). */
        public boolean makeZip = true;
        /** Découpage du Word : un seul document, un par année, ou regroupement d'années sous {@link #maxBytes}. */
        public int split = SPLIT_AUTO;
        /** Taille visée par document en découpage automatique (une année seule peut la dépasser). */
        public long maxBytes = 20L * 1024 * 1024;
    }

    /** Export reçu : fichier de la discussion et nom. */
    public static final class Inspection {
        public String title;
        /** Nom de dossier correspondant au titre. */
        public String safe;
        File chat;
        List<File> files;
    }

    /** Discussion analysée et médias rangés, en attente de la mise en page. */
    public static final class Prepared {
        public String title;
        /** L'archive contenait déjà cette discussion. */
        public boolean update;
        /** Nombre d'exports distincts réunis, messages avant et après ce nouvel export. */
        public int exports, previousMessages, totalMessages;
        /** Invitation à vérifier le début d'une très longue discussion, ou {@code null}. */
        public String warning;
        /** Tous les liens de la discussion ; ceux dont l'aperçu reste à chercher ; parmi eux, vidéos YouTube. */
        public List<String> links, linksToFetch;
        public int youtubeLinks;
        public Archive archive;
        String safe;
        List<Message> messages;
        Map<String, MediaFile> media;
        Map<String, LinkPreviewFetcher.Preview> cachedPreviews;
        Set<String> failedPreviews;
        Options opt;
        File workDir;
    }

    /** Bilan de la conversion. */
    public static final class Result {
        public String title;
        public File folder;
        public File docx;
        /** Nom du document Word le plus récent dans le dossier de la discussion. */
        public String docxName;
        /** Tous les documents Word de la discussion, et ceux qui ont été (re)créés. */
        public List<String> volumes = new ArrayList<>(), rewritten = new ArrayList<>();
        public File zip;
        public DocxWriter.Stats stats;
        public int embeddedPictures;
        public int mediaFiles;
        /** Liens distincts dans la discussion, et aperçus disponibles. */
        public int links, previews;
        public boolean update;
        public int exports, newMessages;
        public String warning;
        public Archive archive;
    }

    private static final String MEDIA_INDEX = Archive.STATE + "/medias.tsv";
    private static final String PREVIEW_INDEX = Archive.STATE + "/apercus.tsv";
    private static final String PREVIEW_DIR = Archive.STATE + "/apercus";
    /** Images tirées des vidéos, conservées : relire toutes les vidéos à chaque mise à jour serait très long. */
    private static final String VIDEO_FRAMES = Archive.STATE + "/images-videos";
    /** Résumé de l'archive (titre, période, nombre de messages, date de mise à jour, nom du document). */
    public static final String SUMMARY = Archive.STATE + "/resume.tsv";
    private static final String VOLUMES = Archive.STATE + "/volumes.tsv";
    /** Pièces jointes dans l'ordre de la discussion (document Word, date, expéditeur, chemin, type). */
    public static final String PIECES = Archive.STATE + "/pieces.tsv";
    /** À augmenter quand la mise en page change, pour que les documents existants soient réécrits. */
    private static final String FORMAT_VERSION = "1.9";

    private static final Pattern TITLE_PREFIX = Pattern.compile(
            "^(?:discussion whatsapp avec |whatsapp chat with |whatsapp chat - |whatsapp chat mit |whatsapp-chat mit "
                    + "|chat de whatsapp con |chat whatsapp con |conversa do whatsapp com |whatsapp-chat met |whatsapp )",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private Converter() { }

    // ================================================================================================

    /** Conversion complète sans dossier Chat2Doc ni aperçus (utilisée par les tests). */
    public static Result convert(File inputDir, File outputDir, File workDir, Options opt,
                                 ImageProcessor images, ProgressListener progress) throws IOException {
        Inspection ins = inspect(inputDir, opt);
        Archive archive = new Archive(new File(outputDir, ins.safe), null);
        return finish(prepare(ins, archive, workDir, opt, progress), null, null, images, progress);
    }

    /** Repère le fichier de la discussion et son nom. */
    public static Inspection inspect(File inputDir, Options opt) throws IOException {
        List<File> all = new ArrayList<>();
        listFiles(inputDir, all);
        File chat = findChatFile(all);
        if (chat == null) {
            throw new IOException("Aucune discussion WhatsApp trouvée : le partage doit contenir le fichier .txt de l’export.");
        }
        Inspection ins = new Inspection();
        ins.chat = chat;
        ins.files = all;
        ins.title = guessTitle(chat.getName(), opt.titleHint);
        ins.safe = safeFileName(ins.title);
        return ins;
    }

    /**
     * Range les médias du nouvel export dans l'archive, y conserve le texte de l'export, fusionne
     * tous les exports de la discussion et repère les liens.
     *
     * @param archive archive de la discussion (vide pour une première conversion)
     */
    public static Prepared prepare(Inspection ins, Archive archive, File workDir, Options opt,
                                   ProgressListener progress) throws IOException {
        progress.onProgress("Lecture de la discussion", 0, 0);
        //noinspection ResultOfMethodCallIgnored
        archive.dir.mkdirs();

        // Médias déjà présents dans l'archive
        Map<String, MediaFile> media = new LinkedHashMap<>();
        for (String[] r : archive.readTable(MEDIA_INDEX)) {
            if (r.length < 4) continue;
            MediaKind kind;
            try {
                kind = MediaKind.valueOf(r[2]);
            } catch (IllegalArgumentException e) {
                kind = MediaKind.of(r[0]);
            }
            long size;
            try {
                size = Long.parseLong(r[3]);
            } catch (NumberFormatException e) {
                size = 0;
            }
            media.put(r[0].toLowerCase(Locale.ROOT), new MediaFile(r[0], r[1], archive.file(r[1]), kind, size));
        }

        // Rangement des nouveaux médias
        int n = 0, total = ins.files.size() - 1;
        for (File f : ins.files) {
            if (f.equals(ins.chat)) continue;
            if (progress.isCancelled()) throw new ProgressListener.CancelledException();
            progress.onProgress("Rangement des médias", ++n, total);
            String key = f.getName().toLowerCase(Locale.ROOT);
            if (media.containsKey(key)) continue; // déjà dans l'archive
            if (f.getName().toLowerCase(Locale.ROOT).endsWith(".txt") && ChatParser.looksLikeChat(readHead(f))) continue;
            MediaKind kind = MediaKind.of(f.getName());
            File dir = archive.file(kind.folder);
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
            File dest = uniqueFile(dir, f.getName());
            long size = f.length();
            if (!f.renameTo(dest)) copyFile(f, dest);
            String rel = kind.folder + "/" + dest.getName();
            archive.markChanged(rel);
            media.put(key, new MediaFile(f.getName(), rel, dest, kind, size));
        }

        // Texte de l'export, conservé à côté des précédents (sauf s'il est identique à l'un d'eux)
        String newText = readUtf8(ins.chat);
        File textsDir = archive.file(Archive.TEXTS);
        //noinspection ResultOfMethodCallIgnored
        textsDir.mkdirs();
        File[] previous = textsDir.listFiles((d, name) -> name.toLowerCase(Locale.ROOT).endsWith(".txt"));
        List<File> texts = new ArrayList<>(previous == null ? new ArrayList<>() : Arrays.asList(previous));
        // Ordre chronologique des exports (date inscrite dans le nom du fichier), indispensable à la fusion
        texts.sort((a, b) -> {
            int c = exportStamp(a.getName()).compareTo(exportStamp(b.getName()));
            return c != 0 ? c : a.getName().compareTo(b.getName());
        });
        boolean duplicate = false;
        for (File t : texts) {
            if (t.length() == ins.chat.length() && readUtf8(t).equals(newText)) duplicate = true;
        }

        List<String> names = new ArrayList<>();
        for (MediaFile mf : media.values()) names.add(mf.name);
        ChatParser parser = new ChatParser(names, opt.dayFirstByDefault, ins.title);

        List<List<Message>> older = new ArrayList<>();
        for (File t : texts) older.add(parser.parse(readUtf8(t)));
        List<Message> fresh = parser.parse(newText);
        if (fresh.isEmpty()) {
            throw new IOException("Le fichier « " + ins.chat.getName() + " » ne contient aucun message reconnu.");
        }

        Prepared p = new Prepared();
        p.title = ins.title;
        p.safe = archive.dir.getName();
        p.archive = archive;
        p.opt = opt;
        p.workDir = workDir;
        p.media = media;
        p.update = !older.isEmpty();
        p.previousMessages = p.update ? countUser(ChatMerge.mergeChronological(older)) : 0;

        List<List<Message>> all = new ArrayList<>(older);
        if (!duplicate) {
            all.add(fresh);
            String base = ins.chat.getName().replaceAll("(?i)\\.txt$", "");
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH'h'mm"));
            String name = safeFileName(base + " - export du " + stamp) + ".txt";
            File dest = uniqueFile(textsDir, name);
            try (OutputStream os = new FileOutputStream(dest)) {
                os.write(newText.getBytes(StandardCharsets.UTF_8));
            }
            archive.markChanged(Archive.TEXTS + "/" + dest.getName());
        }
        p.exports = all.size();
        Set<String> cited = new HashSet<>();
        for (List<Message> l : all) {
            for (Message m : l) for (String a : m.attachments) cited.add(a.toLowerCase(Locale.ROOT));
        }
        p.messages = MediaRecovery.recover(ChatMerge.mergeChronological(all), names, cited);
        p.totalMessages = countUser(p.messages);
        p.warning = startWarning(fresh, total > 0, p.update);

        // Liens, et aperçus déjà connus
        p.cachedPreviews = new HashMap<>();
        p.failedPreviews = new HashSet<>();
        for (String[] r : archive.readTable(PREVIEW_INDEX)) {
            if (r.length < 5) continue;
            if ("x".equals(r[1])) {
                p.failedPreviews.add(r[0]);
            } else {
                File img = r[4].isEmpty() ? null : archive.file(PREVIEW_DIR + "/" + r[4]);
                p.cachedPreviews.put(r[0], new LinkPreviewFetcher.Preview(r[0], blank(r[2]), blank(r[3]), img));
            }
        }
        p.links = Links.collect(p.messages);
        p.linksToFetch = new ArrayList<>();
        for (String l : p.links) {
            if (p.cachedPreviews.containsKey(l) || p.failedPreviews.contains(l)) continue;
            p.linksToFetch.add(l);
            if (Links.youtubeId(l) != null) p.youtubeLinks++;
        }
        return p;
    }

    /**
     * Écrit le document Word, les index de l'archive et, en mode sans dossier, l'archive .zip.
     *
     * @param fetched aperçus obtenus pour {@link Prepared#linksToFetch} (peut être {@code null})
     * @param failed  liens pour lesquels aucun aperçu n'a pu être obtenu (peut être {@code null})
     */
    public static Result finish(Prepared p, Map<String, LinkPreviewFetcher.Preview> fetched, Collection<String> failed,
                                ImageProcessor images, ProgressListener progress) throws IOException {
        Archive archive = p.archive;
        p.messages = HdDuplicates.hide(p.messages, p.media, archive, images, progress);

        // Aperçus : ceux déjà connus, plus les nouveaux (images rangées dans l'archive)
        Map<String, LinkPreviewFetcher.Preview> previews = new HashMap<>(p.cachedPreviews);
        if (fetched != null) {
            int k = 0;
            File dir = archive.file(PREVIEW_DIR);
            for (Map.Entry<String, LinkPreviewFetcher.Preview> e : fetched.entrySet()) {
                LinkPreviewFetcher.Preview pv = e.getValue();
                File img = null;
                if (pv.image != null && pv.image.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                    String ext = MediaKind.extension(pv.image.getName());
                    File dest;
                    do {
                        dest = new File(dir, "a" + System.currentTimeMillis() + "-" + (++k) + "." + ext);
                    } while (dest.exists());
                    if (!pv.image.renameTo(dest)) copyFile(pv.image, dest);
                    archive.markChanged(PREVIEW_DIR + "/" + dest.getName());
                    img = dest;
                }
                previews.put(e.getKey(), new LinkPreviewFetcher.Preview(pv.url, pv.title, pv.site, img));
            }
        }
        Set<String> failedAll = new HashSet<>(p.failedPreviews);
        if (failed != null) failedAll.addAll(failed);
        failedAll.removeAll(previews.keySet());
        if (fetched != null || failed != null) {
            List<String[]> rows = new ArrayList<>();
            for (LinkPreviewFetcher.Preview pv : previews.values()) {
                rows.add(new String[]{pv.url, "ok", nz(pv.title), nz(pv.site), pv.image == null ? "" : pv.image.getName()});
            }
            for (String f : failedAll) rows.add(new String[]{f, "x", "", "", ""});
            rows.sort((a, b) -> a[0].compareTo(b[0]));
            archive.writeTable(PREVIEW_INDEX, "adresse\tétat\ttitre\tsite\timage", rows);
        }

        // Documents Word : un par année (ou un seul) ; seuls ceux dont le contenu a changé sont réécrits
        // Photos réduites pour le Word : gardées seulement le temps de la conversion (pas de doublon des
        // photos dans l'archive). Les anciennes versions les conservaient dans .chat2doc/vignettes : on les retire.
        ThumbCache cache = new ThumbCache(new Archive(new File(p.workDir, "vignettes"), null));
        archive.remove(Archive.STATE + "/vignettes");
        ThumbCache videoCache = new ThumbCache(archive, VIDEO_FRAMES);
        Map<String, List<Message>> byVolume = volumes(p, cache);
        Map<String, String> oldPrints = new HashMap<>();
        Set<String> oldDocs = new HashSet<>();
        for (String[] row : archive.readTable(VOLUMES)) {
            if (row.length >= 3) {
                oldPrints.put(row[1], row[2]);
                oldDocs.add(row[1]);
            }
        }
        for (String[] row : archive.readTable(SUMMARY)) {
            if (row.length >= 7) oldDocs.addAll(Arrays.asList(row[6].split("\\|"))); // version 1.3 : document unique
        }

        List<String> names = new ArrayList<>(), labels = new ArrayList<>();
        for (String v : byVolume.keySet()) {
            names.add(v.isEmpty() ? p.safe + ".docx" : v + " - " + p.safe + ".docx"); // l'année d'abord : lisible même tronqué
            labels.add(v);
        }
        Map<String, String> colors = DocxWriter.colorsFor(p.messages);
        File tmp = new File(p.workDir, "docx-tmp");
        List<String> volumeRows = new ArrayList<>();
        List<String[]> rowsVol = new ArrayList<>();
        int embedded = 0, k = 0;
        List<String> rewritten = new ArrayList<>();
        // D'abord repérer les documents à réécrire, pour pouvoir annoncer combien il en reste
        for (Map.Entry<String, List<Message>> e : byVolume.entrySet()) {
            String name = names.get(k), label = labels.get(k);
            k++;
            String print = fingerprint(e.getValue(), previews, p.opt.imageMaxPx, label, names);
            rowsVol.add(new String[]{label, name, print, String.valueOf(countUser(e.getValue()))});
            volumeRows.add(name);
            boolean present = archive.isRemote() || archive.file(name).exists();
            if (print.equals(oldPrints.get(name)) && present && oldDocs.contains(name)) {
                embedded += countPictures(e.getValue(), p.media);
                continue; // inchangé
            }
            rewritten.add(name);
        }
        k = 0;
        int written = 0;
        for (Map.Entry<String, List<Message>> e : byVolume.entrySet()) {
            String name = names.get(k), label = labels.get(k);
            k++;
            if (!rewritten.contains(name)) continue;
            if (progress.isCancelled()) throw new ProgressListener.CancelledException();
            progress.onDocument(name, ++written, rewritten.size());
            Zips.deleteRecursively(tmp);
            //noinspection ResultOfMethodCallIgnored
            tmp.mkdirs();
            DocxWriter writer = new DocxWriter(tmp, images, p.opt.imageMaxPx, archive, cache, videoCache);
            writer.setColors(colors);
            if (!label.isEmpty()) writer.setVolume(label, otherLabels(labels, label), p.safe);
            writer.write(archive.file(name), p.title, e.getValue(), p.media, previews, progress);
            embedded += writer.getEmbeddedPictures();
            archive.markChanged(name);
        }
        progress.onDocument(null, 0, 0);
        cache.save();
        videoCache.save();
        Zips.deleteRecursively(tmp);
        for (String old : oldDocs) if (!volumeRows.contains(old)) archive.remove(old); // découpage modifié
        archive.writeTable(VOLUMES, "volume\tdocument\tempreinte\tmessages", rowsVol);

        // Pièces jointes (hors photos) dans l'ordre de la discussion, avec leur document Word :
        // l'appli les liste ainsi, document par document, mois par mois
        List<String[]> pieces = new ArrayList<>();
        int vi = 0;
        for (List<Message> msgs : byVolume.values()) {
            String doc = names.get(vi++);
            for (Message m : msgs) {
                for (String a : m.attachments) {
                    MediaFile mf = p.media.get(a.toLowerCase(Locale.ROOT));
                    if (mf == null || mf.kind.isImage()) continue;
                    pieces.add(new String[]{doc, m.time.toString(), m.sender == null ? "" : m.sender,
                            mf.relativePath, mf.kind.name()});
                }
            }
        }
        archive.writeTable(PIECES, "document\tdate\texpéditeur\tchemin\ttype", pieces);
        String docxName = names.get(names.size() - 1);
        File docx = archive.file(docxName);

        // Index des médias
        List<String[]> rows = new ArrayList<>();
        for (MediaFile mf : p.media.values()) {
            rows.add(new String[]{mf.name, mf.relativePath, mf.kind.name(), String.valueOf(mf.size)});
        }
        archive.writeTable(MEDIA_INDEX, "nom\tchemin\ttype\ttaille", rows);

        // Résumé, pour la liste des discussions enregistrées
        DocxWriter.Stats st = DocxWriter.computeStats(p.messages, p.media);
        List<String[]> summary = new ArrayList<>();
        summary.add(new String[]{p.title, st.first == null ? "" : st.first.toString(), st.last == null ? "" : st.last.toString(),
                String.valueOf(st.messages), String.valueOf(p.exports), LocalDateTime.now().withNano(0).toString(),
                String.join("|", volumeRows)});
        archive.writeTable(SUMMARY, "titre\tpremier message\tdernier message\tmessages\texports\tmise à jour\tdocument", summary);

        Result r = new Result();
        r.title = p.title;
        r.folder = archive.dir;
        r.docx = docx;
        r.docxName = docxName;
        r.stats = DocxWriter.computeStats(p.messages, p.media);
        r.embeddedPictures = embedded;
        r.volumes = volumeRows;
        r.rewritten = rewritten;
        r.mediaFiles = p.media.size();
        r.links = p.links.size();
        r.previews = 0;
        for (String l : p.links) if (previews.containsKey(l)) r.previews++;
        r.update = p.update;
        r.exports = p.exports;
        r.newMessages = p.totalMessages - p.previousMessages;
        r.warning = p.warning;
        r.archive = archive;

        if (p.opt.makeZip) {
            File zip = new File(archive.dir.getParentFile(), p.safe + " - Chat2Doc " + LocalDate.now() + ".zip");
            Zips.zipFolder(archive.dir, zip, progress);
            r.zip = zip;
        }
        return r;
    }

    // ------------------------------------------------------------------------------------------------

    /**
     * Répartition des messages en documents. En mode automatique, les années consécutives sont
     * regroupées tant que la taille estimée reste sous le seuil ; une année seule peut le dépasser.
     * Libellés : « » (document unique), « 2025 » ou « 2025-2027 ».
     */
    private static Map<String, List<Message>> volumes(Prepared p, ThumbCache cache) {
        Map<String, List<Message>> out = new LinkedHashMap<>();
        if (p.opt.split == SPLIT_NONE || p.messages.isEmpty()) {
            out.put("", p.messages);
            return out;
        }
        Map<Integer, List<Message>> years = new java.util.TreeMap<>();
        for (Message m : p.messages) years.computeIfAbsent(m.time.getYear(), x -> new ArrayList<>()).add(m);
        if (p.opt.split == SPLIT_YEAR) {
            for (Map.Entry<Integer, List<Message>> e : years.entrySet()) out.put(String.valueOf(e.getKey()), e.getValue());
            return out;
        }
        List<List<Integer>> groups = new ArrayList<>();
        List<Integer> cur = new ArrayList<>();
        long curSize = 0;
        for (Map.Entry<Integer, List<Message>> e : years.entrySet()) {
            long size = estimate(e.getValue(), p, cache);
            if (!cur.isEmpty() && curSize + size > p.opt.maxBytes) {
                groups.add(cur);
                cur = new ArrayList<>();
                curSize = 0;
            }
            cur.add(e.getKey());
            curSize += size;
        }
        groups.add(cur);
        for (List<Integer> g : groups) {
            String label = groups.size() == 1 ? ""
                    : g.size() == 1 ? String.valueOf(g.get(0)) : g.get(0) + "-" + g.get(g.size() - 1);
            List<Message> msgs = new ArrayList<>();
            for (Integer y : g) msgs.addAll(years.get(y));
            out.put(label, msgs);
        }
        return out;
    }

    /** Taille estimée d'un document Word contenant ces messages (photos réduites comprises). */
    private static long estimate(List<Message> msgs, Prepared p, ThumbCache cache) {
        int px = p.opt.imageMaxPx;
        long total = 20_000;
        for (Message m : msgs) {
            total += 300 + (m.text == null ? 0 : m.text.length() / 3);
            for (String a : m.attachments) {
                MediaFile mf = p.media.get(a.toLowerCase(Locale.ROOT));
                if (mf != null && mf.kind == MediaKind.VIDEO) total += 50_000; // image de la vidéo
                if (mf == null || !mf.kind.isImage()) continue;
                if (px == 0) {
                    total += mf.size;
                    continue;
                }
                ThumbCache.Entry e = cache.get(mf.relativePath + "|" + px);
                long est = e != null ? (long) (e.width * (long) e.height * 0.22)
                        : (long) Math.min(mf.size, px * (long) px * 0.75 * 0.22);
                total += mf.kind == MediaKind.STICKER ? Math.min(est, 40_000) : est;
            }
            if (m.text != null && !m.text.isEmpty() && m.text.contains("://")) total += 20_000;
        }
        return total;
    }

    /** Autres volumes, pour la page de garde (« Les autres années : 2024, 2026 »). */
    private static List<String> otherLabels(List<String> labels, String current) {
        List<String> out = new ArrayList<>(labels);
        out.remove(current);
        return out;
    }

    private static int countPictures(List<Message> msgs, Map<String, MediaFile> media) {
        int n = 0;
        for (Message m : msgs) {
            for (String a : m.attachments) {
                MediaFile mf = media.get(a.toLowerCase(Locale.ROOT));
                if (mf != null && mf.kind.isImage()) n++;
            }
        }
        return n;
    }

    /** Empreinte du contenu d'un volume : s'il n'a pas changé, inutile de réécrire le document. */
    private static String fingerprint(List<Message> msgs, Map<String, LinkPreviewFetcher.Preview> previews,
                                      int maxPx, String label, List<String> allNames) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
            StringBuilder sb = new StringBuilder();
            sb.append(FORMAT_VERSION).append('|').append(maxPx).append('|').append(label).append('|')
                    .append(String.join(",", allNames)).append('\n');
            for (Message m : msgs) {
                sb.append(ChatMerge.key(m)).append('|').append(m.attachments).append('|')
                        .append(m.mediaOmitted).append(m.deleted).append(m.edited)
                        .append(m.recovered ? "R" : "").append(m.hdVersion == null ? "" : "HD" + m.hdVersion).append('\n');
                for (Links.Found f : Links.find(m.text)) {
                    LinkPreviewFetcher.Preview pv = previews.get(f.url);
                    if (pv != null) sb.append("L").append(f.url).append(pv.title).append(pv.site).append(pv.image != null).append('\n');
                }
                if (sb.length() > 1 << 16) {
                    md.update(sb.toString().getBytes(StandardCharsets.UTF_8));
                    sb.setLength(0);
                }
            }
            md.update(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : md.digest()) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return String.valueOf(System.nanoTime());
        }
    }

    private static final Pattern EXPORT_STAMP = Pattern.compile("export du (\\d{4}-\\d{2}-\\d{2} \\d{2}h\\d{2})");

    /** Date de l'export inscrite dans le nom du fichier texte (vide si absente : placé en premier). */
    private static String exportStamp(String name) {
        java.util.regex.Matcher m = EXPORT_STAMP.matcher(name);
        return m.find() ? m.group(1) : "";
    }

    private static int countUser(List<Message> msgs) {
        int n = 0;
        for (Message m : msgs) if (!m.isSystem()) n++;
        return n;
    }

    /**
     * WhatsApp n'exporte que les messages récents des très longues discussions, avec une limite non publiée
     * qui varie selon les téléphones (10 000 messages avec médias et 40 000 sans sont souvent cités, mais des
     * exports avec médias bien plus longs existent). À partir de ces nombres, on invite donc à vérifier le
     * début, sans rien affirmer, et seulement à la première conversion.
     */
    static String startWarning(List<Message> fresh, boolean withMedia, boolean update) {
        int n = countUser(fresh);
        if (update || n < (withMedia ? 9500 : 39000)) return null;
        String start = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH).format(fresh.get(0).time);
        return "Discussion très longue : elle commence ici au " + start + ". Vérifiez dans WhatsApp que c’est bien "
                + "son début, car WhatsApp n’exporte parfois que les messages récents."
                + (withMedia ? " S’il en manque, exportez-la aussi « sans les médias » : cet export remonte "
                + "souvent plus loin, et Chat2Doc réunira les deux." : "");
    }

    private static String blank(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static void listFiles(File dir, List<File> out) {
        File[] list = dir.listFiles();
        if (list == null) return;
        Arrays.sort(list);
        for (File f : list) {
            String name = f.getName();
            if (name.startsWith(".") || name.equals("__MACOSX")) continue;
            if (f.isDirectory()) listFiles(f, out);
            else out.add(f);
        }
    }

    /** Le fichier de la discussion : « _chat.txt » (iPhone), sinon le plus gros .txt qui ressemble à un export. */
    static File findChatFile(List<File> files) throws IOException {
        File best = null;
        for (File f : files) {
            String name = f.getName().toLowerCase(Locale.ROOT);
            if (!name.endsWith(".txt")) continue;
            if (name.equals("_chat.txt")) return f;
            if (!ChatParser.looksLikeChat(readHead(f))) continue;
            if (best == null || f.length() > best.length()) best = f;
        }
        return best;
    }

    /** « Discussion WhatsApp avec Famille.txt » → « Famille ». */
    static String guessTitle(String chatFileName, String hint) {
        String t = stripTitle(chatFileName);
        if (t.isEmpty() || t.equalsIgnoreCase("_chat")) t = hint == null ? "" : stripTitle(hint);
        if (t.isEmpty() || t.equalsIgnoreCase("_chat")) t = "Discussion WhatsApp";
        return t;
    }

    private static String stripTitle(String s) {
        s = ChatParser.clean(s).trim();
        s = s.replaceAll("(?i)\\.(txt|zip)$", "").trim();
        s = TITLE_PREFIX.matcher(s).replaceFirst("").trim();
        return s;
    }

    /** Nom utilisable comme nom de fichier sous Windows, Android et macOS. */
    public static String safeFileName(String s) {
        String r = s.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1F\\x7F]", "_").trim();
        while (r.endsWith(".")) r = r.substring(0, r.length() - 1);
        if (r.length() > 80) r = r.substring(0, 80).trim();
        return r.isEmpty() ? "Discussion WhatsApp" : r;
    }

    private static File uniqueFile(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name, ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 2; ; i++) {
            f = new File(dir, base + " (" + i + ")" + ext);
            if (!f.exists()) return f;
        }
    }

    private static void copyFile(File from, File to) throws IOException {
        java.nio.file.Files.copy(from.toPath(), to.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    static String readUtf8(File f) throws IOException {
        try (InputStream is = new FileInputStream(f)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream((int) Math.min(f.length(), Integer.MAX_VALUE));
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String readHead(File f) throws IOException {
        try (InputStream is = new FileInputStream(f)) {
            byte[] buf = new byte[8192];
            int n = is.read(buf);
            return n <= 0 ? "" : new String(buf, 0, n, StandardCharsets.UTF_8);
        }
    }
}
