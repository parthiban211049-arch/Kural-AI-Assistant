package org.example.kural;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import com.googlecode.tesseract.android.TessBaseAPI;
import org.json.JSONObject;
import org.vosk.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import static org.example.kural.DiagnosticReport.State.*;

public class SelfTest extends Activity {
 final DiagnosticReport log=new DiagnosticReport();
 final Handler ui=new Handler(Looper.getMainLooper());
 final CountDownLatch engineReady=new CountDownLatch(1);
 volatile boolean stopped,finished,foreground,engineOK;
 boolean started,launchOK,testing,hit;
 TextView title,stage,body;
 EditText field;
 Button target,stop,share,save,fix;
 LinearLayout panel,fixture;
 String version="5.3",output="";
 Thread worker;
 TextToSpeech engine;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 TextView line(LinearLayout l,String str,int size,int color){
  TextView t=new TextView(this);t.setText(str);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(8),0,dp(8));l.addView(t);return t;
 }
 Button button(LinearLayout l,String str,Runnable f){
  Button b=new Button(this);b.setText(str);b.setAllCaps(false);b.setOnClickListener(v->f.run());l.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  panel=new LinearLayout(this);panel.setOrientation(1);panel.setBackgroundColor(0xff081928);
  panel.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(18),dp(14)+i.getSystemWindowInsetTop(),dp(18),dp(12)+i.getSystemWindowInsetBottom());return i;});
  setContentView(panel);
  title=line(panel,"Kural  •  Self-test",23,0xff75eed3);
  stage=line(panel,"Preparing local checks…",18,Color.WHITE);
  fixture=new LinearLayout(this);fixture.setOrientation(LinearLayout.VERTICAL);panel.addView(fixture);
  target=new Button(this);target.setText("Kural test target");target.setAllCaps(false);
  target.setOnClickListener(v->{hit=true;target.setText("Test action received");});fixture.addView(target);
  field=new EditText(this);field.setHint("Temporary test field");field.setTextColor(Color.WHITE);field.setSaveEnabled(false);field.setShowSoftInputOnFocus(false);field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);fixture.addView(field);
  fixture.setVisibility(View.GONE);
  ScrollView scroll=new ScrollView(this);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  body=new TextView(this);body.setTextColor(0xffd4e6f5);body.setTextSize(15);body.setLineSpacing(dp(3),1);body.setTextIsSelectable(true);
  body.setText("Keep this screen open. When prompted, say Hey Kural, then wait for the Battery prompt. If you see test controls, let Kural operate them.\n\nNo recordings or private app content are saved. No report is sent automatically.");scroll.addView(body);
  fix=new Button(this);fix.setText("Fix setup and retest");fix.setAllCaps(false);fix.setVisibility(View.GONE);
  fix.setOnClickListener(v->{startActivity(new Intent(this,Repairs.class));finish();});panel.addView(fix);
  LinearLayout actions=new LinearLayout(this);panel.addView(actions);
  stop=button(actions,"Stop",()->{if(finished)finish();else cancel();});
  share=button(actions,"Share report",this::shareReport);
  save=button(actions,"Save .txt",this::saveReport);
  share.setVisibility(View.GONE);save.setVisibility(View.GONE);
  try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
  if(!Wake.status.equals("Off")){log.add(SKIP,"Listener busy","Tap Stop on the home screen, then run again.");complete(false);return;}
  if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0)requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},8);
  else probe();
 }
 public void onRequestPermissionsResult(int id,String[] perms,int[] results){super.onRequestPermissionsResult(id,perms,results);if(id==8)probe();}
 void probe(){
  if(started||finished)return;started=true;
  try{startActivityForResult(new Intent(this,Probe.class),9);}catch(RuntimeException e){schedule();}
 }
 protected void onActivityResult(int id,int rc,Intent data){
  super.onActivityResult(id,rc,data);
  if(id==9){launchOK=rc==RESULT_OK;schedule();}
  if(id==10&&rc==RESULT_OK&&data!=null&&data.getData()!=null){
   try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
    if(out==null)throw new IOException();
    out.write(output.getBytes("UTF-8"));out.flush();stage.setText("Report saved.");
   }catch(Exception e){stage.setText("Could not save. Try Share report.");}
  }
 }
 void schedule(){
  ui.postDelayed(()->{
   if(finished||isFinishing()||isDestroyed())return;
   if(!foreground){cancel();return;}
   testing=true;
   try{engine=new TextToSpeech(this,r->{engineOK=r==0;engineReady.countDown();});}catch(Exception e){engineReady.countDown();}
   worker=new Thread(this::runChecks,"KuralDiagnostics");worker.start();
  },400);
 }
 protected void onResume(){super.onResume();foreground=true;}
 protected void onPause(){foreground=false;if(testing&&!finished)cancel();super.onPause();}
 protected void onDestroy(){stopped=true;if(worker!=null)worker.interrupt();ui.removeCallbacksAndMessages(null);if(engine!=null)engine.shutdown();super.onDestroy();}
 void cancel(){
  stopped=true;if(worker!=null)worker.interrupt();
  complete(false);
 }
 void complete(boolean done){
  if(finished||isDestroyed())return;
  finished=true;testing=false;
  getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  fixture.setVisibility(View.GONE);
  stage.setText(done?"Review before sharing":"Stopped • Partial report");
  output=log.report(version,Build.VERSION.SDK_INT,done);body.setText(output);
  fix.setVisibility(View.VISIBLE);stop.setText("Done");share.setVisibility(View.VISIBLE);save.setVisibility(View.VISIBLE);
 }
 void shareReport(){
  Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,output).putExtra(Intent.EXTRA_SUBJECT,"Kural self-test");
  try{startActivity(Intent.createChooser(i,"Share test report"));}catch(Exception e){stage.setText("No sharing app. Use Save .txt.");}
 }
 void saveReport(){
  try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,"Kural-Self-Test.txt"),10);}
  catch(Exception e){stage.setText("File picker unavailable. Use Share report.");}
 }
 void check(String name,boolean ok,String good,String bad){if(!stopped)log.add(ok?PASS:FAIL,name,ok?good:bad);}
 void progress(String s){ui.post(()->{if(!finished)stage.setText(s);});}
 void guard()throws InterruptedException{if(stopped||!foreground||Thread.interrupted())throw new InterruptedException();}
 <T>T main(Callable<T> call)throws Exception{
  guard();FutureTask<T> job=new FutureTask<>(()->{guard();return call.call();});ui.post(job);
  try{return job.get(3,TimeUnit.SECONDS);}finally{job.cancel(false);}
 }
 void section(String name,Callable<Void> task)throws InterruptedException{
  guard();progress(name+"…");
  try{task.call();}catch(InterruptedException e){throw e;}catch(Exception|LinkageError e){log.add(FAIL,name,DiagnosticReport.error(e));}
 }
 void runChecks(){
  boolean done=false;
  try{
   check("Activity launch",launchOK,"Internal probe opened and returned.","Probe failed or was closed.");
   section("System access",()->{
    if(getSystemService(NotificationManager.class).areNotificationsEnabled())log.add(PASS,"Notifications","Enabled.");
    else log.add(SKIP,"Notifications","Off. Stop and launch notifications may be hidden. Use Fix setup.");
    if(android.provider.Settings.canDrawOverlays(this))log.add(PASS,"Appear on top","Permission present. Launch not tested.");
    else log.add(SKIP,"Appear on top","Optional. Background openings may need a notification tap.");
    check("ChatGPT shortcut",getPackageManager().getLaunchIntentForPackage(AgentPlan.GPT)!=null,"Launch target found. Account and app not opened.","Install or enable the official ChatGPT app.");
    check("Command routing",AgentPlan.route("research").equals("research")&&AgentPlan.steps("swipe up then go back").length==2,"Research and navigation plans parsed.","Command parser mismatch.");
    return null;
   });
   section("Screen controls",()->{screen();return null;});
   main(()->{fixture.setVisibility(View.GONE);return null;});
   section("Offline voices",()->{
    if(!engineReady.await(6,TimeUnit.SECONDS)||!engineOK||engine==null)log.add(FAIL,"Speech engine","Check Android text-to-speech settings.");
    else for(Locale l:new Locale[]{Locale.US,new Locale("ta","IN")}){
     String reason=Voices.inspect(this,engine,l);
     check("Offline "+l.getDisplayLanguage(Locale.US),reason.equals("Ready"),"Voice selected. Sound quality not measured.",reason);
    }
    return null;
   });
   section("Loading local speech model",()->{speech();return null;});
   section("Reading OCR samples",()->{ocr();return null;});
   guard();done=true;
  }catch(InterruptedException e){stopped=true;}
  catch(Exception|LinkageError e){log.add(FAIL,"Test runner",DiagnosticReport.error(e));}
  finally{boolean ok=done;ui.post(()->complete(ok));}
 }
 AccessibilityNodeInfo find(boolean editor){
  ScreenControl sc=ScreenControl.current;if(sc==null||!sc.unlocked())return null;
  AccessibilityNodeInfo r=sc.getRootInActiveWindow();String pkg=getPackageName();
  if(!pkg.equals(ScreenControl.owner(r)))return null;
  for(AccessibilityNodeInfo n:ScreenControl.nodes(r,pkg)){
   if(!ScreenControl.valid(n,pkg))continue;
   if(editor?ScreenControl.editable(n,pkg)&&ScreenControl.value(n).isEmpty():n.isClickable()&&"Kural test target".contentEquals(ScreenControl.str(n.getText())))return n;
  }
  return null;
 }
 void screen()throws Exception{
  boolean connected=ScreenControl.current!=null;
  check("Accessibility",connected,"Service connected.","Enable Kural Agent controls under Accessibility.");
  if(!connected){log.add(SKIP,"Screen read, tap and type","Accessibility is off.");return;}
  main(()->{fixture.setVisibility(View.VISIBLE);return null;});
  boolean seen=false;
  for(int i=0;i<6&&!seen;i++){Thread.sleep(240);seen=main(()->find(false)!=null);}
  check("Screen reading",seen,"Found test button in this app.","Screen not exposed. Retry while unlocked.");
  if(!seen){log.add(SKIP,"Click and typing","Test button not visible.");return;}
  boolean clicked=main(()->{AccessibilityNodeInfo n=find(false);return n!=null&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK);});
  Thread.sleep(300);check("Click and verify",clicked&&main(()->hit),"Test button callback received.","No callback. Check service access.");
  boolean wrote=main(()->{
   AccessibilityNodeInfo n=find(true);if(n==null)return false;
   Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,"Kural test 52");
   return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args);
  });
  Thread.sleep(300);check("Type and verify",wrote&&main(()->field.getText().toString().equals("Kural test 52")),"Temporary field matched.","Test editor did not match. Check service access.");
 }
 void speech()throws Exception{
  boolean granted=checkSelfPermission("android.permission.RECORD_AUDIO")==0;
  check("Microphone permission",granted,"Granted.","Allow mic access in App info.");
  if(!granted){log.add(SKIP,"Wake and command","Microphone permission missing.");return;}
  Installed apps=new Installed(this);
  try(Model model=new Model(Wake.unpack(this));Recognizer wake=new Recognizer(model,16000,apps.grammar(false));Recognizer cmd=new Recognizer(model,16000,apps.grammar(true))){
   guard();log.add(PASS,"Offline model","Wake and command decoders loaded.");
   int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
   AudioRecord mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(16000,2*min));
   try{
    guard();mic.startRecording();
    if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException();
    boolean signal=false;
    for(int round=0;round<2;round++){
     guard();boolean first=round==0;Recognizer decoder=first?wake:cmd;
     String phrase=first?"Hey Kural":"Battery";String label=first?"Wake word":"Voice command";
     short[] buf=new short[1600];long end=SystemClock.elapsedRealtime()+7500;boolean match=false;
     int last=-1;
     while(!match&&SystemClock.elapsedRealtime()<end){
      guard();int seconds=(int)((end-SystemClock.elapsedRealtime()+999)/1000);
      if(seconds!=last){progress("Say “"+phrase+"” now • "+seconds+"s");last=seconds;}
      int n=mic.read(buf,0,buf.length,AudioRecord.READ_NON_BLOCKING);
      if(n<0)throw new IllegalStateException();
      if(n==0){Thread.sleep(20);continue;}
      signal|=DiagnosticReport.sound(buf,n);
      if(decoder.acceptWaveForm(buf,n))match=DiagnosticReport.match(new JSONObject(decoder.getResult()).optString("text"),first);
     }
     if(!match)match=DiagnosticReport.match(new JSONObject(decoder.getFinalResult()).optString("text"),first);
     Arrays.fill(buf,(short)0);
     check(label,match,phrase+" recognized.",phrase+" missed. Retry in a quiet place after the prompt.");
    }
    check("Microphone signal",signal,"Audio above the speech threshold.","Low or silent audio. Check privacy toggle and close other mic apps.");
   }finally{mic.release();}
  }
 }
 void ocr()throws Exception{
  File dir=ScreenAgent.dataDir(this);guard();TessBaseAPI api=new TessBaseAPI();
  try{
   if(!api.init(dir.getAbsolutePath()+"/","eng+tam",1))throw new IOException();
   api.setPageSegMode(7);
   for(String text:new String[]{"Kural Agent 51","தமிழ் மொழி"}){
    guard();Bitmap sample=Bitmap.createBitmap(690,136,Bitmap.Config.ARGB_8888);
    try{
     Canvas canvas=new Canvas(sample);canvas.drawColor(Color.WHITE);
     Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);pen.setColor(Color.BLACK);pen.setTextSize(58);
     canvas.drawText(text,24,87,pen);api.setImage(sample);
     String actual=api.getUTF8Text().replace(String.valueOf((char)8204),"").trim();
     check(text.startsWith("Kural")?"English OCR":"Tamil OCR",actual.equals(text),"Rendered sample matched.","Sample mismatch. Check language data or font.");
    }finally{sample.recycle();}
   }
  }finally{api.recycle();}
  if(Build.VERSION.SDK_INT<30)log.add(SKIP,"Screen capture","Scan screen needs Android 11 or later.");
  else log.add(SKIP,"Live screenshot","Not taken for privacy. Test Scan screen separately.");
 }
}
