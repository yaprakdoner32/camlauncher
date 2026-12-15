package com.camlauncher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class AppRepo {
    public static List<AppEntry> loadAll(Context c) {
        PackageManager pm = c.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> l = pm.queryIntentActivities(main, 0);
        List<AppEntry> out = new ArrayList<>();
        for (ResolveInfo ri : l) {
            AppEntry e = new AppEntry();
            e.pkg = ri.activityInfo.packageName;
            e.cn = new ComponentName(e.pkg, ri.activityInfo.name);
            CharSequence cs = ri.loadLabel(pm);
            e.label = cs == null ? e.pkg : cs.toString();
            e.auto = GlyphStore.match(c, e.label);
            out.add(e);
        }
        final Collator col = Collator.getInstance(new Locale("tr", "TR"));
        Collections.sort(out, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return col.compare(a.label, b.label);
            }
        });
        return out;
    }

    public static AppEntry findByIntent(Context c, List<AppEntry> apps, Intent probe) {
        try {
            ResolveInfo ri = c.getPackageManager().resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri == null || ri.activityInfo == null) return null;
            String pkg = ri.activityInfo.packageName;
            if (pkg == null || pkg.equals("android")) return null;
            for (AppEntry e : apps) if (e.pkg.equals(pkg)) return e;
        } catch (Exception ex) {
            // ignore
        }
        return null;
    }
}
