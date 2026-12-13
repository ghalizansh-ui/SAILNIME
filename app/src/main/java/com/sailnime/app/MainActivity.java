
package com.sailnime.app;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import android.text.*;
import java.util.*;

public class MainActivity extends Activity {

    LinearLayout root, content;
    EditText search;
    int purple = Color.rgb(170, 90, 255);
    int white = Color.WHITE;
    int dark = Color.rgb(13, 10, 23);

    String[] anime = {
        "Solo Leveling", "Frieren",
        "Black Clover", "Demon Slayer",
        "Jujutsu Kaisen", "One Piece",
        "Naruto", "Attack on Titan",
        "Re:Zero", "Vinland Saga"
    };

    String[] genres = {
        "Semua", "Action", "Fantasy",
        "Adventure", "Drama", "Comedy"
    };

    HashSet<String> bookmarks = new HashSet<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(dark);
        getWindow().setNavigationBarColor(dark);

        bookmarks = new HashSet<>(
            getSharedPreferences("SAILNIME", 0)
            .getStringSet("bookmarks", new HashSet<>())
        );

        showHome();
    }

    GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(1);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(0);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    void setup(String title) {
        root = column();
        root.setBackgroundColor(dark);
        root.setPadding(18, 18, 18, 10);

        TextView logo = text("SAILNIME", 25, purple);
        root.addView(logo);

        TextView subtitle = text(title, 15, white);
        subtitle.setPadding(0, 12, 0, 14);
        root.addView(subtitle);

        ScrollView scroll = new ScrollView(this);
        content = column();
        scroll.addView(content);
        root.addView(scroll,
            new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = row();
        nav.setGravity(Gravity.CENTER);
        String[] names = {"Home", "Explore", "Bookmark", "Profil"};

        for (String name : names) {
            TextView item = text(name, 12, purple);
            item.setGravity(Gravity.CENTER);
            item.setPadding(10, 16, 10, 16);
            nav.addView(item,
                new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(v -> navigate(name));
        }

        root.addView(nav);
        setContentView(root);
    }

    void heading(String title) {
        TextView t = text(title, 19, white);
        t.setPadding(0, 20, 0, 12);
        content.addView(t);
    }

    void showHome() {
        setup("Discover your next anime");

        TextView banner = text(
            "ANIME OF THE DAY\n\nSOLO LEVELING\n\nDiscover a world beyond limits.",
            23, white
        );
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(20, 25, 20, 25);
        banner.setBackground(bg(
            Color.rgb(76, 30, 120), 22
        ));
        content.addView(banner);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Cari anime...");
        search.setHintTextColor(Color.LTGRAY);
        search.setTextColor(white);
        search.setBackground(bg(
            Color.rgb(38, 30, 50), 18
        ));
        search.setPadding(16, 12, 16, 12);
        LinearLayout.LayoutParams sp =
            new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 18;
        content.addView(search, sp);

        heading("Trending Anime");
        addAnimeList(anime);

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(
                CharSequence s, int a, int c, int f) {}
            public void onTextChanged(
                CharSequence s, int start, int before, int count) {
                filterAnime(s.toString());
            }
            public void afterTextChanged(Editable e) {}
        });
    }

    void addAnimeList(String[] list) {
        for (String name : list) {
            addAnimeCard(name);
        }
    }

    void addAnimeCard(String name) {
        LinearLayout card = row();
        card.setPadding(15, 15, 15, 15);
        card.setBackground(bg(
            Color.rgb(30, 24, 42), 18
        ));

        LinearLayout.LayoutParams cp =
            new LinearLayout.LayoutParams(-1, -2);
        cp.bottomMargin = 10;
        content.addView(card, cp);

        TextView poster = text("✦", 30, purple);
        poster.setGravity(Gravity.CENTER);
        poster.setBackground(bg(
            Color.rgb(65, 35, 95), 14
        ));
        card.addView(poster,
            new LinearLayout.LayoutParams(75, 90));

        LinearLayout info = column();
        info.setPadding(14, 0, 0, 0);
        card.addView(info,
            new LinearLayout.LayoutParams(0, -2, 1));

        info.addView(text(name, 16, white));
        info.addView(text("Anime • Sub / Dub", 12, Color.LTGRAY));

        TextView detail = text("LIHAT DETAIL  ›", 11, purple);
        detail.setPadding(0, 12, 0, 0);
        info.addView(detail);

        card.setOnClickListener(v -> showDetail(name));
    }

    void filterAnime(String query) {
        content.removeAllViews();
        heading("Hasil pencarian");

        for (String name : anime) {
            if (name.toLowerCase().contains(
                query.toLowerCase())) {
                addAnimeCard(name);
            }
        }
    }

    void showDetail(String name) {
        setup("Anime Detail");

        TextView title = text(name, 27, white);
        title.setPadding(0, 25, 0, 15);
        content.addView(title);

        content.addView(text(
            "Informasi anime dan daftar episode.",
            14, Color.LTGRAY
        ));

        Button bookmark = new Button(this);
        bookmark.setText(
            bookmarks.contains(name)
            ? "Hapus Bookmark" : "Tambah Bookmark"
        );
        content.addView(bookmark);

        bookmark.setOnClickListener(v -> {
            if (bookmarks.contains(name)) {
                bookmarks.remove(name);
            } else {
                bookmarks.add(name);
            }

            getSharedPreferences("SAILNIME", 0)
                .edit()
                .putStringSet("bookmarks",
                    new HashSet<>(bookmarks))
                .apply();

            showDetail(name);
        });

        heading("Daftar Episode");

        for (int i = 1; i <= 12; i++) {
            final int episode = i;
            TextView ep = text(
                "Episode " + i + "     ▶",
                15, white
            );
            ep.setPadding(15, 18, 15, 18);
            ep.setBackground(bg(
                Color.rgb(35, 28, 46), 14
            ));

            LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = 8;
            content.addView(ep, p);

            ep.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                    .setTitle("Episode " + episode)
                    .setMessage(
                        "Sumber video resmi belum dihubungkan."
                    )
                    .setPositiveButton("OK", null)
                    .show()
            );
        }
    }

    void navigate(String name) {
        switch (name) {
            case "Home":
                showHome();
                break;
            case "Explore":
                showExplore();
                break;
            case "Bookmark":
                showBookmarks();
                break;
            case "Profil":
                showProfile();
                break;
        }
    }

    void showExplore() {
        setup("Explore Anime");
        heading("Genre");

        for (String genre : genres) {
            TextView g = text(genre, 15, purple);
            g.setPadding(12, 12, 12, 12);
            content.addView(g);
            g.setOnClickListener(v -> {
                content.removeAllViews();
                heading("Anime " + genre);
                addAnimeList(anime);
            });
        }
    }

    void showBookmarks() {
        setup("My Bookmark");
        heading("Anime Tersimpan");
        for (String name : new ArrayList<>(bookmarks)) {
            addAnimeCard(name);
        }
    }

    void showProfile() {
        setup("Profile");
        heading("SAILNIME MEMBER");
        content.addView(text(
            "Selamat datang di SAILNIME V4.",
            15, Color.LTGRAY
        ));
    }
}

