package com.gipril.adhan;
import android.app.Activity; import android.appwidget.*; import android.content.*; import android.os.*; import android.widget.*; import android.view.*; import java.util.*;
public class WT extends Activity {
  static AppWidgetHost host;
  @Override protected void onCreate(Bundle b){ super.onCreate(b);
    LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setBackgroundColor(0xff5d6b86); l.setPadding(0,20,0,0); float k=getResources().getDisplayMetrics().density;
    ScrollView sv=new ScrollView(this); sv.addView(l); setContentView(sv);
    Calendar c=Calendar.getInstance(PrayerTimes.TZ);
    if(getIntent().getBooleanExtra("bad",false)) RadioService.URLS[0]="https://service.webvideocore.net/nothing.m3u8";
    Locale.setDefault(new Locale("ar","EG"));
    if(getIntent().getBooleanExtra("host",false)){
      host=new AppWidgetHost(this,77); host.deleteHost(); AppWidgetManager m=AppWidgetManager.getInstance(this);
      for(int[] z:new int[][]{{313,130},{313,75},{350,190},{165,170}}){ int id=host.allocateAppWidgetId(); Bundle o=new Bundle(); o.putInt("appWidgetMinWidth",z[0]);o.putInt("appWidgetMaxWidth",z[0]);o.putInt("appWidgetMinHeight",z[1]);o.putInt("appWidgetMaxHeight",z[1]);
        boolean ok=m.bindAppWidgetIdIfAllowed(id,new ComponentName(this,CountdownWidget.class),o); android.util.Log.i("wt","bind "+ok);
        if(ok){AppWidgetHostView v=host.createView(this,id,m.getAppWidgetInfo(id)); v.setPadding(0,0,0,0); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams((int)(z[0]*k),(int)(z[1]*k)); p.topMargin=30; l.addView(v,p);} }
      host.startListening(); return; }
    Locale.setDefault(new Locale("ar","EG")); boolean tallFont=getIntent().getBooleanExtra("tall",false);
    if(tallFont){ CountdownWidget.REG=android.graphics.Typeface.createFromAsset(getAssets(),"amiri_quran.ttf"); CountdownWidget.BOLD=CountdownWidget.REG; }
    int[][] S={{313,75,313,75},{350,86,313,70},{350,170,350,170},{250,60,250,60},{165,80,165,80},{165,80,150,66},{110,40,110,40},{165,170,165,170}};
    c.set(2026,11,29,23,45,50); long a=c.getTimeInMillis(); c.set(2026,10,25,17,20,0); long d=c.getTimeInMillis();
    boolean x=getIntent().getBooleanExtra("long",false);
    for(int[] z:S){ FrameLayout f=new FrameLayout(this); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams((int)(z[2]*k),(int)(z[3]*k)); p.topMargin=22; p.gravity=1; l.addView(f,p);
      View v=CountdownWidget.view(this,z[0],z[1],x?d:a,x?d+39000000L:a+19930000L,x?"المغرب":"الفجر").apply(this,f); if(tallFont)((TextView)v.findViewById(R.id.w_chrono)).setTypeface(CountdownWidget.BOLD); f.addView(v); }
    for(int i=0;i<400;i++){ int[] h=CountdownWidget.hijri(a-200*86400000L+i*86400000L); if(h[2]==1){c.setTimeInMillis(a-200*86400000L+i*86400000L);android.util.Log.i("wt",h[0]+"-"+(h[1]+1)+"-1 = "+(c.get(1))+"-"+(c.get(2)+1)+"-"+c.get(5));} }
  } }
