package com.sailnime.app;

import android.app.*;
import android.content.Intent;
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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.GoogleAuthProvider;

public class MainActivity extends Activity {

    int bg = Color.rgb(22,23,28);
    int panel = Color.rgb(31,33,42);
    int purple = Color.rgb(245,205,85);
    LinearLayout root, content;
    EditText search;
    Handler handler = new Handler();
    FirebaseAuth auth;
    FirebaseFirestore db;
    ArrayList<Anime> catalog = new ArrayList<>();
    int currentPage = 1;
    boolean isLoadingMore = false;
    boolean hasMoreAnime = true;

    HashSet<String> bookmarks = new HashSet<>();
    HashSet<String> history = new HashSet<>();
    HashSet<String> following = new HashSet<>();
    HashMap<String, Integer> continueWatching = new HashMap<>();
    LinearLayout continueWatchingContainer;
    int homeBaseChildCount = 0;
    LinearLayout searchResultsContainer;
    android.net.Uri profileAvatarUri;
static final int PICK_PROFILE_AVATAR = 701;
    static final int PICK_CREATOR_VIDEO = 702;
    String creatorUploadAnimeId;
    String creatorUploadTitle;
    int creatorUploadNumber;
    android.net.Uri creatorVideoUri;
    static final String CREATOR_API = "https://sailnime3-w1g5s1e4.back4.app";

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
        for (String item : getPreferences(0).getStringSet(
            "continueWatching", new HashSet<>())) {
            int split = item.lastIndexOf("\t");
            if (split > 0) {
                try {
                    continueWatching.put(item.substring(0, split),
                        Integer.parseInt(item.substring(split + 1)));
                } catch (Exception ignored) {}
            }
        }

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        registerSailnimeFCM();

        showAnimeOpening();
    }


    void registerSailnimeFCM() {
        FirebaseMessaging.getInstance().getToken()
            .addOnSuccessListener(token -> {
                if (auth.getCurrentUser() != null) {
                    String uid = auth.getCurrentUser().getUid();

                    db.collection("users")
                        .document(uid)
                        .collection("devices")
                        .document(token)
                        .set(new HashMap<String, Object>() {{
                            put("token", token);
                            put("platform", "android");
                            put("updatedAt",
                                com.google.firebase.firestore.FieldValue.serverTimestamp());
                        }});
                } else {
                    getPreferences(0).edit()
                        .putString("pending_fcm_token", token)
                        .apply();
                }
            });
    }

    void showAnimeOpening() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setGravity(Gravity.CENTER);
        page.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(5,3,14), Color.rgb(45,15,75),
                      Color.rgb(9,5,22)}
        ));

        TextView symbol = label("✦", 58, purple);
        symbol.setGravity(Gravity.CENTER);
        page.addView(symbol);

        TextView logo = label("SAILNIME", 36, Color.WHITE);
        logo.setGravity(Gravity.CENTER);
        page.addView(logo);

        TextView subtitle = label(
            "YOUR ANIME JOURNEY STARTS HERE", 11,
            Color.rgb(205,170,245)
        );
        subtitle.setGravity(Gravity.CENTER);
        page.addView(subtitle);

        TextView loading = label(
            "✧  ENTERING SAILNIME  ✧", 11, Color.LTGRAY
        );
        loading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 65;
        page.addView(loading, lp);

        setContentView(page);

        android.view.animation.Animation intro =
            android.view.animation.AnimationUtils.loadAnimation(
                this, R.anim.sailnime_fade_in
            );
        symbol.startAnimation(intro);
        logo.startAnimation(intro);
        subtitle.startAnimation(intro);

        handler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (auth.getCurrentUser() == null) {
                authScreen(false);
            } else {
                openApp();
            }
        }, 4000);
    }

    void openApp() {
        if (auth.getCurrentUser() == null) {
            authScreen(false);
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        // Buka Home langsung, jangan tunggu Firestore.
        home();
        loadAnime();

        Map<String, Object> profile = new HashMap<>();
        profile.put("uid", uid);
        profile.put("email", auth.getCurrentUser().getEmail());

        db.collection("users").document(uid)
            .set(profile, com.google.firebase.firestore.SetOptions.merge())
            .addOnFailureListener(error ->
                android.util.Log.e("SAILNIME", "Profil gagal disimpan", error)
            );
    }

    void authScreen(boolean register) {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setGravity(Gravity.CENTER);
        page.setPadding(26, 30, 26, 30);
        page.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{
                Color.rgb(35, 22, 75),
                Color.rgb(75, 55, 140),
                Color.rgb(35, 65, 125)
            }
        ));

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
        email.setBackground(shape(Color.argb(75, 255, 255, 255), 24));
        page.addView(email, new LinearLayout.LayoutParams(-1, -2));

        EditText password = new EditText(this);
        password.setSingleLine(true);
        password.setHint("Password (minimal 6 karakter)");
        password.setHintTextColor(Color.LTGRAY);
        password.setTextColor(Color.WHITE);
        password.setInputType(129);
        password.setPadding(15, 12, 15, 12);
        password.setBackground(shape(Color.argb(75, 255, 255, 255), 24));
        LinearLayout.LayoutParams pp =
            new LinearLayout.LayoutParams(-1, -2);
        pp.topMargin = 14;
        page.addView(password, pp);

        Button submit = styledButton();
        submit.setText(register ? "BUAT AKUN" : "LOGIN");
        LinearLayout.LayoutParams sp =
            new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = 22;
        page.addView(submit, sp);

        Button google = styledButton();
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
                            registerSailnimeFCM();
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
                            registerSailnimeFCM();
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
            GetGoogleIdOption googleOption =
                new GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(getString(R.string.default_web_client_id))
                    .setAutoSelectEnabled(false)
                    .build();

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
                                                registerSailnimeFCM();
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

void pickProfileAvatar() {
    Intent intent = new Intent(
        android.content.Intent.ACTION_OPEN_DOCUMENT
    );

    intent.setType("image/*");
    intent.addCategory(
        android.content.Intent.CATEGORY_OPENABLE
    );

    startActivityForResult(intent, PICK_PROFILE_AVATAR);
}

@Override
protected void onActivityResult(
    int requestCode,
    int resultCode,
    Intent data
) {
    super.onActivityResult(requestCode, resultCode, data);

    if (requestCode == PICK_PROFILE_AVATAR &&
        resultCode == RESULT_OK &&
        data != null &&
        data.getData() != null) {

        profileAvatarUri = data.getData();

        try {
            getContentResolver().takePersistableUriPermission(
                profileAvatarUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (Exception ignored) {}

        getPreferences(0).edit()
            .putString("profile_avatar", profileAvatarUri.toString())
            .apply();

        accountScreen();
    }

    if (requestCode == PICK_CREATOR_VIDEO &&
        resultCode == RESULT_OK &&
        data != null &&
        data.getData() != null) {
        creatorVideoUri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(
                creatorVideoUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (Exception ignored) {}
        uploadCreatorEpisode();
    }
}

    void accountScreen() {
        start("My Profile");

        android.content.SharedPreferences prefs = getPreferences(0);

        String email = auth.getCurrentUser() != null &&
            auth.getCurrentUser().getEmail() != null
            ? auth.getCurrentUser().getEmail() : "sailnime-user";

        String username = prefs.getString(
            "profile_username", email.split("@")[0]
        );

        String guild = prefs.getString(
            "profile_guild", "Belum punya Guild"
        );

        int xp = prefs.getInt("profile_xp", 0);
        int level = (xp / 100) + 1;

        // PROFILE BANNER
        FrameLayout banner = new FrameLayout(this);
        banner.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{
                Color.rgb(42, 57, 83),
                Color.rgb(27, 35, 51),
                Color.rgb(20, 23, 31)
            }
        ));

        TextView bannerTitle = label(
            "SAILNIME ✦", 20, Color.WHITE
        );
        bannerTitle.setPadding(18, 20, 0, 0);
        banner.addView(bannerTitle);

        FrameLayout avatarFrame = new FrameLayout(this);
        avatarFrame.setBackground(shape(Color.rgb(57, 62, 76), 100));
        avatarFrame.setClipToOutline(true);

        TextView initial = label(
            username.substring(0, 1).toUpperCase(Locale.ROOT),
            38, Color.WHITE
        );
        initial.setGravity(Gravity.CENTER);
        avatarFrame.addView(initial,
            new FrameLayout.LayoutParams(-1, -1));

        ImageView avatarPhoto = new ImageView(this);
        avatarPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);

        String savedAvatar = prefs.getString("profile_avatar", null);
        if (savedAvatar != null) {
            try {
                profileAvatarUri = android.net.Uri.parse(savedAvatar);
                avatarPhoto.setImageURI(profileAvatarUri);
                if (avatarPhoto.getDrawable() != null) {
                    initial.setVisibility(View.GONE);
                }
            } catch (Exception ignored) {}
        }

        avatarFrame.addView(avatarPhoto,
            new FrameLayout.LayoutParams(-1, -1));

        TextView cameraIcon = label("📷", 15, Color.WHITE);
        cameraIcon.setGravity(Gravity.CENTER);
        cameraIcon.setBackground(shape(
            Color.rgb(220, 178, 75), 40
        ));
        FrameLayout.LayoutParams cameraParams =
            new FrameLayout.LayoutParams(38, 38);
        cameraParams.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        avatarFrame.addView(cameraIcon, cameraParams);
        cameraIcon.setOnClickListener(v -> pickProfileAvatar());

        FrameLayout.LayoutParams avatarParams =
            new FrameLayout.LayoutParams(120, 120);
        avatarParams.gravity =
            Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        banner.addView(avatarFrame, avatarParams);

        avatarFrame.setOnClickListener(v -> pickProfileAvatar());

        LinearLayout.LayoutParams bannerParams =
            new LinearLayout.LayoutParams(-1, 195);
        bannerParams.setMargins(-18, -16, -18, 0);
        content.addView(banner, bannerParams);


        // USERNAME AND ID
        TextView name = label(username, 23, Color.WHITE);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, 14, 0, 3);
        content.addView(name);

        TextView userId = label(
            "#" + Integer.toHexString(email.hashCode()).toUpperCase(Locale.ROOT),
            12, Color.LTGRAY
        );
        userId.setGravity(Gravity.CENTER);
        content.addView(userId);

        // GUILD AND LEVEL BADGES
        LinearLayout badges = new LinearLayout(this);
        badges.setGravity(Gravity.CENTER);
        badges.setPadding(0, 14, 0, 14);

        TextView guildBadge = label(
            "♛ " + guild, 13, Color.rgb(245, 205, 105)
        );
        guildBadge.setGravity(Gravity.CENTER);
        guildBadge.setPadding(14, 10, 14, 10);
        guildBadge.setBackground(shape(panel, 30));
        badges.addView(guildBadge);

        TextView levelBadge = label(
            "  ⚡ Lvl. " + level + "  ", 14,
            Color.rgb(245, 205, 105)
        );
        levelBadge.setGravity(Gravity.CENTER);
        levelBadge.setPadding(10, 10, 10, 10);
        levelBadge.setBackground(shape(
            Color.rgb(65, 53, 31), 30
        ));

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(8, 0, 0, 0);
        badges.addView(levelBadge, lp);
        content.addView(badges);


