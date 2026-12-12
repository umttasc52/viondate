package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class RegisterActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        setContentView(R.layout.activity_register);

        EditText name = findViewById(R.id.nameInput);
        EditText email = findViewById(R.id.emailInput);
        EditText birthday = findViewById(R.id.birthdayInput);
        EditText password = findViewById(R.id.passwordInput);
        EditText confirm = findViewById(R.id.confirmPasswordInput);
        CheckBox terms = findViewById(R.id.termsCheck);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.openLogin).setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        Button submit = findViewById(R.id.submitRegister);
        submit.setOnClickListener(v -> {
            String nameValue = name.getText().toString().trim();
            String emailValue = email.getText().toString().trim();
            String birthdayValue = birthday.getText().toString().trim();
            String passwordValue = password.getText().toString();
            String confirmValue = confirm.getText().toString();

            if (nameValue.length() < 2) {
                name.setError(getString(R.string.name_invalid));
                name.requestFocus();
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) {
                email.setError(getString(R.string.invalid_email));
                email.requestFocus();
                return;
            }
            if (!isAdult(birthdayValue)) {
                birthday.setError(getString(R.string.birthday_invalid));
                birthday.requestFocus();
                return;
            }
            if (passwordValue.length() < 8) {
                password.setError(getString(R.string.password_too_short));
                password.requestFocus();
                return;
            }
            if (!passwordValue.equals(confirmValue)) {
                confirm.setError(getString(R.string.passwords_dont_match));
                confirm.requestFocus();
                return;
            }
            if (!terms.isChecked()) {
                Toast.makeText(this, R.string.terms_required, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, R.string.register_backend_coming_soon, Toast.LENGTH_LONG).show();
        });
    }

    private boolean isAdult(String value) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setLenient(false);
        try {
            Date birth = format.parse(value);
            if (birth == null || birth.after(new Date())) return false;
            Calendar limit = Calendar.getInstance();
            limit.add(Calendar.YEAR, -18);
            return !birth.after(limit.getTime());
        } catch (ParseException e) {
            return false;
        }
    }
}