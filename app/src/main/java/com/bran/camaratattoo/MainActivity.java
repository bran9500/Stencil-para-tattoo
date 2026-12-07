package com.bran.camaratattoo;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#111111"));
        int p = dp(28);
        root.setPadding(p, p, p, p);

        TextView title = new TextView(this);
        title.setText("Cámara Tattoo");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Ajustes del modo PRO en una ventana flotante.\nAbre la cámara después de activarla.");
        sub.setTextColor(Color.parseColor("#BBBBBB"));
        sub.setTextSize(15);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(12), 0, dp(24));
        root.addView(sub);

        Button start = new Button(this);
        start.setText("Mostrar ventana flotante");
        start.setOnClickListener(v -> startFloat());
        root.addView(start);

        Button stop = new Button(this);
        stop.setText("Cerrar ventana");
        stop.setOnClickListener(v -> stopService(new Intent(this, FloatService.class)));
        root.addView(stop);

        TextView sep = new TextView(this);
        sep.setText("Cuadrícula de referencia");
        sep.setTextColor(Color.WHITE);
        sep.setTextSize(20);
        sep.setGravity(Gravity.CENTER);
        sep.setPadding(0, dp(32), 0, dp(4));
        root.addView(sep);

        TextView sub2 = new TextView(this);
        sub2.setText("Pon una imagen con cuadrícula flotando encima de cualquier app. Acomódala, toca 🔓 Fijar y edita en la app de abajo.\nTambién puedes compartir una foto desde la galería a \"Cuadrícula encima\".");
        sub2.setTextColor(Color.parseColor("#BBBBBB"));
        sub2.setTextSize(14);
        sub2.setGravity(Gravity.CENTER);
        sub2.setPadding(0, 0, 0, dp(12));
        root.addView(sub2);

        Button pick = new Button(this);
        pick.setText("Elegir imagen de referencia");
        pick.setOnClickListener(v -> {
            if (!permiso()) return;
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, 7);
        });
        root.addView(pick);

        Button last = new Button(this);
        last.setText("Usar la última imagen");
        last.setOnClickListener(v -> {
            if (!permiso()) return;
            java.io.File f = new java.io.File(getFilesDir(), "referencia.png");
            if (!f.exists()) { status.setText("Todavía no has elegido ninguna imagen."); return; }
            CompartirActivity.iniciar(this, f.getAbsolutePath());
            moveTaskToBack(true);
        });
        root.addView(last);

        Button solo = new Button(this);
        solo.setText("Solo la cuadrícula (sin imagen)");
        solo.setOnClickListener(v -> {
            if (!permiso()) return;
            CompartirActivity.iniciar(this, null);
            moveTaskToBack(true);
        });
        root.addView(solo);

        Button cerrarG = new Button(this);
        cerrarG.setText("Cerrar cuadrícula");
        cerrarG.setOnClickListener(v -> stopService(new Intent(this, GridService.class)));
        root.addView(cerrarG);

        status = new TextView(this);
        status.setTextColor(Color.parseColor("#FFB300"));
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(20), 0, 0);
        root.addView(status);

        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Color.parseColor("#111111"));
        sv.addView(root);
        setContentView(sv);

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void startFloat() {
        if (!Settings.canDrawOverlays(this)) {
            status.setText("Activa \"Mostrar sobre otras apps\" para Cámara Tattoo y vuelve a tocar el botón.");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        Intent i = new Intent(this, FloatService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        status.setText("Listo. Abre la cámara en modo PRO.");
        moveTaskToBack(true);
    }

    private boolean permiso() {
        if (Settings.canDrawOverlays(this)) return true;
        status.setText("Activa \"Mostrar sobre otras apps\" para Cámara Tattoo y vuelve a tocar el botón.");
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        return false;
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 7 || res != RESULT_OK || data == null || data.getData() == null) return;
        if (CompartirActivity.abrirCuadricula(this, data.getData())) {
            status.setText("Listo. Acomoda la imagen y toca 🔓 Fijar.");
            moveTaskToBack(true);
        } else status.setText("No se pudo abrir la imagen.");
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
