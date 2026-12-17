package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.widget.EditText;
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

public class AccountSettingsActivity extends Activity {
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
    private final Handler mainHandler=new Handler(Looper.getMainLooper());
    private boolean deleting=false;
    private boolean loggingOut=false;
    private boolean changingPassword=false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        if(!AuthSession.hasToken(this)){goToLogin();return;}
        setContentView(R.layout.activity_account_settings);
        SystemBarInsets.apply(this);
        findViewById(R.id.accountSettingsBack).setOnClickListener(v->finish());
        findViewById(R.id.changePasswordButton).setOnClickListener(v->beginPasswordChange());
        findViewById(R.id.deleteAccountButton).setOnClickListener(v->confirmDeleteAccount());
        findViewById(R.id.logoutButton).setOnClickListener(v ->
                ViondateOverlay.showMessage(this, getString(R.string.logout_confirm_title),
                        getString(R.string.logout_confirm_message), getString(R.string.logout_button), this::logout));
    }

    private void beginPasswordChange() {
        ViondateOverlay.showPasswordConfirmation(this,
                getString(R.string.change_password_current_title),
                getString(R.string.change_password_current_message),
                getString(R.string.delete_account_password_hint),
                getString(R.string.cancel), getString(R.string.next_step),
                getString(R.string.change_password_required),
                this::showNewPasswordPrompt);
    }

    private void showNewPasswordPrompt(String currentPassword) {
        ViondateOverlay.showTextInput(this,
                getString(R.string.change_password_new_title),
                getString(R.string.change_password_new_message),
                getString(R.string.password_hint),
                getString(R.string.cancel), getString(R.string.next_step),
                getString(R.string.password_too_short),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, 200,
                newPassword -> {
                    if (newPassword.length() < 8) {
                        ViondateOverlay.showMessage(this, getString(R.string.notice_title),
                                getString(R.string.password_too_short), getString(R.string.ok_button),
                                () -> showNewPasswordPrompt(currentPassword));
                        return;
                    }
                    if (newPassword.equals(currentPassword)) {
                        ViondateOverlay.showMessage(this, getString(R.string.notice_title),
                                getString(R.string.change_password_same), getString(R.string.ok_button),
                                () -> showNewPasswordPrompt(currentPassword));
                        return;
                    }
                    showConfirmNewPasswordPrompt(currentPassword, newPassword);
                });
    }

    private void showConfirmNewPasswordPrompt(String currentPassword, String newPassword) {
        ViondateOverlay.showTextInput(this,
                getString(R.string.change_password_confirm_title),
                getString(R.string.change_password_confirm_message),
                getString(R.string.change_password_confirm_hint),
                getString(R.string.cancel), getString(R.string.ok_button),
                getString(R.string.change_password_required),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, 200,
                confirmation -> {
                    if (!newPassword.equals(confirmation)) {
                        ViondateOverlay.showMessage(this, getString(R.string.notice_title),
                                getString(R.string.passwords_dont_match), getString(R.string.ok_button),
                                () -> showConfirmNewPasswordPrompt(currentPassword, newPassword));
                        return;
                    }
                    submitPasswordChange(currentPassword, newPassword);
                });
    }

    private void submitPasswordChange(String currentPassword, String newPassword) {
        if (changingPassword) return;
        changingPassword = true;
        NETWORK.execute(() -> {
            boolean success = false;
            String error = "password_change_unavailable";
            HttpURLConnection connection = null;
            try {
                JSONObject body = new JSONObject()
                        .put("current_password", currentPassword)
                        .put("new_password", newPassword);
                connection = (HttpURLConnection) new URL(Config.apiAction(Config.ACTION_CHANGE_PASSWORD)).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(Config.READ_TIMEOUT_MS);
                connection.setDoOutput(true);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Authorization", "Bearer " + AuthSession.token(this));
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
                int status = connection.getResponseCode();
                InputStream input = status >= 200 && status < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder raw = new StringBuilder();
                if (input != null) try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(input, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) raw.append(line);
                }
                JSONObject response = raw.length() == 0 ? new JSONObject() : new JSONObject(raw.toString());
                success = status >= 200 && status < 300 && response.optBoolean("ok");
                error = response.optString("error", error);
            } catch (Exception ignored) {
                error = "network_error";
            } finally {
                if (connection != null) connection.disconnect();
            }

            final boolean changed = success;
            final String resultError = error;
            mainHandler.post(() -> {
                changingPassword = false;
                if (isFinishing()) return;
                if (changed) {
                    AuthSession.clear(this);
                    ViondateOverlay.showMessage(this, getString(R.string.notice_title),
                            getString(R.string.change_password_success), getString(R.string.ok_button), this::goToLogin);
                } else {
                    int message = "current_password_incorrect".equals(resultError)
                            ? R.string.change_password_current_incorrect
                            : "session_expired".equals(resultError) ? R.string.session_check_failed
                            : "network_error".equals(resultError) ? R.string.change_password_network_error
                            : R.string.change_password_failed;
                    ViondateOverlay.showMessage(this, getString(R.string.notice_title),
                            getString(message), getString(R.string.ok_button), null);
                }
            });
        });
    }

    private void confirmDeleteAccount() {
        ViondateOverlay.showPasswordConfirmation(this, getString(R.string.delete_account_title),
                getString(R.string.delete_account_warning), getString(R.string.delete_account_password_hint),
                getString(R.string.cancel), getString(R.string.delete_account_confirm),
                getString(R.string.delete_account_password_required), this::deleteAccount);
    }

    private void deleteAccount(String password) {
        if(deleting)return;deleting=true;
        ViondateOverlay.showMessage(this, getString(R.string.delete_account_processing_title), getString(R.string.delete_account_processing), getString(R.string.ok_button), null);
        NETWORK.execute(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_DELETE_ACCOUNT)).openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Accept","application/json");
                c.setRequestProperty("Content-Type","application/json; charset=utf-8");
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                byte[] body=new JSONObject().put("password",password).toString().getBytes(StandardCharsets.UTF_8);
                try(OutputStream out=c.getOutputStream()){out.write(body);}
                int status=c.getResponseCode();
                InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                StringBuilder raw=new StringBuilder();
                if(in!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
                    String line;while((line=reader.readLine())!=null)raw.append(line);
                }
                JSONObject response=raw.length()==0?new JSONObject():new JSONObject(raw.toString());
                if(status>=200&&status<300&&response.optBoolean("ok")){
                    mainHandler.post(()->{
                        AuthSession.clear(this);
                        ViondateOverlay.showMessage(this, getString(R.string.notice_title), getString(R.string.delete_account_success), getString(R.string.ok_button), () -> {
                            Intent i=new Intent(this,MainActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            startActivity(i); finishAffinity();
                        });
                    });
                }else{
                    String error=response.optString("error","");
                    mainHandler.post(()->{
                        deleting=false;
                        int msg="password_incorrect".equals(error)?R.string.delete_account_wrong_password:
                                "session_expired".equals(error)?R.string.session_check_failed:R.string.delete_account_failed;
                        ViondateOverlay.showMessage(this, getString(R.string.notice_title), getString(msg), getString(R.string.ok_button), null);
                    });
                }
                c.disconnect();
            }catch(Exception e){
                mainHandler.post(()->{deleting=false;ViondateOverlay.showMessage(this, getString(R.string.notice_title), getString(R.string.delete_account_network_error), getString(R.string.ok_button), null);});
            }
        });
    }

    private void logout() {
        if (loggingOut) return;
        loggingOut = true;
        NETWORK.execute(() -> {
            HttpURLConnection c = null;
            boolean success = false;
            try {
                c = (HttpURLConnection) new URL(Config.apiAction(Config.ACTION_LOGOUT)).openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                c.setReadTimeout(Config.READ_TIMEOUT_MS);
                c.setRequestProperty("Accept", "application/json");
                c.setRequestProperty("Authorization", "Bearer " + AuthSession.token(this));
                int status = c.getResponseCode();
                InputStream in = status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream();
                StringBuilder raw = new StringBuilder();
                if (in != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) raw.append(line);
                }
                JSONObject response = raw.length() == 0 ? new JSONObject() : new JSONObject(raw.toString());
                success = status >= 200 && status < 300 && response.optBoolean("ok");
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
            final boolean loggedOut = success;
            mainHandler.post(() -> {
                loggingOut = false;
                if (isFinishing()) return;
                if (loggedOut) {
                    AuthSession.clear(this);
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    finishAffinity();
                } else {
                    ViondateOverlay.showMessage(this, getString(R.string.notice_title),
                            getString(R.string.logout_failed), getString(R.string.ok_button), null);
                }
            });
        });
    }
    private void goToLogin(){
        Intent i=new Intent(this,LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();
    }
}