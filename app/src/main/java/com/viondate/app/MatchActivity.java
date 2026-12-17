package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatchActivity extends Activity {
 private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
 private final Handler main=new Handler(Looper.getMainLooper());
 private TextView status; private Button cancel; private String gender="any";
 private boolean stopped=false,requesting=false,leaving=false;
 private final Runnable poll=()->checkQueue();
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
  getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
  gender=getIntent().getStringExtra("gender_filter");if(gender==null)gender="any";
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);root.setPadding(dp(24),dp(24),dp(24),dp(24));root.setBackgroundColor(0xFF0C0A16);
  int l=root.getPaddingLeft(),t=root.getPaddingTop(),r=root.getPaddingRight(),b=root.getPaddingBottom();
  ViewCompat.setOnApplyWindowInsetsListener(root,(v,w)->{Insets i=w.getInsets(WindowInsetsCompat.Type.systemBars());v.setPadding(l+i.left,t+i.top,r+i.right,b+i.bottom);return w;});
  TextView title=new TextView(this);title.setText("VIONDATE");title.setTextColor(Color.WHITE);title.setTextSize(26);title.setGravity(Gravity.CENTER);root.addView(title,new LinearLayout.LayoutParams(-1,dp(70)));
  status=new TextView(this);status.setText("Uygun kullanıcı aranıyor…");status.setTextColor(Color.WHITE);status.setTextSize(18);status.setGravity(Gravity.CENTER);root.addView(status,new LinearLayout.LayoutParams(-1,0,1));
  cancel=new Button(this);cancel.setText("X  İptal");cancel.setOnClickListener(v->leave());root.addView(cancel,new LinearLayout.LayoutParams(-1,dp(56)));
  setContentView(root);search();
 }
 private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 private void search(){send("search");}
 private void checkQueue(){if(!stopped&&!requesting)send("status");}
 private void send(String mode){
  if(stopped||requesting)return;requesting=true;
  NETWORK.execute(()->{
   JSONObject body=new JSONObject();try{body.put("mode",mode);body.put("gender",gender);}catch(Exception ignored){}
   JSONObject result=request(body.toString());
   main.post(()->{
    requesting=false;if(stopped||isFinishing())return;
    if(result==null||!result.optBoolean("ok")){status.setText("Bağlantı kurulamadı. Yeniden deneniyor…");main.postDelayed(poll,2500);return;}
    String state=result.optString("state","searching");
    if("matched".equals(state)){
     stopped=true;long id=result.optLong("match_id",0);
     if(id>0)AgoraCallLauncher.startForMatch(this,id,false,gender);else finish();
    }else{status.setText("Eşleşme aranıyor…");main.postDelayed(poll,1800);}
   });
  });
 }
 private JSONObject request(String body){
  HttpURLConnection c=null;try{
   c=(HttpURLConnection)new URL(Config.apiAction("match-queue")).openConnection();c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
   c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
   try(OutputStream o=c.getOutputStream()){o.write(body.getBytes(StandardCharsets.UTF_8));}
   InputStream in=c.getResponseCode()<300?c.getInputStream():c.getErrorStream();if(in==null)return null;
   StringBuilder s=new StringBuilder();try(BufferedReader br=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=br.readLine())!=null)s.append(line);}
   return new JSONObject(s.toString());
  }catch(Exception e){return null;}finally{if(c!=null)c.disconnect();}
 }
 private void leave(){if(leaving)return;leaving=true;stopped=true;main.removeCallbacks(poll);finish();NETWORK.execute(()->{JSONObject b=new JSONObject();try{b.put("mode","leave");}catch(Exception ignored){}request(b.toString());});}
 @Override public void onBackPressed(){leave();}
 @Override protected void onDestroy(){stopped=true;main.removeCallbacks(poll);super.onDestroy();}
}
