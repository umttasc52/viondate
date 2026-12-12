package com.viondate.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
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

        TextView languageButton = findViewById(R.id.languageButton);
        Button startButton = findViewById(R.id.startButton);
        Button loginButton = findViewById(R.id.loginButton);

        languageButton.setOnClickListener(view -> showLanguagePicker());
        startButton.setOnClickListener(view ->
                Toast.makeText(this, R.string.register_coming_soon, Toast.LENGTH_SHORT).show());
        loginButton.setOnClickListener(view ->
                Toast.makeText(this, R.string.login_coming_soon, Toast.LENGTH_SHORT).show());
    }

    private void applySavedLanguage() {
        String language = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(LANGUAGE_KEY, "en");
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

        LinearLayout english = dialog.findViewById(R.id.englishOption);
        LinearLayout turkish = dialog.findViewById(R.id.turkishOption);
        TextView englishCheck = dialog.findViewById(R.id.englishCheck);
        TextView turkishCheck = dialog.findViewById(R.id.turkishCheck);
        TextView cancel = dialog.findViewById(R.id.cancelLanguage);
        TextView apply = dialog.findViewById(R.id.applyLanguage);

        String current = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(LANGUAGE_KEY, "en");
        final String[] selected = {current};

        Runnable refresh = () -> {
            boolean isEnglish = "en".equals(selected[0]);
            english.setBackgroundResource(isEnglish
                    ? R.drawable.bg_language_option_selected
                    : R.drawable.bg_language_option);
            turkish.setBackgroundResource(!isEnglish
                    ? R.drawable.bg_language_option_selected
                    : R.drawable.bg_language_option);
            englishCheck.setVisibility(isEnglish ? TextView.VISIBLE : TextView.INVISIBLE);
            turkishCheck.setVisibility(!isEnglish ? TextView.VISIBLE : TextView.INVISIBLE);
        };

        english.setOnClickListener(view -> {
            selected[0] = "en";
            refresh.run();
        });
        turkish.setOnClickListener(view -> {
            selected[0] = "tr";
            refresh.run();
        });
        cancel.setOnClickListener(view -> dialog.dismiss());
        apply.setOnClickListener(view -> {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(LANGUAGE_KEY, selected[0]).apply();
            setAppLanguage(selected[0]);
            dialog.dismiss();
            recreate();
        });

        refresh.run();
        dialog.show();
        if (window != null) {
            window.setLayout((int) (getResources().getDisplayMetrics().widthPixels
                    - 48 * getResources().getDisplayMetrics().density),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }
}
