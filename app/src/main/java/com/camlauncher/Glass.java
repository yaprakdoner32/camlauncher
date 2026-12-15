package com.camlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

final class Glass {
    private static final Paint pShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint pTint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint pEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint pRim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final float[] EDGE_W = {14f, 9f, 5f, 2.5f};

    static void draw(Canvas c, View v, RectF r, float rad, float d, boolean dock) {
        Context ctx = v.getContext();
        int trans = Prefs.geti(ctx, dock ? "dockalpha" : "trans");
        int dark = Prefs.geti(ctx, "dark");
        int rim = Prefs.geti(ctx, "rim");
        int shadow = Prefs.geti(ctx, "shadow");
        int hue = Prefs.geti(ctx, "hue");
        int sat = Prefs.geti(ctx, "sat");

        Path p = new Path();
        p.addRoundRect(r, rad, rad, Path.Direction.CW);

        // 1) dis golge (sadece cismin disinda)
        if (shadow > 0) {
            c.save();
            c.clipOutPath(p);
            float u = shadow / 100f * 0.40f;
            pShadow.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 6; i++) {
                float grow = i * 1.8f * d;
                RectF s = new RectF(r.left - grow, r.top - grow + 3 * d, r.right + grow, r.bottom + grow + 3 * d);
                pShadow.setColor(Color.argb((int) (255 * u * (6 - i) / 21f), 0, 0, 0));
                c.drawRoundRect(s, rad + grow, rad + grow, pShadow);
            }
            c.restore();
        }

        // 2) arkadaki bulanik goruntu
        Bitmap bl = Backdrop.blurred;
        if (bl != null) {
            int[] loc = new int[2];
            v.getLocationOnScreen(loc);
            float sc = Backdrop.blurScale;
            Matrix m = new Matrix();
            m.setScale(1f / sc, 1f / sc);
            m.postTranslate(-loc[0], -loc[1]);
            BitmapShader sh = new BitmapShader(bl, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            sh.setLocalMatrix(m);
            pFill.setShader(sh);
            c.drawRoundRect(r, rad, rad, pFill);
            pFill.setShader(null);
        }

        // 3) koyuluk
        if (dark > 0) {
            pTint.setShader(null);
            pTint.setStyle(Paint.Style.FILL);
            pTint.setColor(Color.argb((int) (dark * 0.008f * 255), 0, 0, 0));
            c.drawRoundRect(r, rad, rad, pTint);
        }

        // 4) cam dolgusu (beyaz/renkli, ustten alta degisen)
        float ta = (100 - trans) / 100f * 0.75f;
        if (ta > 0.001f) {
            int rgb = Color.HSVToColor(new float[]{hue, sat / 100f, 1f}) & 0x00FFFFFF;
            int a1 = (int) (255 * Math.min(1f, ta * 1.35f));
            int a2 = (int) (255 * ta * 0.70f);
            pTint.setStyle(Paint.Style.FILL);
            pTint.setColor(Color.WHITE);
            pTint.setShader(new LinearGradient(r.left, r.top, r.left, r.bottom,
                    (a1 << 24) | rgb, (a2 << 24) | rgb, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, pTint);
            pTint.setShader(null);
        }

        // 5) kenar ici isik
        if (rim > 0) {
            c.save();
            c.clipPath(p);
            pEdge.setStyle(Paint.Style.STROKE);
            pEdge.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                    0xFFFFFFFF, 0x59FFFFFF, Shader.TileMode.CLAMP));
            int ea = (int) (rim / 100f * 0.06f * 255);
            for (float w : EDGE_W) {
                pEdge.setStrokeWidth(w * d);
                pEdge.setAlpha(ea);
                c.drawRoundRect(r, rad, rad, pEdge);
            }
            pEdge.setShader(null);
            c.restore();

            // 6) ince parlak kenar cizgisi
            pRim.setStyle(Paint.Style.STROKE);
            pRim.setStrokeWidth(1.5f * d);
            pRim.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                    new int[]{0xFFFFFFFF, 0x30FFFFFF, 0x30FFFFFF, 0xB0FFFFFF},
                    new float[]{0f, 0.35f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            pRim.setAlpha(Math.min(255, (int) (rim * 2.55f)));
            RectF in = new RectF(r.left + 0.75f * d, r.top + 0.75f * d, r.right - 0.75f * d, r.bottom - 0.75f * d);
            c.drawRoundRect(in, Math.max(0f, rad - 0.75f * d), Math.max(0f, rad - 0.75f * d), pRim);
            pRim.setShader(null);
        }
    }
}
