package com.sailnime.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(13, 31, 39);
    private final int panel = Color.rgb(35, 51, 59);
    private final int cyan = Color.rgb(39, 177, 224);
    private LinearLayout root, content, nav;
    private String current = "Home";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(18, 23, 27));
        getWindow().setNavigationBarColor(Color.rgb(18, 23, 27));
        show("Home");
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, int size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void pad(View v, int left, int top, int right, int bottom) {
        v.setPadding(left, top, right, bottom);
    }

    private void addSection(String title, String subtitle) {
        LinearLayout card = column();
        card.setBackground(shape(panel, 24));
        pad(card, 18, 16, 18, 16);
        TextView h = text(title, 19, true, Color.WHITE);
        card.addView(h);
        TextView s = text(subtitle, 13, false, Color.LTGRAY);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 8; card.addView(s, sp);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.setMargins(0, 0, 0, 14);
        content.addView(card, cp);
    }

    private void show(String page) {
        current = page;
        root = column(); root.setBackgroundColor(bg);
        ScrollView scroll = new ScrollView(this);
        content = column(); pad(content, 18, 18, 18, 18);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        if (page.equals("Home")) home();
        else {
            TextView heading = text(page, 27, true, Color.WHITE);
            content.addView(heading);
            addSection(page + " SAILNIME", "Halaman ini sudah disiapkan. Fitur dan data akan dihubungkan pada tahap berikutnya.");
            if (page.equals("Cari")) {
                EditText search = new EditText(this);
                search.setSingleLine(true); search.setHint("Cari judul anime...");
                search.setHintTextColor(Color.LTGRAY); search.setTextColor(Color.WHITE);
                search.setBackground(shape(panel, 18)); pad(search, 16, 8, 16, 8);
                content.addView(search);
            }
        }
        buildNav();
        root.addView(nav);
        setContentView(root);
    }

    private void home() {
        LinearLayout profile = column();
        profile.setBackground(shape(panel, 24)); pad(profile, 18, 16, 18, 16);
        profile.addView(text("SAILNIME MEMBER", 12, true, cyan));
        TextView name = text("Selamat datang di SAILNIME", 20, true, Color.WHITE);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = 8; profile.addView(name, np);
        TextView level = text("LEVEL 1     •     EXP 0 / 1.500", 13, true, Color.LTGRAY);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 8; profile.addView(level, lp);
        content.addView(profile);

        EditText search = new EditText(this);
        search.setSingleLine(true); search.setHint("⌕  Cari Anime Di Sini");
        search.setTextColor(Color.WHITE); search.setHintTextColor(Color.LTGRAY);
        search.setBackground(shape(panel, 20)); pad(search, 16, 5, 16, 5);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.setMargins(0, 14, 0, 16); content.addView(search, ep);
        search.setOnEditorActionListener((v, action, event) -> { show("Cari"); return true; });

        addSection("👑 TOP GIVEAWAY", "Papan peringkat komunitas akan ditampilkan di sini.");
        addSection("👑 Premium", "Nikmati pengalaman menonton tanpa gangguan iklan. (Etalase premium menyusul)");
        addSection("Terakhir Ditonton", "Belum ada riwayat tontonan. Anime yang kamu buka akan muncul di sini.");
        addSection("New Update Anime", "Katalog anime terbaru akan terhubung ke backend pada tahap katalog.");
        addSection("Jadwal Anime", "Lihat jadwal rilis anime mingguan.");
    }

    private void buildNav() {
        nav = new LinearLayout(this);
        nav.setBackgroundColor(Color.rgb(20, 25, 29));
        nav.setGravity(Gravity.CENTER);
        String[] labels = {"Home", "Jadwal", "Riwayat", "Cari", "Profil"};
        String[] icons = {"⌂", "▦", "◷", "▶", "●"};
        for (int i = 0; i < labels.length; i++) {
            final String target = labels[i];
            LinearLayout item = column(); item.setGravity(Gravity.CENTER);
            TextView icon = text(icons[i], 23, true, target.equals(current) ? cyan : Color.WHITE);
            TextView label = text(labels[i], 10, true, target.equals(current) ? cyan : Color.LTGRAY);
            item.addView(icon); item.addView(label);
            item.setPadding(7, 10, 7, 10);
            item.setOnClickListener(v -> show(target));
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }
}
