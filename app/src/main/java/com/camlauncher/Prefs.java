package com.camlauncher;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    public static final String[] STYLE_KEYS = {
        "trans", "dark", "blur", "rim", "shadow", "round", "tile", "gsize", "galpha", "gfade",
        "hue", "sat", "lsize", "cols", "rows", "dim", "dockalpha", "mode", "labels", "dock"
    };

    static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("cam", Context.MODE_PRIVATE);
    }

    public static int def(String k) {
        switch (k) {
            case "trans": return 84;
            case "dark": return 10;
            case "blur": return 8;
            case "rim": return 75;
            case "shadow": return 35;
            case "round": return 27;
            case "tile": return 64;
            case "gsize": return 84;
            case "galpha": return 92;
            case "gfade": return 35;
            case "hue": return 0;
            case "sat": return 0;
            case "lsize": return 11;
            case "cols": return 4;
            case "rows": return 6;
            case "dim": return 20;
            case "dockalpha": return 82;
            case "mode": return 0;
            case "labels": return 1;
            case "dock": return 1;
            default: return 0;
        }
    }

    public static int geti(Context c, String k) {
        return sp(c).getInt(k, def(k));
    }

    public static void puti(Context c, String k, int v) {
        sp(c).edit().putInt(k, v).putLong("stamp", System.nanoTime()).apply();
    }

    public static boolean getb(Context c, String k) {
        return sp(c).getInt(k, def(k)) != 0;
    }

    public static void putb(Context c, String k, boolean v) {
        puti(c, k, v ? 1 : 0);
    }

    public static String gets(Context c, String k) {
        return sp(c).getString(k, "");
    }

    public static void puts(Context c, String k, String v) {
        SharedPreferences.Editor e = sp(c).edit();
        if (v == null || v.length() == 0) e.remove(k); else e.putString(k, v);
        e.putLong("stamp", System.nanoTime()).apply();
    }

    public static boolean hidden(Context c, String pkg) {
        return sp(c).getBoolean("hide_" + pkg, false);
    }

    public static void setHidden(Context c, String pkg, boolean h) {
        SharedPreferences.Editor e = sp(c).edit();
        if (h) e.putBoolean("hide_" + pkg, true); else e.remove("hide_" + pkg);
        e.putLong("stamp", System.nanoTime()).apply();
    }

    public static long stamp(Context c) {
        return sp(c).getLong("stamp", 0L);
    }

    public static long getl(Context c, String k) {
        return sp(c).getLong(k, 0L);
    }

    public static void putl(Context c, String k, long v) {
        sp(c).edit().putLong(k, v).putLong("stamp", System.nanoTime()).apply();
    }

    public static void resetStyle(Context c) {
        SharedPreferences.Editor e = sp(c).edit();
        for (String k : STYLE_KEYS) e.remove(k);
        e.putLong("stamp", System.nanoTime()).apply();
    }
}