int currentXp = xp % 100;

TextView xpLabel = label(
    "⚡ PROGRESS LEVEL " + level +
    "     " + currentXp + " / 100 XP",
    13, Color.rgb(245, 205, 105)
);
xpLabel.setPadding(4, 8, 4, 8);
content.addView(xpLabel);

ProgressBar xpProgress = new ProgressBar(
    this, null, android.R.attr.progressBarStyleHorizontal
);
xpProgress.setMax(100);
xpProgress.setProgress(currentXp);
xpProgress.setProgressTintList(
    android.content.res.ColorStateList.valueOf(purple)
);
xpProgress.setProgressBackgroundTintList(
    android.content.res.ColorStateList.valueOf(
        Color.rgb(65, 55, 75)
    )
);

LinearLayout.LayoutParams xpParams =
    new LinearLayout.LayoutParams(-1, 12);
xpParams.setMargins(4, 0, 4, 16);
content.addView(xpProgress, xpParams);

        // STATISTICS
        LinearLayout stats = new LinearLayout(this);
        stats.setGravity(Gravity.CENTER);
        stats.setPadding(8, 15, 8, 15);
        stats.setBackground(shape(Color.rgb(31, 33, 42), 20));

        String[] values = {
            String.valueOf(bookmarks.size()),
            String.valueOf(following.size()),
            String.valueOf(history.size()),
            String.valueOf(xp)
        };

        String[] captions = {
            "Favorit", "Following", "Riwayat", "XP"
        };

        for (int i = 0; i < values.length; i++) {
            LinearLayout stat = new LinearLayout(this);
            stat.setOrientation(1);
            stat.setGravity(Gravity.CENTER);

            TextView value = label(values[i], 21, Color.WHITE);
            value.setGravity(Gravity.CENTER);
            stat.addView(value);

            TextView caption = label(
                captions[i], 12, Color.LTGRAY
            );
            caption.setGravity(Gravity.CENTER);
            stat.addView(caption);

            stats.addView(stat,
                new LinearLayout.LayoutParams(0, -2, 1));
        }
        content.addView(stats);

        // ACTION BUTTONS
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(0, 14, 0, 18);

        Button guildButton = styledButton();
        guildButton.setText("♛ Guild");
        actions.addView(guildButton,
            new LinearLayout.LayoutParams(0, -2, 1));

        Button affinityButton = styledButton();
        affinityButton.setText("☆ Afinitas");
        actions.addView(affinityButton,
            new LinearLayout.LayoutParams(0, -2, 1));

        content.addView(actions);

        guildButton.setOnClickListener(v -> guildHomeScreen());

        affinityButton.setOnClickListener(v -> affinityScreen());

        Button creatorButton = styledButton();
        creatorButton.setText("✦  CREATOR STUDIO");
        content.addView(creatorButton);
        creatorButton.setOnClickListener(v -> creatorDashboard());

        // PROFILE TABS
        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        tabs.setPadding(5, 8, 5, 8);
        tabs.setBackground(shape(Color.rgb(31, 33, 42), 16));
        String[] tabNames = {"Komentar", "Favorit", "Riwayat"};

        LinearLayout tabContent = new LinearLayout(this);
        tabContent.setOrientation(1);
        tabContent.setPadding(0, 16, 0, 10);

        Runnable showComments = () -> {
            tabContent.removeAllViews();
            TextView empty = label(
                "Belum ada komentar.", 14, Color.LTGRAY
            );
            empty.setPadding(12, 18, 12, 18);
            tabContent.addView(empty);
        };

        Runnable showFavorites = () -> {
            tabContent.removeAllViews();
            if (bookmarks.isEmpty()) {
                tabContent.addView(label(
                    "Belum ada anime favorit.",
                    14, Color.LTGRAY
                ));
            } else {
                for (String item : bookmarks) {
                    TextView row = label(
                        "♡  " + item, 15, Color.WHITE
                    );
                    row.setPadding(14, 15, 14, 15);
                    tabContent.addView(row);
                }
            }
        };

        Runnable showHistory = () -> {
            tabContent.removeAllViews();
            if (history.isEmpty()) {
                tabContent.addView(label(
                    "Belum ada riwayat.", 14, Color.LTGRAY
                ));
            } else {
                for (String item : history) {
                    TextView row = label(
                        "◷  " + item, 15, Color.WHITE
                    );
                    row.setPadding(14, 15, 14, 15);
                    tabContent.addView(row);
                }
            }
        };

        for (int i = 0; i < tabNames.length; i++) {
            final int selected = i;
            Button tab = styledButton();
            tab.setText(tabNames[i]);
            tabs.addView(tab,
                new LinearLayout.LayoutParams(0, -2, 1));

            tab.setOnClickListener(v -> {
                if (selected == 0) showComments.run();
                else if (selected == 1) showFavorites.run();
                else showHistory.run();
            });
        }

        content.addView(tabs);
        content.addView(tabContent);
        showComments.run();

        Button edit = styledButton();
        edit.setText("EDIT PROFILE");
        content.addView(edit);
        edit.setOnClickListener(v -> editProfileDialog());

        Button logout = styledButton();
        logout.setText("LOGOUT");
        content.addView(logout);
        logout.setOnClickListener(v -> {
            auth.signOut();
            authScreen(false);
        });
    }




    void creatorDashboard() {
        start("Creator Studio");
        heading("✦ CREATOR DASHBOARD");

        if (auth.getCurrentUser() == null) {
            content.addView(label(
                "Silakan login untuk menggunakan Creator Studio.",
                14, Color.LTGRAY
            ));
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        TextView info = label(
            "Kelola anime original dan episode buatanmu di sini.",
            14, Color.LTGRAY
        );
        content.addView(info);

        Button addAnime = styledButton();
        addAnime.setText("＋ TAMBAH ANIME");
        content.addView(addAnime);

        heading("ANIME MILIKMU");

        LinearLayout animeList = new LinearLayout(this);
        animeList.setOrientation(LinearLayout.VERTICAL);
        content.addView(animeList);

        Runnable loadAnime = () -> {
            animeList.removeAllViews();

            db.collection("creatorAnime")
                .whereEqualTo("ownerId", uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    animeList.removeAllViews();

                    if (snapshot.isEmpty()) {
                        animeList.addView(label(
                            "Belum ada anime. Tambahkan karya pertamamu!",
                            14, Color.LTGRAY
                        ));
                        return;
                    }

                    for (com.google.firebase.firestore.DocumentSnapshot doc
                            : snapshot.getDocuments()) {
                        String title = doc.getString("title");
                        String status = doc.getString("status");

                        LinearLayout card = new LinearLayout(this);
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setPadding(16, 14, 16, 14);
                        card.setBackground(shape(panel, 18));

                        TextView animeTitle = label(
                            title == null ? "Tanpa judul" : title,
                            17, Color.WHITE
                        );

                        TextView animeStatus = label(
                            "Status: " +
                            (status == null ? "pending" : status),
                            12, purple
                        );

                        card.addView(animeTitle);
                        card.addView(animeStatus);

                        Button uploadButton = styledButton();
                        uploadButton.setText("＋ UPLOAD EPISODE");
                        card.addView(uploadButton);
                        uploadButton.setOnClickListener(v ->
                            ensureBackendAnime(
                                doc,
                                title == null ? "Tanpa judul" : title
                            )
                        );

                        LinearLayout.LayoutParams params =
                            new LinearLayout.LayoutParams(-1, -2);
                        params.setMargins(0, 8, 0, 8);
                        animeList.addView(card, params);
                    }
                })
                .addOnFailureListener(e ->
                    Toast.makeText(
                        this,
                        "Gagal memuat anime: " + e.getMessage(),
                        Toast.LENGTH_LONG
                    ).show()
                );
        };

        addAnime.setOnClickListener(v -> {
            LinearLayout form = new LinearLayout(this);
            form.setOrientation(LinearLayout.VERTICAL);
            form.setPadding(20, 8, 20, 8);

            EditText titleInput = new EditText(this);
            titleInput.setHint("Judul anime");
            form.addView(titleInput);

            EditText descriptionInput = new EditText(this);
            descriptionInput.setHint("Deskripsi anime");
            descriptionInput.setMinLines(3);
            form.addView(descriptionInput);

            new AlertDialog.Builder(this)
                .setTitle("Tambah Anime")
                .setView(form)
                .setNegativeButton("BATAL", null)
                .setPositiveButton("SIMPAN", (dialog, which) -> {
                    String title = titleInput.getText().toString().trim();
                    String description =
                        descriptionInput.getText().toString().trim();

                    if (title.isEmpty()) {
                        Toast.makeText(
                            this, "Judul wajib diisi",
                            Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    HashMap<String, Object> data = new HashMap<>();
                    data.put("title", title);
                    data.put("description", description);
                    data.put("ownerId", uid);
                    data.put("status", "pending");
                    data.put("createdAt",
                        com.google.firebase.firestore.FieldValue.serverTimestamp());

                    db.collection("creatorAnime")
                        .add(data)
                        .addOnSuccessListener(ref -> {
                            Toast.makeText(
                                this,
                                "Anime berhasil didaftarkan!",
                                Toast.LENGTH_SHORT
                            ).show();
                            loadAnime.run();
                        })
                        .addOnFailureListener(e ->
                            Toast.makeText(
                                this,
                                "Gagal menyimpan: " + e.getMessage(),
                                Toast.LENGTH_LONG
                            ).show()
                        );
                })
                .show();
        });

        loadAnime.run();
    }


    void ensureBackendAnime(
        com.google.firebase.firestore.DocumentSnapshot doc,
        String animeTitle
    ) {
        String backendId = doc.getString("backendId");

        if (backendId != null && !backendId.trim().isEmpty()) {
            openCreatorEpisodeForm(backendId);
            return;
        }

        String description = doc.getString("description");

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(CREATOR_API + "/api/creator/anime");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);
                connection.setRequestProperty(
                    "Content-Type", "application/json; charset=UTF-8"
                );

                JSONObject body = new JSONObject();
                body.put("title", animeTitle);
                body.put(
                    "description",
                    description == null ? "" : description
                );

                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.toString().getBytes("UTF-8"));
                }

                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();

                String response = readCreatorResponse(stream);
                if (code < 200 || code >= 300) {
                    throw new Exception(response);
                }

                JSONObject result = new JSONObject(response);
                String id = result.getJSONObject("data").getString("id");

                doc.getReference().update("backendId", id)
                    .addOnSuccessListener(unused ->
                        openCreatorEpisodeForm(id)
                    )
                    .addOnFailureListener(error ->
                        Toast.makeText(
                            this,
                            "ID backend gagal disimpan: " +
                                error.getMessage(),
                            Toast.LENGTH_LONG
                        ).show()
                    );

            } catch (Exception e) {
                runOnUiThread(() ->
                    Toast.makeText(
                        this,
                        "Gagal menghubungkan backend: " +
                            e.getMessage(),
                        Toast.LENGTH_LONG
                    ).show()
                );
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    String readCreatorResponse(InputStream input) throws Exception {
        if (input == null) return "";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;

        try (InputStream in = input) {
            while ((count = in.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
        }
        return output.toString("UTF-8");
    }

    void openCreatorEpisodeForm(String backendId) {
        EditText numberInput = new EditText(this);
        numberInput.setHint("Nomor episode");
        numberInput.setInputType(
            android.text.InputType.TYPE_CLASS_NUMBER
        );

        EditText titleInput = new EditText(this);
        titleInput.setHint("Judul episode");

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(20, 8, 20, 8);
        form.addView(numberInput);
        form.addView(titleInput);

        new AlertDialog.Builder(this)
            .setTitle("Upload Episode")
            .setView(form)
            .setNegativeButton("BATAL", null)
            .setPositiveButton("PILIH VIDEO", (dialog, which) -> {
                try {
                    int number = Integer.parseInt(
                        numberInput.getText().toString().trim()
                    );
                    String title = titleInput.getText()
                        .toString().trim();

                    if (number < 1 || title.isEmpty()) {
                        throw new Exception();
                    }

                    creatorUploadAnimeId = backendId;
                    creatorUploadNumber = number;
                    creatorUploadTitle = title;

                    Intent picker = new Intent(
                        Intent.ACTION_OPEN_DOCUMENT
                    );
                    picker.setType("video/*");
                    picker.addCategory(Intent.CATEGORY_OPENABLE);
                    picker.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION |
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    );
                    startActivityForResult(
                        picker, PICK_CREATOR_VIDEO
                    );

                } catch (Exception e) {
                    Toast.makeText(
                        this,
                        "Nomor dan judul episode harus valid.",
                        Toast.LENGTH_SHORT
                    ).show();
                }
            })
            .show();
    }

    void uploadCreatorEpisode() {
        if (creatorVideoUri == null ||
            creatorUploadAnimeId == null) return;

        Toast.makeText(
            this, "Mengunggah video...", Toast.LENGTH_LONG
        ).show();

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String boundary =
                    "----SAILNIME" + System.currentTimeMillis();

                URL url = new URL(
                    CREATOR_API + "/api/creator/anime/" +
                    creatorUploadAnimeId + "/upload"
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(180000);
                connection.setDoOutput(true);
                connection.setChunkedStreamingMode(64 * 1024);
                connection.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=" + boundary
                );

                try (DataOutputStream out = new DataOutputStream(
                    connection.getOutputStream()
                )) {
                    writeCreatorField(
                        out, boundary, "number",
                        String.valueOf(creatorUploadNumber)
                    );
                    writeCreatorField(
                        out, boundary, "title", creatorUploadTitle
                    );

                    String mime = getContentResolver()
                        .getType(creatorVideoUri);
                    if (mime == null) mime = "video/mp4";

                    out.writeBytes("--" + boundary + "\r\n");
                    out.writeBytes(
                        "Content-Disposition: form-data; " +
                        "name=\"video\"; filename=\"episode.mp4\"\r\n"
                    );
                    out.writeBytes(
                        "Content-Type: " + mime + "\r\n\r\n"
                    );

                    try (InputStream in = getContentResolver()
                        .openInputStream(creatorVideoUri)) {
                        if (in == null) {
                            throw new Exception("File tidak bisa dibaca.");
                        }
                        byte[] buffer = new byte[64 * 1024];
                        int count;
                        while ((count = in.read(buffer)) != -1) {
                            out.write(buffer, 0, count);
                        }
                    }

                    out.writeBytes("\r\n--" + boundary + "--\r\n");
                    out.flush();
                }

                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();

                String response = readCreatorResponse(stream);
                if (code < 200 || code >= 300) {
                    throw new Exception(response);
                }

                JSONObject result = new JSONObject(response);
                String message = result.optString(
                    "message", "Upload berhasil."
                );

                runOnUiThread(() -> {
                    Toast.makeText(
                        this, message, Toast.LENGTH_LONG
                    ).show();
                    creatorDashboard();
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                    Toast.makeText(
                        this,
                        "Upload gagal: " + e.getMessage(),
                        Toast.LENGTH_LONG
                    ).show()
                );
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    void writeCreatorField(
        DataOutputStream out,
        String boundary,
        String name,
        String value
    ) throws Exception {
        out.writeBytes("--" + boundary + "\r\n");
        out.writeBytes(
            "Content-Disposition: form-data; name=\"" +
            name + "\"\r\n\r\n"
        );
        out.write(value.getBytes("UTF-8"));
        out.writeBytes("\r\n");
    }

    void affinityScreen() {
        start("Anime Affinity");
        heading("YOUR ANIME TASTE");

        TextView description = label(
            "Pilih genre anime favoritmu untuk membangun profil afinitas.",
            14, Color.LTGRAY
        );
        content.addView(description);

        String[] genres = {
            "Action", "Adventure", "Fantasy", "Romance",
            "Comedy", "Drama", "Mystery", "Sci-Fi",
            "Horror", "Slice of Life", "Sports", "Thriller"
        };

        HashSet<String> selected = new HashSet<>();
        ArrayList<CheckBox> boxes = new ArrayList<>();

        TextView count = label(
            "Genre dipilih: 0", 14, purple
        );
        count.setPadding(0, 16, 0, 12);
        content.addView(count);

        for (String genre : genres) {
            CheckBox box = new CheckBox(this);
            box.setText(genre);
            box.setTextColor(Color.WHITE);
            box.setButtonTintList(
                android.content.res.ColorStateList.valueOf(purple)
            );
            box.setPadding(8, 5, 8, 5);

            boxes.add(box);
            content.addView(box);

            box.setOnCheckedChangeListener((button, checked) -> {
                if (checked) selected.add(genre);
                else selected.remove(genre);

                count.setText("Genre dipilih: " + selected.size());
            });
        }

        Button save = styledButton();
        save.setText("SIMPAN GENRE FAVORIT");
        content.addView(save);

        Button back = styledButton();
        back.setText("KEMBALI KE PROFIL");
        content.addView(back);

        back.setOnClickListener(v -> accountScreen());

        String uid = auth.getCurrentUser() == null
            ? null : auth.getCurrentUser().getUid();

        if (uid == null) return;

        db.collection("users").document(uid).get()
            .addOnSuccessListener(document -> {
                Object value = document.get("affinityGenres");

                if (value instanceof List) {
                    for (Object item : (List<?>) value) {
                        if (item instanceof String) {
                            selected.add((String) item);
                        }
                    }

                    for (CheckBox box : boxes) {
                        box.setChecked(selected.contains(
                            box.getText().toString()
                        ));
                    }

                    count.setText(
                        "Genre dipilih: " + selected.size()
                    );
                }
            });

        save.setOnClickListener(v -> {
            if (selected.isEmpty()) {
                Toast.makeText(this,
                    "Pilih minimal satu genre.",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            save.setEnabled(false);

            Map<String, Object> data = new HashMap<>();
            data.put("affinityGenres",
                new ArrayList<>(selected));

            db.collection("users").document(uid)
                .set(data, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                        "Genre favorit berhasil disimpan!",
                        Toast.LENGTH_SHORT).show();
                    save.setEnabled(true);
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(this,
                        "Gagal menyimpan: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
                    save.setEnabled(true);
                });
        });
    }

    void guildHomeScreen() {
        start("SAILNIME Guild");
        heading("GUILD CENTER");

        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();

        TextView description = label(
            "Buat Guild sendiri dan kumpulkan anggota!",
            14, Color.LTGRAY
        );
        content.addView(description);

        Button explore = styledButton();
        explore.setText("EXPLORE GUILD");
        content.addView(explore);
        explore.setOnClickListener(v -> exploreGuildScreen());

        db.collection("users").document(uid).get()
            .addOnSuccessListener(user -> {
                if (isFinishing()) return;

                content.removeViews(1, content.getChildCount() - 1);

                content.addView(description);
                content.addView(explore);

                String guildId = user.getString("guildId");
                boolean created = Boolean.TRUE.equals(
                    user.getBoolean("hasCreatedGuild")
                );

                if (guildId != null && !guildId.isEmpty()) {
                    heading("GUILD SAYA");

                    db.collection("guilds").document(guildId).get()
                        .addOnSuccessListener(guild -> {
                            if (!guild.exists()) return;

                            TextView name = label(
                                guild.getString("name"),
                                22, Color.WHITE
                            );
                            content.addView(name);

                            TextView mode = label(
                                "Mode: " + guild.getString("joinMode"),
                                13, Color.LTGRAY
                            );
                            content.addView(mode);

                            TextView members = label(
                                "Anggota: " +
                                guild.getLong("memberCount"),
                                14, Color.WHITE
                            );
                            content.addView(members);

                            if (uid.equals(guild.getString("ownerUid"))) {
                                Button requests = styledButton();
                                requests.setText("KELOLA PERMINTAAN");
                                content.addView(requests);
                                requests.setOnClickListener(v ->
                                    guildRequestsScreen(guildId)
                                );
                            }
                        });
                    return;
                }

                heading("BUAT GUILD");

                TextView status = label(
                    created
                        ? "Kesempatan membuat Guild gratis sudah digunakan."
                        : "Kamu memiliki 1 kesempatan membuat Guild gratis.",
                    14, created ? Color.LTGRAY : Color.GREEN
                );
                content.addView(status);

                if (!created) {
                    Button create = styledButton();
                    create.setText("BUAT GUILD GRATIS");
                    content.addView(create);
                    create.setOnClickListener(v -> createGuildDialog());
                }
            })
            .addOnFailureListener(e ->
                Toast.makeText(this,
                    "Gagal memuat Guild: " + e.getMessage(),
                    Toast.LENGTH_LONG).show()
            );
    }


    void exploreGuildScreen() {
        start("Explore Guild");
        heading("TEMUKAN GUILD");

        EditText searchGuild = new EditText(this);
        searchGuild.setSingleLine(true);
        searchGuild.setHint("Cari nama Guild...");
        searchGuild.setTextColor(Color.WHITE);
        searchGuild.setHintTextColor(Color.LTGRAY);
        content.addView(searchGuild);

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(1);
        content.addView(results);

        Runnable load = () -> {
            String keyword = searchGuild.getText()
                .toString().trim().toLowerCase(Locale.ROOT);

            results.removeAllViews();

            db.collection("guilds")
                .limit(100)
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (com.google.firebase.firestore.DocumentSnapshot doc
                            : snapshot.getDocuments()) {

                        String name = doc.getString("name");
                        if (name == null ||
                            !name.toLowerCase(Locale.ROOT)
                                .contains(keyword)) continue;

                        String mode = doc.getString("joinMode");
                        Long count = doc.getLong("memberCount");

                        LinearLayout card = new LinearLayout(this);
                        card.setOrientation(1);
                        card.setPadding(15, 14, 15, 14);
                        card.setBackground(shape(panel, 15));

                        TextView title = label(
                            "🛡️ " + name, 18, Color.WHITE
                        );
                        card.addView(title);

                        TextView details = label(
                            "Anggota: " + (count == null ? 0 : count) +
                            " • " +
                            ("OPEN".equals(mode)
                                ? "Langsung Join"
                                : "Persetujuan Ketua"),
                            12, Color.LTGRAY
                        );
                        details.setPadding(0, 7, 0, 8);
                        card.addView(details);

                        Button join = styledButton();
                        join.setText("LIHAT / GABUNG");
                        card.addView(join);
                        join.setOnClickListener(v ->
                            joinGuild(doc.getId(), name, mode)
                        );

                        LinearLayout.LayoutParams cp =
                            new LinearLayout.LayoutParams(-1, -2);
                        cp.setMargins(0, 8, 0, 8);
                        results.addView(card, cp);
                    }

                    if (results.getChildCount() == 0) {
                        results.addView(label(
                            "Guild tidak ditemukan.",
                            14, Color.LTGRAY
                        ));
                    }
                })
                .addOnFailureListener(e ->
                    Toast.makeText(this,
                        "Gagal memuat Guild: " + e.getMessage(),
                        Toast.LENGTH_LONG).show()
                );
        };

        searchGuild.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(
                CharSequence s, int st, int c, int a) {}
            public void onTextChanged(
                CharSequence s, int st, int before, int count) {
                load.run();
            }
            public void afterTextChanged(Editable e) {}
        });

        load.run();
    }

    void joinGuild(String guildId, String guildName, String mode) {
        if (auth.getCurrentUser() == null) return;

        String uid = auth.getCurrentUser().getUid();

        new AlertDialog.Builder(this)
            .setTitle(guildName)
            .setMessage("Gabung ke Guild ini?")
            .setNegativeButton("BATAL", null)
            .setPositiveButton("LANJUT", (dialog, which) -> {
                com.google.firebase.firestore.DocumentReference userRef =
                    db.collection("users").document(uid);

                com.google.firebase.firestore.DocumentReference guildRef =
                    db.collection("guilds").document(guildId);

                com.google.firebase.firestore.DocumentReference memberRef =
                    guildRef.collection("members").document(uid);

                if (!"OPEN".equals(mode)) {
                    Map<String, Object> request = new HashMap<>();
                    request.put("uid", uid);
                    request.put("status", "PENDING");
                    request.put("createdAt",
                        com.google.firebase.firestore.FieldValue.serverTimestamp());

                    guildRef.collection("requests").document(uid)
                        .set(request)
                        .addOnSuccessListener(v ->
                            Toast.makeText(this,
                                "Permintaan bergabung dikirim.",
                                Toast.LENGTH_LONG).show()
                        )
                        .addOnFailureListener(e ->
                            Toast.makeText(this,
                                "Gagal mengirim permintaan: " +
                                e.getMessage(), Toast.LENGTH_LONG).show()
                        );
                    return;
                }

                db.runTransaction(transaction -> {
                    com.google.firebase.firestore.DocumentSnapshot user =
                        transaction.get(userRef);
                    com.google.firebase.firestore.DocumentSnapshot guild =
                        transaction.get(guildRef);

                    if (user.getString("guildId") != null) {
                        throw new RuntimeException(
                            "Kamu sudah bergabung dengan Guild."
                        );
                    }

                    if (!guild.exists() ||
                        !"OPEN".equals(guild.getString("joinMode"))) {
                        throw new RuntimeException(
                            "Guild ini tidak menerima join langsung."
                        );
                    }

                    Map<String, Object> member = new HashMap<>();
                    member.put("uid", uid);
                    member.put("role", "MEMBER");
                    member.put("joinedAt",
                        com.google.firebase.firestore.FieldValue.serverTimestamp());

                    Map<String, Object> profile = new HashMap<>();
                    profile.put("guildId", guildId);

                    transaction.set(memberRef, member);
                    transaction.set(userRef, profile,
                        com.google.firebase.firestore.SetOptions.merge());

                    transaction.update(guildRef, "memberCount",
                        (guild.getLong("memberCount") == null
                            ? 0 : guild.getLong("memberCount")) + 1);

                    return null;
                }).addOnSuccessListener(v -> {
                    Toast.makeText(this,
                        "Berhasil bergabung!",
                        Toast.LENGTH_LONG).show();
                    guildHomeScreen();
                }).addOnFailureListener(e ->
                    Toast.makeText(this,
                        "Gagal join: " + e.getMessage(),
                        Toast.LENGTH_LONG).show()
                );
            })
            .show();
    }


    void guildRequestsScreen(String guildId) {
        start("GUILD REQUESTS");
        heading("PERMINTAAN BERGABUNG");

        db.collection("guilds").document(guildId)
            .collection("requests")
            .whereEqualTo("status", "PENDING")
            .get()
            .addOnSuccessListener(result -> {
                if (result.isEmpty()) {
                    content.addView(label(
                        "Belum ada permintaan bergabung.",
                        14, Color.LTGRAY
                    ));
                    return;
                }

                for (com.google.firebase.firestore.DocumentSnapshot doc
                        : result.getDocuments()) {
                    String requestUid = doc.getString("uid");
                    if (requestUid == null) continue;

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(16, 12, 16, 12);
                    card.setBackgroundColor(panel);

                    card.addView(label(
                        "UID: " + requestUid,
                        14, Color.WHITE
                    ));

                    Button accept = styledButton();
                    accept.setText("TERIMA");
                    card.addView(accept);

                    Button reject = styledButton();
                    reject.setText("TOLAK");
                    card.addView(reject);

                    content.addView(card);

                    accept.setOnClickListener(v ->
                        processGuildRequest(
                            guildId, requestUid, true
                        )
                    );

                    reject.setOnClickListener(v ->
                        processGuildRequest(
                            guildId, requestUid, false
                        )
                    );
                }
            })
            .addOnFailureListener(e ->
                Toast.makeText(this,
                    "Gagal memuat permintaan: " + e.getMessage(),
                    Toast.LENGTH_LONG).show()
            );
    }

    void processGuildRequest(
        String guildId, String requestUid, boolean accept
    ) {
        if (auth.getCurrentUser() == null) return;

        String leaderUid = auth.getCurrentUser().getUid();

        com.google.firebase.firestore.DocumentReference guildRef =
            db.collection("guilds").document(guildId);

        com.google.firebase.firestore.DocumentReference userRef =
            db.collection("users").document(requestUid);

        com.google.firebase.firestore.DocumentReference requestRef =
            guildRef.collection("requests").document(requestUid);

        com.google.firebase.firestore.DocumentReference memberRef =
            guildRef.collection("members").document(requestUid);

        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot guild =
                transaction.get(guildRef);

            com.google.firebase.firestore.DocumentSnapshot user =
                transaction.get(userRef);

            com.google.firebase.firestore.DocumentSnapshot request =
                transaction.get(requestRef);

            if (!guild.exists()
                    || !leaderUid.equals(guild.getString("ownerUid"))) {
                throw new RuntimeException("Hanya Leader yang bisa mengelola permintaan.");
            }

            if (!request.exists()
                    || !"PENDING".equals(request.getString("status"))) {
                throw new RuntimeException("Permintaan sudah diproses.");
            }

            if (!accept) {
                transaction.update(requestRef,
                    "status", "REJECTED");
                return null;
            }

            if (user.getString("guildId") != null) {
                throw new RuntimeException("Pengguna sudah bergabung dengan Guild lain.");
            }

            Map<String, Object> member = new HashMap<>();
            member.put("uid", requestUid);
            member.put("role", "MEMBER");
            member.put("joinedAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

            transaction.set(memberRef, member);
            transaction.update(userRef, "guildId", guildId);
            transaction.update(requestRef,
                "status", "ACCEPTED");
            transaction.update(requestRef,
                "decidedAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

            long count = guild.getLong("memberCount") == null
                ? 0 : guild.getLong("memberCount");

            transaction.update(guildRef, new HashMap<String, Object>() {{
                put("memberCount", count + 1);
                put("lastAcceptedUid", requestUid);
            }});

            return null;
        }).addOnSuccessListener(result -> {
            Toast.makeText(this,
                accept ? "Anggota berhasil diterima!" :
                    "Permintaan ditolak.",
                Toast.LENGTH_LONG).show();
            guildRequestsScreen(guildId);
        }).addOnFailureListener(e ->
            Toast.makeText(this,
                "Gagal memproses: " + e.getMessage(),
                Toast.LENGTH_LONG).show()
        );
    }

    void createGuildDialog() {
        if (auth.getCurrentUser() == null) return;

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(1);
        form.setPadding(20, 10, 20, 5);

        EditText name = new EditText(this);
        name.setHint("Nama Guild");
        name.setSingleLine(true);
        form.addView(name);

        EditText desc = new EditText(this);
        desc.setHint("Deskripsi Guild");
        form.addView(desc);

        String[] modes = {
            "Langsung Join",
            "Perlu Persetujuan Ketua"
        };

        final int[] selectedMode = {0};

        new AlertDialog.Builder(this)
            .setTitle("Buat Guild Gratis")
            .setView(form)
            .setSingleChoiceItems(
                modes, 0,
                (dialog, which) -> selectedMode[0] = which
            )
            .setNegativeButton("BATAL", null)
            .setPositiveButton("BUAT", (dialog, which) -> {
                String guildName = name.getText().toString().trim();
                String guildDesc = desc.getText().toString().trim();

                if (guildName.length() < 3) {
                    Toast.makeText(this,
                        "Nama Guild minimal 3 karakter",
                        Toast.LENGTH_SHORT).show();
                    return;
                }

                createGuildOnline(
                    guildName, guildDesc,
                    selectedMode[0] == 0 ? "OPEN" : "APPROVAL"
                );
            })
            .show();
    }

    void createGuildOnline(
        String guildName, String guildDesc, String joinMode
    ) {
        String uid = auth.getCurrentUser().getUid();

        com.google.firebase.firestore.DocumentReference userRef =
            db.collection("users").document(uid);

        com.google.firebase.firestore.DocumentReference guildRef =
            db.collection("guilds").document();

        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot user =
                transaction.get(userRef);

            if (Boolean.TRUE.equals(user.getBoolean("hasCreatedGuild"))) {
                throw new RuntimeException(
                    "Kesempatan membuat Guild sudah digunakan."
                );
            }

            if (user.getString("guildId") != null) {
                throw new RuntimeException(
                    "Kamu sudah menjadi anggota Guild."
                );
            }

            Map<String, Object> guild = new HashMap<>();
            guild.put("name", guildName);
            guild.put("description", guildDesc);
            guild.put("ownerUid", uid);
            guild.put("joinMode", joinMode);
            guild.put("avatar", "🛡️");
            guild.put("memberCount", 1);
            guild.put("createdAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

            Map<String, Object> profile = new HashMap<>();
            profile.put("hasCreatedGuild", true);
            profile.put("guildId", guildRef.getId());

            Map<String, Object> member = new HashMap<>();
            member.put("uid", uid);
            member.put("role", "LEADER");
            member.put("joinedAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

            transaction.set(guildRef, guild);
            transaction.set(userRef, profile,
                com.google.firebase.firestore.SetOptions.merge());

            transaction.set(
                guildRef.collection("members").document(uid),
                member
            );

            return null;
        }).addOnSuccessListener(result -> {
            Toast.makeText(this,
                "Guild berhasil dibuat!",
                Toast.LENGTH_LONG).show();
            guildHomeScreen();
        }).addOnFailureListener(e ->
            Toast.makeText(this,
                "Gagal membuat Guild: " + e.getMessage(),
                Toast.LENGTH_LONG).show()
        );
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

    Button styledButton() {
        Button b = new Button(this);
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{
                Color.rgb(164, 111, 245),
                Color.rgb(100, 116, 245),
                Color.rgb(92, 155, 235)
            }
        );
        d.setCornerRadius(50);
        b.setBackground(d);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setTypeface(null, 1);
        b.setPadding(18, 11, 18, 11);
        b.setElevation(5);
        b.setStateListAnimator(null);
        return b;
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

    void addBubbleWallpaper() {
        root.post(() -> {
            float density = getResources()
                .getDisplayMetrics().density;
            float width = root.getWidth();

            int[] sizes = {18, 28, 14, 36, 22, 12};
            int[] colors = {
                Color.argb(55, 235, 200, 255),
                Color.argb(45, 180, 150, 255),
                Color.argb(60, 255, 210, 245),
                Color.argb(35, 150, 190, 255),
                Color.argb(50, 220, 180, 255),
                Color.argb(45, 255, 255, 255)
            };

            for (int i = 0; i < sizes.length; i++) {
                View bubble = new View(this);
                GradientDrawable circle = new GradientDrawable();
                circle.setShape(GradientDrawable.OVAL);
                circle.setColor(colors[i]);
                bubble.setBackground(circle);
                bubble.setClickable(false);
                bubble.setFocusable(false);

                int size = (int) (sizes[i] * density);
                bubble.setLayoutParams(
                    new android.widget.FrameLayout.LayoutParams(
                        size, size
                    )
                );

                float x = Math.max(
                    0, (width - size) * ((i + 1) / 7f)
                );
                int y = (int) (
                    (root.getHeight() - size) * ((i + 1) / 8f)
                );
                bubble.layout(0, y, size, y + size);
                bubble.setTranslationX(x);
                root.getOverlay().add(bubble);

                android.animation.ObjectAnimator floatUp =
                    android.animation.ObjectAnimator.ofFloat(
                        bubble, View.TRANSLATION_Y,
                        0f, -45f * density, 0f
                    );

                floatUp.setDuration(3500 + i * 450);
                floatUp.setRepeatCount(
                    android.animation.ValueAnimator.INFINITE
                );
                floatUp.start();
            }
        });
    }

    void start(String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(Color.rgb(22, 23, 28));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(1);
        header.setPadding(22, 18, 22, 14);

        TextView logo = label("SAILNIME", 23, Color.WHITE);
        logo.setTypeface(null, 1);
        header.addView(logo);

        TextView sub = label(subtitle, 12, Color.LTGRAY);
        sub.setPadding(0, 5, 0, 0);
        header.addView(sub);
        root.addView(header);

        TextView notificationButton = label("🔔 Notifikasi", 14, purple);
        notificationButton.setPadding(22, 8, 22, 12);
        notificationButton.setOnClickListener(v -> notificationCenterScreen());
        root.addView(notificationButton);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);

        content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(16, 8, 16, 22);
        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(45, 46, 53));
        root.addView(divider, new LinearLayout.LayoutParams(-1, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(5, 7, 5, 7);
        nav.setBackgroundColor(Color.rgb(19, 20, 24));

        String[] names = {
            "Home", "Jadwal", "Subscribed", "History", "Statistics"
        };
        String[] icons = {"⌂", "▦", "▶", "◷", "⌁"};

        for (int i = 0; i < names.length; i++) {
            final String name = names[i];

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(1);
            item.setGravity(Gravity.CENTER);
            item.setPadding(2, 9, 2, 7);

            TextView icon = label(icons[i], 23,
                Color.rgb(235, 235, 240));
            icon.setGravity(Gravity.CENTER);
            item.addView(icon);

            TextView text = label(names[i], 10,
                Color.rgb(190, 191, 200));
            text.setGravity(Gravity.CENTER);
            text.setPadding(0, 4, 0, 0);
            item.addView(text);

            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(v -> navigate(name));
        }

        root.addView(nav);
        setContentView(root);
    }


    void notificationCenterScreen() {
        start("Notification Center");
        heading("🔔 NOTIFIKASI TERBARU");

        if (auth.getCurrentUser() == null) {
            heading("Login untuk melihat notifikasi.");
            return;
        }

        db.collection("users")
            .document(auth.getCurrentUser().getUid())
            .collection("notifications")
            .orderBy("createdAt",
                com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener(snapshot -> {
                if (snapshot.isEmpty()) {
                    heading("Belum ada notifikasi.");
                    return;
                }

                for (com.google.firebase.firestore.DocumentSnapshot doc
                        : snapshot.getDocuments()) {
                    String title = doc.getString("title");
                    String body = doc.getString("body");

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(16, 14, 16, 14);

                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(Color.rgb(35, 37, 46));
                    bg.setCornerRadius(18);
                    card.setBackground(bg);

                    TextView titleView = label(
                        title == null ? "SAILNIME" : title,
                        16, Color.WHITE);
                    titleView.setTypeface(null, 1);
                    card.addView(titleView);

                    TextView bodyView = label(
                        body == null ? "" : body,
                        13, Color.LTGRAY);
                    bodyView.setPadding(0, 7, 0, 0);
                    card.addView(bodyView);

                    LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(-1, -2);
                    params.bottomMargin = 12;
                    content.addView(card, params);
                }
            })
            .addOnFailureListener(e ->
                heading("Gagal memuat notifikasi: " + e.getMessage()));
    }

    void heading(String s) {
        TextView t=label(s,19,Color.WHITE);
        t.setPadding(0,20,0,12);
        content.addView(t);
    }


    void showWeeklySchedule() {
        start("Jadwal Anime");

        String[] days = {
            "Minggu", "Senin", "Selasa", "Rabu",
            "Kamis", "Jumat", "Sabtu"
        };

        Calendar today = Calendar.getInstance();
        int todayIndex = (today.get(Calendar.DAY_OF_WEEK) + 5) % 7;

        heading("JADWAL TAYANG");

        TextView dateLabel = label(
            new java.text.SimpleDateFormat(
                "EEEE, dd MMMM yyyy",
                java.util.Locale.getDefault()
            ).format(today.getTime()),
            12, Color.LTGRAY
        );
        content.addView(dateLabel);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        tabs.setPadding(0, 15, 0, 15);
        content.addView(tabs);

        LinearLayout scheduleList = new LinearLayout(this);
        scheduleList.setOrientation(1);
        content.addView(scheduleList);

        for (int d = 0; d < 7; d++) {
            final int selected = d;

            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(1);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(4, 10, 4, 10);

            TextView day = label(days[d].substring(0, 3), 11,
                d == todayIndex ? Color.BLACK : Color.LTGRAY);
            day.setGravity(Gravity.CENTER);
            tab.addView(day);

            TextView number = label(
                String.valueOf(((today.get(Calendar.DAY_OF_MONTH)
                    - todayIndex + d + 7) % 31) + 1),
                16, d == todayIndex ? Color.BLACK : Color.WHITE
            );
            number.setTypeface(null, 1);
            number.setGravity(Gravity.CENTER);
            tab.addView(number);

            tab.setBackground(shape(
                d == todayIndex ? purple : Color.rgb(34, 35, 42), 13
            ));

            LinearLayout.LayoutParams tp =
                new LinearLayout.LayoutParams(0, -2, 1);
            tp.setMargins(3, 0, 3, 0);
            tabs.addView(tab, tp);

            tab.setOnClickListener(v -> {
                for (int i = 0; i < tabs.getChildCount(); i++) {
                    LinearLayout item = (LinearLayout) tabs.getChildAt(i);
                    item.setBackground(shape(
                        i == selected ? purple : Color.rgb(34, 35, 42), 13
                    ));
                    int textColor = i == selected
                        ? Color.BLACK : Color.WHITE;
                    for (int j = 0; j < item.getChildCount(); j++) {
                        ((TextView)item.getChildAt(j))
                            .setTextColor(textColor);
                    }
                }
                renderScheduleCards(scheduleList, selected, days);
            });
        }

        renderScheduleCards(scheduleList, todayIndex, days);
    }

    void renderScheduleCards(
        LinearLayout destination, int selectedDay, String[] days
    ) {
        destination.removeAllViews();

        TextView dayHeading = label(
            days[(selectedDay + 1) % 7].toUpperCase(),
            16, Color.WHITE
        );
        dayHeading.setTypeface(null, 1);
        dayHeading.setPadding(0, 8, 0, 12);
        destination.addView(dayHeading);

        ArrayList<Anime> matches = new ArrayList<>();
        Calendar airing = Calendar.getInstance();

        for (Anime a : catalog) {
            if (a.airingAt <= 0 || a.nextEpisode <= 0) continue;

            airing.setTimeInMillis(a.airingAt * 1000L);
            int animeDay = (airing.get(Calendar.DAY_OF_WEEK) + 5) % 7;

            if (animeDay == selectedDay) matches.add(a);
        }

        java.util.Collections.sort(matches,
            (a, b) -> Long.compare(a.airingAt, b.airingAt));

        if (matches.isEmpty()) {
            TextView empty = label(
                "Belum ada jadwal anime untuk hari ini.",
                13, Color.LTGRAY
            );
            empty.setPadding(0, 20, 0, 20);
            destination.addView(empty);
            return;
        }

        for (Anime anime : matches) {
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(10, 10, 12, 10);
            card.setBackground(shape(Color.rgb(32, 34, 41), 16));

            LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(-1, -2);
            cp.bottomMargin = 10;
            destination.addView(card, cp);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackground(shape(Color.DKGRAY, 10));
            poster.setClipToOutline(true);
            card.addView(poster,
                new LinearLayout.LayoutParams(76, 100));
            poster.setTag(anime.image);
            loadImage(anime.image, poster);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(1);
            info.setPadding(12, 0, 0, 0);
            card.addView(info,
                new LinearLayout.LayoutParams(0, -2, 1));

            TextView name = label(anime.title, 14, Color.WHITE);
            name.setTypeface(null, 1);
            name.setMaxLines(2);
            info.addView(name);

            info.addView(label(
                "EPISODE " + anime.nextEpisode,
                11, purple
            ));

            String time = new java.text.SimpleDateFormat(
                "HH:mm", java.util.Locale.getDefault()
            ).format(new java.util.Date(anime.airingAt * 1000L));

            info.addView(label(
                "◷  " + time, 12, Color.LTGRAY
            ));

            info.addView(label(
                "★ " + anime.score, 11,
                Color.rgb(245, 205, 85)
            ));

            card.setOnClickListener(v -> showDetail(anime));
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
        start("ANIME • COMMUNITY • DISCOVER");

        // PROFILE HEADER
        android.content.SharedPreferences hp = getPreferences(0);
        String homeName = hp.getString("profile_username", "Anime Explorer");
        int homeXp = hp.getInt("profile_xp", 0);
        int homeLevel = (homeXp / 100) + 1;

        LinearLayout profileHeader = new LinearLayout(this);
        profileHeader.setGravity(Gravity.CENTER_VERTICAL);
        profileHeader.setPadding(16, 15, 16, 15);
        profileHeader.setBackground(shape(Color.rgb(34, 35, 42), 24));

        FrameLayout avatarFrame = new FrameLayout(this);
        avatarFrame.setBackground(shape(Color.rgb(100, 75, 145), 50));
        avatarFrame.setClipToOutline(true);

        ImageView homeAvatar = new ImageView(this);
        homeAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        String avatarUri = hp.getString("profile_avatar", null);
        if (avatarUri != null) {
            try {
                homeAvatar.setImageURI(android.net.Uri.parse(avatarUri));
            } catch (Exception ignored) {}
        }
        avatarFrame.addView(homeAvatar,
            new FrameLayout.LayoutParams(-1, -1));

        LinearLayout.LayoutParams avatarParams =
            new LinearLayout.LayoutParams(58, 58);
        avatarParams.rightMargin = 12;
        profileHeader.addView(avatarFrame, avatarParams);

        LinearLayout profileInfo = new LinearLayout(this);
        profileInfo.setOrientation(1);
        profileInfo.addView(label(homeName, 17, Color.WHITE));
        profileInfo.addView(label(
            "✦ LEVEL " + homeLevel + "  •  " + (homeXp % 100) + " XP",
            12, Color.rgb(245, 205, 85)
        ));
        profileHeader.addView(profileInfo,
            new LinearLayout.LayoutParams(0, -2, 1));

        profileHeader.setOnClickListener(v -> accountScreen());
        LinearLayout.LayoutParams profileParams =
            new LinearLayout.LayoutParams(-1, -2);
        profileParams.bottomMargin = 24;
        content.addView(profileHeader, 0, profileParams);

        heading("FEATURED ANIME");

        TextView heroHint = label(
            "Temukan anime pilihan minggu ini", 12, Color.LTGRAY
        );
        content.addView(heroHint);

        HorizontalScrollView featuredScroll = new HorizontalScrollView(this);
        featuredScroll.setHorizontalScrollBarEnabled(false);
        featuredScroll.setPadding(0, 14, 0, 18);
        LinearLayout featured = new LinearLayout(this);
        featured.setOrientation(LinearLayout.HORIZONTAL);
        featuredScroll.addView(featured);
        content.addView(featuredScroll);

        for (int i = 0; i < 3; i++) {
            final int index = i;
            if (catalog.size() <= index) break;

            Anime anime = catalog.get(index);

            FrameLayout frame = new FrameLayout(this);
            frame.setBackground(shape(Color.rgb(34, 35, 42), 24));
            frame.setClipToOutline(true);
            frame.setElevation(8);

            LinearLayout.LayoutParams fp =
                new LinearLayout.LayoutParams(205, 285);
            fp.setMargins(0, 0, 12, 0);
            featured.addView(frame, fp);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackgroundColor(Color.rgb(35, 25, 45));
            frame.addView(poster, new FrameLayout.LayoutParams(-1, -1));
            loadImage(anime.image, poster);

            TextView number = label(
                "TOP " + (i + 1) + "  •  " + anime.title,
                15, Color.WHITE
            );
            number.setGravity(Gravity.CENTER_VERTICAL);
            number.setPadding(14, 12, 14, 12);
            number.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                    Color.TRANSPARENT,
                    Color.argb(235, 10, 11, 15)
                }
            ));
            number.setTextSize(12);
            FrameLayout.LayoutParams np =
                new FrameLayout.LayoutParams(-1, 65, Gravity.BOTTOM);
            frame.addView(number, np);

            frame.setOnClickListener(v -> showDetail(anime));
        }

        heading("CONTINUE WATCHING  ›");
        continueWatchingContainer = new LinearLayout(this);
        continueWatchingContainer.setOrientation(1);
        content.addView(continueWatchingContainer);
        renderContinueWatching();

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

        searchResultsContainer = new LinearLayout(this);
        searchResultsContainer.setOrientation(1);
        content.addView(searchResultsContainer);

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

        heading("JADWAL TAYANG  ›");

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

        heading("NEW EPISODES  ›");
        showNewEpisodes();

        heading("POPULAR ANIME  ›");
        addAnimeRail("Popular", "Popular");

        String[] genres = {
            "Action", "Adventure", "Comedy", "Drama",
            "Fantasy", "Romance", "Sci-Fi", "Horror",
            "Mystery", "Sports", "Supernatural"
        };

        for (String genre : genres) {
            addAnimeRail(genre, genre);
        }

        homeBaseChildCount = content.getChildCount();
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
        renderContinueWatching();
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
            item.setPadding(0, 0, 12, 0);

            FrameLayout posterFrame = new FrameLayout(this);
            posterFrame.setBackground(shape(panel, 17));
            posterFrame.setClipToOutline(true);
            posterFrame.setElevation(5);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            posterFrame.addView(poster,
                new FrameLayout.LayoutParams(-1, -1));
            loadImage(a.image, poster);

            TextView score = label(
                "★ " + a.score, 11, Color.WHITE
            );
            score.setPadding(9, 6, 9, 6);
            score.setBackground(shape(
                Color.argb(190, 95, 65, 160), 30
            ));
            FrameLayout.LayoutParams scoreParams =
                new FrameLayout.LayoutParams(-2, -2,
                    Gravity.TOP | Gravity.LEFT);
            scoreParams.setMargins(8, 8, 0, 0);
            posterFrame.addView(score, scoreParams);

            item.addView(posterFrame,
                new LinearLayout.LayoutParams(132, 190));

            TextView name = label(a.title, 12, Color.WHITE);
            name.setMaxLines(2);
            name.setPadding(2, 8, 2, 0);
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
        if (searchResultsContainer != null) {
            searchResultsContainer.removeAllViews();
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

    Runnable searchTask;
    int searchRequestId = 0;

    void showSearch(String q) {
        if (content == null) return;

        String keyword = q.trim();
        int requestId = ++searchRequestId;
        clearAnimeResults();

        if (searchTask != null) handler.removeCallbacks(searchTask);

        if (keyword.isEmpty()) {
            showHomeRails();
            return;
        }

        heading("🔎 Search: " + keyword);
        searchResultsContainer.addView(label("Mencari semua anime...", 14, Color.LTGRAY));

        searchTask = () -> searchAnimeOnline(keyword, 1, requestId, false);
        handler.postDelayed(searchTask, 500);
    }

    void searchAnimeOnline(
        String keyword, int page, int requestId, boolean append
    ) {
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                String escaped = JSONObject.quote(keyword);
                String gql = "query { Page(page:" + page +
                    ", perPage:30) { pageInfo { hasNextPage } media(search:" +
                    escaped + ", type:ANIME, isAdult:false, sort:SEARCH_MATCH) {" +
                    " title { romaji english } coverImage { large }" +
                    " description(asHtml:false) averageScore episodes genres" +
                    " nextAiringEpisode { airingAt episode } } } }";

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

                try (OutputStream os = c.getOutputStream()) {
                    os.write(payload.toString().getBytes("UTF-8"));
                }

                int status = c.getResponseCode();
                InputStream stream = status >= 200 && status < 300
                    ? c.getInputStream() : c.getErrorStream();

                if (stream == null) throw new Exception("HTTP " + status);

                StringBuilder out = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(stream, "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) out.append(line);
                }

                if (status < 200 || status >= 300)
                    throw new Exception("HTTP " + status);

                JSONObject pageData = new JSONObject(out.toString())
                    .getJSONObject("data").getJSONObject("Page");

                JSONArray items = pageData.getJSONArray("media");
                boolean next = pageData.getJSONObject("pageInfo")
                    .optBoolean("hasNextPage", false);

                ArrayList<Anime> results = new ArrayList<>();

                for (int i = 0; i < items.length(); i++) {
                    JSONObject a = items.getJSONObject(i);
                    JSONObject titles = a.getJSONObject("title");

                    String name = titles.optString("english", "");
                    if (name.trim().isEmpty())
                        name = titles.optString("romaji", "Anime");

                    String image = a.getJSONObject("coverImage")
                        .optString("large", "");

                    String synopsis = android.text.Html.fromHtml(
                        a.optString("description", "Sinopsis belum tersedia.")
                    ).toString().replaceAll("\\s+", " ").trim();

                    String score = a.isNull("averageScore")
                        ? "-" : String.valueOf(a.optInt("averageScore"));

                    String episodes = a.isNull("episodes")
                        ? "?" : String.valueOf(a.optInt("episodes"));

                    JSONArray genres = a.optJSONArray("genres");
                    StringBuilder gb = new StringBuilder();
                    if (genres != null) {
                        for (int j = 0; j < genres.length(); j++) {
                            if (j > 0) gb.append(", ");
                            gb.append(genres.optString(j));
                        }
                    }

                    Anime anime = new Anime(name, image, score,
                        episodes, gb.length() == 0 ? "Anime" : gb.toString(),
                        synopsis);

                    JSONObject airing = a.optJSONObject("nextAiringEpisode");
                    if (airing != null) {
                        anime.airingAt = airing.optLong("airingAt", 0);
                        anime.nextEpisode = airing.optInt("episode", 0);
                    }
                    results.add(anime);
                }

                handler.post(() -> {
                    if (requestId != searchRequestId) return;
                    if (!append) {
                        clearAnimeResults();
                        searchResultsContainer.addView(
                            label("🔎 HASIL: " + keyword, 16, Color.WHITE)
                        );
                    }
                    if (results.isEmpty()) {
                        searchResultsContainer.addView(label("Anime tidak ditemukan.", 14, Color.LTGRAY));
                    } else {
                        for (Anime a : results) addCard(a, searchResultsContainer);
                        if (next) {
                            TextView more = label("⬇ MUAT HASIL LAINNYA", 14, Color.WHITE);
                            more.setGravity(Gravity.CENTER);
                            more.setPadding(20, 18, 20, 18);
                            more.setBackgroundColor(panel);
                            more.setOnClickListener(v ->
                                searchAnimeOnline(keyword, page + 1, requestId, true)
                            );
                            searchResultsContainer.addView(more);
                        }
                    }
                });

            } catch (Exception e) {
                handler.post(() -> {
                    if (requestId != searchRequestId) return;
                    clearAnimeResults();
                    heading("Pencarian gagal");
                    searchResultsContainer.addView(label(
                        "Periksa koneksi internet lalu coba lagi.",
                        14, Color.LTGRAY
                    ));
                });
            } finally {
                if (c != null) c.disconnect();
            }
        }).start();
    }

    void applyPressEffect(View view) {
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate()
                    .scaleX(0.96f)
                    .scaleY(0.96f)
                    .setDuration(100)
                    .start();
            } else if (
                event.getAction() == android.view.MotionEvent.ACTION_UP ||
                event.getAction() == android.view.MotionEvent.ACTION_CANCEL
            ) {
                v.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(260)
                    .setInterpolator(
                        new android.view.animation.OvershootInterpolator(2f)
                    )
                    .start();
            }
            return false;
        });
    }

    void addCard(Anime a) {
        addCard(a, content);
    }

    void addCard(Anime a, LinearLayout destination) {
        LinearLayout card=new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(10,10,10,10);
        card.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(
                Color.argb(75, 220, 180, 255)
            ),
            shape(panel, 16),
            shape(Color.WHITE, 16)
        ));
        applyPressEffect(card);

        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.bottomMargin=10;
        destination.addView(card,cp);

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

    void loadImage(String address, ImageView target) {
        if (address == null || address.trim().isEmpty()) return;

        new Thread(() -> {
            java.net.HttpURLConnection connection = null;
            try {
                URL url = new URL(address);
                connection = (java.net.HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("User-Agent", "SAILNIME/1.0");
                connection.connect();

                if (connection.getResponseCode() != 200) return;

                Bitmap bitmap;
                try (java.io.InputStream stream = connection.getInputStream()) {
                    bitmap = BitmapFactory.decodeStream(stream);
                }

                if (bitmap != null) {
                    handler.post(() -> {
                        if (!isFinishing() && address.equals(target.getTag())) {
                            target.setImageBitmap(bitmap);
                        }
                    });
                }
            } catch (Exception e) {
                android.util.Log.e("SAILNIME_IMAGE",
                    "Gagal memuat gambar: " + address, e);
            } finally {
                if (connection != null) connection.disconnect();
            }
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

        heading("▶ CONTINUE WATCHING");
        TextView episodeHint = label(
            "Simpan episode terakhir yang sudah kamu tonton.",
            12, Color.LTGRAY);
        content.addView(episodeHint);

        EditText episodeInput = new EditText(this);
        episodeInput.setSingleLine(true);
        episodeInput.setInputType(2);
        episodeInput.setHint("Nomor episode");
        episodeInput.setHintTextColor(Color.LTGRAY);
        episodeInput.setTextColor(Color.WHITE);
        episodeInput.setBackground(shape(panel, 12));
        Integer savedEpisode = continueWatching.get(a.title);
        episodeInput.setText(savedEpisode == null ? "" : String.valueOf(savedEpisode));
        content.addView(episodeInput);

        Button saveEpisode = styledButton();
        saveEpisode.setText("SIMPAN EPISODE TERAKHIR");
        content.addView(saveEpisode);
        saveEpisode.setOnClickListener(v -> {
            try {
                int ep = Integer.parseInt(episodeInput.getText().toString().trim());
                if (ep < 1) throw new NumberFormatException();
                continueWatching.put(a.title, ep);
                saveContinueWatching();
                Toast.makeText(this, "Episode tersimpan!", Toast.LENGTH_SHORT).show();
                showDetail(a);
            } catch (Exception e) {
                Toast.makeText(this, "Masukkan nomor episode yang valid.", Toast.LENGTH_SHORT).show();
            }
        });

        heading("▶ ANIME PLAYER");

        Button playEpisode = styledButton();
        playEpisode.setText("▶  PUTAR EPISODE");
        playEpisode.setTextColor(Color.WHITE);
        playEpisode.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(110, 55, 155)
            )
        );

        content.addView(playEpisode);

        playEpisode.setOnClickListener(v -> {
            try {
                int ep = Integer.parseInt(
                    episodeInput.getText().toString().trim()
                );
                if (ep < 1) throw new NumberFormatException();

                continueWatching.put(a.title, ep);
                saveContinueWatching();
                playBackendEpisode(a, ep);

            } catch (Exception e) {
                Toast.makeText(
                    MainActivity.this,
                    "Masukkan nomor episode yang valid.",
                    Toast.LENGTH_SHORT
                ).show();
            }
        });

        heading("📺 DAFTAR EPISODE");

        TextView episodeListHint = label(
            "Mengambil episode dari server SAILNIME...",
            12, Color.LTGRAY
        );
        content.addView(episodeListHint);

        LinearLayout backendEpisodeList = new LinearLayout(this);
        backendEpisodeList.setOrientation(LinearLayout.VERTICAL);
        content.addView(backendEpisodeList);

        loadBackendEpisodes(a, episodeInput, backendEpisodeList, episodeListHint);

        Button bookmark = styledButton();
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
    }


    JSONObject getCreatorJson(String path) throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(CREATOR_API + path);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);

            int code = connection.getResponseCode();
            InputStream stream = code >= 200 && code < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

            String response = readCreatorResponse(stream);
            if (code < 200 || code >= 300) {
                throw new Exception(response);
            }
            return new JSONObject(response);
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    String findBackendAnimeId(String title) throws Exception {
        JSONObject result = getCreatorJson("/api/anime");
        JSONArray animeList = result.optJSONArray("data");
        if (animeList == null) return null;

        String wanted = title.trim().toLowerCase(Locale.ROOT);

        for (int i = 0; i < animeList.length(); i++) {
            JSONObject item = animeList.getJSONObject(i);
            String backendTitle = item.optString("title", "")
                .trim().toLowerCase(Locale.ROOT);

            if (wanted.equals(backendTitle)) {
                return item.optString("id", null);
            }
        }
        return null;
    }

    void loadBackendEpisodes(
        Anime anime,
        EditText episodeInput,
        LinearLayout episodeList,
        TextView hint
    ) {
        new Thread(() -> {
            try {
                String animeId = findBackendAnimeId(anime.title);

                if (animeId == null) {
                    runOnUiThread(() ->
                        hint.setText("Anime ini belum tersedia di Creator Studio.")
                    );
                    return;
                }

                JSONObject result = getCreatorJson(
                    "/api/anime/" + animeId + "/episodes"
                );
                JSONArray episodes = result.optJSONArray("data");

                runOnUiThread(() -> {
                    episodeList.removeAllViews();

                    if (episodes == null || episodes.length() == 0) {
                        hint.setText("Belum ada episode yang diunggah.");
                        return;
                    }

                    hint.setText(episodes.length() + " episode tersedia.");

                    for (int i = 0; i < episodes.length(); i++) {
                        JSONObject item = episodes.optJSONObject(i);
                        if (item == null) continue;

                        int number = item.optInt("number", 0);
                        String title = item.optString("title", "Episode " + number);

                        if (number < 1) continue;

                        Button button = styledButton();
                        button.setText(
                            "EPISODE " + number + "  •  " + title + "   ▶"
                        );
                        button.setTextColor(Color.WHITE);
                        button.setBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                Color.rgb(48, 34, 68)
                            )
                        );

                        LinearLayout.LayoutParams params =
                            new LinearLayout.LayoutParams(-1, -2);
                        params.topMargin = 5;
                        episodeList.addView(button, params);

                        button.setOnClickListener(v -> {
                            episodeInput.setText(String.valueOf(number));
                            Toast.makeText(
                                MainActivity.this,
                                "Episode " + number + " dipilih.",
                                Toast.LENGTH_SHORT
                            ).show();
                        });
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                    hint.setText("Gagal mengambil episode: " + e.getMessage())
                );
            }
        }).start();
    }

    void playBackendEpisode(Anime anime, int episodeNumber) {
        Toast.makeText(
            this, "Mengambil sumber video...", Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {
            try {
                String animeId = findBackendAnimeId(anime.title);
                if (animeId == null) {
                    throw new Exception("Anime belum tersedia di Creator Studio.");
                }

                JSONObject result = getCreatorJson(
                    "/api/anime/" + animeId + "/episodes"
                );
                JSONArray episodes = result.optJSONArray("data");

                JSONObject selected = null;
                if (episodes != null) {
                    for (int i = 0; i < episodes.length(); i++) {
                        JSONObject item = episodes.optJSONObject(i);
                        if (item != null &&
                            item.optInt("number", -1) == episodeNumber) {
                            selected = item;
                            break;
                        }
                    }
                }

                if (selected == null) {
                    throw new Exception("Episode belum diunggah.");
                }

                String videoUrl = selected.optString("video_url", "");
                if (videoUrl.trim().isEmpty() || videoUrl.equals("null")) {
                    throw new Exception("Sumber video episode belum tersedia.");
                }

                if (!videoUrl.startsWith("http://") &&
                    !videoUrl.startsWith("https://")) {
                    if (videoUrl.startsWith("/")) {
                        videoUrl = CREATOR_API + videoUrl;
                    } else {
                        videoUrl = CREATOR_API + "/videos/" + videoUrl;
                    }
                }

                final String finalVideoUrl = videoUrl;

                runOnUiThread(() -> {
                    Intent intent = new Intent(
                        MainActivity.this, PlayerActivity.class
                    );
                    intent.putExtra("anime_title", anime.title);
                    intent.putExtra("episode", episodeNumber);
                    intent.putExtra("video_url", finalVideoUrl);
                    startActivity(intent);
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                    Toast.makeText(
                        MainActivity.this,
                        "Gagal memutar: " + e.getMessage(),
                        Toast.LENGTH_LONG
                    ).show()
                );
            }
        }).start();
    }

    void saveContinueWatching() {
        HashSet<String> items = new HashSet<>();
        for (String title : continueWatching.keySet()) {
            items.add(title + "\t" + continueWatching.get(title));
        }
        getPreferences(0).edit()
            .putStringSet("continueWatching", items)
            .apply();
    }

    void renderContinueWatching() {
        if (continueWatchingContainer == null) return;
        continueWatchingContainer.removeAllViews();

        if (continueWatching.isEmpty()) {
            continueWatchingContainer.addView(label(
                "Belum ada anime yang ditonton.",
                12, Color.LTGRAY));
            return;
        }

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(row);
        continueWatchingContainer.addView(scroll);

        for (String title : new ArrayList<>(continueWatching.keySet())) {
            Anime found = null;
            for (Anime a : catalog) {
                if (a.title.equals(title)) {
                    found = a;
                    break;
                }
            }
            if (found == null) continue;

            final Anime anime = found;
            int episode = continueWatching.get(title);

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(7, 7, 10, 7);
            item.setBackground(shape(panel, 16));

            LinearLayout.LayoutParams itemParams =
                new LinearLayout.LayoutParams(220, 88);
            itemParams.setMargins(0, 0, 10, 0);
            row.addView(item, itemParams);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackground(shape(Color.DKGRAY, 9));
            item.addView(poster,
                new LinearLayout.LayoutParams(56, 74));
            loadImage(anime.image, poster);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(1);
            info.setPadding(10, 0, 0, 0);
            item.addView(info,
                new LinearLayout.LayoutParams(0, -2, 1));

            TextView animeTitle = label(title, 12, Color.WHITE);
            animeTitle.setMaxLines(2);
            info.addView(animeTitle);
            info.addView(label("Episode " + episode, 11, Color.LTGRAY));

            item.setOnClickListener(v -> showDetail(anime));
        }
    }

    void showList(String title,HashSet<String> names) {
        start(title);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(0, 4, 0, 15);

        TextView headingText = label(title.toUpperCase(), 20, Color.WHITE);
        headingText.setTypeface(null, 1);
        top.addView(headingText, new LinearLayout.LayoutParams(0, -2, 1));

        top.addView(label(names.size() + " ANIME", 11, purple));
        content.addView(top);

        java.util.ArrayList<Anime> results = new java.util.ArrayList<>();
        for (String name : names) {
            for (Anime a : catalog) {
                if (a.title.equals(name)) {
                    results.add(a);
                    break;
                }
            }
        }

        if (results.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(1);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(15, 55, 15, 55);

            TextView symbol = label("✦", 38, purple);
            symbol.setGravity(Gravity.CENTER);
            empty.addView(symbol);

            TextView message = label(
                "Belum ada anime di sini", 15, Color.WHITE
            );
            message.setGravity(Gravity.CENTER);
            message.setPadding(0, 12, 0, 5);
            empty.addView(message);

            TextView hint = label(
                "Anime yang kamu simpan akan muncul di halaman ini.",
                12, Color.LTGRAY
            );
            hint.setGravity(Gravity.CENTER);
            empty.addView(hint);

            content.addView(empty);
            return;
        }

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int sidePadding = (int)(32 * getResources().getDisplayMetrics().density);
        int gap = (int)(10 * getResources().getDisplayMetrics().density);
        int cellWidth = (screenWidth - sidePadding - gap * 2) / 3;
        int posterHeight = (int)(cellWidth * 1.42f);

        LinearLayout row = null;

        for (int i = 0; i < results.size(); i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.TOP);
                LinearLayout.LayoutParams rp =
                    new LinearLayout.LayoutParams(-1, -2);
                rp.bottomMargin = 15;
                content.addView(row, rp);
            }

            Anime a = results.get(i);

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(1);
            item.setPadding(0, 0, 0, 3);

            LinearLayout.LayoutParams ip =
                new LinearLayout.LayoutParams(0, -2, 1);
            ip.setMargins(0, 0, gap, 0);
            row.addView(item, ip);

            FrameLayout posterFrame = new FrameLayout(this);
            posterFrame.setBackground(shape(
                Color.rgb(37, 39, 47), 12
            ));
            posterFrame.setClipToOutline(true);
            item.addView(posterFrame,
                new LinearLayout.LayoutParams(-1, posterHeight));

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setTag(a.image);
            posterFrame.addView(poster,
                new FrameLayout.LayoutParams(-1, -1));
            loadImage(a.image, poster);

            TextView score = label(
                "★ " + a.score, 10, Color.rgb(245, 205, 85)
            );
            score.setPadding(6, 4, 6, 4);
            score.setBackground(shape(
                Color.argb(210, 15, 16, 20), 7
            ));
            FrameLayout.LayoutParams scoreParams =
                new FrameLayout.LayoutParams(
                    -2, -2, Gravity.BOTTOM | Gravity.LEFT
                );
            scoreParams.setMargins(6, 0, 0, 6);
            posterFrame.addView(score, scoreParams);

            TextView name = label(a.title, 12, Color.WHITE);
            name.setTypeface(null, 1);
            name.setMaxLines(2);
            name.setPadding(1, 7, 1, 2);
            item.addView(name);

            TextView eps = label(
                a.episodes + " Episodes", 10, Color.LTGRAY
            );
            item.addView(eps);

            item.setOnClickListener(v -> showDetail(a));
        }

        if (row != null) {
            int remainder = results.size() % 3;
            if (remainder != 0) {
                for (int i = remainder; i < 3; i++) {
                    View spacer = new View(this);
                    row.addView(spacer,
                        new LinearLayout.LayoutParams(0, 1, 1));
                }
            }
        }
    }

    void historyScreen() {
        start("Riwayat Tontonan");
        heading("RECENTLY WATCHED");

        TextView count = label(
            history.size() + " anime dalam riwayat",
            12, Color.LTGRAY
        );
        content.addView(count);

        if (history.isEmpty()) {
            content.addView(label(
                "Riwayat tontonan masih kosong.",
                13, Color.LTGRAY
            ));
            return;
        }

        for (String title : history) {
            Anime found = null;
            for (Anime a : catalog) {
                if (a.title.equals(title)) {
                    found = a;
                    break;
                }
            }
            if (found == null) continue;

            final Anime anime = found;
            Integer episode = continueWatching.get(title);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(10, 10, 12, 10);
            card.setBackground(shape(
                Color.rgb(32, 34, 41), 16
            ));

            LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(-1, -2);
            cp.bottomMargin = 11;
            content.addView(card, cp);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackground(shape(Color.DKGRAY, 10));
            poster.setClipToOutline(true);
            card.addView(poster,
                new LinearLayout.LayoutParams(82, 112));
            poster.setTag(anime.image);
            loadImage(anime.image, poster);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(1);
            info.setPadding(12, 0, 0, 0);
            card.addView(info,
                new LinearLayout.LayoutParams(0, -2, 1));

            TextView name = label(title, 14, Color.WHITE);
            name.setTypeface(null, 1);
            name.setMaxLines(2);
            info.addView(name);

            info.addView(label(
                episode == null
                    ? "Episode belum disimpan"
                    : "Episode " + episode,
                11, purple
            ));

            int totalEpisodes = 0;
            try {
                totalEpisodes = Integer.parseInt(anime.episodes);
            } catch (Exception ignored) {}

            info.addView(label(
                totalEpisodes > 0
                    ? totalEpisodes + " total episode"
                    : "Jumlah episode belum diketahui",
                10, Color.LTGRAY
            ));

            if (episode != null && totalEpisodes > 0) {
                int progress = Math.min(
                    100, episode * 100 / totalEpisodes
                );

                ProgressBar bar = new ProgressBar(
                    this, null,
                    android.R.attr.progressBarStyleHorizontal
                );
                bar.setMax(100);
                bar.setProgress(progress);
                bar.setProgressTintList(
                    android.content.res.ColorStateList.valueOf(purple)
                );
                bar.setProgressBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                        Color.rgb(65, 66, 74)
                    )
                );

                LinearLayout.LayoutParams bp =
                    new LinearLayout.LayoutParams(-1, 7);
                bp.topMargin = 12;
                info.addView(bar, bp);

                info.addView(label(
                    progress + "%", 10, Color.LTGRAY
                ));
            }

            card.setOnClickListener(v -> showDetail(anime));
        }
    }

    void save() {
        getPreferences(0).edit()
            .putStringSet("bookmarks", new HashSet<>(bookmarks))
            .putStringSet("history", new HashSet<>(history))
            .putStringSet("following", new HashSet<>(following))
            .apply();

        saveContinueWatching();
    }

    void statisticsScreen() {
        start("Statistik Aktivitas");

        heading("STATISTIK MENONTON");

        String[] titles = {
            "Anime Favorit", "Anime Diikuti",
            "Riwayat Tontonan", "Total XP"
        };
        String[] values = {
            String.valueOf(bookmarks.size()),
            String.valueOf(following.size()),
            String.valueOf(history.size()),
            String.valueOf(getPreferences(0).getInt("profile_xp", 0))
        };

        for (int i = 0; i < titles.length; i++) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(1);
            card.setPadding(18, 17, 18, 17);
            card.setBackground(shape(
                Color.rgb(31, 33, 42), 18
            ));

            TextView title = label(titles[i], 14, Color.LTGRAY);
            card.addView(title);

            TextView value = label(values[i], 27, Color.WHITE);
            value.setTypeface(null, 1);
            value.setPadding(0, 6, 0, 0);
            card.addView(value);

            LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(-1, -2);
            cp.setMargins(0, 5, 0, 10);
            content.addView(card, cp);
        }
    }

    void subscribedScreen() {
        showList("Subscribed", following);
    }

    void navigate(String name) {
        if (name.equals("Home")) {
            home();
        } else if (name.equals("Jadwal")) {
            start("Jadwal Tayang");
            showWeeklySchedule();
        } else if (name.equals("Subscribed")) {
            subscribedScreen();
        } else if (name.equals("History")) {
            historyScreen();
        } else if (name.equals("Statistics")) {
            statisticsScreen();
        } else if (name.equals("Explore")) {
            start("Explore Anime");
            heading("Discover");
            showCatalog();
        } else if (name.equals("Bookmark")) {
            showList("Favorit", bookmarks);
        } else if (name.equals("Account")) {
            accountScreen();
        }

        if (root != null) {
            root.setAlpha(0.75f);
            root.animate().alpha(1f).setDuration(180).start();
        }
    }

}
