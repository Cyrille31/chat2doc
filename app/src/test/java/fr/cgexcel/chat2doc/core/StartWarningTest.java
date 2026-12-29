/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/** Invitation à vérifier le début d'une très longue discussion. */
public class StartWarningTest {

    private static List<Message> messages(int n) {
        List<Message> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(new Message(LocalDateTime.of(2017, 7, 30, 15, 47).plusMinutes(i), "Paul", "ok"));
        return l;
    }

    @Test
    public void seulementPourUneLongueDiscussionALaPremiereConversion() {
        assertTrue(Converter.startWarning(messages(20000), true, false).contains("30 juillet 2017"));
        assertNull(Converter.startWarning(messages(20000), true, true));
        assertNull(Converter.startWarning(messages(20000), false, false));
        assertNull(Converter.startWarning(messages(500), true, false));
    }
}
