package com.bran.camaratattoo;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * Imagen de referencia con cuadrícula flotando encima de cualquier app.
 * Sin fijar: se mueve con un dedo y se agranda/achica con dos.
 * Fijada: los toques pasan a la app de abajo (para editar la otra imagen) y solo queda la barrita.
 */
public class GridService extends Service {

    static final String EXTRA_IMG = "img";
    private static final int[] ALPHAS = {255, 180, 128, 90, 50};
    private static final int[] COLORS = {Color.rgb(0, 229, 255), Color.rgb(255, 60, 60), Color.rgb(255, 230, 0), Color.BLACK, Color.WHITE};

    private WindowManager wm;
    private GridView gv;
    private WindowManager.LayoutParams lp, tlp;
    private View bar;
    private TextView bLock, bImg, bGrid, bAlpha, bCols;
    private SharedPreferences prefs;
    private int alphaIdx = 1, colorIdx = 0;
    private float ratio = 1.333f; // alto / ancho

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        startAsForeground();
        prefs = getSharedPreferences("grid", MODE_PRIVATE);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        gv = new GridView(this);
        gv.cols = prefs.getInt("cols", 12);
        alphaIdx = prefs.getInt("alpha", 1);
        colorIdx = prefs.getInt("color", 0);
        gv.imgAlpha = ALPHAS[alphaIdx];
        gv.color = COLORS[colorIdx];

        lp = new WindowManager.LayoutParams(100, 100,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        gestos();

        bar = buildBar();
        tlp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        tlp.gravity = Gravity.TOP | Gravity.START;
        tlp.x = prefs.getInt("bx", dp(8));
        tlp.y = prefs.getInt("by", dp(60));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String path = intent != null ? intent.getStringExtra(EXTRA_IMG) : null;
        if (gv.bmp != null) { gv.bmp.recycle(); gv.bmp = null; }
        if (path != null && new File(path).exists()) gv.bmp = BitmapFactory.decodeFile(path);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        ratio = gv.bmp != null ? gv.bmp.getHeight() / (float) gv.bmp.getWidth() : dm.heightPixels / (float) dm.widthPixels;
        int w = (int) (dm.widthPixels * 0.85f);
        lp.width = w;
        lp.height = (int) (w * ratio);
        lp.x = (dm.widthPixels - lp.width) / 2;
        lp.y = Math.max(dp(40), (dm.heightPixels - lp.height) / 2);
        gv.showImg = true;
        setLocked(false);
        if (!gv.isAttachedToWindow()) wm.addView(gv, lp); else wm.updateViewLayout(gv, lp);
        if (bar.isAttachedToWindow()) wm.removeView(bar);
        wm.addView(bar, tlp); // siempre encima de la imagen
        refrescar();
        return START_NOT_STICKY;
    }

