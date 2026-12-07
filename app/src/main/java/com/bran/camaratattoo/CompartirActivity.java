package com.bran.camaratattoo;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Recibe una imagen compartida desde la galería (u otra app) y la pone flotando con la cuadrícula. */
public class CompartirActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Uri u = null;
        Intent i = getIntent();
        if (i != null && Intent.ACTION_SEND.equals(i.getAction())) {
            u = Build.VERSION.SDK_INT >= 33 ? i.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class) : i.getParcelableExtra(Intent.EXTRA_STREAM);
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Abre Cámara Tattoo y activa \"Mostrar sobre otras apps\"", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            finish();
            return;
        }
        if (u == null || !abrirCuadricula(this, u)) Toast.makeText(this, "No se pudo abrir la imagen", Toast.LENGTH_SHORT).show();
        finish();
    }

    /** Copia la imagen (reducida si es enorme) a la app y arranca la ventana con cuadrícula. */
    static boolean abrirCuadricula(Context c, Uri u) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = c.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(in, null, o); }
            int s = 1;
            while (Math.max(o.outWidth, o.outHeight) / s > 2600) s *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = s;
            Bitmap bm;
            try (InputStream in = c.getContentResolver().openInputStream(u)) { bm = BitmapFactory.decodeStream(in, null, o2); }
            if (bm == null) return false;
            File f = new File(c.getFilesDir(), "referencia.png");
            try (FileOutputStream out = new FileOutputStream(f)) { bm.compress(Bitmap.CompressFormat.PNG, 100, out); }
            bm.recycle();
            iniciar(c, f.getAbsolutePath());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void iniciar(Context c, String path) {
        Intent g = new Intent(c, GridService.class);
        if (path != null) g.putExtra(GridService.EXTRA_IMG, path);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(g); else c.startService(g);
    }
}
