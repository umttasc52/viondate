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
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean passwordVisible = false;
    private EditText email, password;
    private Button submit;
    private TextView feedback;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        setContentView(R.layout.activity_login);
        SystemBarInsets.apply(this);
        email=findViewById(R.id.emailInput); password=findViewById(R.id.passwordInput);
        feedback=findViewById(R.id.loginFeedback);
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
        findViewById(R.id.forgotPassword).setOnClickListener(v -> beginPasswordReset());
        findViewById(R.id.createAccount).setOnClickListener(v -> { startActivity(new Intent(this,RegisterActivity.class)); finish(); });
        submit=findViewById(R.id.submitLogin);
        submit.setOnClickListener(v -> signIn());
    }

    private void signIn() {
        String emailValue=email.getText().toString().trim(), passwordValue=password.getText().toString();
        if(!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()){email.setError(getString(R.string.invalid_email));email.requestFocus();return;}
        if(passwordValue.isEmpty()){password.setError(getString(R.string.password_required));password.requestFocus();return;}
        submit.setEnabled(false);
        feedback.setVisibility(View.GONE);
        NETWORK.execute(() -> {
            String error="login_unavailable", token=null;
            HttpURLConnection c=null;
            try {
                JSONObject data=new JSONObject(); data.put("email",emailValue); data.put("password",passwordValue);
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_LOGIN)).openConnection();
                c.setRequestMethod("POST"); c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS); c.setReadTimeout(Config.READ_TIMEOUT_MS); c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json; charset=UTF-8"); c.setRequestProperty("Accept","application/json");
                try(OutputStream os=c.getOutputStream()){os.write(data.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode(); InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                if(in!=null){try(InputStream stream=in){byte[] buf=new byte[2048];int n;while((n=stream.read(buf))!=-1)out.write(buf,0,n);}}
                JSONObject response=new JSONObject(out.toString("UTF-8"));
                if(status>=200&&status<300&&response.optBoolean("ok"))token=response.optString("token",null);
                else error=response.optString("error",error);
            } catch(Exception ignored) {
                error="login_network_error";
            } finally {
                if(c!=null)c.disconnect();
            }
            final String resultToken=token, resultError=error;
            mainHandler.post(() -> {
                submit.setEnabled(true);
                if(isFinishing())return;
                if(resultToken!=null&&resultToken.matches("[a-fA-F0-9]{64}")){
                    if (AuthSession.save(this,resultToken)) {
                        Intent i=new Intent(this,HomeActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    } else {
                        showFeedback(getString(R.string.login_network_error));
                    }
                } else showFeedback(loginError(resultError));
            });
        });
    }
    private void beginPasswordReset() {
        String value=email.getText().toString().trim();
        if(!Patterns.EMAIL_ADDRESS.matcher(value).matches()){
            email.setError(getString(R.string.invalid_email));email.requestFocus();return;
        }
        requestPasswordReset(value);
    }
    private void requestPasswordReset(String address) {
        setResetBusy(true);
        NETWORK.execute(() -> {
            String error="password_reset_unavailable"; boolean ok=false;
            HttpURLConnection c=null;
            try {
                JSONObject data=new JSONObject().put("email",address);
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_REQUEST_PASSWORD_RESET)).openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json; charset=UTF-8");c.setRequestProperty("Accept","application/json");
                try(OutputStream os=c.getOutputStream()){os.write(data.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode();InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                if(in!=null){try(InputStream stream=in){byte[] b=new byte[2048];int n;while((n=stream.read(b))!=-1)out.write(b,0,n);}}
                JSONObject response=new JSONObject(out.toString("UTF-8"));
                ok=status>=200&&status<300&&response.optBoolean("ok");
                error=response.optString("error",error);
            } catch(Exception ignored) { error="password_reset_unavailable"; }
            finally {if(c!=null)c.disconnect();}
            final boolean success=ok;final String resultError=error;
            mainHandler.post(() -> {
                setResetBusy(false);if(isFinishing())return;
                if(success) showResetCodePrompt(address);
                else showFeedback("too_many_requests".equals(resultError)?getString(R.string.too_many_attempts):getString(R.string.password_reset_failed));
            });
        });
    }
    private void showResetCodePrompt(String address) {
        ViondateOverlay.showMessage(this,getString(R.string.password_reset_title),getString(R.string.password_reset_sent),getString(R.string.ok_button),() ->
            ViondateOverlay.showTextInput(this,getString(R.string.password_reset_code_title),getString(R.string.password_reset_code_message),
                getString(R.string.password_reset_code_hint),getString(R.string.cancel),getString(R.string.next_step),
                getString(R.string.password_reset_code_required),InputType.TYPE_CLASS_NUMBER,6,
                code -> showNewPasswordPrompt(address,code)));
    }
    private void showNewPasswordPrompt(String address,String code) {
        ViondateOverlay.showTextInput(this,getString(R.string.password_reset_new_title),getString(R.string.password_reset_new_message),
            getString(R.string.password_hint),getString(R.string.cancel),getString(R.string.ok_button),
            getString(R.string.password_too_short),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,200,
            newPassword -> {
                if(newPassword.length()<8){showFeedback(getString(R.string.password_too_short));return;}
                showConfirmNewPasswordPrompt(address,code,newPassword);
            });
    }
    private void showConfirmNewPasswordPrompt(String address,String code,String newPassword) {
        ViondateOverlay.showTextInput(this,getString(R.string.password_reset_confirm_title),getString(R.string.password_reset_confirm_message),
            getString(R.string.password_reset_confirm_hint),getString(R.string.cancel),getString(R.string.ok_button),
            getString(R.string.passwords_dont_match),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,200,
            confirmation -> {
                if(!newPassword.equals(confirmation)) {
                    showFeedback(getString(R.string.passwords_dont_match));
                    showNewPasswordPrompt(address,code);
                    return;
                }
                completePasswordReset(address,code,newPassword);
            });
    }
    private void completePasswordReset(String address,String code,String newPassword) {
        setResetBusy(true);
        NETWORK.execute(() -> {
            String error="password_reset_unavailable";boolean ok=false;HttpURLConnection c=null;
            try {
                JSONObject data=new JSONObject().put("email",address).put("code",code).put("new_password",newPassword);
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_RESET_PASSWORD)).openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json; charset=UTF-8");c.setRequestProperty("Accept","application/json");
                try(OutputStream os=c.getOutputStream()){os.write(data.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode();InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                if(in!=null){try(InputStream stream=in){byte[] b=new byte[2048];int n;while((n=stream.read(b))!=-1)out.write(b,0,n);}}
                JSONObject response=new JSONObject(out.toString("UTF-8"));
                ok=status>=200&&status<300&&response.optBoolean("ok");error=response.optString("error",error);
            } catch(Exception ignored) {error="password_reset_unavailable";}
            finally {if(c!=null)c.disconnect();}
            final boolean success=ok;final String resultError=error;
            mainHandler.post(() -> {
                setResetBusy(false);if(isFinishing())return;
                if(success){password.setText("");showFeedback(getString(R.string.password_reset_success));}
                else showFeedback("invalid_or_expired_reset_code".equals(resultError)?getString(R.string.password_reset_invalid):"too_many_requests".equals(resultError)?getString(R.string.too_many_attempts):getString(R.string.password_reset_failed));
            });
        });
    }
    private void setResetBusy(boolean busy) { submit.setEnabled(!busy);findViewById(R.id.forgotPassword).setEnabled(!busy); }
    private void showFeedback(String message) {
        feedback.setText(message);
        feedback.setVisibility(View.VISIBLE);
    }
    private String loginError(String error) {
        if("invalid_credentials".equals(error))return getString(R.string.login_invalid_credentials);
        if("account_unavailable".equals(error))return getString(R.string.login_account_unavailable);
        if("too_many_requests".equals(error))return getString(R.string.too_many_attempts);
        return getString(R.string.login_network_error);
    }
}
