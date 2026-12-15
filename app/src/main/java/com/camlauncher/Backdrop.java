package com.camlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;

import java.io.File;
import java.io.InputStream;

public class Backdrop {
    public static Bitmap sharp;
    public static Bitmap blurred;
    public static float blurScale = 1f;
    private static String sig = "";

    public static File bgFile(Context c) {
        return new File(c.getFilesDir(), "bg.jpg");
    }

    public static synchronized void ensure(Context c, int w, int h) {
        String s = w + "x" + h + "|" + Prefs.geti(c, "blur") + "|" + Prefs.geti(c, "dim") + "|" + Prefs.getl(c, "bgstamp");
        if (s.equals(sig) && sharp != null && blurred != null) return;
        sig = s;
        Bitmap src = loadSource(c);
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        cv.drawColor(Color.BLACK);
        if (src != null) {
            float sc = Math.max(w / (float) src.getWidth(), h / (float) src.getHeight());
            Matrix m = new Matrix();
            m.postScale(sc, sc);
            m.postTranslate((w - src.getWidth() * sc) / 2f, (h - src.getHeight() * sc) / 2f);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            cv.drawBitmap(src, m, p);
            src.recycle();
        }
        int dim = Prefs.geti(c, "dim");
        if (dim > 0) cv.drawColor(Color.argb((int) (dim * 2.55f), 0, 0, 0));
        sharp = out;
        int blur = Prefs.geti(c, "blur");
        if (blur <= 0) {
            blurred = out;
            blurScale = 1f;
        } else {
            int sw = Math.max(8, w / 6);
            int sh = Math.max(8, h / 6);
            Bitmap small = Bitmap.createScaledBitmap(out, sw, sh, true);
            int[] px = new int[sw * sh];
            small.getPixels(px, 0, sw, 0, 0, sw, sh);
            int[] tmp = new int[sw * sh];
            int r = Math.max(1, blur / 2);
            for (int i = 0; i < 3; i++) {
                pass(px, tmp, sw, sh, r, true);
                pass(tmp, px, sw, sh, r, false);
            }
            Bitmap b2 = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
            b2.setPixels(px, 0, sw, 0, 0, sw, sh);
            blurred = b2;
            blurScale = sw / (float) w;
        }
    }

    private static Bitmap loadSource(Context c) {
        try {
            File f = bgFile(c);
            if (f.exists()) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(f.getAbsolutePath(), o);
                int ss = 1;
                while (o.outWidth / ss > 2400 || o.outHeight / ss > 2400) ss *= 2;
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = ss;
                Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
                if (b != null) return b;
            }
        } catch (Throwable t) {
            // fall through to default
        }
        try {
            InputStream is = c.getAssets().open("bg_default.jpg");
            Bitmap b = BitmapFactory.decodeStream(is);
            is.close();
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static void pass(int[] src, int[] dst, int w, int h, int r, boolean horiz) {
        int len = horiz ? w : h;
        int lines = horiz ? h : w;
        int stride = horiz ? 1 : w;
        int div = 2 * r + 1;
        for (int line = 0; line < lines; line++) {
            int base = horiz ? line * w : line;
            long sa = 0, sr = 0, sg = 0, sb = 0;
            for (int j = -r; j <= r; j++) {
                int p = src[base + clamp(j, 0, len - 1) * stride];
                sa += p >>> 24;
                sr += (p >> 16) & 255;
                sg += (p >> 8) & 255;
                sb += p & 255;
            }
            for (int i = 0; i < len; i++) {
                dst[base + i * stride] = ((int) (sa / div) << 24) | ((int) (sr / div) << 16)
                        | ((int) (sg / div) << 8) | (int) (sb / div);
                int pa = src[base + clamp(i + r + 1, 0, len - 1) * stride];
                int pr = src[base + clamp(i - r, 0, len - 1) * stride];
                sa += (pa >>> 24) - (pr >>> 24);
                sr += ((pa >> 16) & 255) - ((pr >> 16) & 255);
                sg += ((pa >> 8) & 255) - ((pr >> 8) & 255);
                sb += (pa & 255) - (pr & 255);
            }
        }
    }
}
