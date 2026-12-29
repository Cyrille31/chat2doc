/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Photos HD : WhatsApp exporte deux messages, l'un avec la version légère, l'autre avec la version HD.
 * Le document montre la version légère, avec un lien vers la version HD ; les deux fichiers restent
 * dans « Photos ».
 *
 * <p>Deux photos sont rapprochées si elles ont le même auteur, la même minute et la même légende, des
 * tailles différentes mais les mêmes proportions, et si leurs images se ressemblent ({@link PhotoGrid}).
 * Tailles et comparaisons sont conservées dans l'archive pour ne pas relire les photos à chaque mise à jour.
 */
final class HdDuplicates {

    private static final String INDEX = Archive.STATE + "/photos-hd.tsv";
    /** La version HD est au moins 1,15 fois plus grande ; tolérance de 1 % sur les proportions. */
    private static final double MIN_RATIO = 1.15, SHAPE_TOLERANCE = 0.01;

    private final Archive archive;
    private final ImageProcessor images;
    private final Map<String, int[]> sizes = new HashMap<>();
    private final Map<String, Boolean> pairs = new HashMap<>();
    private boolean dirty;

    private HdDuplicates(Archive archive, ImageProcessor images) {
        this.archive = archive;
        this.images = images;
        for (String[] r : archive.readTable(INDEX)) {
            if (r.length < 4) continue;
            try {
                if (r[0].equals("taille")) sizes.put(r[1], new int[]{Integer.parseInt(r[2]), Integer.parseInt(r[3])});
                else if (r[0].equals("paire")) pairs.put(r[1] + "|" + r[2], r[3].equals("oui"));
            } catch (NumberFormatException ignored) {
                // ligne abîmée : ignorée
            }
        }
    }

    static List<Message> hide(List<Message> msgs, Map<String, MediaFile> media, Archive archive,
                              ImageProcessor images, ProgressListener progress) throws IOException {
        HdDuplicates d = new HdDuplicates(archive, images);
        List<Message> out = new ArrayList<>(msgs.size());
        int i = 0;
        while (i < msgs.size()) {
            Message first = msgs.get(i);
            int end = i + 1;
            while (end < msgs.size() && msgs.get(end).time.equals(first.time)
                    && Objects.equals(msgs.get(end).sender, first.sender)) end++;
            if (end - i > 1 && first.sender != null) {
                if (progress.isCancelled()) throw new ProgressListener.CancelledException();
                progress.onProgress("Recherche des photos en double", end, msgs.size());
                d.hideInGroup(msgs.subList(i, end), media, out);
            } else {
                out.addAll(msgs.subList(i, end));
            }
            i = end;
        }
        d.save();
        return out;
    }

    /** Messages d'un même auteur dans la même minute. */
    private void hideInGroup(List<Message> group, Map<String, MediaFile> media, List<Message> out) {
        List<Message> hidden = new ArrayList<>();
        for (Message hd : group) {
            MediaFile big = onlyPhoto(hd, media);
            if (big == null || hd.hdVersion != null) continue;
            for (Message light : group) {
                if (light == hd || light.hdVersion != null || hidden.contains(light) || !light.text.equals(hd.text)) continue;
                MediaFile small = onlyPhoto(light, media);
                if (small == null || !samePhoto(small, big)) continue;
                light.hdVersion = hd.attachments.get(0);
                hidden.add(hd);
                break;
            }
        }
        for (Message m : group) if (!hidden.contains(m)) out.add(m);
    }

    private boolean samePhoto(MediaFile small, MediaFile big) {
        int[] s = size(small), b = size(big);
        if (s[0] <= 0 || b[0] <= 0 || b[0] < s[0] * MIN_RATIO) return false;
        double shape = ((double) s[0] / s[1]) / ((double) b[0] / b[1]);
        if (Math.abs(shape - 1) > SHAPE_TOLERANCE) return false;
        String key = small.relativePath + "|" + big.relativePath;
        Boolean known = pairs.get(key);
        if (known != null) return known;
        PhotoGrid gs = grid(small), gb = gs == null ? null : grid(big);
        boolean same = gb != null && gs.sameImage(gb);
        pairs.put(key, same);
        dirty = true;
        return same;
    }

    /** Largeur et hauteur ; zéro si la photo n'est pas lisible. */
    private int[] size(MediaFile f) {
        int[] known = sizes.get(f.relativePath);
        if (known != null) return known;
        int[] wh = read(f, images::size);
        if (wh == null || wh.length < 2 || wh[0] <= 0 || wh[1] <= 0) wh = new int[]{0, 0};
        sizes.put(f.relativePath, wh);
        dirty = true;
        return wh;
    }

    private PhotoGrid grid(MediaFile f) {
        ImageProcessor.Pixels p = read(f, images::pixels);
        return p == null ? null : new PhotoGrid(p);
    }

    private interface Reader<T> {
        T read(File f) throws IOException;
    }

    private <T> T read(MediaFile f, Reader<T> reader) {
        File src = archive.fetch(f.relativePath);
        if (src == null) return null;
        try {
            return reader.read(src);
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return null;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            if (archive.isTransient(src, f.relativePath)) src.delete();
        }
    }

    private void save() throws IOException {
        if (!dirty) return;
        List<String[]> rows = new ArrayList<>();
        sizes.forEach((k, v) -> rows.add(new String[]{"taille", k, String.valueOf(v[0]), String.valueOf(v[1])}));
        pairs.forEach((k, v) -> {
            int p = k.indexOf('|');
            rows.add(new String[]{"paire", k.substring(0, p), k.substring(p + 1), v ? "oui" : "non"});
        });
        rows.sort((a, b) -> String.join("\t", a).compareTo(String.join("\t", b)));
        archive.writeTable(INDEX, "genre\tphoto\tlargeur ou photo HD\thauteur ou résultat", rows);
    }

    private static MediaFile onlyPhoto(Message m, Map<String, MediaFile> media) {
        if (m.attachments.size() != 1) return null;
        MediaFile f = media.get(m.attachments.get(0).toLowerCase(Locale.ROOT));
        return f != null && f.kind == MediaKind.PHOTO ? f : null;
    }
}
