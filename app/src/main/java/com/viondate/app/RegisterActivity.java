package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegisterActivity extends Activity {
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private int step = 1;
    private EditText username, firstName, lastName, email, password, confirm, birthday;
    private CheckBox terms;
    private LinearLayout[] panels;
    private TextView stepCounter, stepTitle, stepSubtitle;
    private ProgressBar progress;
    private Button previous, next;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        setContentView(R.layout.activity_register);
        SystemBarInsets.apply(this);

        username=findViewById(R.id.usernameInput);
        firstName=findViewById(R.id.firstNameInput);
        lastName=findViewById(R.id.lastNameInput);
        email=findViewById(R.id.emailInput);
        password=findViewById(R.id.passwordInput);
        confirm=findViewById(R.id.confirmPasswordInput);
        birthday=findViewById(R.id.birthdayInput);
        birthday.setFocusable(false);
        birthday.setClickable(true);
        birthday.setOnClickListener(v -> openBirthdayPicker());
        terms=findViewById(R.id.termsCheck);
        panels=new LinearLayout[]{findViewById(R.id.emailStep),findViewById(R.id.usernameStep),
                findViewById(R.id.namesStep),findViewById(R.id.birthdayStep),findViewById(R.id.passwordStep)};
        stepCounter=findViewById(R.id.stepCounter);
        stepTitle=findViewById(R.id.stepTitle);
        stepSubtitle=findViewById(R.id.stepSubtitle);
        progress=findViewById(R.id.stepProgress);
        previous=findViewById(R.id.previousStep);
        next=findViewById(R.id.nextStep);

        findViewById(R.id.backButton).setOnClickListener(v -> {
            if(step>1){step--;showStep();}else finish();
        });
        findViewById(R.id.openLogin).setOnClickListener(v -> {
            startActivity(new Intent(this,LoginActivity.class));
            finish();
        });
        previous.setOnClickListener(v -> {if(step>1){step--;showStep();}});
        next.setOnClickListener(v -> advance());

        if(state!=null) step=Math.max(1,Math.min(5,state.getInt("step",1)));
        showStep();
    }

    private void advance() {
        switch(step) {
            case 1:
                if(!validateEmail()) return;
                checkEmailAvailability();
                return;
            case 2:
                if(!validateUsername()) return;
                checkUsernameAvailability();
                return;
            case 3:
                if(!validateNames()) return;
                break;
            case 4:
                if(!isAdult(birthday.getText().toString().trim())){
                    birthday.setError(getString(R.string.birthday_invalid));
                    birthday.requestFocus();
                    return;
                }
                break;
            case 5:
                if(!validateCredentials()) return;
                submitRegistration();
                return;
            default:
                return;
        }
        if(step<5){step++;showStep();}
    }

    private boolean validateEmail() {
        String value=email.getText().toString().trim();
        if(!Patterns.EMAIL_ADDRESS.matcher(value).matches()){
            email.setError(getString(R.string.invalid_email));
            email.requestFocus();
            return false;
        }
        return true;
    }

    private void checkEmailAvailability() {
        next.setEnabled(false);
        String checkedEmail=email.getText().toString().trim().toLowerCase(Locale.ROOT);
        NETWORK.execute(() -> {
            int status=0;
            String error="email_check_unavailable";
            HttpURLConnection conn=null;
            try {
                conn=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_CHECK_EMAIL)).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(Config.READ_TIMEOUT_MS);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                conn.setRequestProperty("Accept","application/json");
                JSONObject data=new JSONObject();
                data.put("email",checkedEmail);
                try(OutputStream os=conn.getOutputStream()){
                    os.write(data.toString().getBytes(StandardCharsets.UTF_8));
                }
                status=conn.getResponseCode();
                InputStream stream=status>=200&&status<300?conn.getInputStream():conn.getErrorStream();
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();
                if(stream!=null){
                    byte[] bytes=new byte[2048];int count;
                    while((count=stream.read(bytes))!=-1)buffer.write(bytes,0,count);
                    stream.close();
                }
                JSONObject response=new JSONObject(buffer.toString("UTF-8"));
                if(status>=200&&status<300&&response.optBoolean("ok")&&response.optBoolean("available")){
                    error="";
                }else{
                    error=response.optString("error",error);
                }
            }catch(Exception e){
                error="email_check_unavailable";
            }finally{
                if(conn!=null)conn.disconnect();
            }
            final int resultStatus=status;
            final String resultError=error;
            mainHandler.post(() -> {
                next.setEnabled(true);
                if(isFinishing())return;
                if(resultStatus>=200&&resultStatus<300&&resultError.isEmpty()){
                    step=2;
                    showStep();
                }else if("email_already_registered".equals(resultError)){
                    email.setError(getString(R.string.email_already_registered));
                    email.requestFocus();
                }else if("too_many_requests".equals(resultError)){
                    showError(getString(R.string.too_many_attempts));
                }else{
                    showError(getString(R.string.email_check_failed));
                }
            });
        });
    }

    private boolean validateUsername() {
        String value=username.getText().toString().trim().toLowerCase(Locale.ROOT);
        if(value.length()<3 || value.length()>32){
            username.setError(getString(R.string.username_invalid));
            username.requestFocus();
            return false;
        }
        if(!value.matches("[A-Za-z0-9_.]+")){
            username.setError(getString(R.string.username_chars));
            username.requestFocus();
            return false;
        }
        username.setText(value);
        return true;
    }

    private void checkUsernameAvailability() {
        next.setEnabled(false);
        String checkedUsername = username.getText().toString().trim().toLowerCase(Locale.ROOT);
        NETWORK.execute(() -> {
            int status = 0;
            boolean available = false;
            String error = "username_check_unavailable";
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(Config.apiAction(Config.ACTION_CHECK_USERNAME)).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(Config.READ_TIMEOUT_MS);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("Accept", "application/json");
                JSONObject data = new JSONObject().put("username", checkedUsername);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(data.toString().getBytes(StandardCharsets.UTF_8));
                }
                status = conn.getResponseCode();
                InputStream stream = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                if (stream != null) {
                    byte[] bytes = new byte[2048];
                    int count;
                    while ((count = stream.read(bytes)) != -1) buffer.write(bytes, 0, count);
                    stream.close();
                }
                JSONObject response = new JSONObject(buffer.toString("UTF-8"));
                available = status >= 200 && status < 300 && response.optBoolean("ok")
                        && response.optBoolean("available");
                if (status >= 200 && status < 300 && response.optBoolean("ok")) error = "";
                else error = response.optString("error", error);
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
            final int resultStatus = status;
            final boolean resultAvailable = available;
            final String resultError = error;
            mainHandler.post(() -> {
                next.setEnabled(true);
                if (isFinishing()) return;
                if (resultStatus >= 200 && resultStatus < 300 && resultError.isEmpty()) {
                    if (resultAvailable) {
                        step = 3;
                        showStep();
                    } else {
                        username.setError(getString(R.string.username_already_taken));
                        username.requestFocus();
                    }
                } else if ("too_many_requests".equals(resultError)) {
                    showError(getString(R.string.too_many_attempts));
                } else {
                    showError(getString(R.string.username_check_failed));
                }
            });
        });
    }

    private boolean validateNames() {
        if(firstName.getText().toString().trim().length()<2){
            firstName.setError(getString(R.string.name_invalid));
            firstName.requestFocus();
            return false;
        }
        if(lastName.getText().toString().trim().length()<2){
            lastName.setError(getString(R.string.name_invalid));
            lastName.requestFocus();
            return false;
        }
        return true;
    }

    private boolean validateCredentials() {
        if(password.getText().length()<8){
            password.setError(getString(R.string.password_too_short));
            password.requestFocus();
            return false;
        }
        if(!password.getText().toString().equals(confirm.getText().toString())){
            confirm.setError(getString(R.string.passwords_dont_match));
            confirm.requestFocus();
            return false;
        }
        if(!terms.isChecked()){
            showError(getString(R.string.terms_required));
            return false;
        }
        return true;
    }

    private void submitRegistration() {
        next.setEnabled(false);
        JSONObject data=new JSONObject();
        try {
            data.put("username",username.getText().toString().trim().toLowerCase(Locale.ROOT));
            data.put("first_name",firstName.getText().toString().trim());
            data.put("last_name",lastName.getText().toString().trim());
            data.put("email",email.getText().toString().trim().toLowerCase(Locale.ROOT));
            data.put("password",password.getText().toString());
            data.put("birth_date",birthDateForApi());
            data.put("accepted_terms",terms.isChecked());
        }catch(Exception e){
            next.setEnabled(true);
            showError(getString(R.string.register_failed));
            return;
        }
        NETWORK.execute(() -> {
            String result="network_error";
            boolean ok=false;

            try {
                HttpURLConnection conn=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_REGISTER)).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(Config.READ_TIMEOUT_MS);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                conn.setRequestProperty("Accept","application/json");
                try(OutputStream os=conn.getOutputStream()){
                    os.write(data.toString().getBytes(StandardCharsets.UTF_8));
                }
                int status=conn.getResponseCode();
                InputStream stream=status>=200&&status<300?conn.getInputStream():conn.getErrorStream();
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();
                if(stream!=null){
                    byte[] bytes=new byte[2048];int count;
                    while((count=stream.read(bytes))!=-1)buffer.write(bytes,0,count);
                    stream.close();
                }
                JSONObject response=new JSONObject(buffer.toString("UTF-8"));
                ok=status==202&&response.optBoolean("ok");
                result=response.optString("error","registration_unavailable");
                conn.disconnect();
            }catch(Exception ignored){}
            final boolean success=ok;
            final String error=result;
            mainHandler.post(() -> {
                next.setEnabled(true);
                if(success){
                    ViondateOverlay.showMessage(this, getString(R.string.registration_received_title), getString(R.string.registration_received), getString(R.string.open_login), () -> {
                        startActivity(new Intent(this,LoginActivity.class));
                        finish();
                    });
                }else{
                    showError(errorMessage(error));
                }
            });
        });
    }

    private String errorMessage(String error) {
        if("account_already_exists".equals(error))return getString(R.string.account_exists);
        if("age_restriction".equals(error))return getString(R.string.birthday_invalid);
        if("registration_email_not_configured".equals(error))return getString(R.string.email_service_unavailable);
        if("too_many_requests".equals(error))return getString(R.string.too_many_attempts);
        return getString(R.string.register_failed);
    }

    private void showError(String message) {
        ViondateOverlay.showMessage(this, getString(R.string.notice_title), message, getString(R.string.ok_button), null);
    }

    private void showStep() {
        for(int i=0;i<panels.length;i++)panels[i].setVisibility(i==step-1?View.VISIBLE:View.GONE);
        progress.setMax(5);
        progress.setProgress(step);
        stepCounter.setText(getString(R.string.step_format,step));
        int[] titles={R.string.register_email_title,R.string.username_step_title,R.string.names_step_title,
                R.string.birthday_step_title,R.string.password_step_title};
        int[] subtitles={R.string.register_email_subtitle,R.string.username_step_subtitle,R.string.names_step_subtitle,
                R.string.birthday_step_subtitle,R.string.password_step_subtitle};
        stepTitle.setText(titles[step-1]);
        stepSubtitle.setText(subtitles[step-1]);
        previous.setVisibility(step==1?View.GONE:View.VISIBLE);
        next.setText(step==5?R.string.finish_profile:R.string.next_step);
    }

    private void openBirthdayPicker() {
        Calendar initial=Calendar.getInstance();
        initial.set(2000,Calendar.JANUARY,1);
        String current=birthday.getText().toString().trim();
        try {
            Date parsed=new SimpleDateFormat("dd/MM/yyyy",Locale.US).parse(current);
            if(parsed!=null)initial.setTime(parsed);
        } catch(ParseException ignored) {}
        ViondateOverlay.showDatePicker(this, initial, getString(R.string.birthday_picker_title),
                getString(R.string.cancel), (year,month,day) -> birthday.setText(
                        String.format(Locale.US,"%02d/%02d/%04d",day,month+1,year)));
    }

    private String birthDateForApi() {
        try {
            Date date=new SimpleDateFormat("dd/MM/yyyy",Locale.US)
                    .parse(birthday.getText().toString().trim());
            return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(date);
        } catch(ParseException | NullPointerException e) {
            return "";
        }
    }

    private boolean isAdult(String value) {
        try {
            Date d=new SimpleDateFormat("dd/MM/yyyy",Locale.US).parse(value);
            if(d==null||d.after(new Date()))return false;
            Calendar c=Calendar.getInstance();
            c.add(Calendar.YEAR,-18);
            return !d.after(c.getTime());
        } catch(ParseException e) {
            return false;
        }
    }
}