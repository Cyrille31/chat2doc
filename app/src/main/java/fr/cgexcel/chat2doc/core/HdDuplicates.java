/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Photos HD : WhatsApp exporte deux messages, l'un avec la version normale, l'autre avec la version HD.
 * Le document n'en montre qu'un, avec le fichier le plus gros ; les deux fichiers restent dans « Photos ».
 *
 * <p>Seulement si tout concorde : messages qui se suivent, même auteur, même minute, une seule photo
 * chacun et même légende. Sans légende, rien ne les distingue de deux photos différentes : on les garde.
 */
final class HdDuplicates {

    private HdDuplicates() { }

    static List<Message> hide(List<Message> msgs, Map<String, MediaFile> media) {
        List<Message> out = new ArrayList<>(msgs.size());
        for (Message m : msgs) {
            Message prev = out.isEmpty() ? null : out.get(out.size() - 1);
            MediaFile a = prev == null ? null : onlyPhoto(prev, media), b = onlyPhoto(m, media);
            if (a != null && b != null && !m.text.isEmpty() && m.text.equals(prev.text)
                    && m.time.equals(prev.time) && m.sender != null && m.sender.equals(prev.sender)) {
                if (b.size > a.size) out.set(out.size() - 1, m);
            } else {
                out.add(m);
            }
        }
        return out;
    }

    private static MediaFile onlyPhoto(Message m, Map<String, MediaFile> media) {
        if (m.attachments.size() != 1) return null;
        MediaFile f = media.get(m.attachments.get(0).toLowerCase(Locale.ROOT));
        return f != null && f.kind == MediaKind.PHOTO ? f : null;
    }
}
