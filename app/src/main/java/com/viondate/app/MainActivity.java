package com.viondate.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PREFS = "viondate_preferences";
    private static final String LANGUAGE_KEY = "app_language";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applySavedLanguage();
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        getWindow().getDecorView().setSystemUiVisibility(0);
        setContentView(R.layout.activity_main);

        Button languageButton = findViewById(R.id.languageButton);
        Button startButton = findViewById(R.id.startButton);
        Button loginButton = findViewById(R.id.loginButton);

        languageButton.setText(getString(R.string.language_button));
        languageButton.setOnClickListener(view -> showLanguagePicker());

        startButton.setOnClickListener(view ->
                Toast.makeText(this, R.string.register_coming_soon, Toast.LENGTH_SHORT).show());

        loginButton.setOnClickListener(view ->
                Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show());
    }

    private void applySavedLanguage() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String language = prefs.getString(LANGUAGE_KEY, "en");
        setAppLanguage(language);
    }

    private void setAppLanguage(String language) {
        Locale locale = Locale.forLanguageTag(language);
        Locale.setDefault(locale);
        Configuration configuration = new Configuration(getResources().getConfiguration());
        configuration.setLocale(locale);
        getResources().updateConfiguration(configuration, getResources().getDisplayMetrics());
    }

    private void showLanguagePicker() {
        String[] labels = {
                getString(R.string.language_english),
                getString(R.string.language_turkish)
        };
        String[] codes = {"en", "tr"};
        new AlertDialog.Builder(this)
                .setTitle(R.string.choose_language)
                .setItems(labels, (dialog, which) -> {
                    getSharedPreferences(PREFS, MODE_PRIVATE)
                            .edit()
                            .putString(LANGUAGE_KEY, codes[which])
                            .apply();
                    setAppLanguage(codes[which]);
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
