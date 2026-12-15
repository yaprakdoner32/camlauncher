package com.camlauncher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class GlyphStore {
    private static final HashMap<String, Bitmap> cache = new HashMap<>();
    private static HashMap<String, String> map;
    private static List<String> mapKeys;
    private static String[] keys;

    public static synchronized Bitmap get(Context c, String key) {
        Bitmap b = cache.get(key);
        if (b != null) return b;
        try {
            InputStream is = c.getAssets().open("glyphs/" + key + ".png");
            b = BitmapFactory.decodeStream(is);
            is.close();
            if (b != null) cache.put(key, b);
        } catch (Exception e) {
            // missing glyph
        }
        return b;
    }

    public static synchronized String[] allKeys(Context c) {
        if (keys == null) {
            ArrayList<String> k = new ArrayList<>();
            try {
                String[] l = c.getAssets().list("glyphs");
                if (l != null) {
                    for (String s : l) {
                        if (s.endsWith(".png")) k.add(s.substring(0, s.length() - 4));
                    }
                }
            } catch (Exception e) {
                // ignore
            }
            Collections.sort(k);
            keys = k.toArray(new String[0]);
        }
        return keys;
    }

    static String norm(String s) {
        String t = s.toLowerCase(new Locale("tr", "TR"));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            switch (ch) {
                case 'ç': b.append('c'); break;
                case 'ğ': b.append('g'); break;
                case 'ı': b.append('i'); break;
                case 'ö': b.append('o'); break;
                case 'ş': b.append('s'); break;
                case 'ü': b.append('u'); break;
                default:
                    if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) b.append(ch);
            }
        }
        return b.toString();
    }

    private static void loadMap(Context c) {
        if (map != null) return;
        map = new HashMap<>();
        mapKeys = new ArrayList<>();
        try {
            InputStream is = c.getAssets().open("mapping.txt");
            BufferedReader r = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                int i = line.lastIndexOf('|');
                if (i <= 0) continue;
                String n = norm(line.substring(0, i));
                String key = line.substring(i + 1).trim();
                if (n.length() == 0 || key.length() == 0) continue;
                if (!map.containsKey(n)) mapKeys.add(n);
                map.put(n, key);
            }
            r.close();
        } catch (Exception e) {
            // no mapping available
        }
    }

    public static synchronized String match(Context c, String label) {
        loadMap(c);
        String n = norm(label);
        if (n.length() == 0) return null;
        String exact = map.get(n);
        if (exact != null) return exact;
        String best = null;
        for (String k : mapKeys) {
            if (k.length() >= 5 && n.contains(k)) {
                if (best == null || k.length() > best.length()) best = k;
            }
        }
        return best == null ? null : map.get(best);
    }
}
