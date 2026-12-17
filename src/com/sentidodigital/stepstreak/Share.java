package com.sentidodigital.stepstreak;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Prepara un archivo en la caché privada y arma el intent para compartirlo.
 * El archivo se sirve con {@link ShareProvider}, así que no hace falta
 * exponer nada del sistema de archivos ni pedir permisos.
 */
public final class Share {

    private Share() {
    }

    public static Uri prepare(Context context, String name, byte[] data) throws Exception {
        File dir = ShareProvider.folder(context);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("No se pudo crear la carpeta para compartir");
        }

        File file = new File(dir, name);
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(data);
        } finally {
            out.close();
        }

        return Uri.parse("content://" + ShareProvider.authority(context) + "/" + Uri.encode(name));
    }

    public static Intent chooser(Context context, Uri uri, String mime, String subject) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType(mime);
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_SUBJECT, subject);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return Intent.createChooser(send, context.getString(R.string.share_title));
    }
}
