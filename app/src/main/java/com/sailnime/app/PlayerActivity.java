package com.sailnime.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.net.Uri;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.C;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

public class PlayerActivity extends Activity {

    private ExoPlayer player;
    private PlayerView playerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        );

        String videoUrl = getIntent().getStringExtra("video_url");
        String subtitleUrl = getIntent().getStringExtra("subtitle_url");
        String title = getIntent().getStringExtra("anime_title");

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        playerView = new PlayerView(this);
        playerView.setUseController(true);
        playerView.setShowBuffering(
            PlayerView.SHOW_BUFFERING_ALWAYS
        );
        root.addView(
            playerView,
            new FrameLayout.LayoutParams(-1, -1)
        );

        setContentView(root);

        if (videoUrl == null || videoUrl.trim().isEmpty()) {
            TextView message = new TextView(this);
            message.setText(
                "Sumber video belum tersedia.\n" +
                "Pilih episode dengan sumber video yang sah."
            );
            message.setTextColor(Color.WHITE);
            message.setTextSize(16);
            message.setGravity(17);
            root.addView(
                message,
                new FrameLayout.LayoutParams(-1, -1)
            );
            return;
        }

        initializePlayer(videoUrl, subtitleUrl);
    }

    private void initializePlayer(
        String videoUrl,
        String subtitleUrl
    ) {
        try {
            player = new ExoPlayer.Builder(this).build();
            playerView.setPlayer(player);

            MediaItem.Builder itemBuilder =
                new MediaItem.Builder()
                    .setUri(Uri.parse(videoUrl));

            if (subtitleUrl != null &&
                !subtitleUrl.trim().isEmpty()) {

                MediaItem.SubtitleConfiguration subtitle =
                    new MediaItem.SubtitleConfiguration.Builder(
                        Uri.parse(subtitleUrl)
                    )
                    .setMimeType(MimeTypes.APPLICATION_SUBRIP)
                    .setLanguage("id")
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build();

                itemBuilder.setSubtitleConfigurations(
                    java.util.Collections.singletonList(subtitle)
                );
            }

            player.setMediaItem(itemBuilder.build());
            player.prepare();
            player.play();

        } catch (Exception e) {
            android.util.Log.e(
                "SAILNIME_PLAYER",
                "Gagal memulai player",
                e
            );
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        releasePlayer();
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
        if (playerView != null) {
            playerView.setPlayer(null);
        }
    }
}
