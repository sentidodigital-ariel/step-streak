package com.sentidodigital.stepstreak;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Sirve los archivos que se comparten (informes) sin exponer el sistema
 * de archivos. Hace el trabajo que normalmente hace FileProvider, que en
 * este proyecto no está disponible porque no se usa AndroidX.
 *
 * Solo lectura, y solo desde la carpeta de caché de la app.
 */
public class ShareProvider extends ContentProvider {

    public static final String FOLDER = "share";

    /** La autoridad sigue al package para que la edición Ultra pueda convivir con la estándar. */
    public static String authority(Context context) {
        return context.getPackageName() + ".share";
    }

    public static File folder(Context context) {
        return new File(context.getCacheDir(), FOLDER);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    private File resolve(Uri uri) throws FileNotFoundException {
        Context context = getContext();
        if (context == null) {
            throw new FileNotFoundException("Sin contexto");
        }

        String name = uri.getLastPathSegment();
        if (name == null || name.length() == 0
                || name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new FileNotFoundException("Nombre inválido");
        }

        File dir = folder(context);
        File file = new File(dir, name);
        try {
            String base = dir.getCanonicalPath();
            String path = file.getCanonicalPath();
            if (!path.startsWith(base + File.separator)) {
                throw new FileNotFoundException("Fuera de la carpeta");
            }
        } catch (java.io.IOException e) {
            throw new FileNotFoundException("Ruta inválida");
        }

        if (!file.isFile()) {
            throw new FileNotFoundException(name);
        }
        return file;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode != null && !"r".equals(mode)) {
            throw new FileNotFoundException("Solo lectura");
        }
        return ParcelFileDescriptor.open(resolve(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        String name = uri.getLastPathSegment();
        if (name == null) {
            return null;
        }
        String lower = name.toLowerCase(java.util.Locale.US);
        if (lower.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (lower.endsWith(".csv")) {
            return "text/csv";
        }
        return "application/octet-stream";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        try {
            File file = resolve(uri);

            String[] columns = projection == null
                    ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}
                    : projection;

            MatrixCursor cursor = new MatrixCursor(columns, 1);
            Object[] row = new Object[columns.length];
            for (int i = 0; i < columns.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) {
                    row[i] = file.getName();
                } else if (OpenableColumns.SIZE.equals(columns[i])) {
                    row[i] = file.length();
                } else {
                    row[i] = null;
                }
            }
            cursor.addRow(row);
            return cursor;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Solo lectura");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Solo lectura");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Solo lectura");
    }
}
