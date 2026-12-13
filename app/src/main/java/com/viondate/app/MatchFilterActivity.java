package com.viondate.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Button;
import android.content.Intent;

public class MatchFilterActivity extends Activity {
    private static final String PREFS = "viondate_match_filters";
    private static final String KEY_GENDER = "gender";
    private static final String KEY_CITY = "city";
    private String selectedGender = "any";
    private TextView womenOption, menOption, everyoneOption;
    private EditText cityInput;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        if (!AuthSession.hasToken(this)) {
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i); finish(); return;
        }
        setContentView(R.layout.activity_match_filter);
        womenOption = findViewById(R.id.filterWomen);
        menOption = findViewById(R.id.filterMen);
        everyoneOption = findViewById(R.id.filterEveryone);
        cityInput = findViewById(R.id.filterCity);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        selectedGender = prefs.getString(KEY_GENDER, "any");
        cityInput.setText(prefs.getString(KEY_CITY, ""));
        renderGender();
        womenOption.setOnClickListener(v -> chooseGender("female"));
        menOption.setOnClickListener(v -> chooseGender("male"));
        everyoneOption.setOnClickListener(v -> chooseGender("any"));
        findViewById(R.id.matchFilterBack).setOnClickListener(v -> finish());
        findViewById(R.id.saveMatchFilters).setOnClickListener(v -> saveFilters());
    }

    private void chooseGender(String value) {
        selectedGender = value;
        renderGender();
    }

    private void renderGender() {
        styleOption(womenOption, "female".equals(selectedGender));
        styleOption(menOption, "male".equals(selectedGender));
        styleOption(everyoneOption, "any".equals(selectedGender));
    }

    private void styleOption(TextView option, boolean selected) {
        option.setBackgroundResource(selected ? R.drawable.bg_filter_option_selected : R.drawable.bg_filter_option);
        option.setTextColor(selected ? 0xFF211735 : 0xFFE9E0F6);
        option.setSelected(selected);
    }

    private void saveFilters() {
        String city = cityInput.getText().toString().trim();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_GENDER, selectedGender)
                .putString(KEY_CITY, city)
                .apply();
        ViondateOverlay.showMessage(this, getString(R.string.match_filter_saved_title),
                getString(R.string.match_filter_saved), getString(R.string.ok_button), this::finish);
    }
}
