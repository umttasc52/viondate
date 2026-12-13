package com.viondate.app;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
public class HomeActivity extends Activity {
 @Override protected void onCreate(Bundle state) {
  super.onCreate(state); getWindow().setStatusBarColor(0xFF090914); getWindow().setNavigationBarColor(0xFF090914);
  setContentView(R.layout.activity_home);
  findViewById(R.id.openProfile).setOnClickListener(v -> openProfile());
  findViewById(R.id.completeProfileButton).setOnClickListener(v -> openProfile());
  findViewById(R.id.profileTab).setOnClickListener(v -> openProfile());
  findViewById(R.id.likesTab).setOnClickListener(v -> comingSoon());
  findViewById(R.id.messagesTab).setOnClickListener(v -> comingSoon());
 }
 private void openProfile(){ startActivity(new Intent(this, ProfileActivity.class)); }
 private void comingSoon(){ Toast.makeText(this, R.string.profile_coming_soon, Toast.LENGTH_SHORT).show(); }
}