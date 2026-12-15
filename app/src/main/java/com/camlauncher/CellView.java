package com.camlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;

import java.util.HashMap;
import java.util.HashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CellView extends View {
    public AppEntry entry;
    public String sample;
    public String label;
    public boolean wantLabel = true;
    public boolean inDock = false;

    private final float d;
    private final Paint pGlyph = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pMask = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.text.TextPaint pText = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pIcon = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    public CellView(Context c, AppEntry e, String sample, String label) {
        super(c);
        this.entry = e;
        this.sample = sample;
        this.label = label;
        this.d = c.getResources().getDisplayMetrics().density;
        pText.setColor(0xF2FFFFFF);
        pText.setTextAlign(Paint.Align.CENTER);
        pText.setShadowLayer(3f * d, 0f, 1f * d, 0xAA000000);
    }

    @Override
    public void setPressed(boolean pressed) {
        super.setPressed(pressed);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        int W = getWidth();
        int H = getHeight();
        if (W == 0 || H == 0) return;
        Context ctx = getContext();
        float tile = Math.min(Prefs.geti(ctx, "tile") * d, W * 0.94f);
        boolean lbl = wantLabel && Prefs.getb(ctx, "labels");
        float ls = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, Prefs.geti(ctx, "lsize"),
                getResources().getDisplayMetrics());
        float lh = lbl ? ls * 1.25f : 0f;
        float gap = lbl ? 5f * d : 0f;
        float top = Math.max(0f, (H - tile - gap - lh) / 2f);
        float left = (W - tile) / 2f;
        RectF r = new RectF(left, top, left + tile, top + tile);
        float rad = tile * Prefs.geti(ctx, "round") / 100f;

        int save = c.save();
        if (isPressed()) c.scale(0.92f, 0.92f, W / 2f, top + tile / 2f);
        Glass.draw(c, this, r, rad, d, inDock);
        drawSymbol(c, r, tile);
        if (lbl && label != null) {
            pText.setTextSize(ls);
            String t = TextUtils.ellipsize(label, pText, W - 4f * d, TextUtils.TruncateAt.END).toString();
            c.drawText(t, W / 2f, r.bottom + gap + ls, pText);
        }
        c.restoreToCount(save);
    }

    private void drawSymbol(Canvas c, RectF r, float tile) {
        Context ctx = getContext();
        String kind = "o";
        String key = null;
        if (entry == null) {
            kind = "g";
            key = sample;
        } else {
            int mode = Prefs.geti(ctx, "mode");
            String ov = Prefs.gets(ctx, "ov_" + entry.pkg);
            if (ov.equals("orig")) {
                kind = "o";
            } else if (ov.equals("origc")) {
                kind = "oc";
            } else if (ov.length() > 0) {
                kind = "g";
                key = ov;
            } else if (mode == 1) {
                kind = "o";
            } else if (mode == 2) {
                kind = "oc";
            } else if (entry.auto != null) {
                kind = "g";
                key = entry.auto;
            }
        }
        if (kind.equals("g")) {
            Bitmap gb = key == null ? null : GlyphStore.get(ctx, key);
            if (gb != null) {
                drawGlyph(c, r, tile, gb);
                return;
            }
            kind = "o";
        }
        if (entry == null) return;
        Bitmap ib = IconCache.get(ctx, entry, this);
        if (ib == null) return;
        float s = tile * 0.58f;
        RectF dst = new RectF(r.centerX() - s / 2f, r.centerY() - s / 2f, r.centerX() + s / 2f, r.centerY() + s / 2f);
        if (kind.equals("o")) {
            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(0f);
            ColorMatrix br = new ColorMatrix(new float[]{
                    1.1f, 0, 0, 0, 25,
                    0, 1.1f, 0, 0, 25,
                    0, 0, 1.1f, 0, 25,
                    0, 0, 0, 1, 0});
            cm.postConcat(br);
            pIcon.setColorFilter(new ColorMatrixColorFilter(cm));
        } else {
            pIcon.setColorFilter(null);
        }
        pIcon.setAlpha((int) (Prefs.geti(ctx, "galpha") * 2.55f));
        c.drawBitmap(ib, null, dst, pIcon);
    }

    private void drawGlyph(Canvas c, RectF r, float tile, Bitmap gb) {
        Context ctx = getContext();
        float gs = tile * Prefs.geti(ctx, "gsize") / 100f;
        RectF g = new RectF(r.centerX() - gs / 2f, r.centerY() - gs / 2f, r.centerX() + gs / 2f, r.centerY() + gs / 2f);
        int fade = Prefs.geti(ctx, "gfade");
        int layer = c.saveLayer(g.left - 2f, g.top - 2f, g.right + 2f, g.bottom + 2f, null);
        pGlyph.setAlpha((int) (Prefs.geti(ctx, "galpha") * 2.55f));
        c.drawBitmap(gb, null, g, pGlyph);
        if (fade > 0) {
            int endA = Math.max(0, 255 - (int) (fade * 2.2f));
            pMask.setShader(new LinearGradient(g.left, g.top, g.right, g.bottom,
                    new int[]{0xFFFFFFFF, 0xFFFFFFFF, Color.argb(endA, 255, 255, 255)},
                    new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
            pMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            c.drawRect(g, pMask);
            pMask.setXfermode(null);
            pMask.setShader(null);
        }
        c.restoreToCount(layer);
    }

    /** Uygulamanin gercek simgesini arka planda yukler ve onbellege alir. */
    static final class IconCache {
        private static final HashMap<String, Bitmap> map = new HashMap<>();
        private static final HashSet<String> pending = new HashSet<>();
        private static final ExecutorService ex = Executors.newSingleThreadExecutor();

        static Bitmap get(final Context c, final AppEntry e, final View v) {
            final String k = e.pkg + "/" + e.cn.getClassName();
            synchronized (map) {
                Bitmap b = map.get(k);
                if (b != null) return b;
                if (pending.contains(k)) return null;
                pending.add(k);
            }
            ex.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        android.graphics.drawable.Drawable dr = c.getPackageManager().getActivityIcon(e.cn);
                        int s = 160;
                        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                        Canvas cv = new Canvas(b);
                        dr.setBounds(0, 0, s, s);
                        dr.draw(cv);
                        synchronized (map) {
                            map.put(k, b);
                        }
                        v.postInvalidate();
                    } catch (Throwable t) {
                        // icon yuklenemedi
                    }
                }
            });
            return null;
        }
    }
}
