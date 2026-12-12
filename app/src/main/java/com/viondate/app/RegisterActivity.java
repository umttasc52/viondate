package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class RegisterActivity extends Activity {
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
        Toast.makeText(this,R.string.register_backend_coming_soon,Toast.LENGTH_LONG).show();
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