    private void startAsForeground() {
        String ch = "grid";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(ch, "Cuadrícula flotante", NotificationManager.IMPORTANCE_MIN));
        Notification n = new Notification.Builder(this, ch)
                .setContentTitle("Cuadrícula de referencia")
                .setContentText("Imagen con cuadrícula activa")
                .setSmallIcon(R.drawable.ic_app)
                .build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(2, n);
    }

    // ---------- mover y agrandar la imagen ----------

    private void gestos() {
        final ScaleGestureDetector sg = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                escalar(d.getScaleFactor());
                return true;
            }
        });
        gv.setOnTouchListener(new View.OnTouchListener() {
            float tx, ty; int sx, sy; boolean dosDedos;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (gv.locked) return false;
                sg.onTouchEvent(e);
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        tx = e.getRawX(); ty = e.getRawY(); sx = lp.x; sy = lp.y; dosDedos = false;
                        break;
                    case MotionEvent.ACTION_POINTER_DOWN:
                        dosDedos = true;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (!dosDedos && e.getPointerCount() == 1) {
                            lp.x = sx + (int) (e.getRawX() - tx);
                            lp.y = sy + (int) (e.getRawY() - ty);
                            wm.updateViewLayout(gv, lp);
                        }
                        break;
                }
                return true;
            }
        });
    }

    private void escalar(float f) {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int w0 = lp.width, h0 = lp.height;
        int w = (int) Math.max(dp(120), Math.min(dm.widthPixels * 4f, w0 * f));
        lp.width = w;
        lp.height = (int) (w * ratio);
        lp.x -= (lp.width - w0) / 2;
        lp.y -= (lp.height - h0) / 2;
        wm.updateViewLayout(gv, lp);
    }

    // ---------- fijar / soltar ----------

    private void setLocked(boolean on) {
        gv.locked = on;
        if (on) {
            // Android solo deja pasar los toques si la ventana encima no es más opaca que 0.8
            lp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            lp.alpha = 0.78f;
        } else {
            lp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            lp.alpha = 1f;
        }
        if (gv.isAttachedToWindow()) wm.updateViewLayout(gv, lp);
        gv.invalidate();
        refrescar();
    }

    // ---------- barrita de control ----------

    private View buildBar() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(6), dp(4), dp(6), dp(4));
        box.setBackground(round(Color.argb(225, 15, 15, 15), dp(12)));

        LinearLayout r1 = new LinearLayout(this);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        TextView h = boton("⠿", Color.parseColor("#FFC400"));
        arrastrarBarra(h);
        r1.addView(h);
        bLock = boton("", Color.BLACK);
        bLock.setOnClickListener(v -> {
            setLocked(!gv.locked);
            Toast.makeText(this, gv.locked ? "Fijada: ya puedes usar la app de abajo" : "Suelta: muévela con un dedo, agrándala con dos", Toast.LENGTH_SHORT).show();
        });
        r1.addView(bLock);
        bImg = boton("🖼", Color.WHITE);
        bImg.setOnClickListener(v -> { gv.showImg = !gv.showImg; gv.invalidate(); refrescar(); });
        r1.addView(bImg);
        bGrid = boton("#", Color.WHITE);
        bGrid.setOnClickListener(v -> { gv.showGrid = !gv.showGrid; gv.invalidate(); refrescar(); });
        r1.addView(bGrid);
        TextView x = boton("✕", Color.parseColor("#FF6B6B"));
        x.setOnClickListener(v -> stopSelf());
        r1.addView(x);
        box.addView(r1);

        LinearLayout r2 = new LinearLayout(this);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        bAlpha = boton("", Color.WHITE);
        bAlpha.setOnClickListener(v -> {
            alphaIdx = (alphaIdx + 1) % ALPHAS.length;
            gv.imgAlpha = ALPHAS[alphaIdx];
            prefs.edit().putInt("alpha", alphaIdx).apply();
            gv.invalidate(); refrescar();
        });
        r2.addView(bAlpha);
        TextView menos = boton("−", Color.WHITE);
        menos.setOnClickListener(v -> cols(-1));
        r2.addView(menos);
        bCols = boton("", Color.WHITE);
        r2.addView(bCols);
        TextView mas = boton("＋", Color.WHITE);
        mas.setOnClickListener(v -> cols(1));
        r2.addView(mas);
        TextView col = boton("🎨", Color.WHITE);
        col.setOnClickListener(v -> {
            colorIdx = (colorIdx + 1) % COLORS.length;
            gv.color = COLORS[colorIdx];
            prefs.edit().putInt("color", colorIdx).apply();
            gv.invalidate();
        });
        r2.addView(col);
        TextView zm = boton("⤢", Color.WHITE);
        zm.setOnClickListener(v -> {
            if (gv.locked) return;
            DisplayMetrics dm = getResources().getDisplayMetrics();
            escalar(dm.widthPixels / (float) lp.width);
            lp.x = 0;
            wm.updateViewLayout(gv, lp);
        });
        r2.addView(zm);
        box.addView(r2);
        return box;
    }

    private void cols(int d) {
        gv.cols = Math.max(4, Math.min(24, gv.cols + d));
        prefs.edit().putInt("cols", gv.cols).apply();
        gv.invalidate(); refrescar();
    }

    private void refrescar() {
        if (bLock == null) return;
        bLock.setText(gv.locked ? "🔒 Fijada" : "🔓 Fijar");
        bLock.setBackground(round(gv.locked ? Color.parseColor("#FFC400") : Color.argb(70, 255, 255, 255), dp(8)));
        bLock.setTextColor(gv.locked ? Color.BLACK : Color.WHITE);
        bImg.setAlpha(gv.showImg ? 1f : 0.35f);
        bImg.setVisibility(gv.bmp != null ? View.VISIBLE : View.GONE);
        bGrid.setAlpha(gv.showGrid ? 1f : 0.35f);
        bAlpha.setText("◐ " + Math.round(ALPHAS[alphaIdx] / 2.55f) + "%");
        bAlpha.setVisibility(gv.bmp != null ? View.VISIBLE : View.GONE);
        bCols.setText(gv.cols + " col");
    }

    private void arrastrarBarra(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy; float tx, ty;
            @Override public boolean onTouch(View view, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN: sx = tlp.x; sy = tlp.y; tx = e.getRawX(); ty = e.getRawY(); return true;
                    case MotionEvent.ACTION_MOVE:
                        tlp.x = sx + (int) (e.getRawX() - tx); tlp.y = sy + (int) (e.getRawY() - ty);
                        wm.updateViewLayout(bar, tlp); return true;
                    case MotionEvent.ACTION_UP: prefs.edit().putInt("bx", tlp.x).putInt("by", tlp.y).apply(); return true;
                }
                return false;
            }
        });
    }

    private TextView boton(String s, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(14);
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(dp(36));
        t.setPadding(dp(8), dp(6), dp(8), dp(6));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        t.setLayoutParams(p);
        return t;
    }

    private GradientDrawable round(int color, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(r);
        return g;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    public void onDestroy() {
        if (gv != null && gv.isAttachedToWindow()) wm.removeView(gv);
        if (bar != null && bar.isAttachedToWindow()) wm.removeView(bar);
        if (gv != null && gv.bmp != null) gv.bmp.recycle();
        super.onDestroy();
    }
}
