package com.viondate.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "viondate_preferences";
    private static final String TERMS_URL_KEY = "terms_url";
    private static final String PRIVACY_URL_KEY = "privacy_url";
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(Bundle savedInstanceState) {
        applyEnglishLocale();
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        getWindow().getDecorView().setSystemUiVisibility(0);
        if (!hasValidatedInternet()) {
            startActivity(new Intent(this, OfflineActivity.class));
            finish();
            return;
        }
        if (AuthSession.hasToken(this)) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        SystemBarInsets.apply(this);
        Button startButton = findViewById(R.id.startButton);
        Button loginButton = findViewById(R.id.loginButton);
        TextView termsLink = findViewById(R.id.termsLink);
        TextView privacyLink = findViewById(R.id.privacyLink);
        termsLink.setVisibility(prefs().getString(TERMS_URL_KEY, "").isEmpty() ? View.GONE : View.VISIBLE);
        privacyLink.setVisibility(prefs().getString(PRIVACY_URL_KEY, "").isEmpty() ? View.GONE : View.VISIBLE);
        termsLink.setOnClickListener(view -> openLegalLink(TERMS_URL_KEY));
        privacyLink.setOnClickListener(view -> openLegalLink(PRIVACY_URL_KEY));
        startButton.setOnClickListener(view -> startActivity(new Intent(this, RegisterActivity.class)));
        loginButton.setOnClickListener(view -> startActivity(new Intent(this, LoginActivity.class)));
        refreshLegalLinks();
    }

    private void applyEnglishLocale() {
        Locale locale = Locale.ENGLISH;
        Locale.setDefault(locale);
        Configuration configuration = new Configuration(getResources().getConfiguration());
        configuration.setLocale(locale);
        getResources().updateConfiguration(configuration, getResources().getDisplayMetrics());
    }

    private boolean hasValidatedInternet() {
        android.net.ConnectivityManager manager = (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (manager == null) return false;
        android.net.Network network = manager.getActiveNetwork();
        if (network == null) return false;
        android.net.NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private String request(String endpoint) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(Config.API_BASE_URL + endpoint).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(Config.READ_TIMEOUT_MS);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "Viondate-Android/1.0");
        try {
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
            if (stream == null) throw new IllegalStateException("Empty API response: " + status);
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
            }
            if (status < 200 || status >= 300) throw new IllegalStateException("API returned HTTP " + status);
            return body.toString();
        } finally {
            connection.disconnect();
        }
    }

    private void refreshLegalLinks() {
        NETWORK.execute(() -> {
            try {
                JSONObject response = new JSONObject(request("?action=" + Config.ACTION_LEGAL));
                if (!response.optBoolean("ok")) return;
                String terms = response.optString("terms_url", "");
                String privacy = response.optString("privacy_url", "");
                prefs().edit().putString(TERMS_URL_KEY, terms).putString(PRIVACY_URL_KEY, privacy).apply();
                mainHandler.post(() -> {
                    TextView termsView = findViewById(R.id.termsLink);
                    TextView privacyView = findViewById(R.id.privacyLink);
                    if (termsView != null) termsView.setVisibility(terms.isEmpty() ? View.GONE : View.VISIBLE);
                    if (privacyView != null) privacyView.setVisibility(privacy.isEmpty() ? View.GONE : View.VISIBLE);
                });
            } catch (Exception ignored) {
                // Keep the last configured legal URLs available offline.
            }
        });
    }

    private void openLegalLink(String preferenceKey) {
        String url = prefs().getString(preferenceKey, "");
        if (url == null || url.trim().isEmpty()) {
            ViondateOverlay.showMessage(this, getString(R.string.notice_title), getString(R.string.legal_link_unavailable), getString(R.string.ok_button), null);
            return;
        }
        Uri uri = Uri.parse(url);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            ViondateOverlay.showMessage(this, getString(R.string.notice_title), getString(R.string.legal_link_unavailable), getString(R.string.ok_button), null);
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
            ViondateOverlay.showMessage(this, getString(R.string.notice_title), getString(R.string.legal_link_unavailable), getString(R.string.ok_button), null);
        }
    }
}
