/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Annonce du document Word en cours et du nombre de documents à écrire. */
public class ConverterProgressTest {

    @Rule
    public final TemporaryFolder dir = new TemporaryFolder();

    private List<String> convert(String run, String... lines) throws Exception {
        File in = dir.newFolder(run + "-in"), work = dir.newFolder(run + "-work");
        File out = new File(dir.getRoot(), "out");
        Files.write(new File(in, "Discussion WhatsApp avec Famille.txt").toPath(),
                String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
        Converter.Options opt = new Converter.Options();
        opt.split = Converter.SPLIT_YEAR;
        opt.makeZip = false;
        List<String> seen = new ArrayList<>();
        Converter.convert(in, out, work, opt, (source, maxPx) -> null, new ProgressListener() {
            @Override public void onProgress(String stage, int done, int total) { }
            @Override public void onDocument(String name, int index, int total) {
                seen.add(name + " " + index + "/" + total);
            }
            @Override public boolean isCancelled() { return false; }
        });
        return seen;
    }

    @Test
    public void annonceSeulementLesDocumentsAEcrire() throws Exception {
        String a = "05/01/2024 09:01 - Marie: Bonne année !", b = "20/08/2025 10:00 - Paul: ok",
                c = "20/08/2026 10:00 - Marie: Coucou";
        assertEquals(Arrays.asList("2024 - Famille.docx 1/3", "2025 - Famille.docx 2/3",
                "2026 - Famille.docx 3/3", "null 0/0"), convert("un", a, b, c));
        // Mise à jour : seule l'année 2026 a changé
        assertEquals(Arrays.asList("2026 - Famille.docx 1/1", "null 0/0"),
                convert("deux", a, b, c, "21/08/2026 10:00 - Paul: Nouveau"));
        assertEquals(Arrays.asList("null 0/0"),
                convert("trois", a, b, c, "21/08/2026 10:00 - Paul: Nouveau"));
    }
}
