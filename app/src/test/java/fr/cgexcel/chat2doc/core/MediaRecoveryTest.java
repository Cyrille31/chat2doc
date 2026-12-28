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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.zip.ZipFile;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Médias fournis par WhatsApp mais annoncés « omis ». */
public class MediaRecoveryTest {

    private static final String A = "IMG-20261227-WA0001.jpg", B = "IMG-20261227-WA0002.jpg";
    private static final String CHAT = String.join("\n",
            "27/12/2026 06:59 - Marie: Bonjour",
            "27/12/2026 08:20 - Paul: <Médias omis>",
            "27/12/2026 08:20 - Paul: <Médias omis>",
            "On pense bien à toi",
            "28/12/2026 09:00 - Marie: Merci");

    @Rule
    public final TemporaryFolder dir = new TemporaryFolder();

    private static List<Message> recover(List<String> media, String... cited) {
        List<Message> msgs = new ChatParser(Collections.emptyList(), true, null).parse(CHAT);
        return MediaRecovery.recover(msgs, media, new HashSet<>(Arrays.asList(cited)));
    }

    @Test
    public void autantDeFichiersQueDeMediasOmis() {
        List<Message> r = recover(Arrays.asList(B, A, "facture.pdf"));
        assertEquals(5 - 1, r.size());
        assertEquals(Collections.singletonList(A), r.get(1).attachments);
        assertEquals(Collections.singletonList(B), r.get(2).attachments);
        assertEquals("On pense bien à toi", r.get(2).text);
        assertFalse(r.get(1).mediaOmitted);
    }

    @Test
    public void nombreDifferentMontreEnFinDeJournee() {
        List<Message> r = recover(Collections.singletonList(A));
        assertEquals(5, r.size());
        assertTrue(r.get(1).mediaOmitted);
        assertEquals(MediaRecovery.NOTE, r.get(3).text);
        assertEquals(Collections.singletonList(A), r.get(3).attachments);
    }

    @Test
    public void mediaDunMessageSupprimeNeRevientPas() {
        List<Message> r = recover(Arrays.asList(A, B), A.toLowerCase(), B.toLowerCase());
        assertEquals(4, r.size());
        assertTrue(r.get(1).attachments.isEmpty());
    }

    @Test
    public void photosDansLeDocument() throws Exception {
        File in = dir.newFolder("in");
        Files.write(new File(in, "Discussion WhatsApp avec Famille.txt").toPath(), CHAT.getBytes(StandardCharsets.UTF_8));
        for (String f : new String[]{A, B}) Files.write(new File(in, f).toPath(), new byte[]{1});
        Converter.Options opt = new Converter.Options();
        opt.makeZip = false;
        Converter.Result r = Converter.convert(in, dir.newFolder("out"), dir.newFolder("work"), opt,
                (source, maxPx) -> new ImageProcessor.Result(new byte[]{7}, "jpg", 600, 800), ProgressListener.NONE);
        try (ZipFile z = new ZipFile(r.docx); InputStream is = z.getInputStream(z.getEntry("word/document.xml"))) {
            String doc = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(2, doc.split("<w:drawing>", -1).length - 1);
            assertTrue(doc.contains("média replacé"));
            assertFalse(doc.contains("Média non inclus"));
        }
    }
}
