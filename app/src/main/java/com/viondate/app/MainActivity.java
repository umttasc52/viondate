package com.viondate.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "viondate_preferences";
    private static final String LANGUAGE_KEY = "app_language";
    private static final String LANGUAGES_CACHE = "remote_languages";
    private static final String TRANSLATIONS_CACHE_PREFIX = "translations_";
    private static final String TERMS_URL_KEY = "terms_url";
    private static final String PRIVACY_URL_KEY = "privacy_url";
    private static final String API_BASE = "https://mobilprof.store/viondate/api/v1/";
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<LanguageItem> availableLanguages = new ArrayList<>();
    private JSONObject activeTranslations = new JSONObject();

    private static class LanguageItem {
        final String code;
        final String name;
        final String nativeName;
        LanguageItem(String code, String name, String nativeName) {
            this.code = code;
            this.name = name;
            this.nativeName = nativeName;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applySavedLanguage();
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        getWindow().getDecorView().setSystemUiVisibility(0);
        if (AuthSession.hasToken(this)) {\n            startActivity(new Intent(this, HomeActivity.class));\n            finish();\n            return;\n        }\n        setContentView(R.layout.activity_main);

        Button startButton = findViewById(R.id.startButton);
        Button loginButton = findViewById(R.id.loginButton);
        TextView languageButton = findViewById(R.id.languageButton);
        TextView termsLink = findViewById(R.id.termsLink);
        TextView privacyLink = findViewById(R.id.privacyLink);
        termsLink.setVisibility(prefs().getString(TERMS_URL_KEY, "").isEmpty() ? View.GONE : View.VISIBLE);
        privacyLink.setVisibility(prefs().getString(PRIVACY_URL_KEY, "").isEmpty() ? View.GONE : View.VISIBLE);

        languageButton.setOnClickListener(view -> showLanguagePicker());
        termsLink.setOnClickListener(view -> openLegalLink(TERMS_URL_KEY));
        privacyLink.setOnClickListener(view -> openLegalLink(PRIVACY_URL_KEY));
        startButton.setOnClickListener(view ->
                startActivity(new Intent(this, RegisterActivity.class)));
        loginButton.setOnClickListener(view ->
                startActivity(new Intent(this, LoginActivity.class)));

        loadCachedLanguages();
        loadCachedTranslations(getCurrentLanguage());
        applyTranslationsToWelcome();
        updateLanguageButton();
        refreshRemoteLanguages();
        refreshRemoteTranslations(getCurrentLanguage(), false);
        refreshLegalLinks();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private String getCurrentLanguage() {
        return prefs().getString(LANGUAGE_KEY, "en");
    }

    private void applySavedLanguage() {
        setAppLanguage(getCurrentLanguage());
    }

    private void setAppLanguage(String language) {
        Locale locale = Locale.forLanguageTag(language);
        Locale.setDefault(locale);
        Configuration configuration = new Configuration(getResources().getConfiguration());
        configuration.setLocale(locale);
        getResources().updateConfiguration(configuration, getResources().getDisplayMetrics());
    }

    private String request(String endpoint) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(API_BASE + endpoint).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "Viondate-Android/1.0");
        try {
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            if (stream == null) throw new IllegalStateException("Empty API response: " + status);
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            if (status < 200 || status >= 300) {
                throw new IllegalStateException("API returned HTTP " + status + ": " + body);
            }
            return body.toString();
        } finally {
            connection.disconnect();
        }
    }

    private void refreshRemoteLanguages() {
        NETWORK.execute(() -> {
            try {
                JSONObject response = new JSONObject(request("?action=languages"));
                if (!response.optBoolean("ok")) throw new JSONException("Language API returned an error");
                JSONArray rows = response.optJSONArray("languages");
                if (rows == null) throw new JSONException("Missing languages array");
                prefs().edit().putString(LANGUAGES_CACHE, rows.toString()).apply();
                mainHandler.post(() -> {
                    parseLanguages(rows);
                });
            } catch (Exception ignored) {
                // Cached and built-in language choices remain available offline.
            }
        });
    }

    private void loadCachedLanguages() {
        String cached = prefs().getString(LANGUAGES_CACHE, null);
        if (cached != null) {
            try { parseLanguages(new JSONArray(cached)); return; }
            catch (JSONException ignored) { }
        }
        availableLanguages.clear();
        availableLanguages.add(new LanguageItem("en", "English", "English"));
        availableLanguages.add(new LanguageItem("tr", "Turkish", "Türkçe"));
    }

    private void parseLanguages(JSONArray rows) {
        availableLanguages.clear();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) continue;
            String code = row.optString("language_code", "").trim();
            String name = row.optString("language_name", "").trim();
            String nativeName = row.optString("native_name", name).trim();
            if (code.matches("[a-z]{2,3}(-[a-z0-9]{2,8})*") && !nativeName.isEmpty()) {
                availableLanguages.add(new LanguageItem(code, name, nativeName));
            }
        }
        if (availableLanguages.isEmpty()) {
            availableLanguages.add(new LanguageItem("en", "English", "English"));
            availableLanguages.add(new LanguageItem("tr", "Turkish", "Türkçe"));
        }
        updateLanguageButton();
    }

    private void loadCachedTranslations(String language) {
        String cached = prefs().getString(TRANSLATIONS_CACHE_PREFIX + language, null);
        if (cached == null) {
            activeTranslations = new JSONObject();
            return;
        }
        try { activeTranslations = new JSONObject(cached); }
        catch (JSONException ignored) { activeTranslations = new JSONObject(); }
    }

    private void refreshRemoteTranslations(String language, boolean recreateWhenReady) {
        NETWORK.execute(() -> {
            try {
                JSONObject englishTranslations = new JSONObject();
                if (!"en".equals(language)) {
                    JSONObject englishResponse = new JSONObject(request("?action=translations&lang=en"));
                    if (englishResponse.optBoolean("ok")) {
                        JSONObject englishData = englishResponse.optJSONObject("translations");
                        if (englishData != null) englishTranslations = englishData;
                    }
                }

                JSONObject response = new JSONObject(request("?action=translations&lang=" + language));
                if (!response.optBoolean("ok")) throw new JSONException("Translation API returned an error");
                JSONObject selectedTranslations = response.optJSONObject("translations");
                if (selectedTranslations == null) selectedTranslations = new JSONObject();

                JSONObject translations = new JSONObject(englishTranslations.toString());
                Iterator<String> keys = selectedTranslations.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    translations.put(key, selectedTranslations.get(key));
                }
                prefs().edit().putString(TRANSLATIONS_CACHE_PREFIX + language, translations.toString()).apply();

                JSONObject finalTranslations = translations;
                mainHandler.post(() -> {
                    if (!language.equals(getCurrentLanguage())) return;
                    activeTranslations = finalTranslations;
                    applyTranslationsToWelcome();
                    if (recreateWhenReady) recreate();
                });
            } catch (Exception ignored) {
                // Use the last successful translation cache or Android's built-in English/Turkish resources.
            }
        });
    }

    private String translated(String key, int fallbackResource) {
        String value = activeTranslations.optString(key, "");
        return value.isEmpty() ? getString(fallbackResource) : value;
    }

    private void applyTranslationsToWelcome() {
        if (findViewById(R.id.welcomeTitle) == null) return;
        ((TextView) findViewById(R.id.welcomeTitle)).setText(translated("welcome.title", R.string.welcome_title));
        ((TextView) findViewById(R.id.welcomeDescription)).setText(translated("welcome.description", R.string.welcome_description));
        ((Button) findViewById(R.id.startButton)).setText(translated("welcome.start", R.string.start_button));
        ((Button) findViewById(R.id.loginButton)).setText(translated("welcome.login", R.string.login_button));
        ((TextView) findViewById(R.id.legalNotice)).setText(translated("welcome.legal", R.string.legal_notice));
        ((TextView) findViewById(R.id.termsLink)).setText(translated("legal.terms", R.string.terms_link));
        ((TextView) findViewById(R.id.privacyLink)).setText(translated("legal.privacy", R.string.privacy_link));
    }

    private void refreshLegalLinks() {
        NETWORK.execute(() -> {
            try {
                JSONObject response = new JSONObject(request("?action=legal"));
                if (!response.optBoolean("ok")) return;
                String terms = response.optString("terms_url", "");
                String privacy = response.optString("privacy_url", "");
                prefs().edit()
                        .putString(TERMS_URL_KEY, terms)
                        .putString(PRIVACY_URL_KEY, privacy)
                        .apply();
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
            Toast.makeText(this, R.string.legal_link_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = Uri.parse(url);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            Toast.makeText(this, R.string.legal_link_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
            Toast.makeText(this, R.string.legal_link_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateLanguageButton() {
        TextView button = findViewById(R.id.languageButton);
        if (button != null) button.setText(getCurrentLanguage().toUpperCase(Locale.ROOT) + "  ▾");
    }

    private void showLanguagePicker() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_language);
        dialog.setCancelable(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = new WindowManager.LayoutParams();
            params.copyFrom(window.getAttributes());
            params.width = (int) (getResources().getDisplayMetrics().widthPixels
                    - 48 * getResources().getDisplayMetrics().density);
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            params.dimAmount = 0.72f;
            window.setAttributes(params);
        }

        LinearLayout options = dialog.findViewById(R.id.languageOptions);
        TextView cancel = dialog.findViewById(R.id.cancelLanguage);
        TextView apply = dialog.findViewById(R.id.applyLanguage);
        String[] selected = {getCurrentLanguage()};
        Runnable[] refresh = new Runnable[1];

        refresh[0] = () -> {
            options.removeAllViews();
            for (LanguageItem language : availableLanguages) {
                boolean isSelected = language.code.equals(selected[0]);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), 0, dp(14), 0);
                row.setMinimumHeight(dp(58));
                row.setBackgroundResource(isSelected
                        ? R.drawable.bg_language_option_selected
                        : R.drawable.bg_language_option);

                TextView label = new TextView(this);
                label.setText(language.nativeName);
                label.setTextColor(Color.rgb(247, 243, 255));
                label.setTextSize(15);
                label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                label.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(label, new LinearLayout.LayoutParams(0, dp(58), 1));

                TextView check = new TextView(this);
                check.setText(isSelected ? "✓" : "");
                check.setTextColor(0xFF211735);
                check.setTextSize(15);
                check.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                check.setGravity(Gravity.CENTER);
                GradientDrawable checkBg = new GradientDrawable();
                checkBg.setColor(0xFFC5A5FF);
                checkBg.setCornerRadius(dp(13));
                check.setBackground(checkBg);
                row.addView(check, new LinearLayout.LayoutParams(dp(26), dp(26)));

                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
                rowParams.bottomMargin = dp(10);
                options.addView(row, rowParams);
                row.setOnClickListener(view -> {
                    selected[0] = language.code;
                    refresh[0].run();
                });
            }
        };

        cancel.setOnClickListener(view -> dialog.dismiss());
        apply.setOnClickListener(view -> {
            String language = selected[0];
            prefs().edit().putString(LANGUAGE_KEY, language).apply();
            setAppLanguage(language);
            loadCachedTranslations(language);
            dialog.dismiss();
            recreate();
            refreshRemoteTranslations(language, false);
            refreshRemoteLanguages();
        });

        refresh[0].run();
        dialog.show();
        if (window != null) {
            window.setLayout((int) (getResources().getDisplayMetrics().widthPixels
                    - 48 * getResources().getDisplayMetrics().density),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
