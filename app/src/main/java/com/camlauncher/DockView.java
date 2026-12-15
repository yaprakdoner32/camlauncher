package com.camlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;

public class DockView extends ViewGroup {
    private final float d;

    public DockView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setLongClickable(true);
    }

    private int cellH() {
        return (int) (Prefs.geti(getContext(), "tile") * d + 14 * d);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int W = MeasureSpec.getSize(wSpec);
        int H = cellH() + (int) (12 * d);
        setMeasuredDimension(W, H);
        int n = Math.max(1, getChildCount());
        int padX = (int) (18 * d);
        int cw = Math.max(1, (W - 2 * padX) / n);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(cellH(), MeasureSpec.EXACTLY));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int W = r - l;
        int n = Math.max(1, getChildCount());
        int padX = (int) (18 * d);
        int cw = Math.max(1, (W - 2 * padX) / n);
        int top = (int) (6 * d);
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            v.layout(padX + i * cw, top, padX + (i + 1) * cw, top + cellH());
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        if (getChildCount() == 0) return;
        RectF r = new RectF(10 * d, 2 * d, getWidth() - 10 * d, getHeight() - 2 * d);
        float rad = r.height() * 0.30f;
        Glass.draw(c, this, r, rad, d, true);
    }
}
