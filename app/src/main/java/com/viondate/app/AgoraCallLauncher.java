package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Requests a match-authorized Agora token from Viondate before opening the call screen. */
public final class AgoraCallLauncher {
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AgoraCallLauncher() {}

    public static void startForMatch(Activity activity, long matchId, boolean videoEnabled) { startForMatch(activity, matchId, videoEnabled, "any"); }

    public static void startForMatch(Activity activity, long matchId, boolean videoEnabled, String genderFilter) {
        if (activity == null || matchId < 1) return;
        NETWORK.execute(() -> {
            HttpURLConnection connection = null;
            String error = null;
            JSONObject response = null;
            try {
                String accessToken = AuthSession.token(activity);
                if (accessToken == null || accessToken.isEmpty()) {
                    throw new IllegalStateException("Your session has expired. Please sign in again.");
                }
                connection = (HttpURLConnection) new URL(Config.apiAction(Config.ACTION_AGORA_TOKEN)).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(Config.READ_TIMEOUT_MS);
                connection.setDoOutput(true);
                connection.setRequestProperty("Authorization", "Bearer " + accessToken);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] body = new JSONObject().put("match_id", matchId).toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream output = connection.getOutputStream()) { output.write(body); }
                int status = connection.getResponseCode();
                InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
                if (stream == null) throw new IllegalStateException("Unable to obtain a call token.");
                StringBuilder text = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) text.append(line);
                }
                response = new JSONObject(text.toString());
                if (status < 200 || status >= 300 || !response.optBoolean("ok")) {
                    String code = response.optString("error", "agora_token_unavailable");
                    error = "Unable to start the call (" + code + ").";
                }
            } catch (Exception exception) {
                error = exception.getMessage() == null ? "Unable to start the call." : exception.getMessage();
            } finally {
                if (connection != null) connection.disconnect();
            }

            final String finalError = error;
            final JSONObject tokenResponse = response;
            boolean incompleteDetails = tokenResponse == null;
            if (tokenResponse != null) {
                String returnedAppId = tokenResponse.optString("app_id", "");
                String returnedChannel = tokenResponse.optString("channel", "");
                String returnedToken = tokenResponse.optString("token", "");
                int returnedUid = tokenResponse.optInt("uid", 0);
                incompleteDetails = returnedAppId.isEmpty() || returnedChannel.isEmpty()
                        || returnedToken.isEmpty() || returnedUid < 1;
            }
            if (finalError != null || incompleteDetails) releaseMatch(activity, matchId);
            MAIN.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (finalError != null || tokenResponse == null) {
                    ViondateOverlay.showMessage(activity, activity.getString(R.string.notice_title),
                            finalError == null ? "Unable to start the call." : finalError,
                            activity.getString(R.string.ok_button), null);
                    return;
                }
                String appId = tokenResponse.optString("app_id", "");
                String channel = tokenResponse.optString("channel", "");
                String rtcToken = tokenResponse.optString("token", "");
                int uid = tokenResponse.optInt("uid", 0);
                if (appId.isEmpty() || channel.isEmpty() || rtcToken.isEmpty() || uid < 1) {
                    ViondateOverlay.showMessage(activity, activity.getString(R.string.notice_title),
                            "The call server returned incomplete connection details.",
                            activity.getString(R.string.ok_button), null);
                    return;
                }
                Intent intent = new Intent(activity, AgoraCallActivity.class);
                intent.putExtra("gender_filter", genderFilter);
                intent.putExtra(Config.EXTRA_CALL_MATCH_ID, matchId);
                intent.putExtra(Config.EXTRA_CALL_APP_ID, appId);
                intent.putExtra(Config.EXTRA_CALL_CHANNEL, channel);
                intent.putExtra(Config.EXTRA_CALL_TOKEN, rtcToken);
                intent.putExtra(Config.EXTRA_CALL_UID, uid);
                intent.putExtra(Config.EXTRA_CALL_VIDEO_ENABLED, videoEnabled);
                activity.startActivity(intent);
            });
        });
    }

    private static void releaseMatch(Activity activity, long matchId) {
        HttpURLConnection connection = null;
        try {
            String accessToken = AuthSession.token(activity);
            if (accessToken == null || accessToken.isEmpty()) return;
            connection = (HttpURLConnection) new URL(Config.apiAction("match-queue")).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + accessToken);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            byte[] body = new JSONObject().put("mode", "leave").put("match_id", matchId)
                    .toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }
            connection.getResponseCode();
        } catch (Exception ignored) {
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
