package com.viondate.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class RegisterActivity extends Activity {
    private static final String API_BASE = "https://mobilprof.store/viondate/api/v1/";
    private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private int step = 1;
    private EditText username, firstName, lastName, email, password, confirm, birthday, bio;
    private CheckBox terms;
    private ImageView photoPreview;
    private Uri photoUri;
    private LinearLayout[] panels;
    private TextView stepCounter, stepTitle, stepSubtitle;
    private ProgressBar progress;
    private Button previous, next;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        setContentView(R.layout.activity_register);

        username=findViewById(R.id.usernameInput); firstName=findViewById(R.id.firstNameInput);
        lastName=findViewById(R.id.lastNameInput); email=findViewById(R.id.emailInput);
        password=findViewById(R.id.passwordInput); confirm=findViewById(R.id.confirmPasswordInput);
        birthday=findViewById(R.id.birthdayInput); bio=findViewById(R.id.bioInput);
        terms=findViewById(R.id.termsCheck); photoPreview=findViewById(R.id.profilePreview);
        panels=new LinearLayout[]{findViewById(R.id.accountStep),findViewById(R.id.photoStep),
                findViewById(R.id.birthdayStep),findViewById(R.id.bioStep)};
        stepCounter=findViewById(R.id.stepCounter); stepTitle=findViewById(R.id.stepTitle);
        stepSubtitle=findViewById(R.id.stepSubtitle); progress=findViewById(R.id.stepProgress);
        previous=findViewById(R.id.previousStep); next=findViewById(R.id.nextStep);

        findViewById(R.id.backButton).setOnClickListener(v -> { if(step>1){step--;showStep();}else finish(); });
        findViewById(R.id.openLogin).setOnClickListener(v -> {
            startActivity(new Intent(this,LoginActivity.class)); finish();
        });
        findViewById(R.id.choosePhoto).setOnClickListener(v -> choosePhoto());
        previous.setOnClickListener(v -> {if(step>1){step--;showStep();}});
        next.setOnClickListener(v -> advance());
        if(state!=null){step=state.getInt("step",1);String uri=state.getString("photoUri");
            if(uri!=null){photoUri=Uri.parse(uri);photoPreview.setImageURI(photoUri);}}
        showStep();
    }

    private void advance(){
        if(step==1&&!validateAccount())return;
        if(step==3&&!isAdult(birthday.getText().toString().trim())){
            birthday.setError(getString(R.string.birthday_invalid));birthday.requestFocus();return;
        }
        if(step<4){step++;showStep();return;}
        submitRegistration();
    }


    private void submitRegistration() {
        next.setEnabled(false);
        JSONObject data = new JSONObject();
        try {
            data.put("username", username.getText().toString().trim());
            data.put("first_name", firstName.getText().toString().trim());
            data.put("last_name", lastName.getText().toString().trim());
            data.put("email", email.getText().toString().trim());
            data.put("password", password.getText().toString());
            data.put("birth_date", birthday.getText().toString().trim());
            data.put("bio", bio.getText().toString().trim());
            data.put("accepted_terms", terms.isChecked());
        } catch (Exception e) {
            next.setEnabled(true);
            showError(getString(R.string.register_failed));
            return;
        }
        NETWORK.execute(() -> {
            String result = "network_error";
            boolean ok = false;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(API_BASE + "?action=register").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("Accept", "application/json");
                try (OutputStream os = conn.getOutputStream()) { os.write(data.toString().getBytes(StandardCharsets.UTF_8)); }
                int status = conn.getResponseCode();
                InputStream stream = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                if (stream != null) {
                    byte[] bytes = new byte[2048]; int count;
                    while ((count = stream.read(bytes)) != -1) buffer.write(bytes, 0, count);
                    stream.close();
                }
                JSONObject response = new JSONObject(buffer.toString("UTF-8"));
                ok = status == 201 && response.optBoolean("ok");
                result = response.optString("error", "registration_unavailable");
                conn.disconnect();
            } catch (Exception ignored) { }
            final boolean success = ok;
            final String error = result;
            mainHandler.post(() -> {
                next.setEnabled(true);
                if (success) showVerificationDialog();
                else showError(errorMessage(error));
            });
        });
    }

    private void showVerificationDialog() {
        EditText code = new EditText(this);
        code.setSingleLine(true);
        code.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        code.setHint(R.string.verification_code_hint);
        new AlertDialog.Builder(this).setTitle(R.string.verification_title)
            .setMessage(R.string.verification_message).setView(code)
            .setPositiveButton(R.string.verify_button, (d, w) -> verifyEmail(code.getText().toString().trim()))
            .setNegativeButton(R.string.cancel, null).setCancelable(false).show();
    }

    private void verifyEmail(String code) {
        if (!code.matches("[0-9]{6}")) { showError(getString(R.string.verification_invalid)); return; }
        NETWORK.execute(() -> {
            boolean ok = false;
            try {
                JSONObject data = new JSONObject();
                data.put("email", email.getText().toString().trim());
                data.put("code", code);
                HttpURLConnection conn = (HttpURLConnection) new URL(API_BASE + "?action=verify-email").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                try (OutputStream os = conn.getOutputStream()) { os.write(data.toString().getBytes(StandardCharsets.UTF_8)); }
                int status = conn.getResponseCode();
                InputStream stream = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                if (stream != null) {
                    byte[] bytes = new byte[2048]; int count;
                    while ((count = stream.read(bytes)) != -1) buffer.write(bytes, 0, count);
                    stream.close();
                }
                JSONObject response = new JSONObject(buffer.toString("UTF-8"));
                ok = status >= 200 && status < 300 && response.optBoolean("ok");
                conn.disconnect();
            } catch (Exception ignored) { }
            final boolean verified = ok;
            mainHandler.post(() -> {
                if (verified) new AlertDialog.Builder(this).setTitle(R.string.email_verified_title)
                    .setMessage(R.string.email_verified_message)
                    .setPositiveButton(android.R.string.ok, (d, w) -> {
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.putExtra("email", email.getText().toString().trim());
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        startActivity(intent);
                        finish();
                    }).setCancelable(false).show();
                else showError(getString(R.string.verification_failed));
            });
        });
    }

    private String errorMessage(String error) {
        if ("account_already_exists".equals(error)) return getString(R.string.account_exists);
        if ("age_restriction".equals(error)) return getString(R.string.birthday_invalid);
        if ("registration_email_not_configured".equals(error)) return getString(R.string.email_service_unavailable);
        if ("too_many_requests".equals(error)) return getString(R.string.too_many_attempts);
        return getString(R.string.register_failed);
    }

    private void showError(String message) {
        new AlertDialog.Builder(this).setMessage(message).setPositiveButton(android.R.string.ok, null).show();
    }

    private boolean validateAccount(){
        if(username.getText().toString().trim().length()<3){username.setError(getString(R.string.username_invalid));username.requestFocus();return false;}
        if(!username.getText().toString().trim().matches("[A-Za-z0-9_.]+")){username.setError(getString(R.string.username_chars));username.requestFocus();return false;}
        if(firstName.getText().toString().trim().length()<2){firstName.setError(getString(R.string.name_invalid));firstName.requestFocus();return false;}
        if(lastName.getText().toString().trim().length()<2){lastName.setError(getString(R.string.name_invalid));lastName.requestFocus();return false;}
        if(!Patterns.EMAIL_ADDRESS.matcher(email.getText().toString().trim()).matches()){email.setError(getString(R.string.invalid_email));email.requestFocus();return false;}
        if(password.getText().length()<8){password.setError(getString(R.string.password_too_short));password.requestFocus();return false;}
        if(!password.getText().toString().equals(confirm.getText().toString())){confirm.setError(getString(R.string.passwords_dont_match));confirm.requestFocus();return false;}
        if(!terms.isChecked()){Toast.makeText(this,R.string.terms_required,Toast.LENGTH_SHORT).show();return false;}
        return true;
    }

    private void showStep(){
        for(int i=0;i<panels.length;i++)panels[i].setVisibility(i==step-1?View.VISIBLE:View.GONE);
        progress.setProgress(step);stepCounter.setText(getString(R.string.step_format,step));
        int[] titles={R.string.register_heading,R.string.photo_step_title,R.string.birthday_step_title,R.string.bio_step_title};
        int[] subtitles={R.string.register_subtitle,R.string.photo_step_subtitle,R.string.birthday_step_subtitle,R.string.bio_step_subtitle};
        stepTitle.setText(titles[step-1]);stepSubtitle.setText(subtitles[step-1]);
        previous.setVisibility(step==1?View.GONE:View.VISIBLE);
        next.setText(step==4?R.string.finish_profile:R.string.next_step);
    }

    private void choosePhoto(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");startActivityForResult(intent,101);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==101&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            photoUri=data.getData();try{getContentResolver().takePersistableUriPermission(photoUri,data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
            photoPreview.setImageURI(photoUri);
        }
    }

    @Override protected void onSaveInstanceState(Bundle out){
        out.putInt("step",step);if(photoUri!=null)out.putString("photoUri",photoUri.toString());super.onSaveInstanceState(out);
    }

    private boolean isAdult(String value){
        SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setLenient(false);
        try{Date d=f.parse(value);if(d==null||d.after(new Date()))return false;
            Calendar c=Calendar.getInstance();c.add(Calendar.YEAR,-18);return !d.after(c.getTime());
        }catch(ParseException e){return false;}
    }
}