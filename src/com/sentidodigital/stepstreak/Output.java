package com.sentidodigital.stepstreak;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Guarda un archivo generado en Descargas/StepStreak.
 * En Android 10 o superior usa MediaStore, así no hacen falta permisos.
 */
public final class Output {

    private static final String FOLDER = "StepStreak";

    private Output() {
    }

    public static String save(Context context, String name, String mime, byte[] data)
            throws Exception {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return Api29.save(context, name, mime, data);
        }
        return legacy(context, name, data);
    }

    private static String legacy(Context context, String name, byte[] data) throws Exception {
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (base == null) {
            base = context.getFilesDir();
        }
        File dir = new File(base, FOLDER);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("No se pudo crear la carpeta de salida");
        }
        File file = new File(dir, name);
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(data);
        } finally {
            out.close();
        }
        return "Guardado en " + file.getAbsolutePath();
    }

    /** Todo lo que usa MediaStore, disponible desde Android 10. */
    private static final class Api29 {

        private Api29() {
        }

        static String save(Context context, String name, String mime, byte[] data)
                throws Exception {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);

            Uri uri = context.getContentResolver()
                    .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IllegalStateException("No se pudo crear el archivo en Descargas");
            }

            try {
                OutputStream out = context.getContentResolver().openOutputStream(uri);
                if (out == null) {
                    throw new IllegalStateException("No se pudo abrir el archivo");
                }
                try {
                    out.write(data);
                } finally {
                    out.close();
                }

                ContentValues done = new ContentValues();
                done.put(MediaStore.MediaColumns.IS_PENDING, 0);
                context.getContentResolver().update(uri, done, null, null);

                return "Guardado en Descargas/" + FOLDER + "/" + name;
            } catch (Throwable t) {
                context.getContentResolver().delete(uri, null, null);
                throw t;
            }
        }
    }
}
