package com.viondate.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.ByteArrayOutputStream;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProfileActivity extends Activity {
    private static final int PHOTO_PICK_REQUEST=6101,MAX_IMAGE_EDGE=1600,MAX_PHOTOS=4;
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor();
    private static final ExecutorService IMAGE_NETWORK=Executors.newFixedThreadPool(3);
    private final Handler mainHandler=new Handler(Looper.getMainLooper());
    private final String[] photoUrls=new String[MAX_PHOTOS];
    private final int[] serverSlots=new int[MAX_PHOTOS];
    private final Uri[] localUris=new Uri[MAX_PHOTOS];
    private GridLayout grid;
    private View profileSectionsContainer;
    private TextView profileSectionsExpandButton,profileInlineEditFeedback;
    private EditText profileEditUsername,profileEditFirstName,profileEditLastName,profileEditBio;
    private TextView genderPicker,orientationPicker;
    private String selectedGender="",selectedOrientation="";
    private Button saveInlineProfileButton;
    private GridLayout hobbiesOptions;
    private TextView hobbiesDropdownButton,hobbiesLoading,hobbiesFeedback,hobbiesCount;
    private Button saveHobbiesButton;
    private TextView countryPicker,cityPicker,locationFeedback;
    private final ArrayList<String> countryNames=new ArrayList<>();
    private final Map<String,String> countryCodes=new HashMap<>();
    private ArrayList<String> cityNames=new ArrayList<>();
    private String selectedCountryCode="",selectedCountryName="",selectedCityName="";
    private boolean countriesLoaded=false,locationBusy=false;
    private boolean countriesLoadInProgress=false,countryPickerRequested=false;
    private final JSONArray hobbyItems=new JSONArray();
    private final Set<Integer> selectedHobbies=new HashSet<>();
    private final Set<Integer> savedHobbies=new HashSet<>();
    private boolean hobbiesExpanded=false;
    private boolean hobbiesLoaded=false;
    private boolean hobbiesSaving=false;
    private boolean photosLoaded=false;
    private boolean photoLoadInProgress=false;
    private boolean photoLoadErrorVisible=false;
    private boolean profileLoadErrorVisible=false;
    private boolean photoOperationInProgress=false;
    private boolean profileSummaryLoaded=false;
    private boolean profileSummaryLoadInProgress=false;
    private TextView completionPercent,completionCount;
    private ProgressBar completionProgress;
    private LinearLayout completionMissingList;
    private ScrollView profileScrollView;
    private boolean completionDetailsExpanded=false;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);getWindow().setStatusBarColor(0xFF090914);getWindow().setNavigationBarColor(0xFF090914);
        if(!AuthSession.hasToken(this)){goToLogin();return;}setContentView(R.layout.activity_profile);SystemBarInsets.apply(this);
        findViewById(R.id.homeTab).setOnClickListener(v->{Intent i=new Intent(this,HomeActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);startActivity(i);finish();});
        findViewById(R.id.likesTab).setOnClickListener(v->comingSoon());
        findViewById(R.id.messagesTab).setOnClickListener(v->comingSoon());
        findViewById(R.id.profileSettingsButton).setOnClickListener(v->startActivity(new Intent(this,AccountSettingsActivity.class)));
        grid=findViewById(R.id.photosGridContainer);
        completionPercent=findViewById(R.id.profileCompletionPercent);
        completionCount=findViewById(R.id.profileCompletionCount);
        completionProgress=findViewById(R.id.profileCompletionProgress);
        completionMissingList=findViewById(R.id.profileCompletionMissingList);
        profileScrollView=findViewById(R.id.profileScrollView);
        findViewById(R.id.profileCompletionPanel).setOnClickListener(v->{completionDetailsExpanded=!completionDetailsExpanded;completionMissingList.setVisibility(completionDetailsExpanded?View.VISIBLE:View.GONE);});
        profileSectionsContainer=findViewById(R.id.profileSectionsContainer);
        profileSectionsExpandButton=findViewById(R.id.profileSectionsExpandButton);
        profileEditUsername=findViewById(R.id.profileEditUsername);profileEditFirstName=findViewById(R.id.profileEditFirstName);profileEditLastName=findViewById(R.id.profileEditLastName);profileEditBio=findViewById(R.id.profileEditBio);genderPicker=findViewById(R.id.genderPicker);orientationPicker=findViewById(R.id.orientationPicker);profileInlineEditFeedback=findViewById(R.id.profileInlineEditFeedback);saveInlineProfileButton=findViewById(R.id.saveInlineProfileButton);
        saveInlineProfileButton.setOnClickListener(v->saveInlineProfile());
        genderPicker.setOnClickListener(v->{if(!selectedGender.isEmpty())return;openGenderPicker();});
        orientationPicker.setOnClickListener(v->openOrientationPicker());
        profileSectionsExpandButton.setOnClickListener(v->{boolean open=profileSectionsContainer.getVisibility()!=View.VISIBLE;profileSectionsContainer.setVisibility(open?View.VISIBLE:View.GONE);profileSectionsExpandButton.setText(open?R.string.profile_sections_collapse:R.string.profile_edit_dropdown);});
        hobbiesOptions=findViewById(R.id.hobbiesOptions);
        hobbiesDropdownButton=findViewById(R.id.hobbiesDropdownButton);
        hobbiesLoading=findViewById(R.id.hobbiesLoading);
        hobbiesFeedback=findViewById(R.id.hobbiesFeedback);
        hobbiesCount=findViewById(R.id.hobbiesCount);
        saveHobbiesButton=findViewById(R.id.saveHobbiesButton);
        saveHobbiesButton.setOnClickListener(v->saveHobbies());
        countryPicker=findViewById(R.id.countryPicker);
        cityPicker=findViewById(R.id.cityPicker);
        locationFeedback=findViewById(R.id.locationFeedback);
        countryPicker.setOnClickListener(v->{if(!selectedCountryCode.isEmpty())return;openCountryPicker();});
        cityPicker.setOnClickListener(v->{if(selectedCountryName.isEmpty()){locationFeedback.setText(R.string.location_choose_country_first);locationFeedback.setVisibility(View.VISIBLE);}else if(cityNames.isEmpty())loadCities(selectedCountryName);else openCityPicker();});
        loadProfileSummary();
        hobbiesDropdownButton.setOnClickListener(v->{hobbiesExpanded=!hobbiesExpanded;updateHobbiesDropdown();});
        updateHobbiesDropdown();
        loadHobbies();
        TextView expand=findViewById(R.id.photosExpandButton);
        expand.setOnClickListener(v->{boolean open=grid.getVisibility()!=View.VISIBLE;grid.setVisibility(open?View.VISIBLE:View.GONE);expand.setText(open?R.string.photos_section_collapse:R.string.photos_section_expand);});
        renderGallery();loadPhotos();
    }
    private int dp(float n){return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,n,getResources().getDisplayMetrics());}
    private int count(){int n=0;for(String u:photoUrls)if(u!=null&&!u.isEmpty())n++;return n;}
    @Override protected void onResume(){super.onResume();if(grid!=null&&!profileSummaryLoaded&&!profileSummaryLoadInProgress)loadProfileSummary();}
    private void loadProfileSummary(){
        if(profileSummaryLoaded||profileSummaryLoadInProgress||isFinishing()||isDestroyed())return;
        profileSummaryLoadInProgress=true;
        NETWORK.execute(()->{HttpURLConnection c=null;try{
            c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_ME)).openConnection();c.setRequestMethod("GET");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
            int status=c.getResponseCode();
            InputStream stream=status>=200&&status<300?c.getInputStream():c.getErrorStream();
            JSONObject response=new JSONObject(readBody(stream));if(status<200||status>=300||!response.optBoolean("ok"))throw new IllegalStateException("profile_request_failed");JSONObject user=response.optJSONObject("user");if(user==null)return;
            String name=(user.optString("first_name","")+" "+user.optString("last_name","")).trim();String username="@"+user.optString("username","");String bio=user.isNull("bio")?"":user.optString("bio","");String gender=user.isNull("gender")?"":user.optString("gender","");String orientation=user.isNull("sexual_orientation")?"":user.optString("sexual_orientation","");String countryCode=user.isNull("country_code")?"":user.optString("country_code","");String countryName=user.isNull("country_name")?"":user.optString("country_name","");String cityName=user.isNull("city_name")?"":user.optString("city_name","");
            mainHandler.post(()->{profileSummaryLoadInProgress=false;if(isFinishing()||isDestroyed())return;((TextView)findViewById(R.id.profileDisplayName)).setText(name.isEmpty()?getString(R.string.profile_incomplete):name);((TextView)findViewById(R.id.profileDisplayUsername)).setText(username);((TextView)findViewById(R.id.profileDisplayBio)).setText(bio.isEmpty()?getString(R.string.profile_incomplete_body):bio);profileEditUsername.setText(user.optString("username",""));profileEditUsername.setEnabled(false);profileEditUsername.setFocusable(false);profileEditUsername.setAlpha(0.72f);profileEditFirstName.setText(user.optString("first_name",""));profileEditLastName.setText(user.optString("last_name",""));profileEditBio.setText(bio);selectedGender=gender;updateGenderLabel();genderPicker.setEnabled(selectedGender.isEmpty());genderPicker.setAlpha(selectedGender.isEmpty()?1f:0.72f);selectedOrientation=orientation;updateOrientationLabel();if(!countryCode.isEmpty())selectedCountryCode=countryCode;if(!countryName.isEmpty())selectedCountryName=countryName;countryPicker.setEnabled(selectedCountryCode.isEmpty());countryPicker.setAlpha(selectedCountryCode.isEmpty()?1f:0.72f);if(!cityName.isEmpty())selectedCityName=cityName;updateLocationLabels();profileSummaryLoaded=true;updateProfileMeta();updateProfileCompletion();});
        }catch(Exception e){
            mainHandler.post(()->{
                profileSummaryLoadInProgress=false;
                if(!isFinishing()&&!isDestroyed()&&!profileLoadErrorVisible){
                    profileLoadErrorVisible=true;
                    ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.profile_load_failed),getString(R.string.retry_button),()->{
                        profileLoadErrorVisible=false;
                        loadProfileSummary();
                    });
                }
            });
        }finally{if(c!=null)c.disconnect();}});
    }

    private void updateProfileCompletion(){
        if(!profileSummaryLoaded||!hobbiesLoaded||!photosLoaded||completionProgress==null)return;
        int completed=0;
        String first=profileEditFirstName.getText().toString().trim();
        String last=profileEditLastName.getText().toString().trim();
        String bio=profileEditBio.getText().toString().trim();
        if(first.length()>=2&&last.length()>=2)completed++;
        if(!bio.isEmpty())completed++;
        if(!selectedGender.isEmpty())completed++;
        if(!selectedCountryCode.isEmpty()&&!selectedCityName.isEmpty())completed++;
        if(selectedHobbies.size()>=2)completed++;
        if(count()>=2)completed++;
        int total=6;
        int percent=Math.round(completed*100f/total);
        completionProgress.setMax(total);
        completionProgress.setProgress(completed);
        completionPercent.setText(percent+"%");
        completionCount.setText(getString(R.string.profile_completion_count,completed,total));
        renderMissingProfileSteps();
    }
    private void renderMissingProfileSteps(){
        completionMissingList.removeAllViews();
        boolean missing=false;
        if(profileEditFirstName.getText().toString().trim().length()<2||profileEditLastName.getText().toString().trim().length()<2){
            missing=true;addMissingProfileStep(getString(R.string.profile_step_name),()->openProfileEditor(profileEditFirstName));
        }
        if(profileEditBio.getText().toString().trim().isEmpty()){
            missing=true;addMissingProfileStep(getString(R.string.profile_step_bio),()->openProfileEditor(profileEditBio));
        }
        if(selectedGender.isEmpty()){
            missing=true;addMissingProfileStep(getString(R.string.profile_step_gender),()->{openProfileEditor(genderPicker);openGenderPicker();});
        }
        if(selectedCountryCode.isEmpty()||selectedCityName.isEmpty()){
            missing=true;addMissingProfileStep(getString(R.string.profile_step_location),()->openProfileEditor(countryPicker));
        }
        if(selectedHobbies.size()<2){
            missing=true;addMissingProfileStep(getString(R.string.profile_step_hobbies),()->{
                openProfileEditor(hobbiesDropdownButton);
                if(!hobbiesExpanded){hobbiesExpanded=true;updateHobbiesDropdown();}
            });
        }
        if(count()<2){
            missing=true;addMissingProfileStep(getString(R.string.profile_step_photos),()->{
                openProfileEditor(findViewById(R.id.photosExpandButton));
                if(grid.getVisibility()!=View.VISIBLE){grid.setVisibility(View.VISIBLE);((TextView)findViewById(R.id.photosExpandButton)).setText(R.string.photos_section_collapse);}
            });
        }
        if(!missing){
            TextView done=new TextView(this);done.setText(R.string.profile_all_steps_complete);done.setTextColor(0xFFBCE8C8);done.setTextSize(13);done.setPadding(dp(4),dp(12),dp(4),dp(4));completionMissingList.addView(done);
        }
    }
    private void addMissingProfileStep(String label,Runnable action){
        TextView row=new TextView(this);
        row.setText("•  "+label+"     "+getString(R.string.profile_step_complete_action));
        row.setTextColor(0xFFE4D5FF);row.setTextSize(13);row.setPadding(dp(12),dp(12),dp(12),dp(12));
        GradientDrawable background=new GradientDrawable();background.setColor(0xFF211B32);background.setCornerRadius(dp(12));background.setStroke(dp(1),0xFF514267);row.setBackground(background);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(7);completionMissingList.addView(row,lp);
        row.setOnClickListener(v->action.run());
    }
    private void openProfileEditor(View target){
        if(profileSectionsContainer.getVisibility()!=View.VISIBLE){
            profileSectionsContainer.setVisibility(View.VISIBLE);
            profileSectionsExpandButton.setText(R.string.profile_sections_collapse);
        }
        Rect rect=new Rect();profileScrollView.offsetDescendantRectToMyCoords(target,rect);
        profileScrollView.post(()->profileScrollView.smoothScrollTo(0,Math.max(0,rect.top-dp(24))));
        target.requestFocus();
    }
    private void updateGenderLabel(){
        int label;
        switch(selectedGender){
            case "male":label=R.string.gender_male;break;
            case "female":label=R.string.gender_female;break;
            case "both":label=R.string.gender_both;break;
            case "non_binary":label=R.string.gender_non_binary;break;
            case "other":label=R.string.gender_other;break;
            case "prefer_not_to_say":label=R.string.gender_prefer_not_to_say;break;
            default:label=R.string.gender_choose;
        }
        genderPicker.setText(label);
    }
    private void openGenderPicker(){
        ArrayList<String> options=new ArrayList<>();
        options.add(getString(R.string.gender_male));options.add(getString(R.string.gender_female));
        options.add(getString(R.string.gender_both));options.add(getString(R.string.gender_non_binary));
        options.add(getString(R.string.gender_other));options.add(getString(R.string.gender_prefer_not_to_say));
        ViondateOverlay.showSearchList(this,getString(R.string.gender_title),getString(R.string.gender_search),options,value->{
            if(value.equals(getString(R.string.gender_male)))selectedGender="male";
            else if(value.equals(getString(R.string.gender_female)))selectedGender="female";
            else if(value.equals(getString(R.string.gender_both)))selectedGender="both";
            else if(value.equals(getString(R.string.gender_non_binary)))selectedGender="non_binary";
            else if(value.equals(getString(R.string.gender_other)))selectedGender="other";
            else selectedGender="prefer_not_to_say";
            updateGenderLabel();updateProfileCompletion();
        });
    }
    private void updateOrientationLabel(){
        int label;
        switch(selectedOrientation){
            case "heterosexual":label=R.string.orientation_heterosexual;break;
            case "gay":label=R.string.orientation_gay;break;
            case "lesbian":label=R.string.orientation_lesbian;break;
            case "bisexual":label=R.string.orientation_bisexual;break;
            case "pansexual":label=R.string.orientation_pansexual;break;
            case "asexual":label=R.string.orientation_asexual;break;
            case "queer":label=R.string.orientation_queer;break;
            case "questioning":label=R.string.orientation_questioning;break;
            case "prefer_not_to_say":label=R.string.gender_prefer_not_to_say;break;
            default:label=R.string.orientation_choose;
        }
        orientationPicker.setText(label);
    }
    private void updateProfileMeta(){
        LinearLayout container=findViewById(R.id.profileMetaContainer);
        if(container==null)return;
        container.removeAllViews();
        GridLayout grid=new GridLayout(this);grid.setColumnCount(2);
        ArrayList<String> details=new ArrayList<>();
        String username=((TextView)findViewById(R.id.profileDisplayUsername)).getText().toString().trim();
        if(!username.isEmpty()&&!username.equals(getString(R.string.profile_username_placeholder)))details.add(username);
        if(!selectedGender.isEmpty()&&!"prefer_not_to_say".equals(selectedGender))details.add(getString(R.string.gender_title)+": "+genderPicker.getText().toString());
        if(!selectedOrientation.isEmpty()&&!"prefer_not_to_say".equals(selectedOrientation))details.add(getString(R.string.orientation_title)+": "+orientationDisplayName());
        if(!selectedCountryName.isEmpty()||!selectedCityName.isEmpty()){
            String place=(selectedCityName.isEmpty()?"":selectedCityName)+(selectedCityName.isEmpty()||selectedCountryName.isEmpty()?"":" · ")+selectedCountryName;
            details.add("⌖  "+place);
        }
        for(String value:details){
            TextView chip=createProfileChip(value);
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=0;lp.height=dp(40);lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.setMargins(dp(3),dp(3),dp(3),dp(3));grid.addView(chip,lp);
        }
        if(!details.isEmpty())container.addView(grid);
        String bio=((TextView)findViewById(R.id.profileDisplayBio)).getText().toString().trim();
        if(!bio.isEmpty()&&!bio.equals(getString(R.string.profile_incomplete_body))){
            TextView bioView=new TextView(this);bioView.setText(bio);bioView.setTextColor(0xFFD8D0E8);bioView.setTextSize(13);bioView.setGravity(Gravity.CENTER);bioView.setPadding(dp(12),dp(10),dp(12),dp(10));
            GradientDrawable bg=new GradientDrawable();bg.setColor(0xFF211B32);bg.setCornerRadius(dp(14));bg.setStroke(dp(1),0xFF514267);bioView.setBackground(bg);
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.setMargins(dp(3),dp(7),dp(3),dp(2));container.addView(bioView,bp);
        }
        ArrayList<String> hobbies=new ArrayList<>();
        for(int i=0;i<hobbyItems.length();i++){
            JSONObject item=hobbyItems.optJSONObject(i);if(item!=null&&selectedHobbies.contains(item.optInt("id"))){
                String icon=item.optString("icon","");hobbies.add((icon.isEmpty()?"":icon+"  ")+item.optString("name"));
            }
        }
        if(!hobbies.isEmpty()){
            TextView heading=new TextView(this);heading.setText("INTERESTS");heading.setTextColor(0xFFB9A6D7);heading.setTextSize(10);heading.setLetterSpacing(0.12f);heading.setGravity(Gravity.CENTER);heading.setPadding(0,dp(14),0,dp(8));container.addView(heading);
            GridLayout chips=new GridLayout(this);chips.setColumnCount(2);
            for(String hobby:hobbies){
                TextView chip=createProfileChip(hobby);
                GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=0;lp.height=dp(36);lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.setMargins(dp(3),dp(3),dp(3),dp(3));chips.addView(chip,lp);
            }
            container.addView(chips);
        }
        container.setVisibility(container.getChildCount()==0?View.GONE:View.VISIBLE);
    }
    private TextView createProfileChip(String value){
        TextView chip=new TextView(this);chip.setText(value);chip.setTextColor(0xFFE9DFFF);chip.setTextSize(12);chip.setGravity(Gravity.CENTER);chip.setSingleLine(true);chip.setPadding(dp(9),0,dp(9),0);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xFF211B32);bg.setCornerRadius(dp(18));bg.setStroke(dp(1),0xFF514267);chip.setBackground(bg);return chip;
    }
    private String orientationDisplayName(){
        switch(selectedOrientation){
            case "heterosexual":return getString(R.string.orientation_heterosexual);
            case "gay":return getString(R.string.orientation_gay);
            case "lesbian":return getString(R.string.orientation_lesbian);
            case "bisexual":return getString(R.string.orientation_bisexual);
            case "pansexual":return getString(R.string.orientation_pansexual);
            case "asexual":return getString(R.string.orientation_asexual);
            case "queer":return getString(R.string.orientation_queer);
            case "questioning":return getString(R.string.orientation_questioning);
            default:return "";
        }
    }
    private void openOrientationPicker(){
        ArrayList<String> options=new ArrayList<>();
        options.add(getString(R.string.orientation_heterosexual));
        options.add(getString(R.string.orientation_gay));
        options.add(getString(R.string.orientation_lesbian));
        options.add(getString(R.string.orientation_bisexual));
        options.add(getString(R.string.orientation_pansexual));
        options.add(getString(R.string.orientation_asexual));
        options.add(getString(R.string.orientation_queer));
        options.add(getString(R.string.orientation_questioning));
        options.add(getString(R.string.gender_prefer_not_to_say));
        ViondateOverlay.showSearchList(this,getString(R.string.orientation_title),getString(R.string.orientation_search),options,value->{
            if(value.equals(getString(R.string.orientation_heterosexual)))selectedOrientation="heterosexual";
            else if(value.equals(getString(R.string.orientation_gay)))selectedOrientation="gay";
            else if(value.equals(getString(R.string.orientation_lesbian)))selectedOrientation="lesbian";
            else if(value.equals(getString(R.string.orientation_bisexual)))selectedOrientation="bisexual";
            else if(value.equals(getString(R.string.orientation_pansexual)))selectedOrientation="pansexual";
            else if(value.equals(getString(R.string.orientation_asexual)))selectedOrientation="asexual";
            else if(value.equals(getString(R.string.orientation_queer)))selectedOrientation="queer";
            else if(value.equals(getString(R.string.orientation_questioning)))selectedOrientation="questioning";
            else selectedOrientation="prefer_not_to_say";
            updateOrientationLabel();updateProfileMeta();
        });
    }
    private void saveInlineProfile(){
        String u=profileEditUsername.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
        String f=profileEditFirstName.getText().toString().trim(),l=profileEditLastName.getText().toString().trim(),b=profileEditBio.getText().toString().trim();
        if(!u.matches("[a-z0-9_.]{3,32}")){profileEditUsername.setError(getString(R.string.username_invalid));return;}
        if(f.length()<2||f.length()>80){profileEditFirstName.setError(getString(R.string.name_invalid));return;}
        if(l.length()<2||l.length()>80){profileEditLastName.setError(getString(R.string.name_invalid));return;}
        if(b.length()>300){profileEditBio.setError(getString(R.string.profile_bio_too_long));return;}
        setInlineProfileBusy(true);
        NETWORK.execute(()->{
            boolean ok=false;String error="profile_update_failed";HttpURLConnection c=null;
            try{
                JSONObject data=new JSONObject().put("username",u).put("first_name",f).put("last_name",l).put("bio",b).put("gender",selectedGender).put("sexual_orientation",selectedOrientation);
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_UPDATE_PROFILE)).openConnection();c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));c.setRequestProperty("Content-Type","application/json; charset=UTF-8");c.setRequestProperty("Accept","application/json");
                try(OutputStream os=c.getOutputStream()){os.write(data.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode();JSONObject response=new JSONObject(readBody(status>=200&&status<300?c.getInputStream():c.getErrorStream()));
                ok=status>=200&&status<300&&response.optBoolean("ok");error=response.optString("error","");
            }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
            final boolean success=ok;final String failure=error;
            mainHandler.post(()->{
                setInlineProfileBusy(false);
                if(success){
                    ((TextView)findViewById(R.id.profileDisplayName)).setText(f+" "+l);
                    ((TextView)findViewById(R.id.profileDisplayUsername)).setText("@"+u);
                    ((TextView)findViewById(R.id.profileDisplayBio)).setText(b.isEmpty()?getString(R.string.profile_incomplete_body):b);if(!selectedGender.isEmpty()){genderPicker.setEnabled(false);genderPicker.setAlpha(0.72f);}profileSummaryLoaded=true;updateProfileMeta();updateProfileCompletion();
                    profileInlineEditFeedback.setText(R.string.profile_saved);profileInlineEditFeedback.setVisibility(View.VISIBLE);
                }else{
                    profileInlineEditFeedback.setText("username_already_taken".equals(failure)?getString(R.string.username_already_taken):"too_many_requests".equals(failure)?getString(R.string.too_many_attempts):getString(R.string.profile_update_failed));
                    profileInlineEditFeedback.setVisibility(View.VISIBLE);
                }
            });
        });
    }
    private void setInlineProfileBusy(boolean busy){
        saveInlineProfileButton.setEnabled(!busy);profileEditUsername.setEnabled(!busy);profileEditFirstName.setEnabled(!busy);profileEditLastName.setEnabled(!busy);profileEditBio.setEnabled(!busy);
    }
    private void updateLocationLabels(){
        countryPicker.setText(selectedCountryName.isEmpty()?getString(R.string.location_choose_country):selectedCountryName);
        cityPicker.setText(selectedCityName.isEmpty()?getString(R.string.location_choose_city):selectedCityName);
        cityPicker.setEnabled(!selectedCountryName.isEmpty()&&!locationBusy);
    }
    private void loadCountries(){
        if(countriesLoaded||countriesLoadInProgress)return;
        countriesLoadInProgress=true;
        NETWORK.execute(()->{
            HttpURLConnection c=null;JSONArray data=null;
            try{
                c=(HttpURLConnection)new URL(Config.COUNTRIES_API_BASE_URL + "countries/iso").openConnection();
                c.setRequestMethod("GET");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);
                JSONObject response=new JSONObject(readBody(c.getInputStream()));
                if(!response.optBoolean("error"))data=response.optJSONArray("data");
            }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
            final JSONArray result=data;
            mainHandler.post(()->{
                countriesLoadInProgress=false;
                if(isFinishing()||isDestroyed())return;
                if(result==null){countryPickerRequested=false;locationFeedback.setText(R.string.location_load_failed);locationFeedback.setVisibility(View.VISIBLE);return;}
                countryNames.clear();countryCodes.clear();
                for(int i=0;i<result.length();i++){
                    JSONObject item=result.optJSONObject(i);if(item==null)continue;
                    String name=item.optString("name","").trim(),code=item.optString("Iso2","").trim().toUpperCase(java.util.Locale.ROOT);
                    if(!name.isEmpty()&&code.matches("[A-Z]{2}")){countryNames.add(name);countryCodes.put(name,code);}
                }
                Collections.sort(countryNames,String.CASE_INSENSITIVE_ORDER);countriesLoaded=true;
                if(!selectedCountryName.isEmpty()&&!countryCodes.containsKey(selectedCountryName))countryCodes.put(selectedCountryName,selectedCountryCode);
                if(countryPickerRequested){countryPickerRequested=false;openCountryPicker();}
            });
        });
    }
    private void openCountryPicker(){
        if(!countriesLoaded){countryPickerRequested=true;locationFeedback.setText(R.string.location_loading);locationFeedback.setVisibility(View.VISIBLE);loadCountries();return;}
        countryPickerRequested=false;
        ViondateOverlay.showSearchList(this,getString(R.string.location_country_title),getString(R.string.location_search_country),countryNames,name->{
            selectedCountryName=name;selectedCountryCode=countryCodes.get(name);selectedCityName="";cityNames.clear();
            updateLocationLabels();locationFeedback.setText(R.string.location_choose_city);locationFeedback.setVisibility(View.VISIBLE);
            loadCities(name);
        });
    }
    private void loadCities(String country){
        locationBusy=true;updateLocationLabels();
        NETWORK.execute(()->{
            HttpURLConnection c=null;JSONArray data=null;
            try{
                c=(HttpURLConnection)new URL(Config.COUNTRIES_API_BASE_URL + "countries/cities").openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                JSONObject payload=new JSONObject().put("country",country);
                try(OutputStream os=c.getOutputStream()){os.write(payload.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode();JSONObject response=new JSONObject(readBody(status>=200&&status<300?c.getInputStream():c.getErrorStream()));
                if(status>=200&&status<300&&!response.optBoolean("error"))data=response.optJSONArray("data");
            }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
            final JSONArray result=data;
            mainHandler.post(()->{
                locationBusy=false;updateLocationLabels();
                cityNames.clear();
                if(result==null){locationFeedback.setText(R.string.location_cities_failed);locationFeedback.setVisibility(View.VISIBLE);return;}
                for(int i=0;i<result.length();i++){String city=result.optString(i,"").trim();if(!city.isEmpty())cityNames.add(city);}
                Collections.sort(cityNames,String.CASE_INSENSITIVE_ORDER);
                locationFeedback.setText(cityNames.isEmpty()?R.string.location_cities_failed:R.string.location_city_ready);
                locationFeedback.setVisibility(View.VISIBLE);
                if(cityNames.isEmpty())return;
                openCityPicker();
            });
        });
    }
    private void openCityPicker(){
        if(cityNames.isEmpty()){locationFeedback.setText(R.string.location_loading_cities);locationFeedback.setVisibility(View.VISIBLE);return;}
        ViondateOverlay.showSearchList(this,getString(R.string.location_city_title),getString(R.string.location_search_city),cityNames,city->{
            selectedCityName=city;updateLocationLabels();saveLocation();
        });
    }
    private void saveLocation(){
        if(selectedCountryCode.isEmpty()||selectedCountryName.isEmpty()||selectedCityName.isEmpty())return;
        locationBusy=true;updateLocationLabels();
        NETWORK.execute(()->{
            HttpURLConnection c=null;boolean ok=false;String error="";int remainingDays=0;
            try{
                JSONObject payload=new JSONObject().put("country_code",selectedCountryCode).put("country_name",selectedCountryName).put("city_name",selectedCityName);
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_PROFILE_LOCATION)).openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                try(OutputStream os=c.getOutputStream()){os.write(payload.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode();JSONObject response=new JSONObject(readBody(status>=200&&status<300?c.getInputStream():c.getErrorStream()));
                ok=status>=200&&status<300&&response.optBoolean("ok");error=response.optString("error","");remainingDays=response.optInt("remaining_days",0);
            }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
            final boolean success=ok;final String failure=error;final int days=remainingDays;
            mainHandler.post(()->{
                locationBusy=false;updateLocationLabels();
                if(success){countryPicker.setEnabled(false);countryPicker.setAlpha(0.72f);updateProfileCompletion();}
                if("city_change_cooldown".equals(failure))locationFeedback.setText(getString(R.string.location_city_cooldown,days));
                else locationFeedback.setText(success?R.string.location_saved:R.string.location_save_failed);
                locationFeedback.setVisibility(View.VISIBLE);
            });
        });
    }
    private void updateHobbiesDropdown(){
        hobbiesDropdownButton.setText(hobbiesExpanded?R.string.hobbies_dropdown_open:R.string.hobbies_dropdown_closed);
        hobbiesOptions.setVisibility(hobbiesExpanded&&hobbiesLoaded?View.VISIBLE:View.GONE);
        hobbiesLoading.setVisibility(hobbiesExpanded&&!hobbiesLoaded?View.VISIBLE:View.GONE);
        if(hobbiesLoaded)hobbiesLoading.setText(R.string.hobbies_loading);
        hobbiesCount.setVisibility(hobbiesExpanded&&hobbiesLoaded?View.VISIBLE:View.GONE);
        saveHobbiesButton.setVisibility(hobbiesExpanded&&hobbiesLoaded?View.VISIBLE:View.GONE);
    }
    private void loadHobbies(){
        NETWORK.execute(()->{
            HttpURLConnection c=null;JSONArray items=null,selected=null;String error=null;
            try{
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_HOBBIES)).openConnection();
                c.setRequestMethod("GET");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                int status=c.getResponseCode();
                JSONObject response=new JSONObject(readBody(status>=200&&status<300?c.getInputStream():c.getErrorStream()));
                if(status>=200&&status<300&&response.optBoolean("ok")){
                    items=response.optJSONArray("items");selected=response.optJSONArray("selected_ids");
                }else error=response.optString("error","hobbies_load_failed");
            }catch(Exception e){error="hobbies_load_failed";}finally{if(c!=null)c.disconnect();}
            final JSONArray result=items,chosen=selected;final String failure=error;
            mainHandler.post(()->{
                if(isFinishing()||isDestroyed())return;
                if(result==null){hobbiesLoading.setText(R.string.hobbies_load_failed);hobbiesLoading.setVisibility(hobbiesExpanded?View.VISIBLE:View.GONE);return;}
                for(int i=0;i<result.length();i++)hobbyItems.put(result.optJSONObject(i));
                if(chosen!=null)for(int i=0;i<chosen.length();i++)selectedHobbies.add(chosen.optInt(i));
                savedHobbies.clear();savedHobbies.addAll(selectedHobbies);
                hobbiesLoaded=true;renderHobbies();updateHobbiesDropdown();updateHobbySelectionUi();updateProfileMeta();updateProfileCompletion();
            });
        });
    }
    private void renderHobbies(){
        hobbiesOptions.removeAllViews();
        for(int i=0;i<hobbyItems.length();i++){
            JSONObject item=hobbyItems.optJSONObject(i);if(item==null)continue;
            int id=item.optInt("id");String name=item.optString("name");String icon=item.optString("icon","");
            TextView chip=new TextView(this);
            chip.setText((icon.isEmpty()?"":icon+"  ")+name);
            chip.setTextColor(Color.WHITE);chip.setTextSize(13);chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(12),dp(11),dp(12),dp(11));
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=0;lp.height=dp(44);
            lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.setMargins(dp(4),dp(4),dp(4),dp(4));
            chip.setLayoutParams(lp);styleHobbyChip(chip,selectedHobbies.contains(id));
            chip.setOnClickListener(v->toggleHobby(id,chip));
            hobbiesOptions.addView(chip);
        }
    }
    private void styleHobbyChip(TextView view,boolean selected){
        GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(14));
        bg.setColor(selected?0xFF7547B8:0xFF211B32);
        bg.setStroke(dp(1),selected?0xFFC9A7FF:0xFF49405D);view.setBackground(bg);
    }
    private void toggleHobby(int id,TextView chip){
        if(hobbiesSaving)return;
        if(selectedHobbies.contains(id))selectedHobbies.remove(id);
        else if(selectedHobbies.size()<5)selectedHobbies.add(id);
        else{hobbiesFeedback.setText(R.string.hobbies_limit);hobbiesFeedback.setVisibility(View.VISIBLE);return;}
        styleHobbyChip(chip,selectedHobbies.contains(id));
        updateHobbySelectionUi();
    }
    private void updateHobbySelectionUi(){
        int count=selectedHobbies.size();
        hobbiesCount.setText(getString(R.string.hobbies_selection_count,count));
        saveHobbiesButton.setEnabled(!hobbiesSaving&&count>=2&&count<=5&&!selectedHobbies.equals(savedHobbies));
        if(count<2)hobbiesFeedback.setText(R.string.hobbies_minimum);
        else if(count>5)hobbiesFeedback.setText(R.string.hobbies_limit);
        else hobbiesFeedback.setText("");
        hobbiesFeedback.setVisibility(count<2||count>5?View.VISIBLE:View.GONE);
    }
    private void saveHobbies(){
        if(hobbiesSaving)return;
        int count=selectedHobbies.size();
        if(count<2){hobbiesFeedback.setText(R.string.hobbies_minimum);hobbiesFeedback.setVisibility(View.VISIBLE);return;}
        if(count>5){hobbiesFeedback.setText(R.string.hobbies_limit);hobbiesFeedback.setVisibility(View.VISIBLE);return;}
        hobbiesSaving=true;updateHobbySelectionUi();
        final JSONArray ids=new JSONArray();for(Integer id:selectedHobbies)ids.put(id);
        NETWORK.execute(()->{
            HttpURLConnection c=null;boolean ok=false;
            try{
                JSONObject payload=new JSONObject().put("hobby_ids",ids);
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_HOBBIES)).openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                try(OutputStream os=c.getOutputStream()){os.write(payload.toString().getBytes(StandardCharsets.UTF_8));}
                int status=c.getResponseCode();
                JSONObject response=new JSONObject(readBody(status>=200&&status<300?c.getInputStream():c.getErrorStream()));
                ok=status>=200&&status<300&&response.optBoolean("ok");
            }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
            final boolean success=ok;
            mainHandler.post(()->{
                hobbiesSaving=false;
                updateHobbySelectionUi();
                if(success){
                    savedHobbies.clear();savedHobbies.addAll(selectedHobbies);updateProfileMeta();updateProfileCompletion();
                    saveHobbiesButton.setEnabled(false);
                    hobbiesFeedback.setText(R.string.hobbies_saved);
                    hobbiesFeedback.setVisibility(View.VISIBLE);
                }else{
                    hobbiesFeedback.setText(R.string.hobbies_save_failed);
                    hobbiesFeedback.setVisibility(View.VISIBLE);
                }
            });
        });
    }
    private void renderGallery(){
        grid.removeAllViews();int n=count();
        for(int i=0;i<n;i++){
            final int index=i;FrameLayout tile=new FrameLayout(this);tile.setBackgroundResource(R.drawable.bg_input);
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=0;lp.height=dp(136);lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.setMargins(dp(4),dp(4),dp(4),dp(4));tile.setLayoutParams(lp);
            ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);tile.addView(image,new FrameLayout.LayoutParams(-1,-1));
            if(localUris[i]!=null)image.setImageURI(localUris[i]);else loadRemoteImage(image,photoUrls[i]);
            TextView x=new TextView(this);x.setText("×");x.setTextColor(0xFFFFFFFF);x.setTextSize(21);x.setGravity(Gravity.CENTER);x.setBackgroundResource(R.drawable.bg_photo_remove);
            FrameLayout.LayoutParams xp=new FrameLayout.LayoutParams(dp(30),dp(30),Gravity.TOP|Gravity.END);xp.setMargins(0,dp(5),dp(5),0);tile.addView(x,xp);
            x.setOnClickListener(v->deletePhoto(index));
            grid.addView(tile);
        }
        if(n<MAX_PHOTOS){
            FrameLayout addTile=new FrameLayout(this);addTile.setBackgroundResource(R.drawable.bg_input);
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=0;lp.height=dp(136);lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.setMargins(dp(4),dp(4),dp(4),dp(4));addTile.setLayoutParams(lp);
            TextView plus=new TextView(this);plus.setText("+\n"+getString(R.string.profile_photo_add));plus.setTextColor(0xFFE8DDF7);plus.setTextSize(14);plus.setGravity(Gravity.CENTER);
            addTile.addView(plus,new FrameLayout.LayoutParams(-1,-1));addTile.setOnClickListener(v->choosePhoto());grid.addView(addTile);
        }
        updateProfileCompletion();
    }
    private void choosePhoto(){
        if(!photosLoaded||photoOperationInProgress||count()>=MAX_PHOTOS)return;Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(intent,PHOTO_PICK_REQUEST);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(requestCode!=PHOTO_PICK_REQUEST||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        uploadPhoto(uri);
    }
    private byte[] compressToWebp(Uri uri)throws Exception{
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,bounds);}
        if(bounds.outWidth<=0||bounds.outHeight<=0)throw new IllegalArgumentException("invalid_image");
        int sample=1;while(Math.max(bounds.outWidth/sample,bounds.outHeight/sample)>MAX_IMAGE_EDGE)sample*=2;
        BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=sample;Bitmap bitmap;
        try(InputStream in=getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opts);}
        if(bitmap==null)throw new IllegalArgumentException("image_decode_failed");
        float scale=Math.min(1f,(float)MAX_IMAGE_EDGE/Math.max(bitmap.getWidth(),bitmap.getHeight()));
        if(scale<1f){Bitmap resized=Bitmap.createScaledBitmap(bitmap,Math.round(bitmap.getWidth()*scale),Math.round(bitmap.getHeight()*scale),true);if(resized!=bitmap)bitmap.recycle();bitmap=resized;}
        ByteArrayOutputStream out=new ByteArrayOutputStream();boolean ok=bitmap.compress(Bitmap.CompressFormat.WEBP,82,out);bitmap.recycle();
        if(!ok)throw new IllegalStateException("webp_compression_failed");byte[] bytes=out.toByteArray();if(bytes.length>5*1024*1024)throw new IllegalArgumentException("compressed_image_too_large");return bytes;
    }
    private int firstFreeSlot(){boolean[] used=new boolean[MAX_PHOTOS+1];for(int s:serverSlots)if(s>0&&s<=MAX_PHOTOS)used[s]=true;for(int i=1;i<=MAX_PHOTOS;i++)if(!used[i])return i;return -1;}
    private void uploadPhoto(Uri uri){
        if(!photosLoaded||photoOperationInProgress||count()>=MAX_PHOTOS)return;int slot=firstFreeSlot();if(slot<1)return;photoOperationInProgress=true;renderGallery();
        NETWORK.execute(()->{HttpURLConnection c=null;try{
            byte[] image=compressToWebp(uri);String boundary="Viondate"+Long.toHexString(System.nanoTime());
            c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_UPLOAD_PROFILE_PHOTO)).openConnection();c.setRequestMethod("POST");c.setConnectTimeout(Config.UPLOAD_CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.UPLOAD_READ_TIMEOUT_MS);c.setDoOutput(true);
            c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));c.setRequestProperty("Accept","application/json");c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
            ByteArrayOutputStream body=new ByteArrayOutputStream();body.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"slot\"\r\n\r\n"+slot+"\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"photo\"; filename=\"photo.webp\"\r\nContent-Type: image/webp\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(image);body.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));byte[] payload=body.toByteArray();c.setFixedLengthStreamingMode(payload.length);
            try(OutputStream os=c.getOutputStream()){os.write(payload);}int status=c.getResponseCode();JSONObject r=new JSONObject(readBody(status>=200&&status<300?c.getInputStream():c.getErrorStream()));
            if(status>=200&&status<300&&r.optBoolean("ok")){String url=r.optString("url","");mainHandler.post(()->{int pos=count();if(pos<MAX_PHOTOS){photoUrls[pos]=url;serverSlots[pos]=slot;localUris[pos]=uri;renderGallery();if(pos==0)((ImageView)findViewById(R.id.profileAvatarImage)).setImageURI(uri);}ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.photo_upload_success),getString(R.string.ok_button),null);});}
            else mainHandler.post(()->ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.photo_upload_failed),getString(R.string.ok_button),null));
        }catch(Exception e){mainHandler.post(()->ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.photo_upload_failed),getString(R.string.ok_button),null));}finally{if(c!=null)c.disconnect();mainHandler.post(()->{photoOperationInProgress=false;if(!isFinishing())renderGallery();});}});
    }
    private void loadPhotos(){
        if(photoLoadInProgress||photosLoaded||isFinishing())return;
        photoLoadInProgress=true;
        NETWORK.execute(()->{
            HttpURLConnection c=null;
            try{
                c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_PROFILE_PHOTOS)).openConnection();
                c.setRequestMethod("GET");
                c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);
                c.setReadTimeout(Config.READ_TIMEOUT_MS);
                c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
                c.setRequestProperty("Accept","application/json");
                int status=c.getResponseCode();
                InputStream stream=(status>=200&&status<300)?c.getInputStream():c.getErrorStream();
                JSONObject r=new JSONObject(readBody(stream));
                if(status<200||status>=300||!r.optBoolean("ok")){
                    throw new IllegalStateException(r.optString("error","photo_list_request_failed"));
                }
                JSONArray items=r.optJSONArray("items");
                if(items==null)throw new IllegalStateException("photo_list_invalid_response");
                String[] urls=new String[MAX_PHOTOS];
                int[] slots=new int[MAX_PHOTOS];
                int count=0;
                for(int i=0;i<items.length()&&count<MAX_PHOTOS;i++){
                    JSONObject item=items.optJSONObject(i);
                    if(item==null)continue;
                    String url=item.optString("url","");
                    int slot=item.optInt("slot",0);
                    if(url.isEmpty()||slot<1||slot>MAX_PHOTOS)continue;
                    urls[count]=url;
                    slots[count]=slot;
                    count++;
                }
                mainHandler.post(()->{
                    photoLoadInProgress=false;
                    photoLoadErrorVisible=false;
                    photosLoaded=true;
                    System.arraycopy(urls,0,photoUrls,0,MAX_PHOTOS);
                    System.arraycopy(slots,0,serverSlots,0,MAX_PHOTOS);
                    renderGallery();
                    if(photoUrls[0]!=null)loadAvatar(photoUrls[0]);
                });
            }catch(Exception e){
                mainHandler.post(()->{
                    photoLoadInProgress=false;
                    if(!isFinishing()&&!isDestroyed())showPhotoLoadError();
                });
            }finally{
                if(c!=null)c.disconnect();
            }
        });
    }
    private void showPhotoLoadError(){
        if(photoLoadErrorVisible||isFinishing()||isDestroyed())return;
        photoLoadErrorVisible=true;
        ViondateOverlay.showMessage(this,getString(R.string.notice_title),
                getString(R.string.photo_load_failed),getString(R.string.retry_button),()->{
                    photoLoadErrorVisible=false;
                    photosLoaded=false;
                    loadPhotos();
                });
    }
    private void loadRemoteImage(ImageView target,String imageUrl){
        IMAGE_NETWORK.execute(()->{HttpURLConnection c=null;try{
            c=(HttpURLConnection)new URL(imageUrl).openConnection();c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);
            c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));
            Bitmap b;try(InputStream in=c.getInputStream()){b=BitmapFactory.decodeStream(in);}
            if(b!=null)mainHandler.post(()->{if(!isFinishing())target.setImageBitmap(b);});
        }catch(Exception e){
            mainHandler.post(()->{if(!isFinishing()&&!isDestroyed())showPhotoLoadError();});
        }finally{if(c!=null)c.disconnect();}});
    }
    private void loadAvatar(String url){
        ImageView avatar=findViewById(R.id.profileAvatarImage);
        if(avatar!=null)loadRemoteImage(avatar,url);
    }
    private void deletePhoto(int index){
        int n=count();if(photoOperationInProgress||index<0||index>=n)return;if(n<=2){ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.photo_minimum_two),getString(R.string.ok_button),null);return;}
        int slot=serverSlots[index];photoOperationInProgress=true;renderGallery();NETWORK.execute(()->{HttpURLConnection c=null;try{
            c=(HttpURLConnection)new URL(Config.apiAction(Config.ACTION_DELETE_PROFILE_PHOTO)).openConnection();c.setRequestMethod("POST");c.setConnectTimeout(Config.CONNECT_TIMEOUT_MS);c.setReadTimeout(Config.READ_TIMEOUT_MS);c.setDoOutput(true);
            c.setRequestProperty("Authorization","Bearer "+AuthSession.token(this));c.setRequestProperty("Content-Type","application/json; charset=utf-8");
            byte[] body=new JSONObject().put("slot",slot).toString().getBytes(StandardCharsets.UTF_8);try(OutputStream os=c.getOutputStream()){os.write(body);}
            int status=c.getResponseCode();JSONObject r=new JSONObject(readBody(status>=200&&status<300?c.getInputStream():c.getErrorStream()));
            if(status>=200&&status<300&&r.optBoolean("ok"))mainHandler.post(()->{for(int i=index;i<MAX_PHOTOS-1;i++){photoUrls[i]=photoUrls[i+1];serverSlots[i]=serverSlots[i+1];localUris[i]=localUris[i+1];}photoUrls[MAX_PHOTOS-1]=null;serverSlots[MAX_PHOTOS-1]=0;localUris[MAX_PHOTOS-1]=null;renderGallery();if(index==0&&photoUrls[0]!=null)loadAvatar(photoUrls[0]);ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.photo_deleted),getString(R.string.ok_button),null);});
            else mainHandler.post(()->ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString("minimum_two_photos_required".equals(r.optString("error"))?R.string.photo_minimum_two:R.string.photo_delete_failed),getString(R.string.ok_button),null));
        }catch(Exception e){mainHandler.post(()->ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.photo_delete_failed),getString(R.string.ok_button),null));}finally{if(c!=null)c.disconnect();mainHandler.post(()->{photoOperationInProgress=false;if(!isFinishing())renderGallery();});}});
    }
    private String readBody(InputStream stream)throws Exception{if(stream==null)return "{}";StringBuilder b=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null)b.append(line);}return b.toString();}
    private void goToLogin(){Intent i=new Intent(this,LoginActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
    private void comingSoon(){ViondateOverlay.showMessage(this,getString(R.string.notice_title),getString(R.string.profile_coming_soon),getString(R.string.ok_button),null);}
}
