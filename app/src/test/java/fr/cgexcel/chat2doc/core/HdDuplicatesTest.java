/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Random;
import java.util.zip.ZipFile;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Photo exportée deux fois par WhatsApp (version légère et version HD). */
public class HdDuplicatesTest {

    @Rule
    public final TemporaryFolder dir = new TemporaryFolder();
    private int reads;

    /** Image de synthèse : {@code seed} donne le contenu, indépendamment de la taille. */
    private static final class Img {
        final boolean page;
        final int seed, w, h;

        Img(boolean page, int seed, int w, int h) {
            this.page = page;
            this.seed = seed;
            this.w = w;
            this.h = h;
        }

        static Img read(File f) throws IOException {
            String[] p = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split(" ");
            return new Img(p[0].equals("page"), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
        }

        byte[] bytes() {
            return ((page ? "page " : "photo ") + seed + " " + w + " " + h).getBytes(StandardCharsets.UTF_8);
        }

        ImageProcessor.Pixels pixels() {
            int[] px = new int[w * h];
            java.util.Arrays.fill(px, page ? 0xFFFFFF : 0x808080);
            Random r = new Random(seed);
            for (int k = 0; k < 30; k++) {
                // Page : lignes de texte de longueurs variées ; photo : rectangles de couleur
                double x = page ? 0.1 : r.nextDouble() * 0.8, y = page ? (k + 2) / 34.0 : r.nextDouble() * 0.8;
                double dx = page ? 0.8 * r.nextDouble() : 0.25, dy = page ? 0.007 : 0.25;
                int color = page ? 0 : r.nextInt(1 << 24);
                for (int j = (int) (y * h); j < Math.min(h, (y + dy) * h); j++) {
                    for (int i = (int) (x * w); i < Math.min(w, (x + dx) * w); i++) px[j * w + i] = color;
                }
            }
            return new ImageProcessor.Pixels(px, w, h);
        }
    }

    private static Img photo(int seed, int w, int h) {
        return new Img(false, seed, w, h);
    }

    private static Img page(int seed, int w, int h) {
        return new Img(true, seed, w, h);
    }

    private final ImageProcessor images = new ImageProcessor() {
        @Override public Result process(File f, int maxPx) throws IOException {
            Img i = Img.read(f);
            return new Result(i.bytes(), "jpg", i.w, i.h);
        }
        @Override public int[] size(File f) throws IOException {
            reads++;
            Img i = Img.read(f);
            return new int[]{i.w, i.h};
        }
        @Override public Pixels pixels(File f) throws IOException {
            reads++;
            return Img.read(f).pixels();
        }
    };

    private Converter.Result convert(String run, String chat, Object... files) throws Exception {
        File in = dir.newFolder(run + "-in");
        Files.write(new File(in, "Discussion WhatsApp avec Famille.txt").toPath(), chat.getBytes(StandardCharsets.UTF_8));
        for (int i = 0; i < files.length; i += 2) Files.write(new File(in, (String) files[i]).toPath(), ((Img) files[i + 1]).bytes());
        Converter.Options opt = new Converter.Options();
        opt.makeZip = false;
        return Converter.convert(in, new File(dir.getRoot(), "out"), dir.newFolder(run + "-work"), opt, images, ProgressListener.NONE);
    }

    private static String entry(File docx, String name) throws IOException {
        try (ZipFile z = new ZipFile(docx); InputStream is = z.getInputStream(z.getEntry(name))) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static int pictures(Converter.Result r) throws IOException {
        return entry(r.docx, "word/document.xml").split("<w:drawing>", -1).length - 1;
    }

    private static String msg(String file) {
        return "27/12/2026, 08:20 - Paul: " + file + " (fichier joint)\n";
    }

    @Test
    public void versionLegereMontreeAvecLienVersLaHd() throws Exception {
        String chat = msg("a.jpg") + msg("b.jpg") + "27/12/2026, 09:00 - Marie: Oh\n";
        Converter.Result r = convert("un", chat, "a.jpg", photo(1, 600, 800), "b.jpg", photo(1, 1200, 1600));
        assertEquals(1, pictures(r));
        String doc = entry(r.docx, "word/document.xml");
        assertTrue(doc.contains("name=\"a.jpg\""));
        assertTrue(doc.contains("Voir en haute définition"));
        assertTrue(entry(r.docx, "word/_rels/document.xml.rels").contains("Target=\"Photos/b.jpg\""));
        assertTrue(new File(r.folder, "Photos/a.jpg").exists() && new File(r.folder, "Photos/b.jpg").exists());

        // Mise à jour : même résultat, sans relire les photos pour les comparer
        int before = reads;
        r = convert("deux", chat + "27/12/2026, 10:00 - Marie: Merci");
        assertEquals(1, pictures(r));
        assertEquals(before, reads);
        assertEquals("un seul nouveau message", 1, r.newMessages);
    }

    @Test
    public void plusieursPhotosHdMelangees() throws Exception {
        Converter.Result r = convert("m", msg("a.jpg") + msg("b.jpg") + msg("B.hd.jpg") + msg("A.hd.jpg"),
                "a.jpg", photo(1, 600, 800), "b.jpg", photo(2, 600, 800),
                "A.hd.jpg", photo(1, 1200, 1600), "B.hd.jpg", photo(2, 1200, 1600));
        assertEquals(2, pictures(r));
    }

    @Test
    public void photosDifferentesToujoursMontrees() throws Exception {
        assertEquals(2, pictures(convert("d", msg("a.jpg") + msg("b.jpg"),
                "a.jpg", photo(1, 600, 800), "b.jpg", photo(2, 1200, 1600))));
    }

    @Test
    public void pagesDeTexteDifferentes() {
        assertFalse(grid(page(1, 600, 800)).sameImage(grid(page(2, 1200, 1600))));
        assertTrue(grid(photo(3, 600, 800)).sameImage(grid(photo(3, 1500, 2000))));
    }

    @Test
    public void troisCopiesLienConserve() throws Exception {
        Converter.Result r = convert("t", msg("c.jpg") + msg("b.jpg") + msg("a.jpg"),
                "a.jpg", photo(1, 600, 800), "b.jpg", photo(1, 1200, 1600), "c.jpg", photo(1, 2400, 3200));
        String rels = entry(r.docx, "word/_rels/document.xml.rels");
        String doc = entry(r.docx, "word/document.xml");
        // Chaque copie est soit montrée, soit accessible par un lien
        for (String f : new String[]{"a", "b", "c"}) {
            assertTrue(f, doc.contains("name=\"" + f + ".jpg\"") || rels.contains("Target=\"Photos/" + f + ".jpg\""));
        }
    }

    private static PhotoGrid grid(Img i) {
        return new PhotoGrid(i.pixels());
    }
}
