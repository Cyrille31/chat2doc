/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc.core;

/** Réduction d'une photo à une grille de couleurs moyennes, pour reconnaître la même image en deux définitions. */
final class PhotoGrid {

    private static final int N = 32;
    /** Écart moyen toléré par couleur (sur 255), et ressemblance minimale (1 = identique). */
    private static final double MAX_GAP = 5, MIN_CORRELATION = 0.985;

    private final double[] cells = new double[N * N * 3];

    PhotoGrid(ImageProcessor.Pixels p) {
        for (int y = 0; y < N; y++) {
            int y0 = y * p.height / N, y1 = Math.max(y0 + 1, (y + 1) * p.height / N);
            for (int x = 0; x < N; x++) {
                int x0 = x * p.width / N, x1 = Math.max(x0 + 1, (x + 1) * p.width / N);
                long r = 0, g = 0, b = 0;
                for (int j = y0; j < y1; j++) {
                    for (int i = x0; i < x1; i++) {
                        int c = p.argb[j * p.width + i];
                        r += (c >> 16) & 255;
                        g += (c >> 8) & 255;
                        b += c & 255;
                    }
                }
                double n = (double) (y1 - y0) * (x1 - x0);
                int k = (y * N + x) * 3;
                cells[k] = r / n;
                cells[k + 1] = g / n;
                cells[k + 2] = b / n;
            }
        }
    }

    double gap(PhotoGrid o) {
        double s = 0;
        for (int i = 0; i < cells.length; i++) s += Math.abs(cells[i] - o.cells[i]);
        return s / cells.length;
    }

    /** Corrélation : distingue deux pages de texte, presque blanches toutes les deux. */
    double correlation(PhotoGrid o) {
        double ma = 0, mb = 0;
        for (int i = 0; i < cells.length; i++) {
            ma += cells[i];
            mb += o.cells[i];
        }
        ma /= cells.length;
        mb /= cells.length;
        double ab = 0, aa = 0, bb = 0;
        for (int i = 0; i < cells.length; i++) {
            double a = cells[i] - ma, b = o.cells[i] - mb;
            ab += a * b;
            aa += a * a;
            bb += b * b;
        }
        return aa == 0 || bb == 0 ? 0 : ab / Math.sqrt(aa * bb);
    }

    boolean sameImage(PhotoGrid o) {
        return gap(o) <= MAX_GAP && correlation(o) >= MIN_CORRELATION;
    }
}
