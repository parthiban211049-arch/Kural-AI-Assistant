package org.example.kural;
import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.util.*;
public class ReadBack extends Activity {
 TextToSpeech tts;boolean ready;
 public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  CharSequence data=getIntent().getCharSequenceExtra(Intent.EXTRA_TEXT);
  if(data==null||data.length()==0||!Intent.ACTION_SEND.equals(getIntent().getAction())||getSystemService(KeyguardManager.class).isKeyguardLocked()){finish();return;}
  String text=data.subSequence(0,Math.min(3600,data.length())).toString();
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(44,132,44,105);setContentView(root);
  TextView caption=new TextView(this);caption.setText("Read shared text aloud"+(data.length()>3600?" • First 3600 characters":""));caption.setTextSize(18);root.addView(caption);
  ScrollView wrap=new ScrollView(this);TextView body=new TextView(this);body.setText(text);body.setTextSize(16);wrap.addView(body);root.addView(wrap,new LinearLayout.LayoutParams(-1,0,1));
  Button play=new Button(this);play.setText("Read aloud");play.setEnabled(false);root.addView(play);
  Button stop=new Button(this);stop.setText("Stop");stop.setOnClickListener(v->finish());root.addView(stop);
  tts=new TextToSpeech(this,r->{ready=r==0;play.setEnabled(ready);if(!ready)caption.setText("Install a text to speech engine first.");});
  play.setOnClickListener(v->{
   stopService(new Intent(this,Wake.class));
   Locale loc=text.matches("(?s).*[அ-௿].*")?new Locale("ta","IN"):Locale.US;
   if(!ready||!Voices.apply(this,tts,loc)||tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"shared")!=0)caption.setText("Install an offline "+loc.getDisplayLanguage()+" voice.");
  });
 }
 public void onPause(){if(tts!=null)tts.stop();super.onPause();}
 public void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
}
