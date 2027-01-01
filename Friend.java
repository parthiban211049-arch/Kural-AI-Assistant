package org.example.kural;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.speech.RecognizerIntent;
import android.speech.tts.*;
import android.text.util.Linkify;
import java.util.*;

public class Friend extends Activity {
 static volatile PhonePlan proposal;
 static volatile long expires;
 boolean reviewOnly;
 static Conversation session;
 static String draft="";
 Conversation chat;
 LinearLayout root,feed;
 ScrollView scroll;
 EditText compose;
 TextView state,language;
 CheckBox sound,web,phone;
 TextView runTask;
 TaskRunner tasks=new TaskRunner(this);
 TextToSpeech tts;
 boolean ready,busy,foreground;
 int lang;
 final String[] languages={"English","Tamil","Tanglish"};
 final int ink=0xff0b1727,card=0xff192c43,mint=0xff79efd0,white=0xfff1f7ff,soft=0xffb3c6db;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(LinearLayout box,String s,int size,int color){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(8),dp(6),dp(8),dp(6));box.addView(v);return v;
 }
 GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(15));return d;}
 LinearLayout row(){LinearLayout v=new LinearLayout(this);root.addView(v);return v;}
 TextView action(LinearLayout box,String s,Runnable click,boolean main){
  TextView v=label(box,s,15,main?ink:white);v.setGravity(17);v.setBackground(bg(main?mint:card));v.setOnClickListener(b->click.run());
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);p.setMargins(dp(3),dp(3),dp(3),dp(3));v.setLayoutParams(p);return v;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);
  if(getIntent().getBooleanExtra("review",false)){
   reviewOnly=true;
   PhonePlan p=proposal;proposal=null;
   if(p==null||SystemClock.elapsedRealtime()>expires||Wake.status.equals("Off")){finish();return;}
   getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
   root=new LinearLayout(this);root.setOrientation(1);root.setGravity(17);root.setPadding(dp(20),dp(40),dp(20),dp(32));root.setBackgroundColor(ink);setContentView(root);
   label(root,"Review draft",23,mint);
   TextView body=label(root,p.preview(),17,white);body.setTextIsSelectable(true);body.setMaxLines(12);body.setMovementMethod(new android.text.method.ScrollingMovementMethod());
   state=label(root,"Go back to revise by voice. Nothing is sent automatically.",14,soft);
   LinearLayout options=row();action(options,"Cancel",this::finish,false);runTask=action(options,"Review",tasks::review,true);tasks.offer(p);
   return;
  }
  chat=session;session=null;if(chat==null){finish();return;}
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  lang=getIntent().getBooleanExtra("tamil",false)?1:0;
  root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(ink);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(10),dp(8)+i.getSystemWindowInsetTop(),dp(10),dp(8)+i.getSystemWindowInsetBottom());return i;});setContentView(root);
  LinearLayout top=row();action(top,"‹ Kural",this::finish,false);
  language=action(top,languages[lang],()->{lang=(lang+1)%3;language.setText(languages[lang]);},true);
  action(top,"Clear",()->{if(busy){state.setText("Tap Stop first.");return;}endLoop();tts.stop();tasks.reset();chat.memory.clear();chat.sources="";feed.removeAllViews();compose.setText("");state.setText("Chat cleared on this device.");},false);
  LinearLayout opts=row();web=new CheckBox(this);web.setText("Web search");web.setEnabled(chat.gemini()||Conversation.ROUTER.equals(chat.endpoint));web.setChecked(chat.useWeb);opts.addView(web);
  sound=new CheckBox(this);sound.setText("Read aloud");sound.setChecked(true);opts.addView(sound);
  loop=action(opts,"Voice mode",this::toggleLoop,true);
  LinearLayout taskRow=row();phone=new CheckBox(this);phone.setText("Phone tasks");taskRow.addView(phone);
  runTask=action(taskRow,"Review task",tasks::review,true);runTask.setVisibility(View.GONE);
  phone.setOnCheckedChangeListener((v,on)->{
   endLoop();tts.stop();tasks.reset();chat.memory.clear();feed.removeAllViews();
   web.setEnabled(!on&&(chat.gemini()||Conversation.ROUTER.equals(chat.endpoint)));
   if(on)web.setChecked(false);
   label(feed,on?"Phone tasks":"Friend chat",22,mint);
   label(feed,on?"Try “WhatsApp la Alex ku late ah varuven nu draft pannu”. Then say “Konjam polite ah maathu”. Tap Review when ready. You choose the contact locally. Send manually. Switching modes clears chat.":"Ask a question or turn on Voice mode.",15,white);
   label(feed,"Your words and recent turns go to your AI provider. No screen or contact list is uploaded. Avoid private details.",13,soft);
   state.setText(on?"Tasks on • Review before running":"Chat ready");
  });
  scroll=new ScrollView(this);feed=new LinearLayout(this);feed.setOrientation(1);scroll.addView(feed);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  label(feed,"Vanakkam",25,mint);
  label(feed,"Ask me anything. Turn on Phone tasks to draft messages, open apps, type or search. Switching clears the chat.",16,white);
  label(feed,"Send shares your message and up to four previous exchanges with "+android.net.Uri.parse(chat.endpoint).getHost()+". Your phone handles dictation and read-aloud. Check transcription before sending. New chat when you leave.",13,soft);
  state=label(root,"Ready • "+chat.model,13,soft);
  compose=new EditText(this);compose.setHint("Message Kural…");compose.setText(draft);draft="";compose.setTextColor(white);compose.setHintTextColor(soft);compose.setBackground(bg(card));compose.setPadding(dp(13),dp(10),dp(13),dp(10));compose.setMaxLines(4);compose.setSaveEnabled(false);root.addView(compose);
  LinearLayout buttons=row();action(buttons,"Speak",this::listen,false);action(buttons,"Stop",this::stop,false);action(buttons,"Send",this::send,true);
  tts=new TextToSpeech(this,code->ready=code==TextToSpeech.SUCCESS);
  tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
   public void onStart(String id){}
   public void onDone(String id){runOnUiThread(()->nextTurn(id));}
   public void onError(String id){runOnUiThread(()->{endLoop();state.setText("Speech unavailable. Read the text or install a voice.");});}
  });
  sound.setOnCheckedChangeListener((v,on)->{if(!on){endLoop();tts.stop();}});
 }
 boolean auto,dictating,sendAfterResume;
 int rounds;
 String spokenId="";
 void endLoop(){
  auto=false;sendAfterResume=false;spokenId="";
  if(loop!=null)loop.setText("Voice mode");
 }
 TextView loop;
 void toggleLoop(){
  if(auto){stop();return;}
  if(busy)return;
  if(!ready){state.setText("Wait for text-to-speech or install an English or Tamil voice.");return;}
  if(compose.length()>0){state.setText("Send or clear your draft before starting voice mode.");return;}
  new AlertDialog.Builder(this).setTitle("Start a voice conversation?")
   .setMessage("The phone’s speech service will listen after each answer. Transcripts are sent automatically to your provider, including nearby voices. Usage can cost money. Cancel the mic prompt or say End chat to stop. Up to ten replies per session.")
   .setNegativeButton("Cancel",null).setPositiveButton("Start",(d,w)->{sound.setChecked(true);rounds=0;auto=true;loop.setText("End voice");listen();}).show();
 }
 void nextTurn(String id){
  if(!auto||!spokenId.equals(id))return;
  spokenId="";
  if(!foreground||!sound.isChecked()||++rounds>=10){endLoop();return;}
  state.postDelayed(()->{if(auto&&foreground&&!busy&&!dictating&&compose.length()==0)listen();else endLoop();},450);
 }
 void stop(){
  endLoop();tts.stop();if(!busy)return;phone.setEnabled(true);tasks.reset();
  Conversation old=chat;old.cancel();chat=new Conversation(old.endpoint,old.model,old.token);busy=false;
  state.setText("Stopped. Next message starts fresh.");
 }
 void listen(){
  if(busy||dictating)return;dictating=true;tts.stop();
  try{startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
   .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
   .putExtra(RecognizerIntent.EXTRA_LANGUAGE,lang==0?"en-IN":"ta-IN"),11);}
  catch(Exception e){dictating=false;endLoop();state.setText("Use keyboard dictation or type your message.");}
 }
 protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);
  if(req==42){tasks.picked(result,data);return;}
  dictating=false;
  if(req==11&&result==RESULT_OK&&data!=null){
   ArrayList<String> list=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
   if(list!=null&&!list.isEmpty()&&!list.get(0).trim().isEmpty()){
    String text=list.get(0).trim();
    if(auto&&(VoiceMode.end(text.toLowerCase(Locale.ROOT).replaceAll("[.!?]+$",""))||text.equals("நிறுத்து"))){endLoop();state.setText("Voice mode ended.");return;}
    compose.setText(text);state.setText("Check your words, then tap Send.");
    sendAfterResume=auto;return;
   }
  }
  endLoop();state.setText("Voice input stopped.");
 }
 void showSuggestions(String html){
  try{
   android.webkit.WebView view=new android.webkit.WebView(this);
   android.webkit.WebSettings settings=view.getSettings();
   settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setJavaScriptEnabled(false);settings.setBlockNetworkLoads(true);
   view.setWebViewClient(new android.webkit.WebViewClient(){
    public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest r){
     android.net.Uri u=r.getUrl();
     if(r.hasGesture()&&"https".equals(u.getScheme()))try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception ignored){}
     return true;
    }
   });
   view.loadDataWithBaseURL(null,html,"text/html","UTF-8",null);
   feed.addView(view,new LinearLayout.LayoutParams(-1,dp(100)));
  }catch(RuntimeException e){label(feed,"Search suggestions unavailable",12,soft);}
 }
 void bubble(String who,String s,boolean me){
  label(feed,who,13,me?soft:mint);
  TextView body=label(feed,s,17,white);body.setBackground(bg(me?0xff20475a:card));body.setPadding(dp(14),dp(12),dp(14),dp(12));body.setTextIsSelectable(true);
  scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
 }
 void send(){
  String q=compose.getText().toString().trim();if(busy||q.isEmpty())return;
  if(q.length()>4000){state.setText("Please split this into shorter messages.");return;}
  tts.stop();busy=true;phone.setEnabled(false);tasks.offer(null);compose.setText("");bubble("YOU",q,true);state.setText("Waiting for Kural…");
  ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(compose.getWindowToken(),0);
  Conversation c=chat;int selected=lang;c.language=languages[selected];c.phone=phone.isChecked();c.useWeb=!c.phone&&web.isChecked();
  new Thread(()->{
   try{
    String raw=c.ask(q);PhonePlan plan=c.phone?PhonePlan.parse(raw):null;String answer=plan==null?raw:plan.preview();
    runOnUiThread(()->{
     if(isDestroyed()||c!=chat||c.closed)return;
     busy=false;phone.setEnabled(true);tasks.offer(plan);bubble("KURAL",answer,false);
     if(!c.suggestions.isEmpty())showSuggestions(c.suggestions);
     if(!c.sources.isEmpty()){
      TextView refs=label(feed,c.sources.trim(),13,mint);refs.setLinkTextColor(mint);Linkify.addLinks(refs,Linkify.WEB_URLS);
     }
     state.setText(c.phone?"Phone tasks • Nothing runs until reviewed":!c.sources.isEmpty()?"Source links returned":c.searched?"Web search • No links returned":"No web sources returned");
     if(sound.isChecked()&&foreground){
      spokenId="friend"+System.nanoTime();
      Locale locale=selected==1?new Locale("ta","IN"):Locale.US;
      if(!ready||!Voices.apply(this,tts,locale)||tts.speak(answer.replaceAll("https?://\\S+",""),TextToSpeech.QUEUE_FLUSH,null,spokenId)!=TextToSpeech.SUCCESS){endLoop();state.setText("Install a voice for "+locale.getDisplayLanguage()+" to hear this reply.");}
     }
    });
   }catch(Exception err){
    runOnUiThread(()->{if(isDestroyed()||c!=chat||c.closed)return;busy=false;phone.setEnabled(true);
     String problem="HTTP 402".equals(err.getMessage())?"Check provider credits or spending limit.":Reply.cloudError(err);
     if(c.gemini()&&"HTTP 400".equals(err.getMessage()))problem="Check the Gemini key, model and search availability.";
     if(c.gemini()&&"HTTP 404".equals(err.getMessage()))problem="Check the Gemini model ID in Connect AI.";
     endLoop();state.setText(problem);if(compose.length()==0)compose.setText(q);});
   }
  },"FriendChat").start();
 }
 protected void onResume(){super.onResume();foreground=true;tasks.resumeReview();if(sendAfterResume&&auto){sendAfterResume=false;send();}}
 protected void onPause(){foreground=false;if(!dictating)endLoop();if(tts!=null)tts.stop();super.onPause();}
 protected void onDestroy(){if(runTask!=null)tasks.reset();if(chat!=null)chat.cancel();if(tts!=null)tts.shutdown();super.onDestroy();}
}
