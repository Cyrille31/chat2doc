/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

/** Suivi de l'avancement d'une conversion (appelé depuis le fil de travail). */
public interface ProgressListener {

    /**
     * @param stage libellé de l'étape en cours
     * @param done  éléments traités
     * @param total nombre total d'éléments (0 si inconnu)
     */
    void onProgress(String stage, int done, int total);

    /**
     * Un document Word va être écrit. Seuls les documents à (ré)écrire sont comptés, pas ceux qui sont inchangés.
     *
     * @param name  nom du fichier, ou {@code null} quand tous les documents sont écrits
     * @param index rang du document, à partir de 1
     * @param total nombre de documents à écrire
     */
    default void onDocument(String name, int index, int total) { }

    /** La conversion doit s'interrompre dès que possible. */
    boolean isCancelled();

    /** Levée quand l'utilisateur annule la conversion. */
    final class CancelledException extends RuntimeException {
        public CancelledException() {
            super("Conversion annulée");
        }
    }

    ProgressListener NONE = new ProgressListener() {
        @Override public void onProgress(String stage, int done, int total) { }
        @Override public boolean isCancelled() { return false; }
    };
}
