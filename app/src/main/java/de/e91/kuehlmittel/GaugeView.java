package de.e91.kuehlmittel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** Rundinstrument: 270°-Skala mit Strichen, farbigem Bogen, Zeiger, Wert und Bezeichnung. */
class GaugeView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rc = new RectF();
    private String label = "", text = "";
    private double num = Double.NaN, min = 0, max = 100, red = Double.NaN;
    private int arcColor = 0xFFE0E0E0, textColor = 0xFFFFFFFF;
    private int symbolColor = 0;   // != 0: statt Instrument nur Warndreieck in dieser Farbe zeigen
    private final android.graphics.Path tri = new android.graphics.Path();

    /** Nur Warndreieck mit Ausrufezeichen zeigen (für den Fehlerspeicher). */
    void setSymbol(int color) { symbolColor = color; invalidate(); }

    private float textScale = 1f;
    void setTextScale(float f) { textScale = f; invalidate(); }

    GaugeView(Context c) { super(c); }

    void set(String label, String text, double num, double min, double max, double red, int arcColor, int textColor) {
        this.label = label; this.text = text; this.num = num; this.min = min; this.max = max;
        this.red = red; this.arcColor = arcColor; this.textColor = textColor;
        invalidate();
    }

    private float frac(double v) { return (float) Math.max(0, Math.min(1, (v - min) / (max - min))); }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight(), size = Math.min(w, h), cx = w / 2, cy = h / 2;
        if (symbolColor != 0) { drawSymbol(cv, cx, cy, size); return; }
        float sw = size * 0.07f, r = size / 2 - sw;
        rc.set(cx - r, cy - r, cx + r, cy + r);

        // Skala-Hintergrund
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(sw);
        p.setColor(0x33FFFFFF);
        cv.drawArc(rc, 135, 270, false, p);

        // roter Bereich
        if (!Double.isNaN(red)) {
            float a = frac(red);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setColor(0x80FF3B30);
            cv.drawArc(rc, 135 + 270 * a, 270 * (1 - a), false, p);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        // Wert-Bogen
        boolean has = !Double.isNaN(num);
        float f = has ? frac(num) : 0;
        if (has) {
            p.setColor(arcColor);
            cv.drawArc(rc, 135, Math.max(1f, 270 * f), false, p);
        }

        // Skalenstriche
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setColor(0x99FFFFFF);
        for (int i = 0; i <= 10; i++) {
            double a = Math.toRadians(135 + 27 * i);
            boolean major = i % 5 == 0;
            p.setStrokeWidth(size * (major ? 0.02f : 0.012f));
            float r1 = r - sw * 1.0f, r2 = r1 - size * (major ? 0.08f : 0.045f);
            cv.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                    cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
        }

        // Zeiger
        if (has) {
            double a = Math.toRadians(135 + 270 * f);
            float len = r * 0.7f;
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(size * 0.03f);
            p.setColor(0xFFFF5A1F);
            cv.drawLine(cx, cy, cx + (float) Math.cos(a) * len, cy + (float) Math.sin(a) * len, p);
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(cx, cy, size * 0.045f, p);
        }

        // Wert und Bezeichnung
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setColor(textColor);
        // Number large, unit (bar, V, °C …) smaller next to it, both kept inside the arc
        int sp = text.lastIndexOf(' ');
        String num = sp > 0 ? text.substring(0, sp) : text;
        String unit = sp > 0 ? text.substring(sp) : "";
        float ts = size * 0.19f * textScale, us = 0.62f;
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(ts);
        float nw = p.measureText(num);
        p.setTextSize(ts * us);
        float uw = p.measureText(unit);
        float maxW = r * 1.2f;
        if (nw + uw > maxW) { float k = maxW / (nw + uw); ts *= k; nw *= k; uw *= k; }
        float x0 = cx - (nw + uw) / 2, ty = cy + r * 0.52f;
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 0) {   // dark outline first, so the needle does not hide the value
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(size * 0.045f);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(0xFF101010);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor(textColor);
            }
            p.setTextSize(ts);
            cv.drawText(num, x0, ty, p);
            p.setTextSize(ts * us);
            cv.drawText(unit, x0 + nw, ty, p);
        }
        p.setTextAlign(Paint.Align.CENTER);

        p.setTypeface(Typeface.DEFAULT);
        p.setColor(0xFFBBBBBB);
        float ls = size * 0.085f * textScale;
        p.setTextSize(ls);
        float lw = p.measureText(label), maxL = r * 1.25f;
        if (lw > maxL) p.setTextSize(ls * maxL / lw);
        cv.drawText(label, cx, cy + r * 0.9f, p);
    }

    private void drawSymbol(Canvas cv, float cx, float cy, float size) {
        float h = size * 0.56f, half = h / 1.732f;   // gleichseitiges Dreieck, etwas nach oben gerückt
        float top = cy - h * 0.72f, bottom = cy + h * 0.28f;
        tri.reset();
        tri.moveTo(cx, top);
        tri.lineTo(cx + half, bottom);
        tri.lineTo(cx - half, bottom);
        tri.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(symbolColor);
        p.setPathEffect(new android.graphics.CornerPathEffect(size * 0.05f));
        cv.drawPath(tri, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(size * 0.05f);
        p.setStrokeJoin(Paint.Join.ROUND);
        cv.drawPath(tri, p);
        p.setPathEffect(null);
        // Ausrufezeichen
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF101010);
        float bw = size * 0.065f;
        cv.drawRoundRect(cx - bw / 2, top + h * 0.3f, cx + bw / 2, top + h * 0.68f, bw / 2, bw / 2, p);
        cv.drawCircle(cx, top + h * 0.82f, bw * 0.6f, p);
        // Anzahl darunter
        String n = Double.isNaN(num) ? "–" : String.valueOf((int) num);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(size * 0.2f * textScale);
        p.setColor(textColor);
        cv.drawText(n, cx, cy + size * 0.4f, p);
    }
}
