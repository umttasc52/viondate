package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.app.AlertDialog;
import android.os.Build;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends Activity {
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
    private static final ExecutorService IMAGE_NETWORK=Executors.newSingleThreadExecutor();
    private static final String FILTER_PREFS="viondate_match_filters";
    private static final String FILTER_GENDER="gender";
    private final Handler mainHandler=new Handler(Looper.getMainLooper());
    private TextView womenFilter, menFilter, everyoneFilter, filtersToggle;
    private android.view.View genderFilterPanel;
    private String selectedGender="any";
    private static final int REQUEST_HOME_PERMISSIONS=5101;
    private boolean permissionRequestInProgress=false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); getWindow().setStatusBarColor(0xFF090914); getWindow().setNavigationBarColor(0xFF090914);
        if(!AuthSession.hasToken(this)){goToLogin();return;}
        setContentView(R.layout.activity_home);
        findViewById(R.id.openProfile).setOnClickListener(v -> openProfile());
        findViewById(R.id.matchSearchButton).setOnClickListener(v -> { Intent intent = new Intent(this, MatchActivity.class); intent.putExtra("gender_filter", selectedGender); startActivity(intent); });
        filtersToggle=findViewById(R.id.homeFiltersToggle);
        genderFilterPanel=findViewById(R.id.homeGenderFilterPanel);
        womenFilter=findViewById(R.id.homeFilterWomen);
        menFilter=findViewById(R.id.homeFilterMen);
        everyoneFilter=findViewById(R.id.homeFilterEveryone);
        selectedGender=getSharedPreferences(FILTER_PREFS,MODE_PRIVATE).getString(FILTER_GENDER,"any");
        renderGenderFilter();
        genderFilterPanel.setVisibility(android.view.View.GONE);
        filtersToggle.setOnClickListener(v -> {
            boolean opening=genderFilterPanel.getVisibility()!=android.view.View.VISIBLE;
            genderFilterPanel.setVisibility(opening?android.view.View.VISIBLE:android.view.View.GONE);
            filtersToggle.setText(opening?R.string.home_filters_open:R.string.home_filters_closed);
        });
        womenFilter.setOnClickListener(v -> chooseGender("female"));
        menFilter.setOnClickListener(v -> chooseGender("male"));
        everyoneFilter.setOnClickListener(v -> chooseGender("any"));
        loadHomeAvatar();
        requestHomePermissions();
        findViewById(R.id.completeProfileButton).setOnClickListener(v -> openProfile());
        findViewById(R.id.profileTab).setOnClickListener(v -> openProfile());
        findViewById(R.id.likesTab).setOnClickListener(v -> comingSoon());
        findViewById(R.id.messagesTab).setOnClickListener(v -> comingSoon());
        findViewById(R.id.resendVerificationButton).setOnClickListener(v -> resendVerification());
        findViewById(R.id.refreshVerificationButton).setOnClickListener(v -> validateSession());
    }

    private void chooseGender(String gender){
        selectedGender=gender;
        getSharedPreferences(FILTER_PREFS,MODE_PRIVATE).edit().putString(FILTER_GENDER,gender).apply();
        renderGenderFilter();
        genderFilterPanel.setVisibility(android.view.View.GONE);
        filtersToggle.setText(R.string.home_filters_closed);
    }
    private void renderGenderFilter(){
        styleFilter(womenFilter,"female".equals(selectedGender));
        styleFilter(menFilter,"male".equals(selectedGender));
        styleFilter(everyoneFilter,"any".equals(selectedGender));
    }
    private void styleFilter(TextView option,boolean selected){
        option.setBackgroundResource(selected?R.drawable.bg_filter_option_selected:R.drawable.bg_filter_option);
        option.setTextColor(selected?0xFF211735:0xFFE9E0F6);
        option.setSelected(selected);
    }

    @Override protected void onResume(){
        super.onResume();
        if(AuthSession.hasToken(this)){
            validateSession();
            requestHomePermissions();
        }
    }

    private String[] requiredHomePermissions(){
        if(Build.VERSION.SDK_INT>=31){
            return new String[]{android.Manifest.permission.RECORD_AUDIO,android.Manifest.permission.CAMERA,android.Manifest.permission.BLUETOOTH_CONNECT};
        }
        return new String[]{android.Manifest.permission.RECORD_AUDIO,android.Manifest.permission.CAMERA};
    }

    private void requestHomePermissions(){
        if(permissionRequestInProgress||isFinishing())return;
        java.util.ArrayList<String> missing=new java.util.ArrayList<>();
        for(String permission:requiredHomePermissions()){
            if(checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED)missing.add(permission);
        }
        if(missing.isEmpty())return;
        permissionRequestInProgress=true;
        requestPermissions(missing.toArray(new String[0]),REQUEST_HOME_PERMISSIONS);
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode!=REQUEST_HOME_PERMISSIONS)return;
        permissionRequestInProgress=false;
        boolean allGranted=true;
        for(int result:grantResults)if(result!=PackageManager.PERMISSION_GRANTED)allGranted=false;
        if(allGranted)return;
        boolean canAskAgain=false;
        for(String permission:requiredHomePermissions()){
            if(checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED && shouldShowRequestPermissionRationale(permission))canAskAgain=true;
        }
        if(canAskAgain){
            new AlertDialog.Builder(this)
                .setTitle("İzinler gerekli")
                .setMessage("Sesli ve görüntülü görüşme için mikrofon, kamera ve Bluetooth izinlerini vermeniz gerekiyor.")
                .setPositiveButton("Tekrar sor",(dialog,which)->requestHomePermissions())
                .setNegativeButton("Daha sonra",(dialog,which)->{})
                .show();
        }else{
            new AlertDialog.Builder(this)
                .setTitle("İzinleri etkinleştirin")
                .setMessage("İzin isteği engellenmiş. Viondate uygulama ayarlarından mikrofon, kamera ve Bluetooth izinlerini açın.")
                .setPositiveButton("Ayarları aç",(dialog,which)->{
                    Intent intent=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:"+getPackageName()));
                    startActivity(intent);
                })
                .setNegativeButton("Daha sonra",(dialog,which)->{})
                .show();
        }
    }
    private void validateSession(){
        NETWORK.execute(() -> {
            boolean valid=false, invalidSession=false, emailVerified=false, profileComplete=false;
            String firstName="";
            JSONObject userData=null;
            HttpURLConnection connection=null;
            try{
                connection=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_ME)).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(Config.READ_TIMEOUT_MS);
                connection.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                int status=connection.getResponseCode();
                invalidSession=status==HttpURLConnection.HTTP_UNAUTHORIZED;
                InputStream in=status>=200&&status<300?connection.getInputStream():connection.getErrorStream();
                if(in!=null){
                    try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
                        StringBuilder body=new StringBuilder();
                        String line;
                        while((line=reader.readLine())!=null)body.append(line);
                        JSONObject response=new JSONObject(body.toString());
                        valid=status>=200&&status<300&&response.optBoolean("ok");
                        JSONObject user=response.optJSONObject("user");
                        if(valid&&user!=null){
                            userData=user;
                            firstName=user.optString("first_name","");
                            emailVerified=user.optBoolean("email_verified",false);
                        }
                    }
                }
            }catch(Exception ignored){
                // A timeout or connection failure is not proof that the bearer session is invalid.
            }finally{
                if(connection!=null)connection.disconnect();
            }
            if(valid&&userData!=null){
                JSONObject photos=requestJson("profile-photos");
                JSONObject hobbies=requestJson("hobbies");
                JSONArray photoItems=photos==null?null:photos.optJSONArray("items");
                JSONArray selectedItems=hobbies==null?null:hobbies.optJSONArray("selected_ids");
                int photoCount=photoItems==null?0:photoItems.length();
                int hobbyCount=selectedItems==null?0:selectedItems.length();
                boolean names=userData.optString("first_name","").trim().length()>=2&&userData.optString("last_name","").trim().length()>=2;
                boolean bio=!userData.optString("bio","").trim().isEmpty();
                boolean gender=!userData.optString("gender","").trim().isEmpty();
                boolean location=!userData.optString("country_code","").trim().isEmpty()&&!userData.optString("city_name","").trim().isEmpty();
                profileComplete=names&&bio&&gender&&location&&hobbyCount>=2&&photoCount>=2;
            }
            final boolean isProfileComplete=profileComplete;
            final boolean sessionValid=valid, sessionInvalid=invalidSession, verified=emailVerified;
            final String name=firstName;
            mainHandler.post(() -> {
                if(sessionInvalid){
                    AuthSession.clear(this);
                    goToLogin();
                    return;
                }
                if(!sessionValid)return; // Preserve the local session during network/server failures.
                TextView greeting=findViewById(R.id.homeGreeting);
                if(greeting!=null&&!name.isEmpty())greeting.setText(getString(R.string.home_greeting)+" "+name);
                findViewById(R.id.emailVerificationBanner).setVisibility(verified?android.view.View.GONE:android.view.View.VISIBLE);
                findViewById(R.id.completeProfileButton).setVisibility(isProfileComplete?android.view.View.GONE:android.view.View.VISIBLE);
            });
        });
    }

    private JSONObject requestJson(String action){
        HttpURLConnection c=null;
        try{
            c=(HttpURLConnection)new URL(Config.apiAction(action)).openConnection();
            c.setRequestMethod("GET");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);
            c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
            int status=c.getResponseCode();
            InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
            if(in==null)return null;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
                StringBuilder body=new StringBuilder();String line;
                while((line=reader.readLine())!=null)body.append(line);
                JSONObject response=new JSONObject(body.toString());
                return status>=200&&status<300&&response.optBoolean("ok")?response:null;
            }
        }catch(Exception ignored){return null;}
        finally{if(c!=null)c.disconnect();}
    }

    private void loadHomeAvatar(){
        IMAGE_NETWORK.execute(()->{
            HttpURLConnection c=null;
            try{
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_PROFILE_PHOTOS)).openConnection();
                c.setRequestMethod("GET");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                int status=c.getResponseCode();
                InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                if(in==null)return;
                JSONObject response=new JSONObject(readBody(in));
                if(status<200||status>=300||!response.optBoolean("ok"))return;
                JSONArray items=response.optJSONArray("items");
                if(items==null||items.length()==0)return;
                JSONObject first=items.optJSONObject(0);
                if(first==null)return;
                String imageUrl=first.optString("url","");
                if(imageUrl.isEmpty())return;
                HttpURLConnection imageConnection=(HttpURLConnection)new URL(imageUrl).openConnection();
                imageConnection.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                imageConnection.setReadTimeout(Config.READ_TIMEOUT_MS);
                imageConnection.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                Bitmap bitmap;
                try(InputStream imageStream=imageConnection.getInputStream()){bitmap=BitmapFactory.decodeStream(imageStream);}
                finally{imageConnection.disconnect();}
                if(bitmap!=null)mainHandler.post(()->{
                    ImageView avatar=findViewById(R.id.matchSearchButton);
                    if(avatar!=null&&!isFinishing())avatar.setImageBitmap(bitmap);
                });
            }catch(Exception ignored){}
            finally{if(c!=null)c.disconnect();}
        });
    }
    private String readBody(InputStream stream)throws Exception{
        StringBuilder body=new StringBuilder();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
            String line;while((line=reader.readLine())!=null)body.append(line);
        }
        return body.toString();
    }

    private void goToLogin(){Intent i=new Intent(this,LoginActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
    private void openProfile(){startActivity(new Intent(this,ProfileActivity.class));}
    private void resendVerification(){
        NETWORK.execute(()->{
            String result="verification_email_unavailable";
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_RESEND_VERIFICATION)).openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                c.getOutputStream().close();
                int status=c.getResponseCode();InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                if(in!=null){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] b=new byte[1024];int n;while((n=in.read(b))!=-1)out.write(b,0,n);in.close();JSONObject response=new JSONObject(out.toString("UTF-8"));result=response.optString("status",response.optString("error",result));}
                c.disconnect();
            }catch(Exception ignored){}
            final String response=result;
            mainHandler.post(()->ViondateOverlay.showMessage(this, getString(R.string.notice_title),
                    getString("verification_link_sent".equals(response)?R.string.verification_link_sent:
                    "verification_resend_too_soon".equals(response)?R.string.verification_resend_wait:
                    R.string.verification_link_failed), getString(R.string.ok_button), null));
        });
    }
    private void comingSoon(){ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.profile_coming_soon),getString(R.string.ok_button),null);}
}
