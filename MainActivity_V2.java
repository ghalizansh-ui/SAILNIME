
package com.sailnime.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.Editable;
import android.text.TextWatcher;
import java.util.*;

public class MainActivity extends Activity {

    private final int bg = Color.rgb(10, 19, 29);
    private final int panel = Color.rgb(25, 39, 54);
    private final int cyan = Color.rgb(39, 190, 225);
    private LinearLayout root, content, nav;
    private EditText search;
    private String current = "Home";
    private String selectedAnime = "";
    private final Set<String> bookmarks = new HashSet<>();

    private final String[][] anime = {
        {"Naruto", "Action • Adventure", "Seorang ninja muda bercita-cita menjadi Hokage."},
        {"One Piece", "Adventure • Fantasy", "Petualangan Luffy mencari harta karun legendaris."},
        {"Attack on Titan", "Action • Drama", "Manusia berjuang bertahan hidup di balik tembok."},
        {"Frieren", "Fantasy • Adventure", "Perjalanan seorang penyihir setelah petualangan besar."},
        {"Black Clover", "Action • Magic", "Asta berjuang menjadi Kaisar Sihir."},
        {"Demon Slayer", "Action • Fantasy", "Tanjiro menjalani perjalanan menyelamatkan keluarganya."},
        {"Re:Zero", "Fantasy • Drama", "Subaru menghadapi dunia misterius dengan kemampuan unik."},
        {"Fullmetal Alchemist", "Adventure • Fantasy", "Dua bersaudara mencari cara memulihkan tubuh mereka."}
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 19, 29));
        getWindow().setNavigationBarColor(Color.rgb(10, 19, 29));
        show("Home");
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView text(String value, int size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void addTitle(String value) {
        TextView t = text(value, 23, true, Color.WHITE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, 16);
        content.addView(t, p);
    }

    private void show(String page) {
        current = page;

        root = column();
        root.setBackgroundColor(bg);

        ScrollView scroll = new ScrollView(this);
        content = column();
        content.setPadding(18, 20, 18, 20);
        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        switch (page) {
            case "Home":
                home();
                break;
            case "Cari":
                searchPage();
                break;
            case "Jelajahi":
                explore();
                break;
            case "Bookmark":
                bookmarkPage();
                break;
            case "Riwayat":
                historyPage();
                break;
            case "Detail":
                detailPage();
                break;
            default:
                profilePage();
                break;
        }

        buildNav();
        root.addView(nav);
        setContentView(root);
    }

    private void home() {
        addTitle("SAILNIME");
        content.addView(text("Anime universe, one destination.", 13, false, cyan));

        LinearLayout banner = column();
        banner.setPadding(18, 22, 18, 22);
        banner.setBackground(shape(panel, 22));
        TextView b = text("SELAMAT DATANG!", 22, true, Color.WHITE);
        banner.addView(b);
        banner.addView(text("Temukan anime favoritmu.", 14, false, Color.LTGRAY));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(0, 18, 0, 18);
        content.addView(banner, bp);

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("⌕ Cari anime...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.LTGRAY);
        input.setBackground(shape(panel, 18));
        input.setPadding(15, 8, 15, 8);
        content.addView(input);

        input.setOnClickListener(v -> show("Cari"));

        TextView heading = text("Anime Pilihan", 20, true, Color.WHITE);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.setMargins(0, 22, 0, 12);
        content.addView(heading, hp);

        for (int i = 0; i < 4; i++) addAnimeCard(anime[i]);
    }

    private void addAnimeCard(String[] data) {
        LinearLayout card = column();
        card.setPadding(16, 15, 16, 15);
        card.setBackground(shape(panel, 18));

        TextView name = text("▶  " + data[0], 18, true, Color.WHITE);
        card.addView(name);
        card.addView(text(data[1], 12, false, cyan));
        card.addView(text(data[2], 13, false, Color.LTGRAY));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, 12);
        content.addView(card, p);

        card.setOnClickListener(v -> {
            selectedAnime = data[0];
            show("Detail");
        });
    }

    private void searchPage() {
        addTitle("Cari Anime");

        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Masukkan judul anime...");
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.LTGRAY);
        search.setPadding(15, 8, 15, 8);
        search.setBackground(shape(panel, 18));
        content.addView(search);

        LinearLayout results = column();
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = 16;
        content.addView(results, rp);

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                results.removeAllViews();
                String query = s.toString().toLowerCase(Locale.ROOT);
                for (String[] item : anime) {
                    if (item[0].toLowerCase(Locale.ROOT).contains(query)) {
                        addResult(results, item);
                    }
                }
                if (results.getChildCount() == 0) {
                    results.addView(text("Anime tidak ditemukan.", 14, false, Color.LTGRAY));
                }
            }
            public void afterTextChanged(Editable s) {}
        });

        for (String[] item : anime) addResult(results, item);
    }

    private void addResult(LinearLayout parent, String[] data) {
        TextView t = text("▶  " + data[0] + "\n" + data[1], 16, true, Color.WHITE);
        t.setPadding(15, 15, 15, 15);
        t.setBackground(shape(panel, 16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, 10);
        parent.addView(t, p);
        t.setOnClickListener(v -> {
            selectedAnime = data[0];
            show("Detail");
        });
    }

    private void explore() {
        addTitle("Jelajahi Anime");
        String[] genres = {"Action", "Adventure", "Fantasy", "Drama", "Magic"};
        for (String genre : genres) {
            TextView title = text("✦  " + genre, 18, true, cyan);
            content.addView(title);
            for (String[] item : anime) {
                if (item[1].toLowerCase(Locale.ROOT).contains(genre.toLowerCase(Locale.ROOT))) {
                    addResult(content, item);
                }
            }
        }
    }

    private void detailPage() {
        String[] selected = null;
        for (String[] item : anime) {
            if (item[0].equals(selectedAnime)) selected = item;
        }
        if (selected == null) return;

        addTitle(selected[0]);
        content.addView(text(selected[1], 14, false, cyan));
        content.addView(text("\nSinopsis\n" + selected[2], 15, false, Color.WHITE));

        Button bookmark = new Button(this);
        bookmark.setText(bookmarks.contains(selectedAnime) ? "Hapus Bookmark" : "Tambah Bookmark");
        content.addView(bookmark);

        bookmark.setOnClickListener(v -> {
            if (bookmarks.contains(selectedAnime)) bookmarks.remove(selectedAnime);
            else bookmarks.add(selectedAnime);
            show("Detail");
        });

        addTitle("Daftar Episode");
        for (int i = 1; i <= 12; i++) {
            final int episode = i;
            TextView ep = text("Episode " + i + "     ▶", 15, true, Color.WHITE);
            ep.setPadding(15, 15, 15, 15);
            ep.setBackground(shape(panel, 14));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.setMargins(0, 0, 0, 8);
            content.addView(ep, p);
            ep.setOnClickListener(v -> {
                new android.app.AlertDialog.Builder(this)
                    .setTitle(selectedAnime + " - Episode " + episode)
                    .setMessage("Pemutar video akan dihubungkan ke sumber resmi pada tahap berikutnya.")
                    .setPositiveButton("OK", null)
                    .show();
            });
        }
    }

    private void bookmarkPage() {
        addTitle("Bookmark");
        boolean found = false;
        for (String[] item : anime) {
            if (bookmarks.contains(item[0])) {
                addResult(content, item);
                found = true;
            }
        }
        if (!found) content.addView(text("Belum ada anime yang disimpan.", 14, false, Color.LTGRAY));
    }

    private void historyPage() {
        addTitle("Riwayat");
        content.addView(text("Riwayat tontonan akan tersedia setelah fitur pemutar video diaktifkan.", 14, false, Color.LTGRAY));
    }

    private void profilePage() {
        addTitle("Profil");
        content.addView(text("SAILNIME MEMBER", 20, true, cyan));
        content.addView(text("Level 1  •  EXP 0 / 1.500", 14, false, Color.LTGRAY));
        addResult(content, anime[0]);
    }

    private void buildNav() {
        nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(Color.rgb(18, 28, 39));

        String[] labels = {"Home", "Jelajahi", "Cari", "Bookmark", "Profil"};
        String[] icons = {"⌂", "▦", "⌕", "♡", "●"};

        for (int i = 0; i < labels.length; i++) {
            final String target = labels[i];
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);

            int color = target.equals(current) ? cyan : Color.WHITE;
            item.addView(text(icons[i], 21, true, color));
            item.addView(text(labels[i], 10, true, color));
            item.setPadding(4, 10, 4, 10);
            item.setOnClickListener(v -> show(target));

            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }
}

