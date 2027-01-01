package org.example.kural;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.util.*;
public class Repairs extends Activity {
 TextView status;
 LinearLayout box;
 TextToSpeech engine;
 int epoch;
 boolean ready;
 Button en,ta;
 void note(String text){
  TextView t=new TextView(this);t.setText(text);t.setTextSize(15);t.setTextColor(0xffccdae8);t.setPadding(0,18,0,12);box.addView(t);
 }
 Button button(String s,Runnable fn){
  Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->fn.run());box.addView(b);return b;
 }
 static Intent info(Context c){return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+c.getPackageName()));}
 static void open(Activity a,Intent... intents){
  for(Intent i:intents)try{a.startActivity(i);return;}catch(RuntimeException ignored){}
  Toast.makeText(a,"Open your phone settings manually.",Toast.LENGTH_LONG).show();
 }
 static void notices(Activity a){open(a,new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()),info(a));}
 public void onCreate(Bundle saved){
  super.onCreate(saved);
  ScrollView sc=new ScrollView(this);box=new LinearLayout(this);box.setOrientation(1);sc.setBackgroundColor(0xff09192b);
  sc.addView(box);setContentView(sc);int pad=(int)(getResources().getDisplayMetrics().density*20);
  sc.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(pad,pad+i.getSystemWindowInsetTop(),pad,pad+i.getSystemWindowInsetBottom());return i;});
  TextView head=new TextView(this);head.setText("Kural  •  Fix setup");head.setTextColor(0xff7dedcf);head.setTextSize(24);box.addView(head);
  status=new TextView(this);status.setTextSize(16);status.setTextColor(0xffeff6ff);status.setPadding(0,pad,0,pad);box.addView(status);
  button("Notification settings",()->notices(this));
  note("Allow notifications for the listening indicator, Stop action and app launch requests.");
  button("Accessibility settings",()->open(this,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
  note("Installed apps → Kural Agent controls. This optional service can read and act on your screen. Enable only if you trust this build. If it is already enabled but disconnected, turn it off and back on.");
  button("Voice setup",()->open(this,new Intent("com.android.settings.TTS_SETTINGS"),new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),new Intent(Settings.ACTION_SETTINGS)));
  note("Choose a preferred speech engine. Open its settings and download English and Tamil voices. If these options are missing, search Settings for Text-to-speech.");
  button("Install voice data",()->{
   Intent i=new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
   if(engine!=null&&ready&&engine.getDefaultEngine()!=null)i.setPackage(engine.getDefaultEngine());
   open(this,i,new Intent("com.android.settings.TTS_SETTINGS"),new Intent(Settings.ACTION_SETTINGS));
  });
  en=button("Test English",()->sample(Locale.US,"Hi, the English voice is working."));
  ta=button("தமிழ் குரல் சோதனை",()->sample(new Locale("ta","IN"),"வணக்கம். தமிழ் குரல் வேலை செய்கிறது."));
  button("Refresh checks",this::refresh);
  button("Run Self-Test again",()->{startActivity(new Intent(this,SelfTest.class));finish();});
  button("Done",this::finish);
 }
 void sample(Locale locale,String text){
  if(!ready||!Voices.apply(this,engine,locale)||engine.speak(text,TextToSpeech.QUEUE_FLUSH,null,"sample")!=0)
   Toast.makeText(this,"No usable offline voice. Check Voice setup.",1).show();
 }
 String flags(){
  return "Notifications   "+(getSystemService(NotificationManager.class).areNotificationsEnabled()?"On":"Off")+"\nScreen controls   "+(ScreenControl.current!=null?"Connected":"Disconnected");
 }
 void refresh(){
  release();int id=epoch;
  en.setEnabled(false);ta.setEnabled(false);status.setText(flags()+"\nChecking offline voices…");
  try{engine=new TextToSpeech(this,result->status.post(()->{
   if(epoch!=id||engine==null)return;
   ready=result==0;
   if(!ready){status.setText(flags()+"\nSpeech engine unavailable.");return;}
   en.setEnabled(true);ta.setEnabled(true);
   status.setText(flags()+"\nEnglish   "+Voices.inspect(this,engine,Locale.US)+"\nTamil   "+Voices.inspect(this,engine,new Locale("ta","IN")));
  }));}catch(RuntimeException e){status.setText(flags()+"\nSpeech engine unavailable.");}
  status.postDelayed(()->{if(id==epoch&&!ready)status.setText(flags()+"\nSpeech engine unavailable. Try Voice setup.");},6500);
 }
 void release(){epoch++;ready=false;if(engine!=null){engine.stop();engine.shutdown();engine=null;}}
 protected void onResume(){super.onResume();refresh();}
 protected void onPause(){release();super.onPause();}
}
