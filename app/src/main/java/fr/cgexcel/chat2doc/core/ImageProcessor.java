/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

import java.io.File;
import java.io.IOException;

/**
 * Prépare une image pour son insertion dans le document Word : redressement selon l'orientation EXIF,
 * réduction éventuelle, conversion en JPEG ou PNG (seuls formats lus partout).
 * Implémenté avec les API Android dans l'application, avec javax.imageio pour les tests sur PC.
 */
public interface ImageProcessor {

    /**
     * @param source image d'origine
     * @param maxPx  plus grand côté souhaité en pixels ; 0 = taille d'origine
     * @return l'image prête à insérer, ou {@code null} si le format n'est pas décodable
     */
    Result process(File source, int maxPx) throws IOException;

    /**
     * Image tirée d'une vidéo, marquée d'un bouton « lecture », pour la montrer dans le document.
     *
     * @return l'image, ou {@code null} si la vidéo n'est pas lisible
     */
    default Result videoFrame(File source, int maxPx) throws IOException {
        return null;
    }

    /** Largeur et hauteur de l'image en pixels, sans la décoder ; {@code null} si elle n'est pas lisible. */
    default int[] size(File source) throws IOException {
        return null;
    }

    /** Image fortement réduite (plus petit côté d'au moins 128 pixels si possible), pour comparer deux photos. */
    default Pixels pixels(File source) throws IOException {
        return null;
    }

    final class Pixels {
        public final int[] argb;
        public final int width, height;

        public Pixels(int[] argb, int width, int height) {
            this.argb = argb;
            this.width = width;
            this.height = height;
        }
    }

    final class Result {
        public final byte[] data;
        /** "jpg" ou "png". */
        public final String extension;
        public final int width;
        public final int height;

        public Result(byte[] data, String extension, int width, int height) {
            this.data = data;
            this.extension = extension;
            this.width = width;
            this.height = height;
        }
    }
}
