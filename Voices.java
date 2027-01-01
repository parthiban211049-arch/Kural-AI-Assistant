package org.example.kural;
import android.app.*;
import android.content.*;
import android.speech.tts.*;
import android.widget.*;
import java.util.*;
final class Voices {
 static final String[] styles={"Natural","Warm","Bright","Robot • deep","Robot • high","Soft"};
 static final float[] pitch={1,.88f,1.12f,.63f,1.46f,1.08f},speed={1,.91f,1.04f,.84f,1.13f,.93f};
 static boolean offline(Voice v,String code){
  return v!=null&&v.getLocale()!=null&&VoicePolicy.eligible(code,v.getLocale().getLanguage(),v.isNetworkConnectionRequired(),v.getFeatures()!=null&&v.getFeatures().contains("notInstalled"));
 }
 static int score(Voice v,int style){
  String n=v.getName().toLowerCase(Locale.ROOT);
  return v.getQuality()+(style==5&&n.matches(".*(female|woman|[-_]f[0-9]+).*")?2000:0);
 }
 static int style(Context c){return c.getSharedPreferences("kural",0).getInt("style",5);}
 static boolean apply(Context c,TextToSpeech engine,Locale locale){
  int i=style(c);return choose(engine,locale,i,c.getSharedPreferences("kural",0).getString("voice_"+locale.getLanguage(),""));
 }
 static boolean choose(TextToSpeech engine,Locale locale,int i,String name){
  String code=locale.getLanguage();
  List<Voice> candidates=new ArrayList<>();
  try{
   Set<Voice> voices=engine.getVoices();
   if(voices!=null)for(Voice v:voices)if(offline(v,code))candidates.add(v);
   candidates.sort((a,b)->Integer.compare(rank(b,i,name),rank(a,i,name)));
  }catch(RuntimeException ignored){}
  for(Voice v:candidates)try{
   if(engine.setVoice(v)==0&&offline(engine.getVoice(),code)){tune(engine,i);return true;}
  }catch(RuntimeException ignored){}
  Locale[] alternatives=code.equals("en")?new Locale[]{new Locale("en","IN"),locale,Locale.UK,Locale.ENGLISH}:new Locale[]{locale,new Locale(code)};
  for(Locale loc:alternatives)try{
   if(engine.setLanguage(loc)>=0&&offline(engine.getVoice(),code)){tune(engine,i);return true;}
  }catch(RuntimeException ignored){}
  return false;
 }
 static int rank(Voice v,int style,String name){
  return score(v,style)+(v.getName().equals(name)?10000:0)+("IN".equals(v.getLocale().getCountry())?50:0);
 }
 static void tune(TextToSpeech t,int i){
  if(i<0||i>=pitch.length)i=5;
  t.setPitch(pitch[i]);t.setSpeechRate(speed[i]);
 }
 static String inspect(Context c,TextToSpeech t,Locale locale){
  if(apply(c,t,locale))return "Ready";
  int local=0,remote=0,missing=0;
  try{
   Set<Voice> voices=t.getVoices();
   if(voices!=null)for(Voice v:voices){
    if(v==null||v.getLocale()==null||!locale.getLanguage().equals(v.getLocale().getLanguage()))continue;
    if(v.getFeatures()!=null&&v.getFeatures().contains("notInstalled"))missing++;
    else if(v.isNetworkConnectionRequired())remote++;else local++;
   }
   return VoicePolicy.reason(t.isLanguageAvailable(locale),local,remote,missing);
  }catch(RuntimeException e){return "Voice lookup failed. Check speech engine.";}
 }
 static void picker(Main a){
  if(!Wake.status.equals("Off")){Toast.makeText(a,"Stop listening before previewing voices.",1).show();return;}
  SharedPreferences prefs=a.getSharedPreferences("kural",0);
  LinearLayout box=new LinearLayout(a);box.setOrientation(1);int pad=a.dp(20);box.setPadding(pad,0,pad,0);
  TextView status=new TextView(a);status.setText("Loading installed voices…");box.addView(status);
  Spinner language=new Spinner(a),speaker=new Spinner(a),style=new Spinner(a);
  for(Spinner s:new Spinner[]{language,speaker,style}){box.addView(s);s.setMinimumHeight(a.dp(54));}
  language.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"English","தமிழ்"}));
  style.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,styles));style.setSelection(style(a));
  Button play=new Button(a);play.setText("▶  Preview");play.setEnabled(false);box.addView(play);
  TextView note=new TextView(a);note.setText("Style applies to commands and chat. Choose an installed voice separately for English and Tamil. Robot styles change pitch and speed. Your phone controls voice quality.");box.addView(note);
  ScrollView scroll=new ScrollView(a);scroll.addView(box);
  AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Choose your voice").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  dlg.show();dlg.getButton(-1).setEnabled(false);
  TextToSpeech[] ref=new TextToSpeech[1];
  ref[0]=new TextToSpeech(a,code->a.runOnUiThread(()->box.post(()->{
   if(!dlg.isShowing())return;
   TextToSpeech t=ref[0];
   if(code!=0||t.getVoices()==null){status.setText("Install an offline text-to-speech engine in Android settings.");return;}
   List<String> values=new ArrayList<>();
   Runnable refresh=()->{
    t.stop();boolean tamil=language.getSelectedItemPosition()==1;String lang=tamil?"ta":"en";
    values.clear();List<String> labels=new ArrayList<>();values.add("");labels.add("Automatic • offline");
    for(Voice v:t.getVoices())if(offline(v,lang)){
     values.add(v.getName());labels.add(v.getLocale().getCountry()+" • "+v.getName());
    }
    speaker.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,labels));
    speaker.setSelection(Math.max(0,values.indexOf(prefs.getString("voice_"+lang,""))));
    play.setEnabled(true);dlg.getButton(-1).setEnabled(true);
    status.setText("Select a language, voice and style. Preview before saving.");
   };
   language.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
    public void onItemSelected(AdapterView<?> p,android.view.View v,int i,long id){refresh.run();}
    public void onNothingSelected(AdapterView<?> p){}
   });refresh.run();
   android.view.View.OnClickListener click=v->{
    Locale loc=language.getSelectedItemPosition()==1?new Locale("ta","IN"):Locale.US;
    String name=values.get(Math.max(0,speaker.getSelectedItemPosition()));int i=style.getSelectedItemPosition();
    if(!choose(t,loc,i,name)){status.setText("No offline voice available. Install the language in your phone’s text-to-speech settings.");return;}
    if(v==play)t.speak(loc.getLanguage().equals("ta")?"வணக்கம். நான் குரல். இன்னைக்கு எப்படி இருக்கீங்க?":"Hi. I'm Kural. How was your day?",0,null,"demo");
    else{prefs.edit().putInt("style",i).putString("voice_"+loc.getLanguage(),name).apply();dlg.dismiss();Toast.makeText(a,styles[i]+" saved",0).show();}
   };
   play.setOnClickListener(click);dlg.getButton(-1).setOnClickListener(click);
  })));
  dlg.setOnDismissListener(d->{ref[0].stop();ref[0].shutdown();});
 }
}
