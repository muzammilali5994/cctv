package com.cctv.cameraview;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.rtsp.RtspMediaSource;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.PlayerView;

import java.util.List;

public class MainActivity extends Activity {

    private static final long STALL_TIMEOUT_MS = 20_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private PlayerView playerView;
    private TextView status;
    private ExoPlayer player;
    private List<String[]> cams;
    private int camIndex = 0;
    private int retry = 0;
    private boolean longPressed = false;

    // stall detection
    private long lastProgressAt = 0;
    private long lastPosition = -1;

    private final Runnable hideStatus = () -> status.setVisibility(View.GONE);
    private final Runnable reconnect = this::startPlayback;
    private final Runnable watchdog = new Runnable() {
        @Override public void run() {
            if (player != null) {
                long now = SystemClock.elapsedRealtime();
                long pos = player.getCurrentPosition();
                int state = player.getPlaybackState();
                if (state == Player.STATE_READY && pos != lastPosition) {
                    lastPosition = pos;
                    lastProgressAt = now;
                } else if (now - lastProgressAt > STALL_TIMEOUT_MS) {
                    scheduleReconnect("picture ruk gayi");
                    return;
                }
            }
            handler.postDelayed(this, 3000);
        }
    };

    private final Player.Listener listener = new Player.Listener() {
        @Override public void onPlaybackStateChanged(int state) {
            if (state == Player.STATE_READY) {
                retry = 0;
                showStatus(label(), 3000);
            } else if (state == Player.STATE_ENDED) {
                scheduleReconnect("stream band");
            }
        }

        @Override public void onPlayerError(PlaybackException error) {
            scheduleReconnect(error.getErrorCodeName());
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        playerView = findViewById(R.id.player_view);
        status = findViewById(R.id.status);
        playerView.setUseController(false);
        playerView.setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT);
        playerView.setKeepContentOnPlayerReset(true);

        if (!Prefs.isConfigured(this)) openSettings();
    }

    @Override protected void onStart() {
        super.onStart();
        hideSystemUi();
        if (!Prefs.isConfigured(this)) {
            showStatus("Camera set nahi hai. Remote ka OK button lamba dabayein (Settings).", 0);
            return;
        }
        cams = Prefs.cameras(this);
        camIndex = Prefs.get(this).getInt(Prefs.LAST_CAM, 0);
        if (camIndex < 0 || camIndex >= cams.size()) camIndex = 0;
        retry = 0;
        startPlayback();
    }

    @Override protected void onStop() {
        super.onStop();
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
    }

    private String label() {
        if (cams == null || cams.isEmpty()) return "";
        return cams.get(camIndex)[0] + "   (" + (camIndex + 1) + "/" + cams.size() + ")";
    }

    private void startPlayback() {
        handler.removeCallbacks(reconnect);
        handler.removeCallbacks(watchdog);
        releasePlayer();
        if (cams == null || cams.isEmpty()) return;

        showStatus(label() + " — connect ho raha hai...", 0);

        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(1000, 4000, 500, 1000)   // low latency for live view
                .build();
        player = new ExoPlayer.Builder(this).setLoadControl(loadControl).build();
        player.addListener(listener);
        playerView.setPlayer(player);

        RtspMediaSource source = new RtspMediaSource.Factory()
                .setForceUseRtpTcp(Prefs.useTcp(this))
                .setTimeoutMs(10_000)
                .createMediaSource(MediaItem.fromUri(cams.get(camIndex)[1]));
        player.setMediaSource(source);
        player.setPlayWhenReady(true);
        player.prepare();

        lastPosition = -1;
        lastProgressAt = SystemClock.elapsedRealtime();
        handler.postDelayed(watchdog, 3000);
    }

    private void scheduleReconnect(String reason) {
        handler.removeCallbacks(watchdog);
        handler.removeCallbacks(reconnect);
        handler.post(this::releasePlayer);   // don't release inside the player's own callback
        retry++;
        long delay = Math.min(2000L * retry, 15_000L);
        showStatus(label() + "\nConnection toot gaya (" + reason + ").\n"
                + (delay / 1000) + " second mein dobara koshish... (" + retry + ")", 0);
        handler.postDelayed(reconnect, delay);
    }

    private void releasePlayer() {
        if (player != null) {
            player.removeListener(listener);
            player.release();
            player = null;
        }
    }

    private void switchCamera(int delta) {
        if (cams == null || cams.size() <= 1) {
            showStatus("Sirf ek camera set hai. Mazeed channels Settings mein daalein.", 2500);
            return;
        }
        camIndex = (camIndex + delta + cams.size()) % cams.size();
        Prefs.get(this).edit().putInt(Prefs.LAST_CAM, camIndex).apply();
        retry = 0;
        startPlayback();
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private void showStatus(String text, long autoHideMs) {
        status.setText(text);
        status.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hideStatus);
        if (autoHideMs > 0) handler.postDelayed(hideStatus, autoHideMs);
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private static boolean isOk(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER
                || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER;
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (isOk(keyCode)) {
            if (event.getRepeatCount() == 0) {
                longPressed = false;
                event.startTracking();
            }
            return true;
        }
        switch (keyCode) {
            case KeyEvent.KEYCODE_MENU:
            case KeyEvent.KEYCODE_SETTINGS:
                openSettings();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_CHANNEL_UP:
                switchCamera(+1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_CHANNEL_DOWN:
                switchCamera(-1);
                return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (isOk(keyCode)) {
            longPressed = true;
            openSettings();
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (isOk(keyCode)) {
            if (!longPressed && !event.isCanceled()) {
                if (Prefs.isConfigured(this)) {
                    showStatus(label() + "\nOK lamba dabayein = Settings · Upar/Neeche = camera badlein", 4000);
                } else {
                    openSettings();
                }
            }
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }
}
