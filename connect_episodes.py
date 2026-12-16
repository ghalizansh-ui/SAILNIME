from pathlib import Path

p = Path("app/src/main/java/com/sailnime/app/MainActivity.java")
s = p.read_text()

start = s.index('        playEpisode.setOnClickListener(v -> {', s.index('void showDetail(Anime a)'))
end = s.index('        Button bookmark = styledButton();', start)

replacement = '''        playEpisode.setOnClickListener(v -> {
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

'''

s = s[:start] + replacement + s[end:]

marker = '    void saveContinueWatching() {'
idx = s.index(marker)

methods = r'''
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

'''

s = s[:idx] + methods + s[idx:]
p.write_text(s)
print("Integrasi episode backend berhasil dipasang.")
