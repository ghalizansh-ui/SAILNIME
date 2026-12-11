package com.sailnime.app;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(9, 9, 20);
    private final int PANEL = Color.rgb(24, 23, 43);
    private final int PURPLE = Color.rgb(167, 139, 250);
    private LinearLayout list;
    private EditText search;
    private boolean favoritesOnly = false;

    static class Anime {
        String title, genre, description, year;
        Anime(String t, String g, String d, String y) {
            title=t; genre=g; description=d; year=y;
        }
    }

    private final ArrayList<Anime> catalog = new ArrayList<>(Arrays.asList(
        new Anime("Frieren: Beyond Journey's End", "Fantasy • Adventure",
            "Seorang penyihir elf memulai perjalanan untuk memahami arti hubungan dan waktu.", "2023"),
        new Anime("Fullmetal Alchemist: Brotherhood", "Action • Fantasy",
            "Dua saudara mencari cara untuk memulihkan apa yang hilang melalui alkimia.", "2009"),
        new Anime("Vinland Saga", "Adventure • Drama",
            "Kisah perjalanan seorang pemuda di dunia para petarung dan penjelajah.", "2019"),
        new Anime("Re:Zero", "Fantasy • Drama",
            "Seorang remaja tiba di dunia lain dan menghadapi rangkaian kejadian misterius.", "2016"),
        new Anime("Black Clover", "Action • Fantasy",
            "Dua sahabat mengejar impian menjadi penyihir terkuat.", "2017"),
        new Anime("Haikyu!!", "Sports • Comedy",
            "Tim bola voli sekolah berjuang berkembang dan meraih prestasi.", "2014")
    ));

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        showHome();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void showHome() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 22, 20, 28);
        root.setBackgroundColor(BG);
        scroll.addView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = text("SAILNIME", 27, Color.WHITE, true);
        header.addView(logo, new LinearLayout.LayoutParams(0, -2, 1));
        TextView profile = text("●  ANIME", 12, PURPLE, true);
        header.addView(profile);
        root.addView(header);
        addGap(root, 18);

        TextView hero = text("Dunia anime,\ndalam satu tempat.", 26, Color.WHITE, true);
        root.addView(hero);
        addGap(root, 6);
        root.addView(text("Temukan cerita yang ingin kamu tonton.", 14, 0xFFAAA8BD, false));
        addGap(root, 18);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(0xFF85839A);
        search.setHint("Cari judul anime...");
        search.setPadding(16, 12, 16, 12);
        search.setBackground(shape(PANEL, 18));
        root.addView(search, new LinearLayout.LayoutParams(-1, dp(52)));

        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){ renderCatalog(list, s.toString()); }
            public void afterTextChanged(android.text.Editable e){}
        });
        addGap(root, 18);

        LinearLayout tabs = new LinearLayout(this);
        Button all = tabButton("Semua", false);
        Button fav = tabButton("♥ Favorit", true);
        tabs.addView(all, new LinearLayout.LayoutParams(0, dp(42), 1));
        tabs.addView(fav, new LinearLayout.LayoutParams(0, dp(42), 1));
        root.addView(tabs);
        all.setOnClickListener(v -> { favoritesOnly=false; renderCatalog(list, search.getText().toString()); });
        fav.setOnClickListener(v -> { favoritesOnly=true; renderCatalog(list, search.getText().toString()); });
        addGap(root, 20);

        TextView heading = text("Jelajahi Anime", 20, Color.WHITE, true);
        root.addView(heading);
        addGap(root, 12);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        renderCatalog(list, "");
        addGap(root, 20);
        TextView footer = text("SAILNIME • Katalog demo  |  Tonton melalui platform resmi", 11, 0xFF77758A, false);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(scroll);
    }

    private Button tabButton(String label, boolean secondary) {
        Button b = new Button(this);
        b.setText(label); b.setTextSize(12); b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(shape(secondary ? PANEL : 0xFF39305F, 16));
        return b;
    }

    private void renderCatalog(LinearLayout target, String query) {
        if (target == null) return;
        target.removeAllViews();
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        int count = 0;
        for (Anime a : catalog) {
            boolean favorite = getPreferences(0).getBoolean(a.title, false);
            if (favoritesOnly && !favorite) continue;
            if (!a.title.toLowerCase(Locale.ROOT).contains(q) &&
                !a.genre.toLowerCase(Locale.ROOT).contains(q)) continue;
            target.addView(animeCard(a, favorite));
            addGap(target, 10);
            count++;
        }
        if (count == 0) {
            TextView empty = text(favoritesOnly ? "Belum ada anime favorit." : "Anime tidak ditemukan.", 14, 0xFFAAA8BD, false);
            empty.setPadding(4, 20, 4, 20);
            target.addView(empty);
        }
    }

    private View animeCard(Anime a, boolean favorite) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 15, 16, 15);
        card.setBackground(shape(PANEL, 18));
        TextView tag = text("ANIME  •  " + a.year, 10, PURPLE, true);
        card.addView(tag);
        addGap(card, 6);
        TextView title = text(a.title, 17, Color.WHITE, true);
        card.addView(title);
        addGap(card, 4);
        card.addView(text(a.genre, 12, 0xFFB7B3CC, false));
        addGap(card, 12);
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView detail = text("Lihat detail  →", 13, PURPLE, true);
        actions.addView(detail, new LinearLayout.LayoutParams(0, -2, 1));
        TextView heart = text(favorite ? "♥" : "♡", 23, favorite ? 0xFFFF79B8 : Color.WHITE, true);
        actions.addView(heart);
        card.addView(actions);
        card.setOnClickListener(v -> showDetails(a));
        heart.setOnClickListener(v -> {
            boolean next = !getPreferences(0).getBoolean(a.title, false);
            getPreferences(0).edit().putBoolean(a.title, next).apply();
            heart.setText(next ? "♥" : "♡");
            heart.setTextColor(next ? 0xFFFF79B8 : Color.WHITE);
            if (favoritesOnly && !next) renderCatalog(list, search.getText().toString());
        });
        return card;
    }

    private void showDetails(Anime a) {
        boolean favorite = getPreferences(0).getBoolean(a.title, false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(20, 10, 20, 8);
        box.addView(text(a.title, 21, Color.WHITE, true));
        addGap(box, 8);
        box.addView(text(a.year + "  •  " + a.genre, 12, PURPLE, true));
        addGap(box, 12);
        box.addView(text(a.description, 14, 0xFFE0DEEA, false));
        addGap(box, 14);
        box.addView(text("Episode", 16, Color.WHITE, true));
        addGap(box, 6);
        box.addView(text("Daftar episode akan ditampilkan setelah sumber katalog resmi dihubungkan.", 13, 0xFFAAA8BD, false));

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(box)
            .setPositiveButton("Buka platform resmi", (d,w) -> {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.crunchyroll.com/"));
                startActivity(i);
            })
            .setNegativeButton(favorite ? "Hapus favorit" : "Tambah favorit", (d,w) -> {
                getPreferences(0).edit().putBoolean(a.title, !favorite).apply();
                renderCatalog(list, search.getText().toString());
            })
            .setNeutralButton("Tutup", null)
            .create();
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(shape(PANEL, 20));
        dialog.getButton(-1).setTextColor(PURPLE);
        dialog.getButton(-2).setTextColor(PURPLE);
        dialog.getButton(-3).setTextColor(PURPLE);
    }

    private void addGap(LinearLayout l, int h) {
        View v = new View(this);
        l.addView(v, new LinearLayout.LayoutParams(1, dp(h)));
    }
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }
}
