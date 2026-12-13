package com.viondate.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.InputFilter;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Calendar;
import java.util.Locale;
import java.util.ArrayList;

public final class ViondateOverlay {
    public interface DateSelectionListener { void onSelected(int year, int month, int day); }
    public interface PasswordListener { void onConfirmed(String password); }
    public interface TextInputListener { void onSubmitted(String value); }
    private ViondateOverlay() {}
    private static int dp(Activity a,int n){return (int)(n*a.getResources().getDisplayMetrics().density+0.5f);}
    private static GradientDrawable bg(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);if(stroke!=0)d.setStroke(1,stroke);return d;}
    private static TextView label(Activity a,String s,int size,int color,boolean bold){TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private static Button button(Activity a,String s,boolean primary){Button b=new Button(a);b.setText(s);b.setAllCaps(false);b.setTextSize(14);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setTextColor(primary?0xFF211735:0xFFE9E0F6);b.setBackground(bg(primary?0xFFC5A5FF:0xFF211B30,primary?0:0xFF514365,dp(a,17)));return b;}
    private static FrameLayout attach(Activity a,LinearLayout panel){FrameLayout root=(FrameLayout)a.findViewById(android.R.id.content);FrameLayout overlay=new FrameLayout(a);overlay.setBackgroundColor(0xB8000000);overlay.setClickable(true);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);lp.setMargins(dp(a,24),dp(a,20),dp(a,24),dp(a,20));overlay.addView(panel,lp);root.addView(overlay,new FrameLayout.LayoutParams(-1,-1));return overlay;}
    private static LinearLayout panel(Activity a,String title,String message){LinearLayout p=new LinearLayout(a);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(a,22),dp(a,22),dp(a,22),dp(a,20));p.setBackground(bg(0xFF171525,0xFF514365,dp(a,24)));TextView h=label(a,title,20,Color.WHITE,true);h.setGravity(Gravity.START);p.addView(h,new LinearLayout.LayoutParams(-1,-2));if(message!=null&&!message.isEmpty()){TextView m=label(a,message,14,0xFFBDB5CE,false);m.setGravity(Gravity.START);m.setLineSpacing(dp(a,3),1f);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,-2);mp.topMargin=dp(a,12);p.addView(m,mp);}return p;}
    public static void showMessage(Activity a,String title,String message,String action,Runnable callback){LinearLayout p=panel(a,title,message);Button ok=button(a,action,true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(a,52));bp.topMargin=dp(a,22);p.addView(ok,bp);FrameLayout o=attach(a,p);ok.setOnClickListener(v->{((ViewGroup)o.getParent()).removeView(o);if(callback!=null)callback.run();});}
    public static void showPasswordConfirmation(Activity a,String title,String message,String hint,String cancel,String confirm,String required,PasswordListener callback){LinearLayout p=panel(a,title,message);EditText input=new EditText(a);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setHint(hint);input.setTextColor(Color.WHITE);input.setHintTextColor(0xFF887F9B);input.setPadding(dp(a,14),0,dp(a,14),0);input.setBackground(bg(0xFF171525,0xFF514365,dp(a,14)));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(a,54));ip.topMargin=dp(a,18);p.addView(input,ip);TextView err=label(a,required,12,0xFFFF9EAA,false);err.setGravity(Gravity.START);err.setVisibility(View.GONE);p.addView(err);LinearLayout row=new LinearLayout(a);row.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(a,52));rp.topMargin=dp(a,18);p.addView(row,rp);Button no=button(a,cancel,false),yes=button(a,confirm,true);row.addView(no,new LinearLayout.LayoutParams(0,-1,1));LinearLayout.LayoutParams yp=new LinearLayout.LayoutParams(0,-1,1);yp.leftMargin=dp(a,10);row.addView(yes,yp);FrameLayout o=attach(a,p);no.setOnClickListener(v->((ViewGroup)o.getParent()).removeView(o));yes.setOnClickListener(v->{String value=input.getText().toString();if(value.trim().isEmpty()){err.setVisibility(View.VISIBLE);input.requestFocus();return;}((ViewGroup)o.getParent()).removeView(o);callback.onConfirmed(value);});}
    public static void showTextInput(Activity a,String title,String message,String hint,String cancel,String confirm,String required,int inputType,int maxLength,TextInputListener callback){
        LinearLayout p=panel(a,title,message);
        EditText input=new EditText(a);input.setSingleLine(true);input.setInputType(inputType);input.setHint(hint);
        input.setTextColor(Color.WHITE);input.setHintTextColor(0xFF887F9B);input.setPadding(dp(a,14),0,dp(a,14),0);
        input.setBackground(bg(0xFF171525,0xFF514365,dp(a,14)));
        if(maxLength>0)input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(a,54));ip.topMargin=dp(a,18);p.addView(input,ip);
        TextView err=label(a,required,12,0xFFFF9EAA,false);err.setGravity(Gravity.START);err.setVisibility(View.GONE);p.addView(err);
        LinearLayout row=new LinearLayout(a);row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(a,52));rp.topMargin=dp(a,18);p.addView(row,rp);
        Button no=button(a,cancel,false),yes=button(a,confirm,true);
        row.addView(no,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout.LayoutParams yp=new LinearLayout.LayoutParams(0,-1,1);yp.leftMargin=dp(a,10);row.addView(yes,yp);
        FrameLayout o=attach(a,p);
        no.setOnClickListener(v->((ViewGroup)o.getParent()).removeView(o));
        yes.setOnClickListener(v->{String value=input.getText().toString().trim();if(value.isEmpty()){err.setVisibility(View.VISIBLE);input.requestFocus();return;}((ViewGroup)o.getParent()).removeView(o);callback.onSubmitted(value);});
    }
    public interface SearchSelectionListener { void onSelected(String value); }
    public static void showSearchList(Activity a,String title,String hint,ArrayList<String> items,SearchSelectionListener callback){
        LinearLayout p=panel(a,title,"");
        EditText search=new EditText(a);search.setSingleLine(true);search.setHint(hint);
        search.setTextColor(Color.WHITE);search.setHintTextColor(0xFF887F9B);search.setPadding(dp(a,14),0,dp(a,14),0);
        search.setBackground(bg(0xFF211B30,0xFF514365,dp(a,14)));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(a,50));sp.topMargin=dp(a,14);p.addView(search,sp);
        ScrollView scroll=new ScrollView(a);LinearLayout.LayoutParams scp=new LinearLayout.LayoutParams(-1,dp(a,320));scp.topMargin=dp(a,10);p.addView(scroll,scp);
        LinearLayout list=new LinearLayout(a);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);
        Button close=button(a,"Close",false);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(a,48));cp.topMargin=dp(a,10);p.addView(close,cp);
        FrameLayout o=attach(a,p);
        Runnable render=()->{
            list.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
            int shown=0;
            for(String item:items){
                if(!q.isEmpty()&&!item.toLowerCase(Locale.ROOT).contains(q))continue;
                TextView row=label(a,item,15,0xFFF4EFFF,false);row.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                row.setPadding(dp(a,12),0,dp(a,12),0);row.setBackground(bg(0xFF211B30,0xFF403751,dp(a,12)));
                LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(a,46));rp.bottomMargin=dp(a,5);list.addView(row,rp);
                row.setOnClickListener(v->{((ViewGroup)o.getParent()).removeView(o);callback.onSelected(item);});
                shown++;
            }
            if(shown==0){TextView empty=label(a,"No results",13,0xFFAAA2BE,false);list.addView(empty,new LinearLayout.LayoutParams(-1,dp(a,48)));}
        };
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){render.run();}
            public void afterTextChanged(Editable e){}
        });
        close.setOnClickListener(v->((ViewGroup)o.getParent()).removeView(o));
        render.run();
    }
    public static void showDatePicker(Activity a,Calendar initial,String title,String cancel,DateSelectionListener callback){
        Calendar shown=(Calendar)initial.clone(),today=Calendar.getInstance();
        LinearLayout p=panel(a,title,"");
        LinearLayout nav=new LinearLayout(a);nav.setGravity(Gravity.CENTER);
        Button prev=button(a,"‹",false),next=button(a,"›",false);
        TextView month=label(a,"",16,Color.WHITE,true);
        nav.addView(prev,new LinearLayout.LayoutParams(dp(a,48),dp(a,44)));
        nav.addView(month,new LinearLayout.LayoutParams(0,dp(a,44),1));
        nav.addView(next,new LinearLayout.LayoutParams(dp(a,48),dp(a,44)));
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,dp(a,44));np.topMargin=dp(a,12);p.addView(nav,np);
        GridLayout grid=new GridLayout(a);grid.setColumnCount(7);
        LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,-2);gp.topMargin=dp(a,8);p.addView(grid,gp);
        Button close=button(a,cancel,false);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(a,48));cp.topMargin=dp(a,12);p.addView(close,cp);
        FrameLayout o=attach(a,p);
        boolean[] yearMode={false};
        int[] yearPage={Math.max(0,(shown.get(Calendar.YEAR)/12)*12)};
        Runnable[] render=new Runnable[1];
        render[0]=()->{
            grid.removeAllViews();
            if(yearMode[0]){
                month.setText("Select year");
                grid.setColumnCount(3);
                int startYear=yearPage[0];
                for(int i=0;i<12;i++){
                    final int year=startYear+i;
                    TextView cell=label(a,String.valueOf(year),14,year>today.get(Calendar.YEAR)?0xFF625B70:0xFFF4EFFF,year==shown.get(Calendar.YEAR));
                    cell.setBackground(bg(year==shown.get(Calendar.YEAR)?0xFF7251A8:0xFF211B30,0,dp(a,10)));
                    cell.setEnabled(year<=today.get(Calendar.YEAR));
                    cell.setOnClickListener(v->{shown.set(Calendar.YEAR,year);yearMode[0]=false;render[0].run();});
                    GridLayout.LayoutParams x=new GridLayout.LayoutParams();
                    x.width=0;x.height=dp(a,48);x.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
                    x.setMargins(dp(a,3),dp(a,3),dp(a,3),dp(a,3));grid.addView(cell,x);
                }
                prev.setEnabled(startYear>=12);
                next.setEnabled(startYear+12<=today.get(Calendar.YEAR));
            }else{
                month.setText(String.format(Locale.US,"%tB %tY",shown,shown));
                grid.setColumnCount(7);
                String[] names={"S","M","T","W","T","F","S"};
                for(String name:names){
                    TextView t=label(a,name,11,0xFF9E94B1,true);
                    GridLayout.LayoutParams x=new GridLayout.LayoutParams();
                    x.width=0;x.height=dp(a,30);x.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);grid.addView(t,x);
                }
                Calendar first=(Calendar)shown.clone();first.set(Calendar.DAY_OF_MONTH,1);
                int offset=first.get(Calendar.DAY_OF_WEEK)-Calendar.SUNDAY;
                for(int i=0;i<offset;i++){
                    View blank=new View(a);GridLayout.LayoutParams x=new GridLayout.LayoutParams();
                    x.width=0;x.height=dp(a,40);x.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);grid.addView(blank,x);
                }
                for(int day=1;day<=first.getActualMaximum(Calendar.DAY_OF_MONTH);day++){
                    final int d=day;Calendar candidate=(Calendar)shown.clone();candidate.set(Calendar.DAY_OF_MONTH,d);
                    boolean future=candidate.after(today);
                    TextView cell=label(a,String.valueOf(d),13,future?0xFF625B70:0xFFF4EFFF,false);
                    cell.setBackground(bg(candidate.get(Calendar.YEAR)==initial.get(Calendar.YEAR)&&candidate.get(Calendar.MONTH)==initial.get(Calendar.MONTH)&&d==initial.get(Calendar.DAY_OF_MONTH)?0xFF7251A8:0xFF211B30,0,dp(a,10)));
                    cell.setEnabled(!future);
                    cell.setOnClickListener(v->{((ViewGroup)o.getParent()).removeView(o);callback.onSelected(shown.get(Calendar.YEAR),shown.get(Calendar.MONTH),d);});
                    GridLayout.LayoutParams x=new GridLayout.LayoutParams();
                    x.width=0;x.height=dp(a,40);x.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
                    x.setMargins(dp(a,2),dp(a,2),dp(a,2),dp(a,2));grid.addView(cell,x);
                }
                prev.setEnabled(true);
                next.setEnabled(shown.get(Calendar.YEAR)<today.get(Calendar.YEAR)||shown.get(Calendar.MONTH)<today.get(Calendar.MONTH));
            }
        };
        month.setOnClickListener(v->{
            if(!yearMode[0]){yearMode[0]=true;yearPage[0]=Math.max(0,(shown.get(Calendar.YEAR)/12)*12);}
            else yearMode[0]=false;
            render[0].run();
        });
        prev.setOnClickListener(v->{
            if(yearMode[0])yearPage[0]=Math.max(0,yearPage[0]-12);
            else shown.add(Calendar.MONTH,-1);
            render[0].run();
        });
        next.setOnClickListener(v->{
            if(yearMode[0])yearPage[0]+=12;
            else{
                Calendar c=(Calendar)shown.clone();c.add(Calendar.MONTH,1);
                if(c.get(Calendar.YEAR)<today.get(Calendar.YEAR)||(c.get(Calendar.YEAR)==today.get(Calendar.YEAR)&&c.get(Calendar.MONTH)<=today.get(Calendar.MONTH)))shown.setTimeInMillis(c.getTimeInMillis());
            }
            render[0].run();
        });
        close.setOnClickListener(v->((ViewGroup)o.getParent()).removeView(o));
        render[0].run();
    }
}
