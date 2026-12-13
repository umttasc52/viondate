package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;

public class LoginActivity extends Activity {
    private static final String API_BASE = "https://mobilprof.store/viondate/api/v1/";
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean passwordVisible = false;
    private EditText email, password;
    private Button submit;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        setContentView(R.layout.activity_login);
        email=findViewById(R.id.emailInput); password=findViewById(R.id.passwordInput);
        TextView toggle=findViewById(R.id.togglePassword);
        String prefilled=getIntent().getStringExtra("email");
        if(prefilled!=null) email.setText(prefilled);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        toggle.setOnClickListener(v -> {
            passwordVisible=!passwordVisible; int selection=password.getSelectionStart();
            password.setInputType(passwordVisible ? InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
            password.setSelection(Math.max(0,selection));
            toggle.setText(passwordVisible?R.string.hide_password:R.string.show_password);
        });
        findViewById(R.id.forgotPassword).setOnClickListener(v -> Toast.makeText(this,R.string.forgot_password_coming_soon,Toast.LENGTH_SHORT).show());
        findViewById(R.id.createAccount).setOnClickListener(v -> { startActivity(new Intent(this,RegisterActivity.class)); finish(); });
        submit=findViewById(R.id.submitLogin);
        submit.setOnClickListener(v -> signIn());
    }

    private void signIn() {
        String emailValue=email.getText().toString().trim(), passwordValue=password.getText().toString();
        if(!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()){email.setError(getString(R.string.invalid_email));email.requestFocus();return;}
        if(passwordValue.isEmpty()){password.setError(getString(R.string.password_required));password.requestFocus();return;}
        submit.setEnabled(false);
        NETWORK.execute(() -> {
            String error="login_unavailable", token=null;
            try {
                JSONObject data=new JSONObject(); data.put("email",emailValue); data.put("password",passwordValue);
                HttpURLConnection c=(HttpURLConnection)new URL(API_BASE+"?action=login").openConnection();
                c.setRequestMethod("POST"); c.setConnectTimeout(15000); c.setReadTimeout(15000); c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json; charset=UTF-8"); c.setRequestProperty("Accept","application/json");
                try(OutputStream os=c.getOutputStream()){os.write(data.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode(); InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                if(in!=null){byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);in.close();}
                JSONObject response=new JSONObject(out.toString("UTF-8"));
                if(status>=200&&status<300&&response.optBoolean("ok"))token=response.optString("token",null);
                else error=response.optString("error",error);
                c.disconnect();
            } catch(Exception ignored) {}
            final String resultToken=token, resultError=error;
            mainHandler.post(() -> {
                submit.setEnabled(true);
                if(resultToken!=null&&resultToken.matches("[a-fA-F0-9]{64}")){
                    AuthSession.save(this,resultToken);
                    Intent i=new Intent(this,HomeActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                } else Toast.makeText(this,loginError(resultError),Toast.LENGTH_LONG).show();
            });
        });
    }
    private String loginError(String error) {
        if("invalid_credentials".equals(error))return getString(R.string.login_invalid_credentials);
        if("email_not_verified".equals(error))return getString(R.string.login_email_not_verified);
        if("account_unavailable".equals(error))return getString(R.string.login_account_unavailable);
        if("too_many_requests".equals(error))return getString(R.string.too_many_attempts);
        return getString(R.string.login_network_error);
    }
}
