package com.camlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private FrameLayout root;
    private LinearLayout content;
    private Ui.BackdropView bgView;
    private PagerView pager;
    private Ui.DotsView dots;
    private DockView dock;
    private String builtSig = "";
    private int keepPage = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.edgeToEdge(this);
        DisplayMetrics dm = Ui.real(this);
        Backdrop.ensure(this, dm.widthPixels, dm.heightPixels);

        root = new FrameLayout(this);
        bgView = new Ui.BackdropView(this);
        root.addView(bgView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        pager = new PagerView(this);
        content.addView(pager, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        dots = new Ui.DotsView(this);
        content.addView(dots, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 22)));
        dock = new DockView(this);
        dock.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                openSettings();
                return true;
            }
        });
        content.addView(dock, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                content.setPadding(0, insets.getSystemWindowInsetTop(), 0,
                        insets.getSystemWindowInsetBottom() + Ui.dp(MainActivity.this, 6));
                return insets;
            }
        });
        pager.setListener(new PagerView.Listener() {
            @Override
            public void onPage(int page) {
                dots.set(pager.pageCount(), page);
            }
        });
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshIfNeeded();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (pager != null) pager.goTo(0);
    }

    @Override
    public void onBackPressed() {
        // ana ekranda geri tusu bir sey yapmaz
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private void refreshIfNeeded() {
        List<AppEntry> all = AppRepo.loadAll(this);
        StringBuilder sb = new StringBuilder();
        for (AppEntry e : all) sb.append(e.pkg).append(',');
        String sig = sb.toString() + "|" + Prefs.stamp(this);
        if (sig.equals(builtSig)) return;
        builtSig = sig;
        keepPage = pager.currentPage();
        rebuild(all);
    }

    private void rebuild(List<AppEntry> all) {
        DisplayMetrics dm = Ui.real(this);
        Backdrop.ensure(this, dm.widthPixels, dm.heightPixels);
        bgView.invalidate();

        boolean useDock = Prefs.getb(this, "dock");
        List<AppEntry> dockApps = new ArrayList<>();
        if (useDock) {
            String csv = Prefs.gets(this, "dockpkgs");
            if (csv.length() > 0) {
                for (String p : csv.split(",")) {
                    for (AppEntry e : all) {
                        if (e.pkg.equals(p)) {
                            dockApps.add(e);
                            break;
                        }
                    }
                }
            } else {
                Intent[] probes = {
                        new Intent(Intent.ACTION_DIAL),
                        new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                        new Intent(MediaStore.ACTION_IMAGE_CAPTURE),
                        new Intent(Intent.ACTION_VIEW, Uri.parse("http://www.google.com"))
                };
                for (Intent pr : probes) {
                    AppEntry e = AppRepo.findByIntent(this, all, pr);
                    if (e != null && !dockApps.contains(e)) dockApps.add(e);
                }
            }
        }

        List<AppEntry> grid = new ArrayList<>();
        for (AppEntry e : all) {
            if (Prefs.hidden(this, e.pkg)) continue;
            if (dockApps.contains(e)) continue;
            grid.add(e);
        }

        int cols = Math.max(2, Prefs.geti(this, "cols"));
        int rows = Math.max(2, Prefs.geti(this, "rows"));
        int per = cols * rows;
        List<View> pages = new ArrayList<>();
        for (int i = 0; i < grid.size(); i += per) {
            PageView pv = new PageView(this, cols, rows);
            pv.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    openSettings();
                    return true;
                }
            });
            for (int j = i; j < Math.min(grid.size(), i + per); j++) {
                pv.addView(makeCell(grid.get(j), true, false));
            }
            pages.add(pv);
        }
        if (pages.isEmpty()) pages.add(new PageView(this, cols, rows));
        pager.setPages(pages, dm.widthPixels);
        int pg = Math.min(keepPage, pages.size() - 1);
        pager.jumpTo(pg);
        dots.set(pages.size(), pg);

        dock.removeAllViews();
        for (AppEntry e : dockApps) dock.addView(makeCell(e, false, true));
        dock.setVisibility(dockApps.isEmpty() ? View.GONE : View.VISIBLE);
        dock.requestLayout();
        dock.invalidate();
    }

    private View makeCell(final AppEntry e, boolean label, boolean inDock) {
        CellView cv = new CellView(this, e, null, e.label);
        cv.wantLabel = label;
        cv.inDock = inDock;
        cv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch(e);
            }
        });
        cv.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showMenu(e);
                return true;
            }
        });
        return cv;
    }

    private void launch(AppEntry e) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setComponent(e.cn);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
        } catch (Exception ex) {
            // uygulama acilamadi
        }
    }

    private void showMenu(final AppEntry e) {
        final boolean inDock = isInDock(e);
        String[] items = {
                "Simge seç",
                inDock ? "Dock'tan çıkar" : "Dock'a ekle",
                "Gizle",
                "Uygulama bilgisi",
                "Kaldır",
                "Launcher ayarları"
        };
        new AlertDialog.Builder(this)
                .setTitle(e.label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            Ui.pickIcon(MainActivity.this, e, new Runnable() {
                                @Override
                                public void run() {
                                    refreshIfNeeded();
                                }
                            });
                        } else if (which == 1) {
                            toggleDock(e);
                        } else if (which == 2) {
                            Prefs.setHidden(MainActivity.this, e.pkg, true);
                            refreshIfNeeded();
                        } else if (which == 3) {
                            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + e.pkg));
                            startActivity(i);
                        } else if (which == 4) {
                            Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + e.pkg));
                            startActivity(i);
                        } else {
                            openSettings();
                        }
                    }
                })
                .show();
    }

    private boolean isInDock(AppEntry e) {
        String csv = Prefs.gets(this, "dockpkgs");
        if (csv.length() == 0) return false;
        for (String p : csv.split(",")) if (p.equals(e.pkg)) return true;
        return false;
    }

    private void toggleDock(AppEntry e) {
        String csv = Prefs.gets(this, "dockpkgs");
        List<String> l = new ArrayList<>();
        if (csv.length() > 0) {
            for (String p : csv.split(",")) l.add(p);
        } else {
            // otomatik dock'u ilk degisiklikte kalici hale getir
            for (int i = 0; i < dock.getChildCount(); i++) {
                View v = dock.getChildAt(i);
                if (v instanceof CellView && ((CellView) v).entry != null) l.add(((CellView) v).entry.pkg);
            }
        }
        if (l.contains(e.pkg)) l.remove(e.pkg);
        else if (l.size() < 5) l.add(e.pkg);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(l.get(i));
        }
        Prefs.puts(this, "dockpkgs", sb.length() == 0 ? "-" : sb.toString());
        refreshIfNeeded();
    }
}
