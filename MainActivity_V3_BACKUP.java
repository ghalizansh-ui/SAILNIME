package com.sailnime.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.SharedPreferences;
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

    private final int BG = Color.rgb(8, 15, 27);
    private final int PANEL = Color.rgb(20, 32, 49);
    private final int PANEL2 = Color.rgb(28, 45, 65);
    private final int CYAN = Color.rgb(38, 202, 225);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(170, 185, 202);

    private LinearLayout root, content, nav;
    private SharedPreferences prefs;
    private String currentPage = "Home";
    private String selectedAnime = "";
    private String selectedGenre = "Semua";

    private final String[][] anime = {
        {"Naruto", "Action • Adventure", "Seorang ninja muda bermimpi menjadi Hokage.", "12"},
        {"One Piece", "Adventure • Fantasy", "Luffy dan kru Topi Jerami mencari harta karun legendaris.", "12"},
        {"Attack on Titan", "Action • Drama", "Manusia berjuang bertahan hidup di balik tembok.", "12"},
        {"Frieren", "Fantasy • Adventure", "Penyihir elf mengenang perjalanan bersama teman-temannya.", "12"},
        {"Black Clover", "Action • Magic", "Asta berjuang menjadi Kaisar Sihir.", "12"},
        {"Demon Slayer", "Action • Fantasy", "Tanjiro menjalani perjalanan untuk menyelamatkan keluarganya.", "12"},
        {"Re:Zero", "Fantasy • Drama", "Subaru terjebak dalam kejadian misterius di dunia lain.", "12"},
        {"Fullmetal Alchemist", "Adventure • Fantasy", "Dua saudara mencari cara memulihkan tubuh mereka.", "12"},
        {"Haikyuu", "Sports • Drama", "Perjalanan tim voli sekolah mengejar impian.", "12"},
        {"Blue Lock", "Sports • Action", "Para pemain bersaing menjadi striker terbaik.", "12"},
        {"Spy x Family", "Action • Comedy", "Keluarga palsu menjalani kehidupan penuh rahasia.", "12"},
        {"Jujutsu Kaisen", "Action • Fantasy", "Yuji memasuki dunia para penyihir jujutsu.", "12"},
        {"Dr. Stone", "Adventure • Sci-Fi", "Senku berusaha membangun kembali peradaban manusia.", "12"},
        {"Solo Leveling", "Action • Fantasy", "Seorang hunter mengalami perkembangan kekuatan unik.", "12"},
        {"Mob Psycho 100", "Action • Comedy", "Seorang siswa dengan kekuatan psikis luar biasa.", "12"},
        {"Death Note", "Mystery • Drama", "Sebuah buku misterius mengubah kehidupan Light.", "12"},
        {"My Hero Academia", "Action • Fantasy", "Deku berusaha menjadi pahlawan profesional.", "12"},
        {"Vinland Saga", "Action • Drama", "Kisah perjalanan seorang pemuda di era Viking.", "12"},
        {"Hunter x Hunter", "Adventure • Fantasy", "Gon memulai perjalanan menjadi Hunter.", "12"},
        {"The Promised Neverland", "Mystery • Drama", "Anak-anak menemukan rahasia besar panti asuhan.", "12"}
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("SAILNIME_DATA", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        showPage("Home");
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView makeText(String value, int size, boolean bold, int color) {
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

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void title(String value) {
        TextView t = makeText(value, 23, true, WHITE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 15;
        content.addView(t, p);
    }

    private void showPage(String page) {
        currentPage = page;

        root = column();
        root.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        content = column();
        content.setPadding(18, 22, 18, 22);
        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        switch (page) {
            case "Home": homePage(); break;
            case "Cari": searchPage(); break;
            case "Jelajahi": explorePage(); break;
            case "Bookmark": bookmarkPage(); break;
            case "Riwayat": historyPage(); break;
            case "Detail": detailPage(); break;
            default: profilePage(); break;
        }

        buildNavigation();
        root.addView(nav);
        setContentView(root);
    }

    private void homePage() {
        TextView brand = makeText("SAILNIME", 28, true, WHITE);
        content.addView(brand);
        content.addView(makeText("YOUR ANIME UNIVERSE", 11, true, CYAN));

        LinearLayout banner = column();
        banner.setPadding(20, 24, 20, 24);
        banner.setBackground(shape(PANEL2, 22));

        TextView tag = makeText("WELCOME TO SAILNIME", 11, true, CYAN);
        banner.addView(tag);

        TextView headline = makeText("Temukan dunia anime favoritmu.", 23, true, WHITE);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = 12;
        banner.addView(headline, hp);

        TextView desc = makeText("Jelajahi berbagai cerita dan petualangan.", 13, false, MUTED);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1, -2);
        dp.topMargin = 8;
        banner.addView(desc, dp);

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = 20;
        bp.bottomMargin = 20;
        content.addView(banner, bp);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("⌕  Cari anime favorit...");
        search.setTextColor(WHITE);
        search.setHintTextColor(MUTED);
        search.setPadding(16, 12, 16, 12);
        search.setBackground(shape(PANEL, 16));
        content.addView(search);

        search.setOnClickListener(v -> showPage("Cari"));

        sectionHeading("Anime Pilihan", "Lihat semua", "Jelajahi");

        for (int i = 0; i < 8; i++) {
            addAnimeCard(content, anime[i]);
        }

        sectionHeading("Anime Terbaru", "Cari anime", "Cari");
        for (int i = 8; i < 14; i++) {
            addAnimeCard(content, anime[i]);
        }
    }

    private void sectionHeading(String heading, String action, String target) {
        LinearLayout r = row();
        TextView left = makeText(heading, 19, true, WHITE);
        r.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

        TextView right = makeText(action + "  ›", 12, true, CYAN);
        r.addView(right);
        right.setOnClickListener(v -> showPage(target));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = 22;
        p.bottomMargin = 12;
        content.addView(r, p);
    }

    private void addAnimeCard(LinearLayout parent, String[] data) {
        LinearLayout card = column();
        card.setPadding(16, 16, 16, 16);
        card.setBackground(shape(PANEL, 18));

        LinearLayout top = row();

        TextView poster = makeText(data[0].substring(0, 1).toUpperCase(Locale.ROOT), 34, true, CYAN);
        poster.setGravity(Gravity.CENTER);
        poster.setBackground(shape(PANEL2, 14));
        top.addView(poster, new LinearLayout.LayoutParams(64, 76));

        LinearLayout info = column();
        info.setPadding(14, 0, 0, 0);
        info.addView(makeText(data[0], 17, true, WHITE));
        info.addView(makeText(data[1], 12, false, CYAN));

        TextView synopsis = makeText(data[2], 12, false, MUTED);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 7;
        info.addView(synopsis, sp);

        top.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(top);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 11;
        parent.addView(card, p);

        card.setOnClickListener(v -> openAnime(data[0]));
    }

    private void openAnime(String name) {
        selectedAnime = name;
        String old = prefs.getString("history", "");
        LinkedHashSet<String> list = new LinkedHashSet<>();
        if (!old.isEmpty()) list.addAll(Arrays.asList(old.split("\\|")));
        list.remove(name);
        list.add(name);

        StringBuilder result = new StringBuilder();
        for (String s : list) {
            if (result.length() > 0) result.append("|");
            result.append(s);
        }
        prefs.edit().putString("history", result.toString()).apply();
        showPage("Detail");
    }

    private void searchPage() {
        title("Cari Anime");

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Ketik judul anime...");
        input.setTextColor(WHITE);
        input.setHintTextColor(MUTED);
        input.setPadding(15, 12, 15, 12);
        input.setBackground(shape(PANEL, 16));
        content.addView(input);

        LinearLayout results = column();
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = 18;
        content.addView(results, rp);

        Runnable update = () -> {
            results.removeAllViews();
            String q = input.getText().toString().toLowerCase(Locale.ROOT);
            int count = 0;

            for (String[] item : anime) {
                if (item[0].toLowerCase(Locale.ROOT).contains(q)) {
                    addAnimeCard(results, item);
                    count++;
                }
            }

            if (count == 0) {
                results.addView(makeText("Anime tidak ditemukan.", 14, false, MUTED));
            }
        };

        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { update.run(); }
            public void afterTextChanged(Editable s) {}
        });

        update.run();
    }

    private void explorePage() {
        title("Jelajahi Anime");
        String[] genres = {"Semua", "Action", "Adventure", "Fantasy", "Drama", "Magic", "Sports", "Mystery"};

        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        LinearLayout chips = row();

        for (String genre : genres) {
            TextView chip = makeText(genre, 12, true, genre.equals(selectedGenre) ? BG : WHITE);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(15, 10, 15, 10);
            chip.setBackground(shape(genre.equals(selectedGenre) ? CYAN : PANEL, 30));

            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.setMargins(0, 0, 8, 0);
            chips.addView(chip, cp);

            chip.setOnClickListener(v -> {
                selectedGenre = genre;
                showPage("Jelajahi");
            });
        }

        horizontal.addView(chips);
        content.addView(horizontal);

        LinearLayout results = column();
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = 18;
        content.addView(results, rp);

        int count = 0;
        for (String[] item : anime) {
            if (selectedGenre.equals("Semua") ||
                item[1].toLowerCase(Locale.ROOT).contains(selectedGenre.toLowerCase(Locale.ROOT))) {
                addAnimeCard(results, item);
                count++;
            }
        }

        if (count == 0) results.addView(makeText("Belum ada anime untuk genre ini.", 14, false, MUTED));
    }

    private void detailPage() {
        String[] selected = findAnime(selectedAnime);
        if (selected == null) {
            title("Anime tidak ditemukan");
            return;
        }

        TextView poster = makeText(selected[0].toUpperCase(Locale.ROOT), 27, true, CYAN);
        poster.setGravity(Gravity.CENTER);
        poster.setBackground(shape(PANEL2, 22));
        content.addView(poster, new LinearLayout.LayoutParams(-1, 155));

        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = 18;
        content.addView(makeText(selected[0], 25, true, WHITE), tp);
        content.addView(makeText(selected[1], 13, true, CYAN));

        TextView synopsis = makeText("\nSINOPSIS\n" + selected[2], 14, false, MUTED);
        content.addView(synopsis);

        boolean saved = isBookmarked(selectedAnime);
        Button bookmark = new Button(this);
        bookmark.setText(saved ? "♥  Hapus Bookmark" : "♡  Tambah Bookmark");
        bookmark.setTextColor(WHITE);
        bookmark.setBackgroundTintList(android.content.res.ColorStateList.valueOf(PANEL2));

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = 18;
        content.addView(bookmark, bp);

        bookmark.setOnClickListener(v -> {
            toggleBookmark(selectedAnime);
            showPage("Detail");
        });

        sectionHeading("Daftar Episode", "", "Detail");

        for (int i = 1; i <= 12; i++) {
            final int ep = i;
            TextView episode = makeText("▶     Episode " + i + "                    ›", 14, true, WHITE);
            episode.setPadding(16, 17, 16, 17);
            episode.setBackground(shape(PANEL, 14));

            LinearLayout.LayoutParams epP = new LinearLayout.LayoutParams(-1, -2);
            epP.bottomMargin = 9;
            content.addView(episode, epP);

            episode.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                    .setTitle(selectedAnime + " - Episode " + ep)
                    .setMessage("Sumber video resmi belum dihubungkan. Episode ini masih berupa contoh tampilan.")
                    .setPositiveButton("Mengerti", null)
                    .show();
            });
        }
    }

    private String[] findAnime(String name) {
        for (String[] item : anime) {
            if (item[0].equals(name)) return item;
        }
        return null;
    }

    private boolean isBookmarked(String name) {
        Set<String> saved = prefs.getStringSet("bookmarks", new HashSet<>());
        return saved.contains(name);
    }

    private void toggleBookmark(String name) {
        Set<String> saved = new HashSet<>(prefs.getStringSet("bookmarks", new HashSet<>()));
        if (saved.contains(name)) saved.remove(name);
        else saved.add(name);
        prefs.edit().putStringSet("bookmarks", saved).apply();
    }

    private void bookmarkPage() {
        title("Bookmark");
        Set<String> saved = prefs.getStringSet("bookmarks", new HashSet<>());
        int count = 0;

        for (String[] item : anime) {
            if (saved.contains(item[0])) {
                addAnimeCard(content, item);
                count++;
            }
        }

        if (count == 0) content.addView(makeText("Belum ada anime yang disimpan.", 14, false, MUTED));
    }

    private void historyPage() {
        title("Riwayat Tontonan");
        String history = prefs.getString("history", "");
        int count = 0;

        if (!history.isEmpty()) {
            String[] names = history.split("\\|");
            for (int i = names.length - 1; i >= 0; i--) {
                String[] item = findAnime(names[i]);
                if (item != null) {
                    addAnimeCard(content, item);
                    count++;
                }
            }
        }

        if (count == 0) content.addView(makeText("Belum ada riwayat anime.", 14, false, MUTED));

        TextView clear = makeText("Hapus riwayat", 13, true, CYAN);
        clear.setPadding(0, 15, 0, 15);
        content.addView(clear);
        clear.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("Hapus riwayat?")
            .setMessage("Semua riwayat tontonan akan dihapus.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus", (d, w) -> {
                prefs.edit().remove("history").apply();
                showPage("Riwayat");
            }).show());
    }

    private void profilePage() {
        title("Profil");
        LinearLayout card = column();
        card.setPadding(20, 22, 20, 22);
        card.setGravity(Gravity.CENTER);
        card.setBackground(shape(PANEL, 20));

        TextView avatar = makeText("S", 38, true, CYAN);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(shape(PANEL2, 50));
        card.addView(avatar, new LinearLayout.LayoutParams(85, 85));

        TextView name = makeText("SAILNIME MEMBER", 19, true, WHITE);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2);
        np.topMargin = 15;
        card.addView(name, np);
        card.addView(makeText("Selamat datang di dunia anime!", 12, false, MUTED));

        content.addView(card);
        sectionHeading("Aktivitas", "", "Riwayat");
        addMenu("♡  Anime Bookmark", "Bookmark");
        addMenu("◷  Riwayat Tontonan", "Riwayat");
        addMenu("⌂  Kembali ke Home", "Home");
    }

    private void addMenu(String label, String page) {
        TextView item = makeText(label + "     ›", 15, true, WHITE);
        item.setPadding(16, 17, 16, 17);
        item.setBackground(shape(PANEL, 14));

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = 9;
        content.addView(item, p);
        item.setOnClickListener(v -> showPage(page));
    }

    private void buildNavigation() {
        nav = row();
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(3, 5, 3, 5);
        nav.setBackgroundColor(Color.rgb(15, 25, 39));

        String[] labels = {"Home", "Jelajahi", "Cari", "Bookmark", "Profil"};
        String[] icons = {"⌂", "▦", "⌕", "♡", "●"};

        for (int i = 0; i < labels.length; i++) {
            final String target = labels[i];
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);

            int color = target.equals(currentPage) ? CYAN : MUTED;
            item.addView(makeText(icons[i], 21, true, color));
            item.addView(makeText(labels[i], 10, true, color));
            item.setPadding(2, 8, 2, 8);
            item.setOnClickListener(v -> showPage(target));

            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }
}
