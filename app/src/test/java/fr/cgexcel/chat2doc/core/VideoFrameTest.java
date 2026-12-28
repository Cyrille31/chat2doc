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
import java.util.zip.ZipFile;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Image des vidéos dans le document Word. */
public class VideoFrameTest {

    @Rule
    public final TemporaryFolder dir = new TemporaryFolder();
    private int reads;

    private Converter.Result convert(String run, String extra) throws Exception {
        File in = dir.newFolder(run + "-in"), work = dir.newFolder(run + "-work");
        String text = "27/12/2026 06:59 - Marie: Bonjour\n"
                + "27/12/2026 07:00 - Marie: VID-20261227-WA0000.mp4 (fichier joint)\n"
                + "27/12/2026 07:05 - Marie: VID-20261227-WA0001.mp4 (fichier joint)\nIllisible" + extra;
        Files.write(new File(in, "Discussion WhatsApp avec Famille.txt").toPath(), text.getBytes(StandardCharsets.UTF_8));
        Files.write(new File(in, "VID-20261227-WA0000.mp4").toPath(), new byte[]{1});
        Files.write(new File(in, "VID-20261227-WA0001.mp4").toPath(), new byte[]{0});
        Converter.Options opt = new Converter.Options();
        opt.makeZip = false;
        return Converter.convert(in, new File(dir.getRoot(), "out"), work, opt, new ImageProcessor() {
            @Override public Result process(File source, int maxPx) { return null; }
            @Override public Result videoFrame(File source, int maxPx) throws IOException {
                reads++;
                return Files.readAllBytes(source.toPath())[0] == 1 ? new Result(new byte[]{7}, "jpg", 800, 450) : null;
            }
        }, ProgressListener.NONE);
    }

    private static String entry(File docx, String name) throws IOException {
        try (ZipFile z = new ZipFile(docx); InputStream is = z.getInputStream(z.getEntry(name))) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    public void imageCliquableEtConservee() throws Exception {
        Converter.Result r = convert("un", "");
        String doc = entry(r.docx, "word/document.xml");
        assertEquals("une image pour la vidéo lisible seulement", 2, doc.split("<w:drawing>", -1).length);
        assertTrue(doc.contains("VID-20261227-WA0001.mp4 (")); // le lien reste, même sans image
        assertTrue(entry(r.docx, "word/_rels/document.xml.rels").contains("Target=\"Videos/VID-20261227-WA0000.mp4\""));
        assertEquals("une vidéo n'est pas une photo", 0, r.embeddedPictures);
        assertEquals(2, reads);

        // Mise à jour : document réécrit, sans relire aucune des deux vidéos
        r = convert("deux", "\n27/12/2026 09:00 - Paul: Merci");
        assertFalse(r.rewritten.isEmpty());
        assertEquals(2, entry(r.docx, "word/document.xml").split("<w:drawing>", -1).length);
        assertEquals(2, reads);
    }
}
