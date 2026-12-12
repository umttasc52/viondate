package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class LoginActivity extends Activity {
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        setContentView(R.layout.activity_login);

        EditText email = findViewById(R.id.emailInput);
        EditText password = findViewById(R.id.passwordInput);
        TextView toggle = findViewById(R.id.togglePassword);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        toggle.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            int selection = password.getSelectionStart();
            password.setInputType(passwordVisible
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            password.setSelection(Math.max(0, selection));
            toggle.setText(passwordVisible ? R.string.hide_password : R.string.show_password);
        });

        findViewById(R.id.forgotPassword).setOnClickListener(v ->
                Toast.makeText(this, R.string.forgot_password_coming_soon, Toast.LENGTH_SHORT).show());
        findViewById(R.id.createAccount).setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        });

        Button submit = findViewById(R.id.submitLogin);
        submit.setOnClickListener(v -> {
            String emailValue = email.getText().toString().trim();
            String passwordValue = password.getText().toString();
            if (emailValue.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) {
                email.setError(getString(R.string.invalid_email));
                email.requestFocus();
                return;
            }
            if (passwordValue.isEmpty()) {
                password.setError(getString(R.string.password_required));
                password.requestFocus();
                return;
            }
            Toast.makeText(this, R.string.login_backend_coming_soon, Toast.LENGTH_LONG).show();
        });
    }
}