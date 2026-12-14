package com.sailnime.app;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import com.google.firebase.auth.FirebaseAuth;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.GoogleAuthProvider;

public class MainActivity extends Activity {

    int bg = Color.rgb(12,10,20);
    int panel = Color.rgb(29,23,42);
    int purple = Color.rgb(180,100,255);
    LinearLayout root, content;
    EditText search;
    Handler handler = new Handler();
    FirebaseAuth auth;
    ArrayList<Anime> catalog = new ArrayList<>();
    int currentPage = 1;
    boolean isLoadingMore = false;
    boolean hasMoreAnime = true;

    HashSet<String> bookmarks = new HashSet<>();
    HashSet<String> history = new HashSet<>();
    HashSet<String> following = new HashSet<>();

    class Anime {
        String title, image, synopsis;
        String score, episodes, genre;
        long airingAt = 0;
        int nextEpisode = 0;

        Anime(String t, String i, String s, String ep, String g, String sy) {
            title=t; image=i; score=s; episodes=ep; genre=g; synopsis=sy;
        }
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        createAnimeNotificationChannel();
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{"android.permission.POST_NOTIFICATIONS"}, 901
            );
        }
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        bookmarks = new HashSet<>(getPreferences(0)
            .getStringSet("bookmarks", new HashSet<>()));
        history = new HashSet<>(getPreferences(0)
            .getStringSet("history", new HashSet<>()));
        following = new HashSet<>(getPreferences(0)
            .getStringSet("following", new HashSet<>()));

        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            authScreen(false);
        } else {
            openApp();
        }
    }

    void openApp() {
        home();
        loadAnime();
    }

    void authScreen(boolean register) {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setGravity(Gravity.CENTER);
        page.setPadding(26, 30, 26, 30);
        page.setBackgroundColor(bg);

        TextView logo = label("SAILNIME ✦", 30, purple);
        logo.setGravity(Gravity.CENTER);
        page.addView(logo);

        TextView subtitle = label(
            register ? "Buat akun baru" : "Selamat datang kembali",
            15, Color.LTGRAY
        );
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 10, 0, 28);
        page.addView(subtitle);

        EditText email = new EditText(this);
        email.setSingleLine(true);
        email.setHint("Email");
        email.setHintTextColor(Color.LTGRAY);
        email.setTextColor(Color.WHITE);
        email.setInputType(33);
        email.setPadding(15, 12, 15, 12);
        email.setBackground(shape(panel, 14));
        page.addView(email, new LinearLayout.LayoutParams(-1, -2));

        EditText password = new EditText(this);
        password.setSingleLine(true);
        password.setHint("Password (minimal 6 karakter)");
        password.setHintTextColor(Color.LTGRAY);
        password.setTextColor(Color.WHITE);
        password.setInputType(129);
        password.setPadding(15, 12, 15, 12);
        password.setBackground(shape(panel, 14));
        LinearLayout.LayoutParams pp =
            new LinearLayout.LayoutParams(-1, -2);
        pp.topMargin = 14;
        page.addView(password, pp);

        Button submit = new Button(this);
        submit.setText(register ? "BUAT AKUN" : "LOGIN");
        LinearLayout.LayoutParams sp =
            new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 22;
        page.addView(submit, sp);

        Button google = new Button(this);
        google.setText("LANJUTKAN DENGAN GOOGLE");
        LinearLayout.LayoutParams gp =
            new LinearLayout.LayoutParams(-1, -2);
        gp.topMargin = 10;
        page.addView(google, gp);
        google.setOnClickListener(v -> googleSignIn());

        TextView change = label(
            register ? "Sudah punya akun? Login" : "Belum punya akun? Daftar",
            14, purple
        );
        change.setGravity(Gravity.CENTER);
        change.setPadding(0, 22, 0, 15);
        page.addView(change);
        change.setOnClickListener(v -> authScreen(!register));

        submit.setOnClickListener(v -> {
            String mail = email.getText().toString().trim();
            String pass = password.getText().toString();

            if (mail.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Email dan password wajib diisi",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            if (pass.length() < 6) {
                Toast.makeText(this, "Password minimal 6 karakter",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            submit.setEnabled(false);
            submit.setText("MOHON TUNGGU...");

            if (register) {
                auth.createUserWithEmailAndPassword(mail, pass)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this, "Akun berhasil dibuat",
                                Toast.LENGTH_SHORT).show();
                            openApp();
                        } else {
                            submit.setEnabled(true);
                            submit.setText("BUAT AKUN");
                            Toast.makeText(this,
                                task.getException() != null
                                    ? task.getException().getMessage()
                                    : "Pendaftaran gagal",
                                Toast.LENGTH_LONG).show();
                        }
                    });
            } else {
                auth.signInWithEmailAndPassword(mail, pass)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this, "Login berhasil",
                                Toast.LENGTH_SHORT).show();
                            openApp();
                        } else {
                            submit.setEnabled(true);
                            submit.setText("LOGIN");
                            Toast.makeText(this,
                                task.getException() != null
                                    ? task.getException().getMessage()
                                    : "Login gagal",
                                Toast.LENGTH_LONG).show();
                        }
                    });
            }
        });

        setContentView(page);
    }

    void googleSignIn() {
        try {
            GetSignInWithGoogleOption googleOption =
                new GetSignInWithGoogleOption.Builder(
                    getString(R.string.default_web_client_id)
                ).build();

            GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                    .addCredentialOption(googleOption)
                    .build();

            CredentialManager manager =
                CredentialManager.create(this);

            manager.getCredentialAsync(
                this,
                request,
                new CancellationSignal(),
                command -> handler.post(command),
                new CredentialManagerCallback<
                    GetCredentialResponse, GetCredentialException>() {

                    @Override
                    public void onResult(GetCredentialResponse result) {
                        Credential credential = result.getCredential();

                        if (credential instanceof CustomCredential
                            && GoogleIdTokenCredential
                                .TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                .equals(credential.getType())) {

                            try {
                                GoogleIdTokenCredential googleCredential =
                                    GoogleIdTokenCredential.createFrom(
                                        ((CustomCredential) credential).getData()
                                    );

                                AuthCredential firebaseCredential =
                                    GoogleAuthProvider.getCredential(
                                        googleCredential.getIdToken(), null
                                    );

                                auth.signInWithCredential(firebaseCredential)
                                    .addOnCompleteListener(MainActivity.this,
                                        task -> {
                                            if (task.isSuccessful()) {
                                                Toast.makeText(
                                                    MainActivity.this,
                                                    "Login Google berhasil",
                                                    Toast.LENGTH_SHORT
                                                ).show();
                                                openApp();
                                            } else {
                                                Toast.makeText(
                                                    MainActivity.this,
                                                    "Login Firebase gagal: " +
                                                    (task.getException() != null
                                                        ? task.getException().getMessage()
                                                        : "Unknown error"),
                                                    Toast.LENGTH_LONG
                                                ).show();
                                            }
                                        });

                            } catch (Exception e) {
                                Toast.makeText(
                                    MainActivity.this,
                                    "Gagal membaca akun Google: " +
                                    e.getMessage(),
                                    Toast.LENGTH_LONG
                                ).show();
                            }
                        } else {
                            Toast.makeText(
                                MainActivity.this,
                                "Jenis akun tidak didukung",
                                Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        Toast.makeText(
                            MainActivity.this,
                            "Google Sign-In: " + e.getMessage(),
                            Toast.LENGTH_LONG
                        ).show();
                    }
                }
            );

        } catch (Exception e) {
            Toast.makeText(
                this,
                "Google Sign-In gagal: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }

    void accountScreen() {
        start("My Profile");
        android.content.SharedPreferences prefs = getPreferences(0);

        String email = auth.getCurrentUser() != null &&
            auth.getCurrentUser().getEmail() != null
            ? auth.getCurrentUser().getEmail() : "Pengguna SAILNIME";

        String username = prefs.getString(
            "profile_username",
            auth.getCurrentUser() != null &&
            auth.getCurrentUser().getDisplayName() != null
                ? auth.getCurrentUser().getDisplayName()
                : email.split("@")[0]
        );

        String guild = prefs.getString(
            "profile_guild", "Belum bergabung"
        );

        int xp = prefs.getInt("profile_xp", 0);
        int level = (xp / 100) + 1;
        int progress = xp % 100;

        heading("PROFILE");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setGravity(Gravity.CENTER);
        card.setPadding(18, 24, 18, 22);
        card.setBackground(shape(panel, 20));

        TextView avatar = label(
            username.substring(0, 1).toUpperCase(Locale.ROOT),
            32, Color.WHITE
        );
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(shape(
            Color.rgb(105, 55, 155), 100
        ));
        LinearLayout.LayoutParams ap =
            new LinearLayout.LayoutParams(76, 76);
        card.addView(avatar, ap);

        TextView name = label(username, 22, Color.WHITE);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, 14, 0, 4);
        card.addView(name);

        TextView mail = label(email, 12, Color.LTGRAY);
        mail.setGravity(Gravity.CENTER);
        card.addView(mail);

        TextView guildText = label(
            "✦ " + guild, 13, purple
        );
        guildText.setGravity(Gravity.CENTER);
        guildText.setPadding(0, 12, 0, 12);
        card.addView(guildText);

        content.addView(card);

        heading("LEVEL & EXPERIENCE");

        LinearLayout xpCard = new LinearLayout(this);
        xpCard.setOrientation(1);
        xpCard.setPadding(16, 16, 16, 16);
        xpCard.setBackground(shape(panel, 16));

        TextView levelText = label(
            "LEVEL " + level, 20, Color.WHITE
        );
        xpCard.addView(levelText);

        TextView xpText = label(
            xp + " XP  •  " + progress + "/100 menuju level berikutnya",
            12, Color.LTGRAY
        );
        xpText.setPadding(0, 8, 0, 10);
        xpCard.addView(xpText);

        ProgressBar xpBar = new ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal
        );
        xpBar.setMax(100);
        xpBar.setProgress(progress);
        xpCard.addView(xpBar,
            new LinearLayout.LayoutParams(-1, 12));

        content.addView(xpCard);

        heading("ANIME FAVORIT");

        TextView favoriteCount = label(
            "Total bookmark: " + bookmarks.size(),
            13, Color.LTGRAY
        );
        content.addView(favoriteCount);

        if (bookmarks.isEmpty()) {
            TextView empty = label(
                "Belum ada anime favorit. Tambahkan anime ke Bookmark!",
                13, Color.LTGRAY
            );
            empty.setPadding(0, 10, 0, 10);
            content.addView(empty);
        } else {
            for (String favorite : bookmarks) {
                TextView item = label("♡  " + favorite, 14, Color.WHITE);
                item.setPadding(14, 12, 14, 12);
                item.setBackground(shape(panel, 12));
                LinearLayout.LayoutParams ip =
                    new LinearLayout.LayoutParams(-1, -2);
                ip.setMargins(0, 5, 0, 5);
                content.addView(item, ip);
            }
        }

        heading("AKTIVITAS");

        TextView stats = label(
            "Anime di Bookmark: " + bookmarks.size() +
            "\nAnime di Following: " + following.size() +
            "\nRiwayat anime: " + history.size() +
            "\nDurasi menonton: Segera hadir",
            14, Color.WHITE
        );
        stats.setPadding(16, 16, 16, 16);
        stats.setBackground(shape(panel, 16));
        content.addView(stats);

        Button edit = new Button(this);
        edit.setText("EDIT PROFILE");
        content.addView(edit);
        edit.setOnClickListener(v -> editProfileDialog());

        Button logout = new Button(this);
        logout.setText("LOGOUT");
        content.addView(logout);

        logout.setOnClickListener(v -> {
            auth.signOut();
            authScreen(false);
        });
    }

    void editProfileDialog() {
        android.content.SharedPreferences prefs = getPreferences(0);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(1);
        form.setPadding(22, 12, 22, 4);

        EditText usernameInput = new EditText(this);
        usernameInput.setSingleLine(true);
        usernameInput.setHint("Username");
        usernameInput.setTextColor(Color.WHITE);
        usernameInput.setHintTextColor(Color.LTGRAY);
        usernameInput.setText(prefs.getString(
            "profile_username",
            auth.getCurrentUser() != null &&
            auth.getCurrentUser().getDisplayName() != null
                ? auth.getCurrentUser().getDisplayName()
                : auth.getCurrentUser() != null &&
                  auth.getCurrentUser().getEmail() != null
                    ? auth.getCurrentUser().getEmail().split("@")[0]
                    : "Anime Explorer"
        ));
        form.addView(usernameInput);

        EditText guildInput = new EditText(this);
        guildInput.setSingleLine(true);
        guildInput.setHint("Nama Guild");
        guildInput.setTextColor(Color.WHITE);
        guildInput.setHintTextColor(Color.LTGRAY);
        guildInput.setText(prefs.getString(
            "profile_guild", "Belum bergabung"
        ));
        form.addView(guildInput);

        new AlertDialog.Builder(this)
            .setTitle("Edit Profile")
            .setView(form)
            .setNegativeButton("BATAL", null)
            .setPositiveButton("SIMPAN", (dialog, which) -> {
                String newName = usernameInput.getText()
                    .toString().trim();
                String newGuild = guildInput.getText()
                    .toString().trim();

                if (newName.isEmpty()) newName = "Anime Explorer";
                if (newGuild.isEmpty()) newGuild = "Belum bergabung";

                prefs.edit()
                    .putString("profile_username", newName)
                    .putString("profile_guild", newGuild)
                    .apply();

                accountScreen();
                Toast.makeText(
                    this, "Profil berhasil disimpan",
                    Toast.LENGTH_SHORT
                ).show();
            })
            .show();
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    TextView label(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(null, 1);
        return t;
    }

    void start(String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(18, 16, 18, 8);
        root.setBackgroundColor(bg);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(1);
        header.setPadding(2, 4, 2, 14);

        TextView logo = label("SAILNIME ✦", 25, purple);
        header.addView(logo);

        TextView sub = label(subtitle, 12, Color.LTGRAY);
        sub.setPadding(0, 5, 0, 0);
        header.addView(sub);

        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);

        content = new LinearLayout(this);
        content.setOrientation(1);
        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(55, 43, 70));
        root.addView(divider, new LinearLayout.LayoutParams(-1, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, 5, 0, 2);
        nav.setBackgroundColor(bg);

        String[] names = {"Home", "Explore", "Jadwal", "Bookmark", "History", "Account"};
        String[] icons = {"⌂", "⌕", "▦", "♡", "◷", "●"};

        for (int i = 0; i < names.length; i++) {
            final String name = names[i];

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(1);
            item.setGravity(Gravity.CENTER);
            item.setPadding(2, 7, 2, 7);

            TextView icon = label(icons[i], 20, purple);
            icon.setGravity(Gravity.CENTER);
            item.addView(icon);

            TextView text = label(names[i], 10, Color.LTGRAY);
            text.setGravity(Gravity.CENTER);
            text.setPadding(0, 3, 0, 0);
            item.addView(text);

            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(v -> navigate(name));
        }

        root.addView(nav);
        setContentView(root);
    }

    void heading(String s) {
        TextView t=label(s,19,Color.WHITE);
        t.setPadding(0,20,0,12);
        content.addView(t);
    }


    void showWeeklySchedule() {
        String[] days = {
            "Minggu", "Senin", "Selasa", "Rabu",
            "Kamis", "Jumat", "Sabtu"
        };

        Calendar now = Calendar.getInstance();
        Calendar airing = Calendar.getInstance();

        heading("📅 Jadwal Tayang Mingguan");

        for (int day = 2; day <= 8; day++) {
            int calendarDay = day == 8 ? Calendar.SUNDAY : day;

            TextView dayTitle = label(
                days[calendarDay - 1], 17, Color.WHITE
            );
            content.addView(dayTitle);

            boolean found = false;

            for (Anime a : catalog) {
                if (a.airingAt <= 0) continue;

                airing.setTimeInMillis(a.airingAt * 1000L);

                int animeDay = airing.get(Calendar.DAY_OF_WEEK);
                int targetDay = calendarDay;

                if (animeDay != targetDay) continue;
                if (a.nextEpisode <= 0) continue;

                String time = new java.text.SimpleDateFormat(
                    "HH:mm", java.util.Locale.getDefault()
                ).format(airing.getTime());

                content.addView(label(
                    "• " + a.title + " — Episode " +
                    a.nextEpisode + " | " + time,
                    14, Color.LTGRAY
                ));

                found = true;
            }

            if (!found) {
                content.addView(label(
                    "Belum ada jadwal di katalog.",
                    13, Color.GRAY
                ));
            }
        }
    }

    void showScheduleDay(LinearLayout box, int selectedDay) {
        while (box.getChildCount() > 1) {
            box.removeViewAt(1);
        }

        int targetIndex = selectedDay;
        String[] dayNames = {
            "Senin", "Selasa", "Rabu", "Kamis",
            "Jumat", "Sabtu", "Minggu"
        };

        TextView title = label(dayNames[targetIndex], 14, purple);
        title.setPadding(2, 4, 2, 8);
        box.addView(title);

        boolean found = false;
        Calendar airing = Calendar.getInstance();

        for (Anime anime : catalog) {
            if (anime.airingAt <= 0 || anime.nextEpisode <= 0) continue;

            airing.setTimeInMillis(anime.airingAt * 1000L);
            int animeIndex = (airing.get(Calendar.DAY_OF_WEEK) + 5) % 7;

            if (animeIndex != targetIndex) continue;

            String time = new java.text.SimpleDateFormat(
                "HH:mm", java.util.Locale.getDefault()
            ).format(airing.getTime());

            TextView item = label(
                "• " + time + "  " + anime.title +
                " — Episode " + anime.nextEpisode,
                13, Color.WHITE
            );
            item.setPadding(2, 5, 2, 5);
            box.addView(item);
            found = true;
        }

        if (!found) {
            box.addView(label(
                "Belum ada jadwal anime untuk hari ini.",
                12, Color.LTGRAY
            ));
        }
    }

    void showNewEpisodes() {
        ArrayList<Anime> updates = new ArrayList<>();

        for (Anime a : catalog) {
            if (a.airingAt > 0 && a.nextEpisode > 0) {
                updates.add(a);
            }
        }

        java.util.Collections.sort(updates,
            (a, b) -> Long.compare(a.airingAt, b.airingAt));

        if (updates.isEmpty()) {
            content.addView(label(
                "Belum ada informasi episode terbaru.",
                13, Color.LTGRAY
            ));
            return;
        }

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        int limit = Math.min(updates.size(), 10);

        for (int i = 0; i < limit; i++) {
            Anime a = updates.get(i);

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(1);
            item.setPadding(0, 0, 12, 0);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackground(shape(panel, 12));
            poster.setClipToOutline(true);

            item.addView(poster,
                new LinearLayout.LayoutParams(125, 165));
            loadImage(a.image, poster);

            TextView name = label(a.title, 12, Color.WHITE);
            name.setMaxLines(2);
            name.setPadding(0, 7, 0, 3);
            item.addView(name);

            TextView episode = label(
                "EPISODE " + a.nextEpisode, 11, Color.WHITE
            );
            item.addView(episode);

            String date = new java.text.SimpleDateFormat(
                "EEE, dd MMM • HH:mm",
                java.util.Locale.getDefault()
            ).format(new java.util.Date(a.airingAt * 1000L));

            TextView time = label(date, 10, Color.LTGRAY);
            time.setPadding(0, 3, 0, 0);
            item.addView(time);

            item.setOnClickListener(v -> showDetail(a));
            row.addView(item);
        }

        scroll.addView(row);
        content.addView(scroll);
    }

    void home() {
        start("Discover your next favorite anime");

        heading("TRENDING ANIME ✦");

        TextView heroHint = label(
            "Anime populer pilihan untuk kamu", 12, Color.LTGRAY
        );
        content.addView(heroHint);

        LinearLayout featured = new LinearLayout(this);
        featured.setGravity(Gravity.CENTER);
        featured.setPadding(0, 14, 0, 18);
        content.addView(featured);

        for (int i = 0; i < 3; i++) {
            final int index = i;
            LinearLayout.LayoutParams fp =
                new LinearLayout.LayoutParams(0, 190, 1);
            fp.setMargins(4, 0, 4, 0);

            FrameLayout frame = new FrameLayout(this);
            frame.setBackground(shape(panel, 14));
            frame.setClipToOutline(true);
            featured.addView(frame, fp);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(poster, new FrameLayout.LayoutParams(-1, -1));

            TextView number = label(
                String.valueOf(i + 1), 22, Color.WHITE
            );
            number.setGravity(Gravity.BOTTOM | Gravity.LEFT);
            number.setPadding(8, 8, 8, 8);
            number.setBackgroundColor(Color.rgb(35, 20, 50));
            FrameLayout.LayoutParams np =
                new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            frame.addView(number, np);

            frame.setOnClickListener(v -> {
                if (catalog.size() > index) showDetail(catalog.get(index));
            });
        }

        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("⌕  Search your favorite anime...");
        search.setHintTextColor(Color.LTGRAY);
        search.setTextColor(Color.WHITE);
        search.setTextSize(14);
        search.setPadding(17, 14, 17, 14);
        search.setBackground(shape(panel, 18));

        LinearLayout.LayoutParams sp =
            new LinearLayout.LayoutParams(-1, -2);
        sp.bottomMargin = 12;
        content.addView(search, sp);

        LinearLayout categories = new LinearLayout(this);
        categories.setGravity(Gravity.CENTER);
        String[] categoryNames = {
            "🔥 Popular", "⭐ Top Rated", "🎬 All Anime"
        };

        for (String category : categoryNames) {
            TextView chip = label(category, 11, Color.WHITE);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(8, 12, 8, 12);
            chip.setBackground(shape(panel, 14));

            LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(0, -2, 1);
            cp.setMargins(3, 0, 3, 0);
            categories.addView(chip, cp);

            chip.setOnClickListener(v -> {
                search.setText("");
                if (category.contains("Top Rated"))
                    showCategory("Top Rated");
                else if (category.contains("All Anime"))
                    showCategory("All Anime");
                else showCategory("Popular");
            });
        }
        content.addView(categories);

        heading("📅 JADWAL TAYANG MINGGU INI");

        LinearLayout schedulePreview = new LinearLayout(this);
        schedulePreview.setOrientation(1);
        schedulePreview.setPadding(12, 10, 12, 10);
        schedulePreview.setBackground(shape(panel, 16));
        content.addView(schedulePreview);

        String[] scheduleDays = {
            "Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"
        };

        LinearLayout dayTabs = new LinearLayout(this);
        dayTabs.setGravity(Gravity.CENTER);
        schedulePreview.addView(dayTabs);

        int todayIndex = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7;

        for (int d = 0; d < 7; d++) {
            final int selectedDay = d;
            TextView day = label(scheduleDays[d], 11, Color.WHITE);
            day.setGravity(Gravity.CENTER);
            day.setPadding(5, 10, 5, 10);
            day.setBackground(shape(
                d == todayIndex ? purple : bg, 10
            ));

            LinearLayout.LayoutParams dp =
                new LinearLayout.LayoutParams(0, -2, 1);
            dp.setMargins(2, 0, 2, 8);
            dayTabs.addView(day, dp);

            day.setOnClickListener(v -> {
                for (int i = 0; i < dayTabs.getChildCount(); i++) {
                    dayTabs.getChildAt(i).setBackground(shape(
                        i == selectedDay ? purple : bg, 10
                    ));
                }
                showScheduleDay(schedulePreview, selectedDay);
            });
        }

        showScheduleDay(schedulePreview, todayIndex);

        heading("🆕 NEW EPISODE");
        showNewEpisodes();

        heading("🔥 POPULAR ANIME");
        addAnimeRail("Popular", "Popular");

        String[] genres = {
            "Action", "Adventure", "Comedy", "Drama",
            "Fantasy", "Romance", "Sci-Fi", "Horror",
            "Mystery", "Sports", "Supernatural"
        };

        for (String genre : genres) {
            addAnimeRail(genre, genre);
        }

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int c,int f){}
            public void onTextChanged(CharSequence s,int a,int b,int c) {
                showSearch(s.toString());
            }
            public void afterTextChanged(Editable e){}
        });

        if (!catalog.isEmpty()) {
            showHomeRails();
        } else {
            content.addView(label(
                "Memuat katalog anime...", 13, Color.LTGRAY
            ));
        }
    }

    void showHomeRails() {
        if (content == null || search == null) return;
        // Poster unggulan dan rak akan diisi dari katalog.
        int child = 0;
        for (int i = 0; i < content.getChildCount(); i++) {
            View v = content.getChildAt(i);
            if (v instanceof FrameLayout) {
                FrameLayout frame = (FrameLayout) v;
                if (frame.getChildAt(0) instanceof ImageView &&
                    catalog.size() > child) {
                    loadImage(catalog.get(child).image,
                        (ImageView) frame.getChildAt(0));
                    child++;
                }
            }
        }
    }

    void addAnimeRail(String title, String genre) {
        TextView heading = label(title, 18, Color.WHITE);
        heading.setPadding(0, 18, 0, 9);
        content.addView(heading);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        for (Anime a : catalog) {
            if (!genre.equals("Popular") &&
                !java.util.Arrays.asList(a.genre.split(",\\s*"))
                    .contains(genre)) continue;

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(1);
            item.setPadding(0, 0, 10, 0);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackground(shape(panel, 12));
            item.addView(poster, new LinearLayout.LayoutParams(112, 150));
            loadImage(a.image, poster);

            TextView name = label(a.title, 12, Color.WHITE);
            name.setMaxLines(2);
            name.setPadding(0, 6, 0, 0);
            item.addView(name);

            item.setOnClickListener(v -> showDetail(a));
            row.addView(item);
        }

        scroll.addView(row);
        content.addView(scroll);
    }

    void loadAnime() {
        currentPage = 1;
        hasMoreAnime = true;
        loadAnimePage(1, false);
    }

    void loadAnimePage(int page, boolean append) {
        if (isLoadingMore || (!hasMoreAnime && append)) return;

        isLoadingMore = true;

        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                String gql =
                    "query { Page(page:" + page + ", perPage:50) { pageInfo { hasNextPage } media(type: ANIME, sort: POPULARITY_DESC, isAdult: false) { title { romaji english } coverImage { large } description(asHtml:false) averageScore episodes genres nextAiringEpisode { airingAt episode } } } }";

                JSONObject payload = new JSONObject();
                payload.put("query", gql);

                c = (HttpURLConnection) new URL(
                    "https://graphql.anilist.co"
                ).openConnection();

                c.setRequestMethod("POST");
                c.setConnectTimeout(15000);
                c.setReadTimeout(20000);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("Accept", "application/json");

                try (OutputStream os = c.getOutputStream()) {
                    os.write(payload.toString().getBytes("UTF-8"));
                }

                int status = c.getResponseCode();
                InputStream stream = status >= 200 && status < 300
                    ? c.getInputStream() : c.getErrorStream();

                if (stream == null) {
                    throw new Exception("HTTP " + status);
                }

                StringBuilder out = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(stream, "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) out.append(line);
                }

                if (status < 200 || status >= 300) {
                    throw new Exception("Server HTTP " + status);
                }

                JSONObject response = new JSONObject(out.toString());
                JSONObject data = response.getJSONObject("data");
                JSONObject pageData = data.getJSONObject("Page");
                JSONArray items = pageData.getJSONArray("media");
                boolean nextPage = pageData.getJSONObject("pageInfo")
                    .optBoolean("hasNextPage", false);

                ArrayList<Anime> result = new ArrayList<>();

                for (int i = 0; i < items.length(); i++) {
                    JSONObject a = items.getJSONObject(i);
                    JSONObject titles = a.getJSONObject("title");

                    String name = titles.optString("english", "");
                    if (name.trim().isEmpty()) {
                        name = titles.optString("romaji", "Anime");
                    }

                    String image = a.getJSONObject("coverImage")
                        .optString("large", "");

                    String rawSynopsis = a.optString(
                        "description", "Sinopsis belum tersedia."
                    );
                    String synopsis = android.text.Html
                        .fromHtml(rawSynopsis).toString()
                        .replace("\\u00a0", " ")
                        .replaceAll("\\s+", " ")
                        .trim();

                    String score = a.isNull("averageScore")
                        ? "-" : String.valueOf(a.getInt("averageScore"));

                    String episodes = a.isNull("episodes")
                        ? "?" : String.valueOf(a.getInt("episodes"));

                    StringBuilder genreBuilder = new StringBuilder();
                    JSONArray genres = a.optJSONArray("genres");

                    if (genres != null) {
                        for (int j = 0; j < genres.length(); j++) {
                            if (genreBuilder.length() > 0) {
                                genreBuilder.append(", ");
                            }
                            genreBuilder.append(genres.optString(j));
                        }
                    }

                    String genre = genreBuilder.length() > 0
                        ? genreBuilder.toString() : "Anime";

                    Anime anime = new Anime(
                        name, image, score, episodes, genre, synopsis
                    );

                    JSONObject airing = a.optJSONObject("nextAiringEpisode");
                    if (airing != null) {
                        anime.airingAt = airing.optLong("airingAt", 0);
                        anime.nextEpisode = airing.optInt("episode", 0);
                    }

                    result.add(anime);
                }

                handler.post(() -> {
                    if (!append) catalog.clear();
                    catalog.addAll(result);
                    scheduleFollowingNotifications();
                    currentPage = page;
                    hasMoreAnime = nextPage;
                    isLoadingMore = false;

                    if (append) showCatalog();
                    else home();
                });

            } catch (Exception e) {
                handler.post(() -> {
                    isLoadingMore = false;
                    if (!append) {
                        home();
                        content.removeAllViews();
                        heading("Katalog gagal dimuat");
                        content.addView(label(
                            "Periksa koneksi internet lalu buka ulang aplikasi.",
                            14, Color.LTGRAY
                        ));
                    } else {
                        showCatalog();
                    }
                });
            } finally {
                if (c != null) c.disconnect();
            }
        }).start();
    }

    void clearAnimeResults() {
        if (content == null) return;

        // Pertahankan komponen utama Home.
        while (content.getChildCount() > 5) {
            content.removeViewAt(5);
        }
    }

    void showGenre(String genre) {
        if (content == null) return;

        clearAnimeResults();

        heading(genre.equals("All")
            ? "🎬 All Anime"
            : "🎭 Genre: " + genre);

        int count = 0;

        for (Anime a : catalog) {
            if (genre.equals("All") ||
                java.util.Arrays.asList(a.genre.split(",\\s*"))
                    .contains(genre)) {
                addCard(a);
                count++;
            }
        }

        if (count == 0) {
            content.addView(label(
                "Belum ada anime untuk genre ini di katalog yang dimuat.",
                14, Color.LTGRAY
            ));
        }

        addLoadMoreButton();
    }

    void showCategory(String category) {
        if (content == null) return;

        clearAnimeResults();

        String headingText = category.equals("Top Rated")
            ? "⭐ Top Rated Anime"
            : category.equals("All Anime")
                ? "🎬 All Anime"
                : "🔥 Popular Anime";

        heading(headingText);

        ArrayList<Anime> sorted = new ArrayList<>(catalog);

        if (category.equals("Top Rated")) {
            Collections.sort(sorted, (a, b) -> {
                int scoreA = 0;
                int scoreB = 0;
                try { scoreA = Integer.parseInt(a.score); }
                catch (Exception ignored) {}
                try { scoreB = Integer.parseInt(b.score); }
                catch (Exception ignored) {}
                return Integer.compare(scoreB, scoreA);
            });
        }

        for (Anime a : sorted) addCard(a);
        addLoadMoreButton();
    }

    void addLoadMoreButton() {
        if (content == null || !hasMoreAnime) return;

        TextView more = label(
            "⬇  MUAT ANIME LAINNYA", 14, Color.WHITE
        );
        more.setGravity(Gravity.CENTER);
        more.setPadding(20, 18, 20, 18);
        more.setBackgroundColor(panel);
        more.setOnClickListener(v -> {
            if (!isLoadingMore && hasMoreAnime) {
                more.setText("Memuat anime...");
                loadAnimePage(currentPage + 1, true);
            }
        });
        content.addView(more);
    }

    void showCatalog() {
        if (content == null) return;

        clearAnimeResults();
        heading("🔥 Popular Anime");

        for (Anime a : catalog) addCard(a);
        addLoadMoreButton();
    }

    void showSearch(String q) {
        if (content == null) return;

        clearAnimeResults();

        heading(q.trim().isEmpty()
            ? "🔥 Popular Anime"
            : "Search Results");

        for (Anime a : catalog) {
            if (q.trim().isEmpty() ||
                a.title.toLowerCase().contains(q.toLowerCase())) {
                addCard(a);
            }
        }

        if (q.trim().isEmpty()) addLoadMoreButton();
    }

    void addCard(Anime a) {
        LinearLayout card=new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(10,10,10,10);
        card.setBackground(shape(panel,16));

        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.bottomMargin=10;
        content.addView(card,cp);

        ImageView poster=new ImageView(this);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(shape(Color.rgb(60,40,80),12));
        card.addView(poster,new LinearLayout.LayoutParams(88,118));
        loadImage(a.image,poster);

        LinearLayout info=new LinearLayout(this);
        info.setOrientation(1);
        info.setPadding(12,0,0,0);
        card.addView(info,new LinearLayout.LayoutParams(0,-2,1));

        info.addView(label(a.title,15,Color.WHITE));
        info.addView(label("★ "+a.score+"  •  "+a.episodes+" eps",12,purple));
        info.addView(label(a.genre,12,Color.LTGRAY));

        TextView detail=label("LIHAT DETAIL  ›",11,purple);
        detail.setPadding(0,12,0,0);
        info.addView(detail);

        card.setOnClickListener(v -> showDetail(a));
    }

    void loadImage(String address,ImageView target) {
        if(address.isEmpty())return;
        new Thread(() -> {
            try {
                URL url=new URL(address);
                Bitmap bitmap=BitmapFactory.decodeStream(url.openStream());
                handler.post(() -> target.setImageBitmap(bitmap));
            } catch(Exception ignored){}
        }).start();
    }

    void createAnimeNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            android.app.NotificationChannel channel =
                new android.app.NotificationChannel(
                    "sailnime_episodes",
                    "Anime Episode Updates",
                    android.app.NotificationManager.IMPORTANCE_DEFAULT
                );
            channel.setDescription("Pengingat episode anime yang diikuti");

            android.app.NotificationManager manager =
                getSystemService(android.app.NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    void scheduleAnimeNotification(Anime a) {
        if (a.airingAt <= System.currentTimeMillis() / 1000L) return;

        android.content.Intent intent = new android.content.Intent(
            this, AnimeNotificationReceiver.class
        );
        intent.putExtra("title", a.title);
        intent.putExtra("episode", a.nextEpisode);

        int requestCode = a.title.hashCode();

        android.app.PendingIntent pending =
            android.app.PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT |
                android.app.PendingIntent.FLAG_IMMUTABLE
            );

        android.app.AlarmManager alarm =
            (android.app.AlarmManager) getSystemService(ALARM_SERVICE);

        alarm.setAndAllowWhileIdle(
            android.app.AlarmManager.RTC_WAKEUP,
            a.airingAt * 1000L,
            pending
        );
    }

    void cancelAnimeNotification(Anime a) {
        android.content.Intent intent = new android.content.Intent(
            this, AnimeNotificationReceiver.class
        );

        android.app.PendingIntent pending =
            android.app.PendingIntent.getBroadcast(
                this,
                a.title.hashCode(),
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT |
                android.app.PendingIntent.FLAG_IMMUTABLE
            );

        android.app.AlarmManager alarm =
            (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
        alarm.cancel(pending);
        pending.cancel();
    }

    void scheduleFollowingNotifications() {
        for (Anime a : catalog) {
            if (following.contains(a.title)) {
                scheduleAnimeNotification(a);
            }
        }
    }

    void showDetail(Anime a) {
        history.add(a.title);
        save();

        start("Anime Details");

        ImageView poster = new ImageView(this);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(shape(panel, 18));

        LinearLayout.LayoutParams pp =
            new LinearLayout.LayoutParams(-1, 250);
        pp.bottomMargin = 16;
        content.addView(poster, pp);
        loadImage(a.image, poster);

        heading(a.title);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(1);
        info.setPadding(16, 14, 16, 14);
        info.setBackground(shape(panel, 16));

        info.addView(label(
            "★  " + a.score + "     •     " + a.episodes + " Episodes",
            14, purple
        ));

        TextView genre = label(
            "GENRE  •  " + (a.genre == null ? "Anime" : a.genre),
            12, Color.LTGRAY
        );
        genre.setPadding(0, 9, 0, 0);
        info.addView(genre);

        content.addView(info);

        heading("Synopsis");

        TextView synopsis = label(
            a.synopsis == null || a.synopsis.isEmpty()
                ? "Sinopsis belum tersedia."
                : a.synopsis,
            14, Color.LTGRAY
        );
        synopsis.setTypeface(null, 0);
        synopsis.setLineSpacing(5, 1f);
        content.addView(synopsis);

        Button bookmark = new Button(this);
        bookmark.setText(bookmarks.contains(a.title)
            ? "♥  HAPUS BOOKMARK"
            : "♡  TAMBAH BOOKMARK");
        bookmark.setTextColor(Color.WHITE);
        bookmark.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(110, 55, 155)
            )
        );

        LinearLayout.LayoutParams bp =
            new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = 22;
        content.addView(bookmark, bp);

        bookmark.setOnClickListener(v -> {
            if (bookmarks.contains(a.title)) {
                bookmarks.remove(a.title);
            } else {
                bookmarks.add(a.title);
            }
            save();
            showDetail(a);
        });

        Button follow = new Button(this);
        follow.setText(following.contains(a.title)
            ? "🔔  FOLLOWING"
            : "🔔  FOLLOW ANIME");
        follow.setTextColor(Color.WHITE);
        follow.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(85, 65, 145)
            )
        );

        LinearLayout.LayoutParams followParams =
            new LinearLayout.LayoutParams(-1, -2);
        followParams.topMargin = 10;
        content.addView(follow, followParams);

        follow.setOnClickListener(v -> {
            if (following.contains(a.title)) {
                following.remove(a.title);
                cancelAnimeNotification(a);
            } else {
                following.add(a.title);
                scheduleAnimeNotification(a);
            }
            save();
            showDetail(a);
        });

        Button followingList = new Button(this);
        followingList.setText("📋  MY FOLLOWING");
        followingList.setTextColor(Color.WHITE);
        followingList.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(55, 45, 75)
            )
        );
        content.addView(followingList);
        followingList.setOnClickListener(v -> showList(
            "My Following", following
        ));

        heading("Episodes");

        TextView episodeInfo = label(
            "Daftar episode dan pemutar resmi akan hadir pada pembaruan berikutnya.",
            13, Color.LTGRAY
        );
        episodeInfo.setTypeface(null, 0);
        content.addView(episodeInfo);
    }

    void showList(String title,HashSet<String> names) {
        start(title);
        heading(title);
        for(String n:names) {
            for(Anime a:catalog) {
                if(a.title.equals(n)) addCard(a);
            }
        }
    }

    void save() {
        getPreferences(0).edit()
            .putStringSet("bookmarks",new HashSet<>(bookmarks))
            .putStringSet("history",new HashSet<>(history))
            .putStringSet("following",new HashSet<>(following))
            .apply();
    }

    void navigate(String name) {
        if(name.equals("Home")) {
            home();
        } else if(name.equals("Explore")) {
            start("Explore Anime");
            heading("Discover");
            showCatalog();
        } else if(name.equals("Bookmark")) {
            showList("My Bookmark",bookmarks);
        } else if(name.equals("History")) {
            showList("Watch History",history);
        } else if(name.equals("Jadwal")) {
            start("Weekly Anime Schedule");
            showWeeklySchedule();
        } else if(name.equals("Account")) {
            accountScreen();
        }
    }
}
