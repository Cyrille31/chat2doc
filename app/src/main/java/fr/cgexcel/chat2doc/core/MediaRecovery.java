/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Médias présents dans l'export mais cités par aucun message : WhatsApp écrit parfois « Médias omis »
 * alors qu'il a bien fourni le fichier (cas constaté avec des photos HD).
 *
 * <p>Le nom du fichier donne sa date ({@code IMG-20261227-WA0001.jpg}). S'il y a, ce jour-là, autant de
 * fichiers non cités que de « Médias omis », on les associe dans l'ordre. Sinon on ne devine pas : les
 * fichiers sont montrés à la fin de la journée.
 */
final class MediaRecovery {

    private static final Pattern DATED = Pattern.compile("^[a-z]+-(\\d{4})(\\d{2})(\\d{2})-wa(\\d+).*", Pattern.CASE_INSENSITIVE);

    static final String NOTE = "Médias de ce jour présents dans l’export, sans indication du message d’origine";

    private MediaRecovery() { }

    /**
     * @param msgs  discussion fusionnée, dans l'ordre chronologique
     * @param media noms des médias de l'archive
     * @param cited noms (en minuscules) cités dans au moins un export : un tel fichier absent de la discussion
     *              vient d'un message supprimé depuis, et ne doit pas réapparaître
     * @return la discussion complétée
     */
    static List<Message> recover(List<Message> msgs, Collection<String> media, Set<String> cited) {
        Map<LocalDate, TreeMap<String, String>> orphans = new TreeMap<>();
        for (String name : media) {
            if (cited.contains(name.toLowerCase(Locale.ROOT))) continue;
            Matcher m = DATED.matcher(name);
            if (!m.matches()) continue;
            LocalDate day;
            try {
                day = LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
            } catch (java.time.DateTimeException e) {
                continue;
            }
            // Tri par numéro, puis par nom
            String number = m.group(4);
            String order = String.format(Locale.ROOT, "%3d", number.length()) + number + name;
            orphans.computeIfAbsent(day, d -> new TreeMap<>()).put(order, name);
        }
        if (orphans.isEmpty()) return msgs;

        Map<LocalDate, List<Message>> omitted = new TreeMap<>();
        for (Message m : msgs) {
            if (m.mediaOmitted && m.attachments.isEmpty()) {
                omitted.computeIfAbsent(m.time.toLocalDate(), d -> new ArrayList<>()).add(m);
            }
        }

        List<Message> out = new ArrayList<>(msgs.size());
        for (int i = 0; i < msgs.size(); i++) {
            Message m = msgs.get(i);
            out.add(m);
            LocalDate day = m.time.toLocalDate();
            boolean endOfDay = i + 1 == msgs.size() || !msgs.get(i + 1).time.toLocalDate().equals(day);
            if (!endOfDay || !orphans.containsKey(day)) continue;
            List<String> files = new ArrayList<>(orphans.get(day).values());
            List<Message> holes = omitted.getOrDefault(day, new ArrayList<>());
            if (holes.size() == files.size()) {
                for (int k = 0; k < files.size(); k++) {
                    Message hole = holes.get(k);
                    hole.attachments.add(files.get(k));
                    hole.mediaOmitted = false;
                    hole.recovered = true;
                }
            } else {
                Message note = new Message(m.time, null, NOTE);
                note.attachments.addAll(files);
                note.recovered = true;
                out.add(note);
            }
        }
        return out;
    }
}
