package org.example.kural;
import android.app.*;
import android.content.*;
import android.os.*;
import android.net.Uri;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import android.speech.RecognizerIntent;
import java.util.*;
public class Bridge extends Activity {
 EditText question;TextView status;CheckBox include,tamil;
 String mode;int ticket;boolean away,recognizing;
 final Handler h=new Handler(Looper.getMainLooper());
 LinearLayout box;
 Button button(String title,Runnable f){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->f.run());box.addView(b);return b;}
 void say(String s){status.setText(s);Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 boolean locked(){return getSystemService(KeyguardManager.class).isKeyguardLocked()||!getSystemService(PowerManager.class).isInteractive();}
 public void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  mode=getIntent().getStringExtra("mode");if(mode==null||locked()){finish();return;}
  ScrollView view=new ScrollView(this);box=new LinearLayout(this);box.setOrientation(1);view.addView(box);setContentView(view);
  int pad=(int)(getResources().getDisplayMetrics().density*20);box.setPadding(pad,pad*3,pad,pad*2);
  status=new TextView(this);status.setTextSize(17);status.setText("Kural pauses its mic here. Your keyboard or phone speech service handles dictation. Review before sharing.");box.addView(status);
  question=new EditText(this);question.setMinLines(2);question.setMaxLines(6);question.setSaveEnabled(false);question.setHint("Speak or type your question");box.addView(question);
  tamil=new CheckBox(this);tamil.setText("Tamil speech and reply");tamil.setChecked(mode.equals("tamil"));box.addView(tamil);
  include=new CheckBox(this);include.setText("Include memory in ChatGPT draft");box.addView(include);
  button("Speak",this::listen);button("Review ChatGPT draft",this::review);
  button("Google search",()->search(false));button("YouTube search",()->search(true));
  button("ChatGPT Voice • open app",this::voice);button("Personal memory",()->Profile.edit(this));
  button("Back to Kural",this::finish);
  stopService(new Intent(this,Wake.class));
  h.postDelayed(()->{if(isFinishing()||away||locked())return;
   if(mode.equals("voice"))voice();else if(mode.equals("memory"))Profile.edit(this);else if(!mode.equals("manual"))listen();
  },650);
 }
 void listen(){
  if(locked()||recognizing)return;
  try{recognizing=true;startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
   .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
   .putExtra(RecognizerIntent.EXTRA_LANGUAGE,tamil.isChecked()?"ta-IN":"en-IN"),71);}
  catch(Exception e){recognizing=false;say("Use keyboard dictation instead.");}
 }
 public void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);recognizing=false;
  if(req!=71||result!=RESULT_OK||data==null)return;
  ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
  if(words==null||words.isEmpty())return;
  question.setText(words.get(0));status.setText("Check the text. Choose where to use it.");
  if(mode.equals("research")||mode.equals("tamil"))h.postDelayed(this::review,300);
 }
 String q(){return question.getText().toString().trim();}
 void search(boolean yt){
  if(q().isEmpty()||locked())return;
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse((yt?"https://www.youtube.com/results?search_query=":"https://www.google.com/search?q=")+Uri.encode(q()))));}
  catch(Exception e){say("No browser found.");}
 }
 void review(){
  if(locked()||away||q().isEmpty()||isFinishing())return;
  if(SearchRules.secret("",q())){say("Remove any credentials first.");return;}
  String text=AgentPlan.prompt(q(),include.isChecked()?Profile.get(this):"",tamil.isChecked());
  new AlertDialog.Builder(this).setTitle("Check draft • send manually").setMessage(text)
   .setNegativeButton("Edit",null).setNeutralButton("Copy", (d,w)->copy(text)).setPositiveButton("Open and fill",(d,w)->open(text)).show();
 }
 void copy(String text){
  if(locked())return;
  ClipData clip=ClipData.newPlainText("Kural",text);
  PersistableBundle flags=new PersistableBundle();flags.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(flags);
  getSystemService(ClipboardManager.class).setPrimaryClip(clip);say("Copied. Paste it into ChatGPT.");
 }
 void voice(){open("");}
 void open(String text){
  if(locked())return;
  Intent i=getPackageManager().getLaunchIntentForPackage(AgentPlan.GPT);
  if(i==null){say("Install ChatGPT or use Copy and open your browser.");return;}
  if(!text.isEmpty()&&ScreenControl.current==null){say("Enable Kural Agent controls or choose Copy.");return;}
  try{startActivity(i);if(!text.isEmpty())check(text,++ticket,0);else say("Tap Voice in ChatGPT. End Voice before restarting Kural.");}
  catch(Exception e){say("Could not open ChatGPT.");}
 }
 void check(String text,int id,int tries){
  h.postDelayed(()->{
   if(id!=ticket||isDestroyed()||isFinishing()||locked())return;
   try{
    ScreenControl sc=ScreenControl.current;
    if(sc==null){say("Screen controls unavailable.");return;}
    AccessibilityNodeInfo root=sc.getRootInActiveWindow(),target=null;String app=ScreenControl.owner(root);
    boolean match=AgentPlan.GPT.equals(app);int count=0;
    if(match){
     AccessibilityNodeInfo focus=root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
     if(focus!=null&&ScreenControl.privateInput(focus)){say("Private field. Nothing typed.");return;}
    }
    if(match)for(AccessibilityNodeInfo n:ScreenControl.nodes(root,app)){
     if(n.isVisibleToUser()&&n.isEditable()){target=n;count++;}
    }
    String next=AgentPlan.decide(match,count,target==null||ScreenControl.value(target).isEmpty(),target==null||ScreenControl.editable(target,app)&&ScreenControl.searchRank(target,app)==0);
    if(next.equals("wait")&&tries<9&&(match||app.isEmpty()||app.equals(getPackageName()))){check(text,id,tries+1);return;}
    if(!next.equals("write")||target==null||!target.refresh()||!ScreenControl.editable(target,app)||!ScreenControl.value(target).isEmpty()||locked()||!app.equals(ScreenControl.owner(sc.getRootInActiveWindow()))||sc.getRootInActiveWindow().getWindowId()!=root.getWindowId()){say("No unique empty field. Go back and use Copy.");return;}
    AccessibilityNodeInfo written=target;
    Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
    if(!written.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args)){say("Typing unavailable. Go back and choose Copy.");return;}
    h.postDelayed(()->{
     if(id!=ticket||locked())return;
     try{say(written.refresh()&&ScreenControl.editable(written,app)&&text.equals(ScreenControl.value(written))?"Draft verified. Check chat and send manually.":"Check draft. No retry to avoid duplicate text.");}catch(Exception ignored){say("Please check the draft.");}
    },350);
   }catch(Exception e){say("Could not verify the draft.");}
  },tries==0?700:300);
 }
 protected void onResume(){super.onResume();if(away)ticket++;away=false;}
 protected void onPause(){away=true;super.onPause();}
 protected void onDestroy(){ticket++;h.removeCallbacksAndMessages(null);super.onDestroy();}
}
