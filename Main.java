package org.example.kural;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.speech.RecognizerIntent;
import android.provider.*;
import java.util.*;
import java.io.*;
import java.net.*;
import org.json.*;
public class Main extends Activity {
 final int navy=0xff091525,card=0xff14263b,mint=0xff72efd2,white=0xffeff6ff,muted=0xffabc0d7;
 LinearLayout root; EditText input; TextView reply,lang; SharedPreferences prefs;
 String endpoint="",model="",token=""; boolean busy;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(radius));g.setColor(color);return g;}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(7),0,dp(7));t.setLineSpacing(dp(3),1);root.addView(t);return t;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);root.addView(l);return l;}
 TextView key(LinearLayout l,String s,boolean primary,Runnable f){
 TextView t=new TextView(this);t.setText(s);t.setTextColor(primary?navy:white);t.setTypeface(Typeface.DEFAULT_BOLD);t.setTextSize(15);t.setGravity(17);t.setBackground(bg(primary?mint:card,16));t.setPadding(dp(5),dp(14),dp(5),dp(14));t.setMinHeight(dp(52));t.setOnClickListener(v->f.run());
 LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),dp(4),dp(3),dp(4));l.addView(t,p);return t;}
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("kural",0);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);
  root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff071322,0xff12263c,0xff061321}));
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(25),i.getSystemWindowInsetTop()+dp(16),dp(25),i.getSystemWindowInsetBottom()+dp(22));return i;});
  setContentView(root);
  TextView title=label("KURAL",17,mint);title.setLetterSpacing(.34f);title.setGravity(17);
  orb=new View(this){
   Paint pen=new Paint(3);
   protected void onDraw(Canvas canvas){
    float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.82f;
    if(r<1)return;
    boolean on=!Wake.status.equals("Off");
    double t=SystemClock.uptimeMillis()/350.;
    pen.setShader(new RadialGradient(x,y,r,new int[]{on?0x683fcbc9:0x40468daa,0x263997a1,0x002abbb8},null,Shader.TileMode.CLAMP));
    canvas.drawCircle(x,y,r,pen);pen.setShader(null);pen.setStyle(Paint.Style.STROKE);
    pen.setStrokeWidth(dp(1));pen.setColor(0x444cdcc3);canvas.drawCircle(x,y,r*.76f,pen);
    pen.setColor(on?mint:muted);pen.setStrokeWidth(Math.max(2,r*.035f));pen.setStrokeCap(Paint.Cap.ROUND);
    for(int i=-6;i<=6;i++){
     float h=(float)(r*(.30-Math.abs(i)*.037)*(.70+.30*Math.cos(i*1.7+(on?t:0))));
     canvas.drawLine(x+i*r*.078f,y-h,x+i*r*.078f,y+h,pen);
    }
    pen.setStyle(Paint.Style.FILL);if(on)postInvalidateDelayed(55);
   }
  };
  root.addView(orb,new LinearLayout.LayoutParams(-1,0,1));
  reply=label("",16,white);reply.setGravity(17);reply.setMinLines(2);reply.setMaxLines(3);
  LinearLayout buttons=row();
  listenButton=key(buttons,"Listen",true,this::listen);
  listenButton.setOnLongClickListener(v->{go(new Intent(this,Bridge.class).putExtra("mode","manual"));return true;});
  TextView stop=key(buttons,"Stop",false,()->{Wake.pending=null;stopService(new Intent(this,Wake.class));stopService(new Intent(this,Recorder.class));});
  stop.setOnLongClickListener(v->{if(Wake.status.equals("Off"))setup();else say("Stop listening before setup.");return true;});
 }
 View orb;TextView listenButton;
 Handler timer=new Handler(Looper.getMainLooper());
 boolean waiting;
 Runnable tick=new Runnable(){public void run(){
  boolean idle=Wake.status.equals("Off");
  reply.setText(idle?(prefs.contains("cloud")?"Ready":"Ready • No key")+"\nHold Stop for self-test":Wake.status);
  listenButton.setEnabled(idle);listenButton.setAlpha(idle?1:.55f);orb.invalidate();timer.postDelayed(this,350);
 }};
 protected void onResume(){
  super.onResume();Wake.visible=this;timer.post(tick);
  if(waiting){waiting=false;timer.postDelayed(()->{if(Wake.visible==this)begin();},400);}
 }
 protected void onPause(){if(Wake.visible==this)Wake.visible=null;timer.removeCallbacks(tick);super.onPause();}
 void say(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 boolean go(Intent i){try{startActivity(i);return true;}catch(Exception e){return false;}}
 void listen(){if(!prefs.getBoolean("configured5",false))setup();else permissions();}
 void setup(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(21),dp(8),dp(21),0);
  ScrollView wrap=new ScrollView(this);wrap.addView(box);
  Button tests=new Button(this);tests.setText("Run Self-Test");tests.setAllCaps(false);box.addView(tests);
  Button repairs=new Button(this);repairs.setText("Fix setup");repairs.setAllCaps(false);box.addView(repairs);
  TextView tip=new TextView(this);tip.setText("Say Hey Kural and Battery when prompted. Local test only. You choose whether to share the report.");box.addView(tip);
  TextView info=new TextView(this);info.setText("Listen keeps the microphone on until Stop, including while locked. Hey Kural is detected locally. In optional AI mode after wake, Gemini receives short voice turns, including nearby voices, and recent conversation. Follow-ups stay open for up to 20 seconds after replies. Web search and soft AI speech can cost money. Anyone nearby can trigger commands and hear answers.\n\nUse a fresh restricted Gemini key. Saved encrypted on this phone. If the model is missing, Kural tries Gemini Helium. Hold Stop while idle to change setup. No key removes the saved key. Use English wake commands, then say Research, Tamil question, Scan screen, or Chat voice. Research pauses listening and can use your phone speech provider. Hold Listen for manual research.");box.addView(info);
  EditText secret=new EditText(this);secret.setSingleLine();secret.setInputType(129);secret.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);secret.setSaveEnabled(false);secret.setHint(prefs.contains("cloud")?"Blank keeps saved key":"Gemini API key");box.addView(secret);
  EditText model=new EditText(this);model.setSingleLine();model.setText(prefs.getString("engine",Gemini.MODEL));model.setHint("Audio model");box.addView(model);
  CheckBox attach=new CheckBox(this);attach.setText("Share saved personal memory with Gemini for voice requests");attach.setChecked(prefs.getBoolean("attachMemory",false));box.addView(attach);
  Button memory=new Button(this);memory.setText("Personal memory");memory.setOnClickListener(v->Profile.edit(this));box.addView(memory);
  Button settings=new Button(this);settings.setText("Screen controls");settings.setOnClickListener(v->controls());box.addView(settings);
  Button direct=new Button(this);direct.setText("Background app opening");direct.setOnClickListener(v->access());box.addView(direct);
  Button studio=new Button(this);studio.setText("Preview phone voices");studio.setOnClickListener(v->Voices.picker(this));box.addView(studio);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Set up Kural").setView(wrap).setPositiveButton("Enable AI",null).setNegativeButton("Cancel",null).setNeutralButton("No key",(a,w)->{
   prefs.edit().remove("cloud").remove("iv").remove("attachMemory").putBoolean("configured5",true).apply();permissions();
  }).show();
  repairs.setOnClickListener(v->{d.dismiss();go(new Intent(this,Repairs.class));});
  tests.setOnClickListener(v->{d.dismiss();go(new Intent(this,SelfTest.class));});
  d.getButton(-1).setOnClickListener(v->{
   String k=secret.getText().toString().trim(),m=model.getText().toString().trim();
   if(Gemini.url(m).isEmpty()){model.setError("Check model ID");return;}
   if(k.isEmpty()&&!prefs.contains("cloud")){secret.setError("Enter your Gemini key");return;}
   try{if(!k.isEmpty())Vault.save(prefs,k);}catch(Exception e){say("Key storage unavailable. Try offline mode.");return;}
   prefs.edit().putBoolean("attachMemory",attach.isChecked()).putInt("style",5).putString("engine",m).putBoolean("configured5",true).apply();d.dismiss();permissions();
  });
 }
 void permissions(){
  ArrayList<String> p=new ArrayList<>();
  if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0)p.add("android.permission.RECORD_AUDIO");
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)p.add("android.permission.POST_NOTIFICATIONS");
  if(p.isEmpty())begin();else requestPermissions(p.toArray(new String[0]),42);
 }
 public void onRequestPermissionsResult(int id,String[] p,int[] results){
  super.onRequestPermissionsResult(id,p,results);if(id==42){if(Wake.visible==this)begin();else waiting=true;}
 }
 void begin(){
  if(!Wake.status.equals("Off"))return;
  if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0){
   say("Enable microphone access for Kural.");Repairs.open(this,Repairs.info(this));return;
  }
  if(VoicePolicy.askBeforeListening(Build.VERSION.SDK_INT,getSystemService(NotificationManager.class).areNotificationsEnabled())){
   new AlertDialog.Builder(this).setTitle("Notifications are off")
    .setMessage("The microphone stays active even while locked. The Stop notification and background launch prompts may be hidden. Return to the app and tap Stop to end listening.")
    .setPositiveButton("Settings",(d,w)->Repairs.notices(this)).setNeutralButton("Listen once",(d,w)->startListener()).setNegativeButton("Cancel",null).show();return;
  }
  startListener();
 }
 void startListener(){
  if(!Wake.status.equals("Off")||isFinishing())return;
  try{
   String k=Vault.read(prefs),m=prefs.getString("engine",Gemini.MODEL);
   Wake.pending=k.isEmpty()?null:new Conversation(Gemini.url(m),m,k);
   if(Wake.pending!=null)Wake.pending.useWeb=true;
   startForegroundService(new Intent(this,Wake.class));
  }catch(Exception e){Wake.pending=null;say("Could not start. Hold Stop to check setup.");}
 }
 void controls(){
  new AlertDialog.Builder(this).setTitle("Voice controls for navigation and search")
   .setMessage("Accessibility access can read and control screen elements. Kural can click labelled buttons, copy selected text, paste into focused fields, capture screenshots, swipe, go back, use available Forward controls and return Home on your voice command. It can read visible text aloud, select text and type in compatible text fields across apps. Screen data stays on this device. Your search is shared with the site when you submit. Search suggestions may use text as you type. Anyone nearby can speak commands while unlocked.\n\nSelect Kural Agent controls in Accessibility settings under Installed apps. Disable it there anytime.\n\nSay Hey Kural, Type. Wait for the prompt and speak English words. Review drafts yourself. Say Search only for a search field. Close app returns Home.")
   .setNegativeButton("Cancel",null).setPositiveButton("Accessibility settings",(d,w)->go(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))).show();
 }
 void access(){
  new AlertDialog.Builder(this).setTitle("Open apps from the Home screen")
   .setMessage("Android calls this special access “Appear on top” or “Display over other apps”. It lets apps draw over other apps. Kural does not draw any overlay. It uses this permission to request app launches while your screen is on and unlocked. Anyone nearby could trigger a launch.\n\nSelect Kural in Settings and turn the permission on or off. Without it, background launches use a notification.")
   .setNegativeButton("Cancel",null).setPositiveButton("Open settings",(d,w)->{
    Intent settings=new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));
    if(!go(settings)&&!go(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)))
     Toast.makeText(this,"Search Settings for Appear on top and select Kural.",Toast.LENGTH_LONG).show();
   }).show();
 }
}
