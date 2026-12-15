package com.camlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends Activity {
    private static final int REQ_BG = 41;

    private FrameLayout root;
    private LinearLayout content;
    private LinearLayout previewBox;
    private LinearLayout list;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable rebuildBackdrop = new Runnable() {
        @Override
        public void run() {
            DisplayMetrics dm = Ui.real(SettingsActivity.this);
            Backdrop.ensure(SettingsActivity.this, dm.widthPixels, dm.heightPixels);
            Ui.invalidateAll(root);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.edgeToEdge(this);
        DisplayMetrics dm = Ui.real(this);
        Backdrop.ensure(this, dm.widthPixels, dm.heightPixels);

        root = new FrameLayout(this);
        root.addView(new Ui.BackdropView(this), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // baslik
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 4));
        TextView title = new TextView(this);
        title.setText("Cam Ayarları");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button done = new Button(this);
        done.setText("Bitti");
        done.setAllCaps(false);
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(done);
        content.addView(bar);

        // canli onizleme
        previewBox = new LinearLayout(this);
        previewBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] keys = {"tel", "msg", "cam", "wapp", "gear"};
        String[] names = {"Telefon", "Mesaj", "Kamera", "WhatsApp", "Ayarlar"};
        for (int i = 0; i < keys.length; i++) {
            CellView cv = new CellView(this, null, keys[i], names[i]);
            row.addView(cv, new LinearLayout.LayoutParams(0, Ui.dp(this, 96), 1f));
        }
        previewBox.addView(row);
        DockView pd = new DockView(this);
        String[] dk = {"tel", "msg", "cam", "set"};
        for (String k : dk) {
            CellView cv = new CellView(this, null, k, "");
            cv.wantLabel = false;
            cv.inDock = true;
            pd.addView(cv);
        }
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        previewBox.addView(pd, dlp);
        content.addView(previewBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        // ayar listesi
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0x88000000);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, Ui.dp(this, 40));
        sv.addView(list, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = Ui.dp(this, 8);
        content.addView(sv, slp);

        buildList();

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                content.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        setContentView(root);
    }

    private void buildList() {
        list.removeAllViews();
        header("CAM KUTUSU");
        slider("Saydamlık (100 = tamamen şeffaf)", "trans", 0, 100, "%");
        slider("Koyuluk", "dark", 0, 80, "%");
        slider("Bulanıklık", "blur", 0, 20, "");
        slider("Kenar parlaklığı", "rim", 0, 100, "%");
        slider("Gölge", "shadow", 0, 100, "%");
        slider("Köşe yuvarlaklığı", "round", 10, 50, "%");

        header("CAM RENGİ");
        slider("Renk tonu", "hue", 0, 360, "°");
        slider("Renk yoğunluğu (0 = beyaz)", "sat", 0, 100, "%");

        header("SEMBOLLER");
        slider("Sembol boyutu", "gsize", 40, 120, "%");
        slider("Sembol opaklığı", "galpha", 20, 100, "%");
        slider("Sembol solma geçişi", "gfade", 0, 100, "%");
        modeRadio();

        header("BOYUT VE YERLEŞİM");
        slider("Kutu boyutu", "tile", 44, 92, " dp");
        slider("Sütun sayısı", "cols", 3, 6, "");
        slider("Satır sayısı", "rows", 4, 8, "");
        slider("Yazı boyutu", "lsize", 8, 16, " sp");
        toggle("Uygulama adlarını göster", "labels");

        header("ARKA PLAN");
        slider("Karartma", "dim", 0, 80, "%");
        button("Arka plan resmi seç", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                startActivityForResult(i, REQ_BG);
            }
        });
        button("Varsayılan arka plana dön", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Backdrop.bgFile(SettingsActivity.this).delete();
                Prefs.putl(SettingsActivity.this, "bgstamp", System.currentTimeMillis());
                rebuildBackdrop.run();
            }
        });

        header("DOCK");
        toggle("Dock göster", "dock");
        slider("Dock saydamlığı", "dockalpha", 0, 100, "%");

        header("DİĞER");
        button("Bu launcher'ı varsayılan ana ekran yap", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                }
            }
        });
        button("Gizlenen uygulamalar", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHidden();
            }
        });
        button("Tüm ayarları sıfırla", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.resetStyle(SettingsActivity.this);
                buildList();
                rebuildBackdrop.run();
            }
        });
        TextView tip = new TextView(this);
        tip.setText("İpucu: Ana ekranda bir uygulamaya uzun basarak simgesini değiştirebilir, "
                + "dock'a ekleyebilir veya gizleyebilirsin. Boş bir yere uzun basınca bu ayarlar açılır.");
        tip.setTextColor(0xFFB8B8C0);
        tip.setTextSize(12f);
        tip.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), 0);
        list.addView(tip);
    }

    private void header(String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextColor(0xFF9FB4FF);
        tv.setTextSize(12f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 2));
        list.addView(tv);
    }

    private void slider(final String title, final String key, final int min, final int max, final String unit) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 2));
        final TextView tv = new TextView(this);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(14f);
        int cur = Math.max(min, Math.min(max, Prefs.geti(this, key)));
        tv.setText(title + ": " + cur + unit);
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(cur - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                int v = p + min;
                tv.setText(title + ": " + v + unit);
                if (fromUser) {
                    Prefs.puti(SettingsActivity.this, key, v);
                    changed(key);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                changed(key);
            }
        });
        row.addView(tv);
        row.addView(sb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        list.addView(row);
    }

    private void toggle(String title, final String key) {
        Switch sw = new Switch(this);
        sw.setText(title);
        sw.setTextColor(Color.WHITE);
        sw.setTextSize(14f);
        sw.setChecked(Prefs.getb(this, key));
        sw.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean on) {
                Prefs.putb(SettingsActivity.this, key, on);
                changed(key);
            }
        });
        list.addView(sw);
    }

    private void modeRadio() {
        TextView tv = new TextView(this);
        tv.setText("Simge türü");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(14f);
        tv.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), 0);
        list.addView(tv);
        RadioGroup g = new RadioGroup(this);
        g.setOrientation(RadioGroup.VERTICAL);
        g.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 4));
        String[] names = {"Çizim semboller (eşleşmeyenler gri orijinal)", "Hepsi orijinal simge (gri)",
                "Hepsi orijinal simge (renkli)"};
        int cur = Prefs.geti(this, "mode");
        final int[] ids = new int[names.length];
        for (int i = 0; i < names.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(names[i]);
            rb.setTextColor(Color.WHITE);
            rb.setTextSize(13f);
            rb.setId(View.generateViewId());
            ids[i] = rb.getId();
            g.addView(rb);
            if (i == cur) rb.setChecked(true);
        }
        g.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                for (int i = 0; i < ids.length; i++) {
                    if (ids[i] == checkedId) {
                        Prefs.puti(SettingsActivity.this, "mode", i);
                        changed("mode");
                    }
                }
            }
        });
        list.addView(g);
    }

    private void button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), 0);
        list.addView(b, lp);
    }

    private void changed(String key) {
        if (key.equals("blur") || key.equals("dim")) {
            h.removeCallbacks(rebuildBackdrop);
            h.postDelayed(rebuildBackdrop, 200);
        } else {
            Ui.invalidateAll(previewBox);
        }
    }

    private void showHidden() {
        final List<AppEntry> hid = new ArrayList<>();
        for (AppEntry e : AppRepo.loadAll(this)) if (Prefs.hidden(this, e.pkg)) hid.add(e);
        if (hid.isEmpty()) {
            Toast.makeText(this, "Gizlenmiş uygulama yok", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[hid.size()];
        final boolean[] checked = new boolean[hid.size()];
        for (int i = 0; i < hid.size(); i++) {
            names[i] = hid.get(i).label;
            checked[i] = true;
        }
        new AlertDialog.Builder(this)
                .setTitle("Gizli kalacaklar (işareti kaldırırsan geri gelir)")
                .setMultiChoiceItems(names, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("Uygula", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        for (int i = 0; i < hid.size(); i++) {
                            if (!checked[i]) Prefs.setHidden(SettingsActivity.this, hid.get(i).pkg, false);
                        }
                    }
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_BG || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Uri u = data.getData();
            InputStream is = getContentResolver().openInputStream(u);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
            is.close();
            byte[] bytes = bo.toByteArray();

            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
            int ss = 1;
            while (o.outWidth / ss > 2400 || o.outHeight / ss > 2400) ss *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = ss;
            Bitmap bm = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o2);
            if (bm == null) throw new Exception("decode");

            int rot = 0;
            try {
                ExifInterface ex = new ExifInterface(new ByteArrayInputStream(bytes));
                int ori = ex.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                if (ori == ExifInterface.ORIENTATION_ROTATE_90) rot = 90;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_180) rot = 180;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_270) rot = 270;
            } catch (Exception ignore) {
                // exif okunamadi
            }
            if (rot != 0) {
                Matrix m = new Matrix();
                m.postRotate(rot);
                bm = Bitmap.createBitmap(bm, 0, 0, bm.getWidth(), bm.getHeight(), m, true);
            }
            FileOutputStream fo = new FileOutputStream(Backdrop.bgFile(this));
            bm.compress(Bitmap.CompressFormat.JPEG, 90, fo);
            fo.close();
            Prefs.putl(this, "bgstamp", System.currentTimeMillis());
            rebuildBackdrop.run();
        } catch (Exception e) {
            Toast.makeText(this, "Resim yüklenemedi", Toast.LENGTH_SHORT).show();
        }
    }
}
