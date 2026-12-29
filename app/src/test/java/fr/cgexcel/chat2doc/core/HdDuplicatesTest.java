/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** Photo exportée deux fois par WhatsApp (version normale et version HD). */
public class HdDuplicatesTest {

    /** Fichiers restant affichés ; tailles : a.jpg 100, b.jpg 900, c.jpg 500. */
    private static String shown(String... lines) {
        Map<String, MediaFile> media = new HashMap<>();
        String[] names = {"a.jpg", "b.jpg", "c.jpg"};
        long[] sizes = {100, 900, 500};
        for (int i = 0; i < names.length; i++) {
            media.put(names[i], new MediaFile(names[i], "Photos/" + names[i], null, MediaKind.PHOTO, sizes[i]));
        }
        List<Message> msgs = new ChatParser(media.keySet(), true, null).parse(String.join("\n", lines));
        List<String> out = new ArrayList<>();
        for (Message m : HdDuplicates.hide(msgs, media)) out.addAll(m.attachments);
        return String.join(" ", out);
    }

    @Test
    public void seuleLaPlusGrandeEstMontree() {
        assertEquals("b.jpg", shown("27/12/2026, 08:20 - Paul: a.jpg (fichier joint)", "Bravo",
                "27/12/2026, 08:20 - Paul: b.jpg (fichier joint)", "Bravo"));
        assertEquals("b.jpg", shown("27/12/2026, 08:20 - Paul: b.jpg (fichier joint)", "Bravo",
                "27/12/2026, 08:20 - Paul: a.jpg (fichier joint)", "Bravo"));
    }

    @Test
    public void auMoindreDouteLesDeuxSontGardees() {
        String first = "27/12/2026, 08:20 - Paul: a.jpg (fichier joint)\nBravo\n";
        assertEquals("légende différente", "a.jpg b.jpg", shown(first + "27/12/2026, 08:20 - Paul: b.jpg (fichier joint)\nMerci"));
        assertEquals("autre auteur", "a.jpg b.jpg", shown(first + "27/12/2026, 08:20 - Marie: b.jpg (fichier joint)\nBravo"));
        assertEquals("autre minute", "a.jpg b.jpg", shown(first + "27/12/2026, 08:21 - Paul: b.jpg (fichier joint)\nBravo"));
        assertEquals("message entre les deux", "a.jpg b.jpg", shown(first + "27/12/2026, 08:20 - Marie: Oh\n"
                + "27/12/2026, 08:20 - Paul: b.jpg (fichier joint)\nBravo"));
        assertEquals("sans légende", "a.jpg b.jpg", shown("27/12/2026, 08:20 - Paul: a.jpg (fichier joint)\n"
                + "27/12/2026, 08:20 - Paul: b.jpg (fichier joint)"));
    }
}
