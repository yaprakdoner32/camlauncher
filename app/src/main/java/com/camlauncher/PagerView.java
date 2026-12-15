package com.camlauncher;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import java.util.List;

public class PagerView extends HorizontalScrollView {
    public interface Listener {
        void onPage(int page);
    }

    private final LinearLayout holder;
    private int pageW = 0;
    private int startPage = 0;
    private boolean flung = false;
    private int targetPage = 0;
    private Listener listener;
    private final GestureDetector gd;

    public PagerView(Context c) {
        super(c);
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setFillViewport(true);
        holder = new LinearLayout(c);
        holder.setOrientation(LinearLayout.HORIZONTAL);
        addView(holder, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                int t = startPage;
                if (vx < -600f) t = startPage + 1;
                else if (vx > 600f) t = startPage - 1;
                targetPage = t;
                flung = true;
                return true;
            }
        });
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public int pageCount() {
        return holder.getChildCount();
    }

    public int currentPage() {
        if (pageW <= 0) return 0;
        return Math.round(getScrollX() / (float) pageW);
    }

    public void setPages(List<View> pages, int widthPx) {
        holder.removeAllViews();
        pageW = widthPx;
        for (View v : pages) {
            holder.addView(v, new LinearLayout.LayoutParams(pageW, ViewGroup.LayoutParams.MATCH_PARENT));
        }
    }

    public void goTo(int page) {
        int max = Math.max(0, holder.getChildCount() - 1);
        int p = Math.max(0, Math.min(max, page));
        smoothScrollTo(p * pageW, 0);
    }

    public void jumpTo(int page) {
        int max = Math.max(0, holder.getChildCount() - 1);
        int p = Math.max(0, Math.min(max, page));
        scrollTo(p * pageW, 0);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (w > 0 && w != pageW) {
            pageW = w;
            for (int i = 0; i < holder.getChildCount(); i++) {
                View v = holder.getChildAt(i);
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                lp.width = pageW;
                v.setLayoutParams(lp);
            }
        }
    }

    @Override
    protected void onScrollChanged(int l, int t, int ol, int ot) {
        super.onScrollChanged(l, t, ol, ot);
        for (int i = 0; i < holder.getChildCount(); i++) {
            View page = holder.getChildAt(i);
            int left = i * pageW;
            if (left + pageW < l - 1 || left > l + pageW + 1) continue;
            Ui.invalidateAll(page);
        }
        if (listener != null && pageW > 0) listener.onPage(Math.round(l / (float) pageW));
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            startPage = currentPage();
            flung = false;
        }
        gd.onTouchEvent(e);
        boolean handled = super.onTouchEvent(e);
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            goTo(flung ? targetPage : currentPage());
            return true;
        }
        return handled;
    }
}
