package com.viondate.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProfileEditActivity extends Activity {
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private EditText username,firstName,lastName,bio;
    private Button save;
    private TextView feedback;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);getWindow().setStatusBarColor(0xFF090914);getWindow().setNavigationBarColor(0xFF090914);
        if(!AuthSession.hasToken(this)){Intent i=new Intent(this,LoginActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();return;}
        setContentView(R.layout.activity_profile_edit);
        SystemBarInsets.apply(this);
        username=findViewById(R.id.editUsername);firstName=findViewById(R.id.editFirstName);lastName=findViewById(R.id.editLastName);bio=findViewById(R.id.editBio);
        save=findViewById(R.id.saveProfileButton);feedback=findViewById(R.id.profileEditFeedback);
        findViewById(R.id.editProfileBack).setOnClickListener(v->finish());save.setOnClickListener(v->saveProfile());
        loadProfile();
    }
    private void loadProfile(){
        setBusy(true);
        NETWORK.execute(()->{
            JSONObject user=null;String error=null;HttpURLConnection c=null;
            try{
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_ME)).openConnection();c.setRequestMethod("GET");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                int status=c.getResponseCode();InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null){try(InputStream s=in){byte[] b=new byte[2048];int n;while((n=s.read(b))!=-1)out.write(b,0,n);}}
                JSONObject response=new JSONObject(out.toString("UTF-8"));if(status>=200&&status<300&&response.optBoolean("ok"))user=response.optJSONObject("user");else error=response.optString("error","profile_load_failed");
            }catch(Exception e){error="profile_load_failed";}finally{if(c!=null)c.disconnect();}
            final JSONObject result=user;final String failure=error;
            main.post(()->{setBusy(false);if(isFinishing())return;if(result==null){showFeedback(getString(R.string.profile_load_failed));return;}
                username.setText(result.optString("username",""));firstName.setText(result.optString("first_name",""));lastName.setText(result.optString("last_name",""));bio.setText(result.optString("bio",""));});
        });
    }
    private void saveProfile(){
        String u=username.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
        String f=firstName.getText().toString().trim(),l=lastName.getText().toString().trim(),b=bio.getText().toString().trim();
        if(!u.matches("[a-z0-9_.]{3,32}")){username.setError(getString(R.string.username_invalid));return;}
        if(f.length()<2||f.length()>80){firstName.setError(getString(R.string.name_invalid));return;}
        if(l.length()<2||l.length()>80){lastName.setError(getString(R.string.name_invalid));return;}
        if(b.length()>300){bio.setError(getString(R.string.profile_bio_too_long));return;}
        setBusy(true);
        NETWORK.execute(()->{
            boolean ok=false;String error="profile_update_failed";HttpURLConnection c=null;
            try{
                JSONObject data=new JSONObject().put("username",u).put("first_name",f).put("last_name",l).put("bio",b);
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_UPDATE_PROFILE)).openConnection();c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));c.setRequestProperty("Content-Type","application/json; charset=UTF-8");c.setRequestProperty("Accept","application/json");
                try(OutputStream os=c.getOutputStream()){os.write(data.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode();InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null){try(InputStream s=in){byte[] bytes=new byte[2048];int n;while((n=s.read(bytes))!=-1)out.write(bytes,0,n);}}
                JSONObject response=new JSONObject(out.toString("UTF-8"));ok=status>=200&&status<300&&response.optBoolean("ok");error=response.optString("error",error);
            }catch(Exception e){error="profile_update_failed";}finally{if(c!=null)c.disconnect();}
            final boolean success=ok;final String failure=error;
            main.post(()->{setBusy(false);if(isFinishing())return;if(success){ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.profile_saved),getString(R.string.ok_button),this::finish);}
                else showFeedback("username_already_taken".equals(failure)?getString(R.string.username_already_taken):"too_many_requests".equals(failure)?getString(R.string.too_many_attempts):getString(R.string.profile_update_failed));});
        });
    }
    private void setBusy(boolean busy){save.setEnabled(!busy);username.setEnabled(!busy);firstName.setEnabled(!busy);lastName.setEnabled(!busy);bio.setEnabled(!busy);}
    private void showFeedback(String value){feedback.setText(value);feedback.setVisibility(View.VISIBLE);}
}
