package com.camlauncher;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

public class PageView extends ViewGroup {
    private final int cols;
    private final int rows;
    private final float d;

    public PageView(Context c, int cols, int rows) {
        super(c);
        this.cols = cols;
        this.rows = rows;
        this.d = c.getResources().getDisplayMetrics().density;
        setWillNotDraw(true);
        setLongClickable(true);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int W = MeasureSpec.getSize(wSpec);
        int H = MeasureSpec.getSize(hSpec);
        setMeasuredDimension(W, H);
        int pad = (int) (8 * d);
        int cw = Math.max(1, (W - 2 * pad) / cols);
        int ch = Math.max(1, (H - pad) / rows);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int W = r - l;
        int H = b - t;
        int pad = (int) (8 * d);
        int cw = Math.max(1, (W - 2 * pad) / cols);
        int ch = Math.max(1, (H - pad) / rows);
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            int col = i % cols;
            int row = i / cols;
            int x = pad + col * cw;
            int y = row * ch;
            v.layout(x, y, x + cw, y + ch);
        }
    }
}
