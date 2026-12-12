package com.viondate.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF090914);
        getWindow().setNavigationBarColor(0xFF090914);
        getWindow().getDecorView().setSystemUiVisibility(0);
        setContentView(R.layout.activity_main);

        Button startButton = findViewById(R.id.startButton);
        Button loginButton = findViewById(R.id.loginButton);

        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Toast.makeText(MainActivity.this,
                        "Kayıt ekranını bir sonraki aşamada hazırlıyoruz.",
                        Toast.LENGTH_SHORT).show();
            }
        });

        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Toast.makeText(MainActivity.this,
                        "Giriş ekranı sıradaki adımda eklenecek.",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}
