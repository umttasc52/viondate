package com.viondate.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.Gravity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatchActivity extends Activity {
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private TextView profile;
    private Button like, pass;
    private String gender="any";
    private int candidateId=0;
    private boolean busy=false;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
        gender=getIntent().getStringExtra("gender_filter");if(gender==null)gender="any";
        buildUi();loadNext();
    }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setGravity(Gravity.CENTER);return t;}
    private void buildUi(){
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(24),dp(24),dp(24),dp(24));root.setBackgroundColor(0xFF0C0A16);
        final int baseLeft=root.getPaddingLeft(),baseTop=root.getPaddingTop(),baseRight=root.getPaddingRight(),baseBottom=root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root,(view,windowInsets)->{Insets bars=windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());view.setPadding(baseLeft+bars.left,baseTop+bars.top,baseRight+bars.right,baseBottom+bars.bottom);return windowInsets;});
        TextView title=text("Discover",26);root.addView(title,new LinearLayout.LayoutParams(-1,dp(60)));
        profile=text("Finding people for you…",17);profile.setPadding(dp(16),dp(24),dp(16),dp(24));root.addView(profile,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);
        pass=new Button(this);pass.setText("Pass");pass.setOnClickListener(v->decide("pass"));actions.addView(pass,new LinearLayout.LayoutParams(0,dp(56),1));
        like=new Button(this);like.setText("Like");like.setOnClickListener(v->decide("like"));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(56),1);lp.leftMargin=dp(12);actions.addView(like,lp);
        root.addView(actions,new LinearLayout.LayoutParams(-1,dp(64)));
        Button close=new Button(this);close.setText("Close");close.setOnClickListener(v->finish());root.addView(close);
        setContentView(root);
    }
    private void loading(String message){profile.setText(message);like.setEnabled(false);pass.setEnabled(false);}
    private void loadNext(){
        if(busy)return;busy=true;loading("Finding people for you…");
        NETWORK.execute(()->{
            JSONObject result=request("GET",Config.apiAction("match-next")+"&gender="+gender,null);
            main.post(()->{busy=false;if(isFinishing())return;
                if(result==null||!result.optBoolean("ok")){String error=result==null?"network_error":result.optString("error","match_search_unavailable");loading(error.equals("profile_incomplete")?"Complete your profile first: add your details, 2 photos and 2 interests.":"Could not load people. Please try again.");return;}
                if(!result.optBoolean("found")){loading("No new profiles found. Try again later.");return;}
                JSONObject c=result.optJSONObject("candidate");if(c==null){loading("No profile available.");return;}
                candidateId=c.optInt("id",0);
                String hobbies="";JSONArray arr=c.optJSONArray("hobbies");if(arr!=null)for(int i=0;i<arr.length();i++){if(i>0)hobbies+=", ";hobbies+=arr.optString(i);}
                profile.setText(c.optString("first_name")+" "+c.optString("last_name")+", "+c.optInt("age")+"\n"+c.optString("city_name")+"\n\n"+c.optString("bio")+"\n\nInterests: "+hobbies);
                like.setEnabled(true);pass.setEnabled(true);
            });
        });
    }
    private void decide(String decision){
        if(busy||candidateId<1)return;busy=true;like.setEnabled(false);pass.setEnabled(false);final int selected=candidateId;
        NETWORK.execute(()->{
            JSONObject body=new JSONObject();try{body.put("user_id",selected);body.put("decision",decision);}catch(Exception ignored){}
            JSONObject result=request("POST",Config.apiAction("match-action"),body.toString());
            main.post(()->{busy=false;if(isFinishing())return;
                if(result==null||!result.optBoolean("ok")){loading("Action failed. Please try again.");return;}
                if(result.optBoolean("matched")){
                    long matchId=result.optLong("match_id",0);
                    ViondateOverlay.showMessage(this,"It's a match!","You both liked each other.", "Start voice call",()->AgoraCallLauncher.startForMatch(this,matchId,false));
                }else loadNext();
            });
        });
    }
    private JSONObject request(String method,String url,String body){
        HttpURLConnection c=null;
        try{
            c=(HttpURLConnection)new URL(url).openConnection();c.setRequestMethod(method);c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);
            c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
            if(body!=null){c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}}
            int status=c.getResponseCode();InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();if(in==null)return null;
            StringBuilder b=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null)b.append(line);}
            return new JSONObject(b.toString());
        }catch(Exception e){return null;}finally{if(c!=null)c.disconnect();}
    }
}
