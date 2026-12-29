/*
 * Chat2Doc — CGExcel
 * (c) 2026 Cyrille Gindre — Licence MIT + BAL 1.0 (Bonne Action License)
 * En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour.
 * Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez.
 */
package fr.cgexcel.chat2doc;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import fr.cgexcel.chat2doc.core.ImageProcessor;

/** Préparation des photos avec les outils d'Android (JPEG, PNG, WebP, GIF, HEIC selon la version). */
final class AndroidImageProcessor implements ImageProcessor {

    private static final int JPEG_QUALITY = 82;

    @Override
    public Result process(File source, int maxPx) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        String mime = bounds.outMimeType == null ? "" : bounds.outMimeType;
        int rotation = exifRotation(source, mime);

        // Taille d'origine demandée, et fichier déjà au bon format : on le reprend tel quel
        if (maxPx == 0 && rotation == 0 && (mime.equals("image/jpeg") || mime.equals("image/png"))) {
            byte[] data = Files.readAllBytes(source.toPath());
            return new Result(data, mime.equals("image/png") ? "png" : "jpg", bounds.outWidth, bounds.outHeight);
        }

        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 1;
        if (maxPx > 0) {
            while (longest / (opts.inSampleSize * 2) >= maxPx) opts.inSampleSize *= 2;
        }
        Bitmap bmp = BitmapFactory.decodeFile(source.getPath(), opts);
        if (bmp == null) return null;

        try {
            // Réduction exacte au plus grand côté demandé
            int w = bmp.getWidth(), h = bmp.getHeight();
            if (maxPx > 0 && Math.max(w, h) > maxPx) {
                double k = (double) maxPx / Math.max(w, h);
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, (int) Math.round(w * k)),
                        Math.max(1, (int) Math.round(h * k)), true);
                if (scaled != bmp) bmp.recycle();
                bmp = scaled;
            }
            // Redressement selon l'orientation enregistrée par l'appareil photo
            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                if (rotated != bmp) bmp.recycle();
                bmp = rotated;
            }

            boolean transparent = bmp.hasAlpha() && !mime.equals("image/jpeg");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            if (transparent) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
            } else {
                if (bmp.hasAlpha()) {
                    Bitmap opaque = Bitmap.createBitmap(bmp.getWidth(), bmp.getHeight(), Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(opaque);
                    c.drawColor(Color.WHITE);
                    c.drawBitmap(bmp, 0, 0, null);
                    bmp.recycle();
                    bmp = opaque;
                }
                bmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, bos);
            }
            return new Result(bos.toByteArray(), transparent ? "png" : "jpg", bmp.getWidth(), bmp.getHeight());
        } finally {
            bmp.recycle();
        }
    }

    @Override
    public int[] size(File source) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), bounds);
        return bounds.outWidth <= 0 || bounds.outHeight <= 0 ? null : new int[]{bounds.outWidth, bounds.outHeight};
    }

    @Override
    public Pixels pixels(File source) {
        int[] size = size(source);
        if (size == null) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 1;
        while (Math.min(size[0], size[1]) / (opts.inSampleSize * 2) >= 128) opts.inSampleSize *= 2;
        Bitmap bmp = BitmapFactory.decodeFile(source.getPath(), opts);
        if (bmp == null) return null;
        try {
            int w = bmp.getWidth(), h = bmp.getHeight();
            int[] argb = new int[w * h];
            bmp.getPixels(argb, 0, w, 0, 0, w, h);
            return new Pixels(argb, w, h);
        } finally {
            bmp.recycle();
        }
    }

    @Override
    public Result videoFrame(File source, int maxPx) throws IOException {
        MediaMetadataRetriever video = new MediaMetadataRetriever();
        Bitmap frame;
        try {
            video.setDataSource(source.getPath());
            // Un peu après le début : la toute première image est souvent noire
            String d = video.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long ms = d == null ? 0 : Long.parseLong(d);
            frame = video.getFrameAtTime(ms > 3000 ? 1_000_000L : 0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (frame == null) frame = video.getFrameAtTime();
        } catch (RuntimeException e) {
            return null; // vidéo abîmée ou format inconnu du téléphone
        } finally {
            video.release();
        }
        if (frame == null) return null;

        double k = Math.min(1.0, (double) maxPx / Math.max(frame.getWidth(), frame.getHeight()));
        int w = Math.max(1, (int) Math.round(frame.getWidth() * k));
        int h = Math.max(1, (int) Math.round(frame.getHeight() * k));
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        try {
            Canvas c = new Canvas(out);
            c.drawColor(Color.BLACK);
            c.drawBitmap(frame, null, new Rect(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));

            // Bouton « lecture » au centre
            float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) * 0.13f;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(0x99000000);
            c.drawCircle(cx, cy, r, p);
            p.setColor(Color.WHITE);
            Path triangle = new Path();
            triangle.moveTo(cx - r * 0.35f, cy - r * 0.5f);
            triangle.lineTo(cx - r * 0.35f, cy + r * 0.5f);
            triangle.lineTo(cx + r * 0.55f, cy);
            triangle.close();
            c.drawPath(triangle, p);

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            out.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, bos);
            return new Result(bos.toByteArray(), "jpg", w, h);
        } finally {
            frame.recycle();
            out.recycle();
        }
    }

    private static int exifRotation(File f, String mime) {
        if (!mime.equals("image/jpeg") && !mime.equals("image/heif") && !mime.equals("image/heic")) return 0;
        try {
            ExifInterface exif = new ExifInterface(f.getPath());
            switch (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                case ExifInterface.ORIENTATION_TRANSPOSE:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                case ExifInterface.ORIENTATION_TRANSVERSE:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }
}
