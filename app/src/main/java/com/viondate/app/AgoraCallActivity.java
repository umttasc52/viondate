package com.viondate.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.OutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.Bundle;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;


import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import io.agora.rtc2.ChannelMediaOptions;
import io.agora.rtc2.Constants;
import io.agora.rtc2.IRtcEngineEventHandler;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.RtcEngineConfig;
import io.agora.rtc2.video.VideoCanvas;

public class AgoraCallActivity extends Activity {
    private static final int REQUEST_MEDIA_PERMISSIONS = 7401;
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private long matchId;
    private String genderFilter = "any";
    private Button skipButton, endButton;
    private boolean controlsUnlocked = false;
    private int remoteUid = 0;
    private long callStartedAt;
    private TextView timerText;
    private final Runnable unlockControls = () -> {
        controlsUnlocked = true;
        skipButton.setEnabled(true);
        endButton.setEnabled(true);
    };
    private final Runnable videoUpgrade = () -> enableVideoAfterThirtySeconds();
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            if (!joined || isFinishing()) return;
            long seconds = Math.max(0, (System.currentTimeMillis() - callStartedAt) / 1000);
            timerText.setText(String.format(java.util.Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60));
            timerHandler.postDelayed(this, 1000);
        }
    };
    private final Runnable peerCheck = new Runnable() {
        @Override public void run() {
            if (!joined || isFinishing()) return;
            checkPeerCall();
            timerHandler.postDelayed(this, 2500);
        }
    };
    private final Runnable callHeartbeat = new Runnable() {
        @Override public void run() {
            if (joined || isFinishing() || matchId < 1) return;
            sendCallHeartbeat();
            timerHandler.postDelayed(this, 8000);
        }
    };

    private RtcEngine rtcEngine;
    private FrameLayout remoteContainer;
    private FrameLayout localContainer;
    private TextView statusText;
    private Button muteButton;
    private Button videoButton;
    private boolean joined = false;
    private boolean muted = false;
    private boolean peerCheckInProgress = false;
    private boolean queueActionInProgress = false;
    private boolean heartbeatInProgress = false;
    private boolean videoEnabled = true;
    private String appId;
    private String channelName;
    private String rtcToken;
    private int localUid;

    public static void start(Activity activity, String appId, String channelName, String token, int uid, boolean videoEnabled) {
        Intent intent = new Intent(activity, AgoraCallActivity.class);
        intent.putExtra(Config.EXTRA_CALL_APP_ID, appId);
        intent.putExtra(Config.EXTRA_CALL_CHANNEL, channelName);
        intent.putExtra(Config.EXTRA_CALL_TOKEN, token);
        intent.putExtra(Config.EXTRA_CALL_UID, uid);
        intent.putExtra(Config.EXTRA_CALL_VIDEO_ENABLED, videoEnabled);
        activity.startActivity(intent);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        matchId = getIntent().getLongExtra(Config.EXTRA_CALL_MATCH_ID, 0);
        genderFilter = getIntent().getStringExtra("gender_filter"); if(genderFilter==null)genderFilter="any";
        appId = getIntent().getStringExtra(Config.EXTRA_CALL_APP_ID);
        channelName = getIntent().getStringExtra(Config.EXTRA_CALL_CHANNEL);
        rtcToken = getIntent().getStringExtra(Config.EXTRA_CALL_TOKEN);
        localUid = getIntent().getIntExtra(Config.EXTRA_CALL_UID, 0);
        videoEnabled = getIntent().getBooleanExtra(Config.EXTRA_CALL_VIDEO_ENABLED, true);

        buildCallUi();
        if (channelName == null || channelName.trim().isEmpty()) {
            showError("Görüşme kanalı belirtilmedi.");
            return;
        }
        if (appId == null || !appId.matches("[a-fA-F0-9]{32}")) {
            showError("Agora App ID henüz Config.java dosyasına eklenmedi.");
            return;
        }
        if (Config.AGORA_TOKEN_REQUIRED && (rtcToken == null || rtcToken.trim().isEmpty())) {
            showError("Güvenli görüşme token'ı alınamadı.");
            return;
        }
        if (matchId > 0) timerHandler.post(callHeartbeat);
        if (hasMediaPermissions()) initializeAndJoin();
        else requestMediaPermissions();
    }

    private void buildCallUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(12, 10, 22));
        root.setPadding(dp(16), dp(16), dp(16), dp(16));
        final int baseLeft = root.getPaddingLeft();
        final int baseTop = root.getPaddingTop();
        final int baseRight = root.getPaddingRight();
        final int baseBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(baseLeft + bars.left, baseTop + bars.top,
                    baseRight + bars.right, baseBottom + bars.bottom);
            return windowInsets;
        });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER);
        statusText = new TextView(this);
        statusText.setText(getString(R.string.call_connecting));
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(18);
        statusText.setGravity(Gravity.CENTER);
        header.addView(statusText);
        timerText = new TextView(this);
        timerText.setText("00:00");
        timerText.setTextColor(Color.LTGRAY);
        timerText.setTextSize(15);
        header.addView(timerText);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(64)));

        remoteContainer = new FrameLayout(this);
        remoteContainer.setBackgroundColor(Color.rgb(35, 30, 48));
        LinearLayout.LayoutParams remoteParams = new LinearLayout.LayoutParams(-1, 0, 3f);
        remoteParams.bottomMargin = dp(10);
        root.addView(remoteContainer, remoteParams);

        localContainer = new FrameLayout(this);
        localContainer.setBackgroundColor(Color.rgb(25, 22, 36));
        LinearLayout.LayoutParams localParams = new LinearLayout.LayoutParams(dp(112), dp(156));
        localParams.gravity = Gravity.END;
        root.addView(localContainer, localParams);

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(0, dp(16), 0, dp(8));

        muteButton = controlButton(getString(R.string.call_mute));
        muteButton.setOnClickListener(v -> toggleMute());
        controls.addView(muteButton, new LinearLayout.LayoutParams(0, dp(52), 1f));

        videoButton = controlButton(getString(R.string.call_video_wait));
        videoButton.setEnabled(false);
        controls.addView(videoButton, new LinearLayout.LayoutParams(0, dp(52), 1f));

        skipButton = controlButton(getString(R.string.call_skip));
        skipButton.setEnabled(false);
        skipButton.setOnClickListener(v -> skipMatch());
        controls.addView(skipButton, new LinearLayout.LayoutParams(0, dp(52), 1f));

        endButton = controlButton(getString(R.string.call_end));
        endButton.setBackgroundColor(Color.rgb(170, 45, 65));
        endButton.setEnabled(false);
        endButton.setOnClickListener(v -> leaveMatch());
        controls.addView(endButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        root.addView(controls);
        setContentView(root);
    }

    private Button controlButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(11);
        button.setAllCaps(false);
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private boolean hasMediaPermissions() {
        boolean audio = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        boolean camera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        return audio && (!videoEnabled || camera);
    }

    private void requestMediaPermissions() {
        if (videoEnabled) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA},
                    REQUEST_MEDIA_PERMISSIONS);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_MEDIA_PERMISSIONS);
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_MEDIA_PERMISSIONS + 1) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                enableVideoAfterThirtySeconds();
            } else {
                videoButton.setText(getString(R.string.call_video_on));
                videoButton.setEnabled(false);
            }
            return;
        }
        if (requestCode != REQUEST_MEDIA_PERMISSIONS) return;
        if (hasMediaPermissions()) initializeAndJoin();
        else showError("Görüşme için mikrofon ve kamera izinleri gerekli.");
    }

    private void initializeAndJoin() {
        try {
            RtcEngineConfig config = new RtcEngineConfig();
            config.mContext = getApplicationContext();
            config.mAppId = appId;
            config.mEventHandler = eventHandler;
            rtcEngine = RtcEngine.create(config);

            rtcEngine.setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION);
            rtcEngine.enableAudio();
            rtcEngine.setEnableSpeakerphone(true);

            ChannelMediaOptions options = new ChannelMediaOptions();
            options.channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION;
            options.clientRoleType = Constants.CLIENT_ROLE_BROADCASTER;
            options.publishMicrophoneTrack = true;
            options.autoSubscribeAudio = true;
            options.autoSubscribeVideo = true;
            options.publishCameraTrack = videoEnabled;

            if (videoEnabled) {
                rtcEngine.enableVideo();
                SurfaceView localView = new SurfaceView(this);
                localView.setZOrderMediaOverlay(true);
                localContainer.addView(localView);
                rtcEngine.setupLocalVideo(new VideoCanvas(localView, VideoCanvas.RENDER_MODE_HIDDEN, 0));
                rtcEngine.startPreview();
            }

            int result = rtcEngine.joinChannel(
                    rtcToken == null || rtcToken.trim().isEmpty() ? null : rtcToken,
                    channelName, localUid, options);
            if (result != 0) showError("Agora kanalına katılma başlatılamadı: " + result);
            else statusText.setText("Kanala bağlanıyor…");
        } catch (Exception error) {
            showError("Agora başlatılamadı: " + error.getMessage());
        }
    }

    private final IRtcEngineEventHandler eventHandler = new IRtcEngineEventHandler() {
        @Override public void onJoinChannelSuccess(String channel, int uid, int elapsed) {
            runOnUiThread(() -> {
                joined = true;
                timerHandler.removeCallbacks(callHeartbeat);
                callStartedAt = System.currentTimeMillis();
                statusText.setText(getString(R.string.call_started));
                timerHandler.postDelayed(unlockControls, 7000);
                timerHandler.postDelayed(videoUpgrade, 30000);
                timerHandler.post(clockTick);
                timerHandler.postDelayed(peerCheck, 2500);
            });
        }

        @Override public void onUserJoined(int uid, int elapsed) {
            runOnUiThread(() -> {
                remoteUid = uid;
                if (!videoEnabled || rtcEngine == null) return;
                remoteContainer.removeAllViews();
                SurfaceView remoteView = new SurfaceView(AgoraCallActivity.this);
                remoteContainer.addView(remoteView);
                rtcEngine.setupRemoteVideo(new VideoCanvas(remoteView, VideoCanvas.RENDER_MODE_HIDDEN, uid));
                statusText.setText("Karşı taraf bağlandı");
            });
        }

        @Override public void onUserOffline(int uid, int reason) {
            runOnUiThread(() -> {
                remoteContainer.removeAllViews();
                statusText.setText(getString(R.string.call_peer_left));
                queueAction("leave", AgoraCallActivity.this::finishCallAndReturnHome);
            });
        }

        @Override public void onError(int err) {
            runOnUiThread(() -> statusText.setText("Görüşme hatası: " + err));
        }
    };

    private void enableVideoAfterThirtySeconds() {
        if (isFinishing() || rtcEngine == null) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_MEDIA_PERMISSIONS + 1);
            return;
        }
        videoEnabled = true; rtcEngine.enableVideo(); rtcEngine.muteLocalVideoStream(false);
        SurfaceView local = new SurfaceView(this); local.setZOrderMediaOverlay(true); localContainer.removeAllViews(); localContainer.addView(local);
        rtcEngine.setupLocalVideo(new VideoCanvas(local, VideoCanvas.RENDER_MODE_HIDDEN, 0)); rtcEngine.startPreview();
        videoButton.setText(getString(R.string.call_video_off));
        videoButton.setEnabled(true);
        videoButton.setOnClickListener(v -> toggleVideo());
        attachRemoteVideo(); statusText.setText(getString(R.string.call_video_started));
    }
    private void attachRemoteVideo() {
        if (rtcEngine == null || remoteUid == 0 || !videoEnabled) return;
        remoteContainer.removeAllViews(); SurfaceView remote = new SurfaceView(this); remoteContainer.addView(remote);
        rtcEngine.setupRemoteVideo(new VideoCanvas(remote, VideoCanvas.RENDER_MODE_HIDDEN, remoteUid));
    }
    private void queueAction(String mode, Runnable done) {
        if (queueActionInProgress || isFinishing()) return;
        queueActionInProgress = true;
        NETWORK.execute(() -> {
            HttpURLConnection c = null;
            boolean success = false;
            try {
                c = (HttpURLConnection) new URL(Config.apiAction("match-queue")).openConnection();
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                c.setReadTimeout(Config.READ_TIMEOUT_MS);
                c.setRequestProperty("Authorization", "Bearer " + AuthSession.token(this));
                c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                JSONObject payload = new JSONObject().put("mode", mode).put("match_id", matchId);
                try (OutputStream out = c.getOutputStream()) {
                    out.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }
                int status = c.getResponseCode();
                InputStream input = status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream();
                if (input != null) {
                    StringBuilder raw = new StringBuilder();
                    try (java.io.BufferedReader reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(input, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) raw.append(line);
                    }
                    success = status >= 200 && status < 300 && new JSONObject(raw.toString()).optBoolean("ok");
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
            final boolean completed = success;
            runOnUiThread(() -> {
                queueActionInProgress = false;
                if (isFinishing()) return;
                if (completed) {
                    done.run();
                } else {
                    controlsUnlocked = true;
                    showError("Görüşme sunucuda sonlandırılamadı. Bağlantıyı kontrol edip tekrar deneyin.");
                }
            });
        });
    }
    private void skipMatch() {
        if (!controlsUnlocked || queueActionInProgress) return;
        controlsUnlocked = false;
        queueAction("skip", () -> {
            timerHandler.removeCallbacksAndMessages(null);
            finish();
            Intent i = new Intent(this, MatchActivity.class);
            i.putExtra("gender_filter", genderFilter);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        });
    }

    private void leaveMatch() {
        if (!controlsUnlocked || queueActionInProgress) return;
        controlsUnlocked = false;
        queueAction("leave", this::finishCallAndReturnHome);
    }

    private void finishCallAndReturnHome() {
        timerHandler.removeCallbacksAndMessages(null);
        finish();
        Intent home = new Intent(this, HomeActivity.class);
        home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(home);
    }

    private void checkPeerCall() {
        if (peerCheckInProgress || queueActionInProgress || isFinishing()) return;
        peerCheckInProgress = true;
        NETWORK.execute(() -> {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(Config.apiAction("match-queue")).openConnection();
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setConnectTimeout(5000);
                c.setReadTimeout(5000);
                c.setRequestProperty("Authorization", "Bearer " + AuthSession.token(this));
                c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] body = new JSONObject().put("mode", "call-status").put("match_id", matchId).toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream out = c.getOutputStream()) { out.write(body); }
                int code = c.getResponseCode();
                InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
                if (in == null) return;
                StringBuilder response = new StringBuilder();
                try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                }
                JSONObject json = new JSONObject(response.toString());
                if (!json.optBoolean("ok") || !"matched".equals(json.optString("state")) || json.optLong("match_id", 0) != matchId) {
                    runOnUiThread(() -> {
                        if (!isFinishing()) {
                            statusText.setText(getString(R.string.call_peer_ended));
                            finishCallAndReturnHome();
                        }
                    });
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
                runOnUiThread(() -> peerCheckInProgress = false);
            }
        });
    }

    private void sendCallHeartbeat() {
        if (heartbeatInProgress || matchId < 1 || isFinishing()) return;
        heartbeatInProgress = true;
        NETWORK.execute(() -> {
            HttpURLConnection c = null;
            boolean active = false;
            boolean validResponse = false;
            try {
                c = (HttpURLConnection) new URL(Config.apiAction("match-queue")).openConnection();
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setConnectTimeout(5000);
                c.setReadTimeout(5000);
                c.setRequestProperty("Authorization", "Bearer " + AuthSession.token(this));
                c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] body = new JSONObject().put("mode", "heartbeat").put("match_id", matchId).toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream out = c.getOutputStream()) { out.write(body); }
                int code = c.getResponseCode();
                InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
                if (in != null) {
                    StringBuilder response = new StringBuilder();
                    try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) response.append(line);
                    }
                    JSONObject json = new JSONObject(response.toString());
                    validResponse = code >= 200 && code < 300 && json.optBoolean("ok");
                    active = validResponse && "matched".equals(json.optString("state"));
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
                final boolean stillActive = active;
                final boolean responseOk = validResponse;
                runOnUiThread(() -> {
                    heartbeatInProgress = false;
                    if (responseOk && !stillActive && !isFinishing() && !joined) {
                        statusText.setText(getString(R.string.call_peer_ended));
                        finishCallAndReturnHome();
                    }
                });
            }
        });
    }

    @Override public void onBackPressed() {
        if (queueActionInProgress || isFinishing()) return;
        controlsUnlocked = false;
        queueAction("leave", this::finishCallAndReturnHome);
    }

    private void toggleMute() {
        muted = !muted;
        if (rtcEngine != null) rtcEngine.muteLocalAudioStream(muted);
        muteButton.setText(muted ? getString(R.string.call_unmute) : getString(R.string.call_mute));
    }

    private void toggleVideo() {
        videoEnabled = !videoEnabled;
        if (rtcEngine != null) {
            rtcEngine.muteLocalVideoStream(!videoEnabled);
            if (videoEnabled) rtcEngine.startPreview();
            else rtcEngine.stopPreview();
        }
        localContainer.setVisibility(videoEnabled ? View.VISIBLE : View.INVISIBLE);
        videoButton.setText(videoEnabled ? getString(R.string.call_video_off) : getString(R.string.call_video_on));
    }

    private void showError(String message) {
        if (statusText != null) statusText.setText(message);
        if (!isFinishing()) ViondateOverlay.showMessage(this, getString(R.string.notice_title), message, getString(R.string.ok_button), null);
    }

    @Override protected void onDestroy() {
        timerHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
        if (rtcEngine != null) {
            if (joined) rtcEngine.leaveChannel();
            RtcEngine.destroy();
            rtcEngine = null;
        }
    }
}
