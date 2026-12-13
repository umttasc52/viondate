package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends Activity {
    private static final String API_BASE="https://mobilprof.store/viondate/api/v1/";
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
    private final Handler mainHandler=new Handler(Looper.getMainLooper());
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); getWindow().setStatusBarColor(0xFF090914); getWindow().setNavigationBarColor(0xFF090914);
        if(!AuthSession.hasToken(this)){goToLogin();return;}
        setContentView(R.layout.activity_home);
        findViewById(R.id.openProfile).setOnClickListener(v -> openProfile());
        findViewById(R.id.completeProfileButton).setOnClickListener(v -> openProfile());
        findViewById(R.id.profileTab).setOnClickListener(v -> openProfile());
        findViewById(R.id.likesTab).setOnClickListener(v -> comingSoon());
        findViewById(R.id.messagesTab).setOnClickListener(v -> comingSoon());
        validateSession();
    }
    private void validateSession(){
        NETWORK.execute(() -> {
            boolean valid=false, rejected=false; String firstName="";
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(API_BASE+"?action=me").openConnection();
                c.setRequestMethod("GET");c.setConnectTimeout(12000);c.setReadTimeout(12000);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                int status=c.getResponseCode(); rejected=status==401||status==403; InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                if(in!=null){BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);r.close();
                    JSONObject response=new JSONObject(b.toString());valid=status>=200&&status<300&&response.optBoolean("ok");
                    JSONObject user=response.optJSONObject("user");if(valid&&user!=null)firstName=user.optString("first_name","");
                }c.disconnect();
            }catch(Exception ignored){}
            final boolean sessionValid=valid, sessionRejected=rejected;final String name=firstName;
            mainHandler.post(() -> {
                if(!sessionValid){AuthSession.clear(this);goToLogin();}
                else if(!name.isEmpty()){
                    TextView greeting=findViewById(R.id.homeGreeting);
                    if(greeting!=null)greeting.setText(getString(R.string.home_greeting)+" "+name);
                }
            });
        });
    }
    private void goToLogin(){Intent i=new Intent(this,LoginActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
    private void openProfile(){startActivity(new Intent(this,ProfileActivity.class));}
    private void comingSoon(){Toast.makeText(this,R.string.profile_coming_soon,Toast.LENGTH_SHORT).show();}
}
