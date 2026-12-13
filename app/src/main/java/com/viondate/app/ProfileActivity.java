package com.viondate.app;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
public class ProfileActivity extends Activity {
 @Override protected void onCreate(Bundle state) {
  super.onCreate(state); getWindow().setStatusBarColor(0xFF090914); getWindow().setNavigationBarColor(0xFF090914);
  setContentView(R.layout.activity_profile);
  findViewById(R.id.homeTab).setOnClickListener(v -> {
   Intent i=new Intent(this,HomeActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP); startActivity(i); finish();
  });
  findViewById(R.id.likesTab).setOnClickListener(v -> comingSoon());
  findViewById(R.id.messagesTab).setOnClickListener(v -> comingSoon());
  findViewById(R.id.editProfileButton).setOnClickListener(v -> comingSoon());
  findViewById(R.id.profileSettingsButton).setOnClickListener(v -> comingSoon());
 }
 private void comingSoon(){ Toast.makeText(this,R.string.profile_coming_soon,Toast.LENGTH_SHORT).show(); }
}