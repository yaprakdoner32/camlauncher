package com.camlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.LinearLayout;

public class Ui {
    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static void edgeToEdge(Activity a) {
        Window w = a.getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            w.setNavigationBarContrastEnforced(false);
            w.setStatusBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(lp);
        }
    }

    public static DisplayMetrics real(Activity a) {
        DisplayMetrics dm = new DisplayMetrics();
        a.getWindowManager().getDefaultDisplay().getRealMetrics(dm);
        return dm;
    }

    public static void invalidateAll(View v) {
        v.invalidate();
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) invalidateAll(g.getChildAt(i));
        }
    }

    /** Tam ekran arka plan resmi. */
    public static class BackdropView extends View {
        private final Rect dst = new Rect();

        public BackdropView(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            if (Backdrop.sharp != null) {
                dst.set(0, 0, getWidth(), getHeight());
                c.drawBitmap(Backdrop.sharp, null, dst, null);
            } else {
                c.drawColor(Color.BLACK);
            }
        }
    }

    /** Sayfa noktalari. */
    public static class DotsView extends View {
        private int count = 1;
        private int cur = 0;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        public DotsView(Context c) {
            super(c);
        }

        public void set(int count, int cur) {
            this.count = Math.max(1, count);
            this.cur = cur;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float r = 3f * d;
            float step = 14f * d;
            float x0 = getWidth() / 2f - (count - 1) * step / 2f;
            float y = getHeight() / 2f;
            for (int i = 0; i < count; i++) {
                p.setColor(i == cur ? 0xFFFFFFFF : 0x66FFFFFF);
                c.drawCircle(x0 + i * step, y, i == cur ? r * 1.15f : r, p);
            }
        }
    }

    /** Uygulama icin sembol secme penceresi. */
    public static void pickIcon(final Activity a, final AppEntry e, final Runnable done) {
        final AlertDialog[] holder = new AlertDialog[1];
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 12), dp(a, 8), dp(a, 12), dp(a, 8));

        final String[] opts = {"Otomatik", "Orijinal (gri)", "Orijinal (renkli)"};
        final String[] vals = {"", "orig", "origc"};
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            Button b = new Button(a);
            b.setText(opts[i]);
            b.setTextSize(11f);
            b.setAllCaps(false);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.puts(a, "ov_" + e.pkg, vals[idx]);
                    holder[0].dismiss();
                    done.run();
                }
            });
            row.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        box.addView(row);

        final String[] keys = GlyphStore.allKeys(a);
        GridView gv = new GridView(a);
        gv.setNumColumns(4);
        gv.setAdapter(new BaseAdapter() {
            @Override
            public int getCount() {
                return keys.length;
            }

            @Override
            public Object getItem(int i) {
                return keys[i];
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View convert, ViewGroup parent) {
                CellView cv = new CellView(a, null, keys[i], "");
                cv.wantLabel = false;
                cv.setLayoutParams(new AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 78)));
                return cv;
            }
        });
        gv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                Prefs.puts(a, "ov_" + e.pkg, keys[pos]);
                holder[0].dismiss();
                done.run();
            }
        });
        box.addView(gv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 360)));

        AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle(e.label)
                .setView(box)
                .setNegativeButton("Vazgeç", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                })
                .create();
        holder[0] = dlg;
        dlg.show();
    }
}
