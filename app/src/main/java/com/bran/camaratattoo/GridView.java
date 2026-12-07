package com.bran.camaratattoo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

/** Dibuja la imagen de referencia con la cuadrícula encima (columnas A, B, C… y filas 1, 2, 3…). */
public class GridView extends View {

    Bitmap bmp;
    int cols = 12;
    boolean showImg = true, showGrid = true, locked = false;
    int imgAlpha = 255;
    int color = Color.rgb(0, 229, 255);

    private final Paint pImg = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint pLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect dst = new Rect();

    public GridView(Context c) {
        super(c);
        pText.setFakeBoldText(true);
        pEdge.setStyle(Paint.Style.STROKE);
        pEdge.setColor(Color.argb(200, 255, 196, 0));
        pEdge.setPathEffect(new DashPathEffect(new float[]{18, 12}, 0));
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (bmp != null && showImg) {
            pImg.setAlpha(imgAlpha);
            dst.set(0, 0, w, h);
            c.drawBitmap(bmp, null, dst, pImg);
        }
        if (showGrid) {
            float cell = w / (float) cols;
            int rows = (int) Math.ceil(h / cell);
            float thin = Math.max(1.5f, w / 700f), thick = thin * 2.6f;
            // sombra oscura debajo de cada línea para que se vea sobre fondos claros y oscuros
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i <= cols; i++) {
                    boolean big = i % 3 == 0;
                    line(c, pass, big ? thick : thin, i * cell, 0, i * cell, h, big);
                }
                for (int j = 0; j <= rows; j++) {
                    boolean big = j % 3 == 0;
                    line(c, pass, big ? thick : thin, 0, j * cell, w, j * cell, big);
                }
            }
            float ts = Math.max(18f, Math.min(cell * 0.32f, 46f));
            pText.setTextSize(ts);
            for (int i = 0; i < cols; i++) label(c, String.valueOf((char) ('A' + i)), i * cell + cell / 2f - ts * 0.3f, ts + 4);
            for (int j = 0; j < rows; j++) label(c, String.valueOf(j + 1), 6, j * cell + cell / 2f + ts * 0.35f);
        }
        if (!locked) {
            pEdge.setStrokeWidth(Math.max(3f, w / 300f));
            c.drawRect(2, 2, w - 2, h - 2, pEdge);
        }
    }

    private void line(Canvas c, int pass, float wdt, float x0, float y0, float x1, float y1, boolean big) {
        if (pass == 0) { pLine.setColor(Color.argb(110, 0, 0, 0)); pLine.setStrokeWidth(wdt + 2); }
        else { pLine.setColor(color); pLine.setAlpha(big ? 255 : 190); pLine.setStrokeWidth(wdt); }
        c.drawLine(x0, y0, x1, y1, pLine);
    }

    private void label(Canvas c, String s, float x, float y) {
        pText.setStyle(Paint.Style.STROKE);
        pText.setStrokeWidth(pText.getTextSize() / 6f);
        pText.setColor(Color.BLACK);
        c.drawText(s, x, y, pText);
        pText.setStyle(Paint.Style.FILL);
        pText.setColor(color);
        c.drawText(s, x, y, pText);
    }
}
