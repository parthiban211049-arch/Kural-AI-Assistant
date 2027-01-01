package org.example.kural;

import android.app.*;
import android.content.*;
import android.os.*;
import android.media.*;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.widget.Toast;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import org.json.JSONObject;
import org.vosk.*;

public class Wake extends Service {
 static volatile String status="Off";
 static final String channel="wake2";
 volatile boolean running,ready;
 volatile long muteUntil;
 PowerManager.WakeLock lock;
 TextToSpeech voice;
 Handler handler=new Handler(Looper.getMainLooper());
 public IBinder onBind(Intent i){return null;}
 PendingIntent retry;
 String retryLabel;
 final Runnable clearRetry=()->{retry=null;if(running)update(status);};
 Notification notification(String line){
  int f=PendingIntent.FLAG_IMMUTABLE;
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),f);
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Wake.class).setAction("stop"),f);
  Notification.Builder builder=new Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_btn_speak_now)
    .setContentTitle("Kural • Microphone on").setContentText(line).setContentIntent(open)
    .setOnlyAlertOnce(true).setOngoing(true).addAction(android.R.drawable.ic_delete,"Stop",stop);
  if(retry!=null)builder.addAction(android.R.drawable.ic_menu_view,retryLabel,retry);
  return builder.build();
 }
 void update(String line){
  handler.post(()->{if(running){status=line;getSystemService(NotificationManager.class).notify(33,notification(line));}});
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(i==null||"stop".equals(i.getAction())){running=false;stopSelf();return START_NOT_STICKY;}
  if(running)return START_NOT_STICKY;
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(channel,"Hands-free listening",NotificationManager.IMPORTANCE_LOW));
  status="Starting offline speech…";
  try{startForeground(33,notification(status));}catch(RuntimeException e){stopSelf();return START_NOT_STICKY;}
  chat=pending;pending=null;running=true;
  lock=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Kural:Listener");
  lock.acquire();
  voice=new TextToSpeech(this,result->handler.post(()->{
   if(!running||result!=TextToSpeech.SUCCESS)return;
   voice.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener(){
    public void onStart(String id){}
    public void onDone(String id){}
    public void onError(String id){handler.post(()->{ready=false;if(running)feedback(Reply.noVoice);});}
   });
   ready=true;
  }));
  new Thread(this::recognize,"WakeListener").start();
  return START_NOT_STICKY;
 }
 AlertDialog dialog;volatile boolean scanning;int planId;
 void bridge(String route){
  if(route.equals("ocr")){command("ocr","");return;}
  if(getSystemService(KeyguardManager.class).isKeyguardLocked()){feedback(Reply.unlock);return;}
  launch(8800,"Kural assistant",new Intent(this,Bridge.class).putExtra("mode",route));
 }
 public void onDestroy(){
  planId++;if(dialog!=null)dialog.dismiss();
  if(ScreenControl.current!=null)ScreenControl.current.forget();
  Friend.proposal=null;running=false;if(speaker!=null)speaker.interrupt();status="Off";if(chat!=null)chat.cancel();getSystemService(NotificationManager.class).cancel(34);
  if(voice!=null){voice.stop();voice.shutdown();}
  if(lock!=null&&lock.isHeld())lock.release();
  handler.removeCallbacks(clearRetry);stopForeground(true);super.onDestroy();
 }
 synchronized static String unpack(Context ctx)throws IOException{
  File dir=new File(ctx.getFilesDir(),"speech15"),done=new File(dir,"ok");
  if(!done.exists()){
   dir.mkdirs();
   try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(ctx.getAssets().open("speech.zip")))){
    ZipEntry e;byte[] buf=new byte[65536];
    while((e=z.getNextEntry())!=null){
     File p=new File(dir,e.getName());
     if(!p.getCanonicalPath().startsWith(dir.getCanonicalPath()+"/"))throw new IOException();
     if(e.isDirectory())continue;
     p.getParentFile().mkdirs();
     try(OutputStream out=new FileOutputStream(p)){
      int n;while((n=z.read(buf))>0)out.write(buf,0,n);
     }
    }
   }
   done.createNewFile();
  }
  return new File(dir,"vosk-model-small-en-us-0.15").getAbsolutePath();
 }
 long now(){return SystemClock.elapsedRealtime();}
 volatile boolean playing;
 volatile Thread speaker;
 void talk(String text){
  if(!running)return;
  boolean tamil=text.matches("(?s).*[அ-௿].*");
  boolean translated=tamil||getSharedPreferences("kural",0).getBoolean("ta",false)&&Reply.clip(text)!=null;
  if(ready&&Voices.apply(this,voice,translated?new Locale("ta","IN"):Locale.US)){
   muteUntil=now()+350;
   if(voice.speak(Spoken.translate(text,translated),TextToSpeech.QUEUE_FLUSH,null,"response")==TextToSpeech.SUCCESS)return;
   ready=false;
  }
  if(chat!=null&&Reply.clip(text)==null&&LocalVoice.keys(text)[0].equals("other")){handler.post(()->{if(running&&visible!=null)Toast.makeText(this,text,Toast.LENGTH_LONG).show();});return;}
  playing=true;
  speaker=new Thread(()->{
   try{if(running)Playback.play(this,text);}
   catch(Exception e){if(running)update("Audio failed • Check media output");}
   finally{muteUntil=now()+60;playing=false;}
  },"KuralSpeech");
  speaker.start();
 }
 static volatile Main visible;
 static volatile Conversation pending;
 Conversation chat;
 Installed installed;
 void launch(int index){launch(index,null,null);}
 void openOther(String title){
  int found=installed.find(title);
  if(found<0){feedback(Reply.appNumber);return;}
  launch(100+found,installed.labels.get(found),installed.target(found));
 }
 void launch(int index,String label,Intent supplied){
  handler.post(()->{
   if(!running)return;
   String name=supplied==null?VoiceMode.names[index]:label;
   Intent target;boolean website=false;
   if(supplied!=null)target=supplied;else if(index<Commands.apps.length){
    String[] app=Commands.apps[index];
    target=getPackageManager().getLaunchIntentForPackage(app[1]);
    website=target==null;if(website)target=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(app[2]));
   }else target=new Intent(index==8?android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA:android.provider.Settings.ACTION_SETTINGS);
   target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   Main a=visible;
   KeyguardManager guard=getSystemService(KeyguardManager.class);
   boolean locked=guard.isKeyguardLocked()||guard.isDeviceLocked();
   boolean focused=a!=null&&a.hasWindowFocus();
   boolean screen=getSystemService(PowerManager.class).isInteractive();
   NotificationManager manager=getSystemService(NotificationManager.class);
   manager.cancel(34);
   handler.removeCallbacks(clearRetry);retry=null;
   PendingIntent click=PendingIntent.getActivity(this,80+index,target,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   boolean directFailed=false;
   if(LaunchPolicy.direct(screen,locked,focused,android.provider.Settings.canDrawOverlays(this))){
    try{
     if(focused)a.startActivity(target);else startActivity(target);
     // Android can silently decline a background request. Keep an optional manual action.
     if(!focused){
      retry=click;retryLabel="Open "+name;
      handler.postDelayed(clearRetry,30000);
     }
     update("Requested "+name+" • Say Hey Kural");
     if(index==8800)return;else if(index==8901)talk("Review your draft in Kural.");else if(index==9000)feedback(Reply.approveVideo);else if(website)feedback(Reply.webFallback);else talk("Opening "+name);return;
    }catch(ActivityNotFoundException|SecurityException ex){
     directFailed=true;
    }
   }
   manager.createNotificationChannel(new NotificationChannel("open3","Voice app requests",NotificationManager.IMPORTANCE_HIGH));
   manager.notify(34,new Notification.Builder(this,"open3").setSmallIcon(android.R.drawable.ic_menu_view)
    .setContentTitle("Open "+name).setContentText("Tap to continue and unlock if asked.")
    .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(click).setTimeoutAfter(60000).setAutoCancel(true).build());
   feedback(directFailed?Reply.blocked:locked||!screen?Reply.lockedLaunch:Reply.launchPermission);
  });
 }
 void feedback(String line){
  if(!running)return;
  update(line);talk(line);
 }
 void screenAction(String words, String query){
  handler.post(()->{
   if(!running)return;
   if(words.equals("cancel")){planId++;if(dialog!=null)dialog.dismiss();if(ScreenControl.current!=null)ScreenControl.current.forget();feedback("Cancelled");return;}
   try{
   ScreenControl control=ScreenControl.current;
   if(control==null){feedback("Enable voice controls");return;}
   if(!control.unlocked()){feedback("Unlock first");return;}
   if(query!=null){control.type(query,this::feedback);return;}
   String nav=Navigation.parse(words);
   if(!nav.isEmpty()){
    ScreenAgent check=new ScreenAgent(this,control);
    int initial=check.stamp(),id=++planId;
    control.navigate(nav,line->{
     if(!running)return;
     if(Reply.clip(line)!=null)feedback(line);
     else check.verify(initial,0,id,()->update("Screen changed • Listening"));
    });
    return;
   }
   if(SearchRules.close(words))feedback(control.home(words));
   else if(SearchRules.submit(words))feedback(control.submit());
   }catch(RuntimeException e){feedback(Reply.screenFail);}
  });
 }
 void command(String kind,String label){
  handler.post(()->{
   if(!running)return;
   if(kind.equals("stop")){
    if(Recorder.active){stopService(new Intent(this,Recorder.class));update("Stopping screen recording");}
    else feedback(Reply.notRecording);
    return;
   }
   if(getSystemService(KeyguardManager.class).isKeyguardLocked()||!getSystemService(PowerManager.class).isInteractive()){feedback(Reply.unlock);return;}
   if(kind.equals("record")){
    if(Recorder.active){feedback(Reply.recordingOn);return;}
    if(Build.VERSION.SDK_INT<29){feedback(Reply.captureFail);return;}
    launch(9000,"Screen recorder",new Intent(this,Capture.class));return;
   }
   ScreenControl control=ScreenControl.current;
   if(control==null){feedback(Reply.access);return;}
   try{
    ScreenAgent agent=new ScreenAgent(this,control);
    if(kind.equals("ocr")){agent.scan();return;}
    if(kind.equals("steps")){agent.plan(label);return;}
    if(kind.equals("paste")||kind.equals("capture")||kind.equals("click")){
     String pkg=agent.app();
     int window=control.getRootInActiveWindow().getWindowId();
     agent.confirm("Confirm "+kind, pkg+" "+label,()->{
      try{
       if(!agent.safe(pkg)||control.getRootInActiveWindow().getWindowId()!=window){feedback(Reply.touch);return;}
       int before=agent.stamp();String result=control.operate(kind,label);
       if(kind.equals("click")&&result.equals("Clicked"))agent.verify(before,0,++planId,()->feedback("Screen changed."));
       else feedback(result);
      }catch(Exception e){feedback(Reply.screenFail);}
     });return;
    }
    if(kind.equals("closeNamed")){
     if(label.equals(ScreenControl.owner(control.getRootInActiveWindow())))feedback(control.home("close app"));
     else feedback(Reply.wrong);
     return;
    }
    if(kind.equals("read")||kind.equals("range")){
     String content=control.visibleText(label);
     if(content.isEmpty()){feedback(kind.equals("read")?Reply.noRead:Reply.focus);return;}
     if(kind.equals("range")){feedback("Text selected");return;}
     if(!ready||!Voices.apply(this,voice,content.matches("(?s).*[அ-௿].*")?new Locale("ta","IN"):Locale.US)){feedback(Reply.noVoice);return;}
     update("Reading visible text");muteUntil=now()+350;
     if(voice.speak(content,TextToSpeech.QUEUE_FLUSH,null,"visible")!=TextToSpeech.SUCCESS)feedback(Reply.noVoice);
     return;
    }
    String result=control.operate(kind,label);
    if(Reply.clip(result)!=null||ready)feedback(result);else update(result);
   }catch(RuntimeException e){feedback(Reply.screenFail);}
  });
 }
 boolean interruptVoice(Recognizer detector,short[] samples,int n)throws Exception{
  boolean end=detector.acceptWaveForm(samples,n);
  String text=new JSONObject(end?detector.getResult():detector.getPartialResult()).optString(end?"text":"partial","");
  if(!text.equals("stop listening"))return false;
  handler.post(()->{if(voice!=null)voice.stop();stopSelf();});return true;
 }
 void runCloud(AudioRecord mic,Recognizer wake,Recognizer free,Recognizer stop)throws Exception{
  CloudSound brain=new CloudSound(chat);
  if(getSharedPreferences("kural",0).getBoolean("attachMemory",false))brain.context=Profile.get(this);
  short[] buf=new short[1600],samples=new short[16*16000];
  boolean active=false,dictate=false,muted=false;int turns=0;long sessionUntil=0;
  long deadline=0;int count=0,last=0,loud=0;
  String idle="Say Hey Kural";
  update(idle);
  while(running){
   int n=mic.read(buf,0,buf.length);if(n<=0)continue;
   if(playing||now()<muteUntil||(ready&&voice.isSpeaking())){muted=true;if(interruptVoice(stop,buf,n))return;continue;}
   if(muted){stop.reset();
    muted=false;wake.reset();free.reset();count=last=loud=0;
    if(active)deadline=now()+20000;
   }
   if(active&&((now()>deadline&&last==0)||now()>sessionUntil||turns>=12)){
    active=dictate=false;count=last=loud=0;wake.reset();free.reset();update(idle);
   }
   if(!active){
    if(!wake.acceptWaveForm(buf,n))continue;
    String w=new JSONObject(wake.getResult()).optString("text","");
    if(!WakeRules.route(w,false).equals("wake")&&LocalVoice.afterWake(w).equals(w))continue;
    active=true;turns=0;sessionUntil=now()+300000;deadline=now()+20000;update("Listening • Tamil or English");talk("Yes?");continue;
   }
   long energy=0;for(int i=0;i<n;i++)energy+=(long)buf[i]*buf[i];
   int take=Math.min(n,samples.length-count);
   System.arraycopy(buf,0,samples,count,take);count+=take;
   if(energy/n>220L*220){loud+=take;if(loud>=2400)last=count;}
   boolean end=free.acceptWaveForm(buf,n);
   if(last==0&&count>=16000){System.arraycopy(samples,count-4800,samples,0,4800);count=4800;loud=0;}
   if(last==0)continue;
   if(count<samples.length&&count-last<17600&&!(end&&count-last>=8000))continue;
   String local=new JSONObject(end?free.getResult():free.getFinalResult()).optString("text","");
   free.reset();byte[] wav=VoiceTurn.wav(samples,count);Arrays.fill(samples,(short)0);count=last=loud=0;
   if(local.equals("stop listening")){handler.post(this::stopSelf);return;}
   if(VoiceMode.end(local)||local.equals("cancel")){active=dictate=false;chat.memory.clear();update(idle);talk("Cancelled");continue;}
   mic.stop();
   try{
    update("Thinking…");
    turns++;VoiceTurn v=brain.hear(wav);
    if(!running)return;
    if(dictate){
     dictate=false;
     if(v.heard.isEmpty())feedback(Reply.dictRetry);else screenAction("",v.heard);
    }else if(v.plan==null){
     String cmd=v.control;
     if(cmd.equals("stop listening")){handler.post(this::stopSelf);return;}
     if(AgentPlan.steps(cmd).length>1){active=false;command("steps",cmd);continue;}
     if(!AgentPlan.route(cmd).isEmpty()){active=false;bridge(AgentPlan.route(cmd));continue;}
     if(cmd.equals("end chat")){active=false;chat.memory.clear();update(idle);talk("Chat ended.");}
     else if(cmd.equals("start typing")){
      ScreenControl sc=ScreenControl.current;
      if(sc==null)feedback(Reply.access);else if(!sc.unlocked())feedback(Reply.unlock);
      else{dictate=true;handler.post(sc::beginType);feedback(Reply.dictate);}
     }else{
      String[] act=ActionWords.parse(cmd);
      if(act!=null)command(act[0],act[1]);else screenAction(cmd,null);
     }
    }else{
     PhonePlan p=v.plan;
     if(p.action.equals("chat")){
      update("Speaking • Say Stop listening to interrupt");
      mic.startRecording();
      Thread reply=new Thread(()->brain.speak(this,p.reply),"SpokenReply");
      reply.start();stop.reset();
      while(running&&reply.isAlive()){
       int size=mic.read(buf,0,buf.length);if(size>0&&interruptVoice(stop,buf,size)){return;}
      }
      mic.stop();stop.reset();
      if(running)update("Listening • Say End chat to pause");
     }else if(getSystemService(KeyguardManager.class).isKeyguardLocked()||!getSystemService(PowerManager.class).isInteractive()){
      feedback(Reply.unlock);
     }else if(p.action.equals("open")){
      int ix=installed.find(p.app);
      if(ix>=0&&ActionWords.normalize(p.app).equals(ActionWords.normalize(installed.labels.get(ix))))launch(100+ix,installed.labels.get(ix),installed.target(ix));else feedback(Reply.appNumber);
     }else if(p.action.equals("web")||p.action.equals("youtube")){
      boolean yt=p.action.equals("youtube");
      launch(8900,yt?"YouTube":"Search",new Intent(Intent.ACTION_VIEW,android.net.Uri.parse((yt?"https://www.youtube.com/results?search_query=":"https://www.google.com/search?q=")+android.net.Uri.encode(p.text))));
     }else{
      Friend.proposal=p;Friend.expires=now()+60000;
      launch(8901,"Review draft",new Intent(this,Friend.class).putExtra("review",true));
      active=false;
     }
    }
   }catch(Exception e){
    if(!running)return;
    boolean wasTyping=dictate;active=dictate=false;
    if(wasTyping||!localFallback(local))feedback(e instanceof org.json.JSONException?Reply.repeat:Reply.cloudError(e));
   }finally{
    Arrays.fill(wav,(byte)0);
    if(running){mic.startRecording();muteUntil=now()+280;deadline=now()+20000;}
   }
  }
 }
 boolean localFallback(String s){
  if(!Navigation.parse(s).isEmpty()||SearchRules.close(s)||SearchRules.submit(s)){screenAction(s,null);return true;}
  int i=VoiceMode.app(s);if(i>=0){launch(i);return true;}
  String[] act=ActionWords.parse(s);
  if(act!=null&&!act[0].matches("app|from|label|record|click")){command(act[0],act[1]);return true;}
  return false;
 }
 void recognize(){
  AudioRecord mic=null;
  try{
   String path=unpack(this);
   if(!running)return;
   installed=new Installed(this);
   try(Model model=new Model(path);Recognizer wake=new Recognizer(model,16000,installed.grammar(false));Recognizer rec=new Recognizer(model,16000,installed.grammar(true));Recognizer free=new Recognizer(model,16000);Recognizer stop=new Recognizer(model,16000,"[\"stop listening\",\"[unk]\"]")){
    if(!running)return;
    mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(16000,AudioRecord.getMinBufferSize(16000,16,2)*2));
    mic.startRecording();
    if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException();
    if(chat!=null&&chat.gemini()){runCloud(mic,wake,free,stop);return;}
    short[] buf=new short[1600];
    long until=0,deadline=0;
    String idle="Ready • Say Hey Kural";
    update(idle);
    boolean muted=false,live=false,typing=false,waiting=false;
    int misses=0;String pendingName="";
    while(running){
     int n=mic.read(buf,0,buf.length);if(n<=0)throw new IOException();
     if(!running)break;
     if(playing||now()<muteUntil||(ready&&voice.isSpeaking())){muted=true;if(interruptVoice(stop,buf,n))return;continue;}
     if(muted){stop.reset();
      wake.reset();rec.reset();free.reset();muted=false;
      if(until>0){until=now()+(live?25000:15000);if(!live&&status.startsWith("Wake detected"))update("Listening now • Say Time or Battery");}
     }
     if(until>0&&(now()>until||(live&&now()>deadline))){
      String reason=typing?Reply.dictTimeout:waiting?Reply.quiet:null;
      until=0;live=false;typing=false;waiting=false;pendingName="";misses=0;
      if(chat!=null)chat.memory.clear();wake.reset();rec.reset();free.reset();
      if(reason!=null){feedback(reason);continue;}
      update(idle);
     }
     Recognizer decoder=(live||typing||!pendingName.isEmpty())?free:(until==0?wake:rec);
     if(!decoder.acceptWaveForm(buf,n))continue;
     String words=new JSONObject(decoder.getResult()).optString("text","").trim();
     if(words.isEmpty()){
      if(typing){
       if(++misses<2){feedback(Reply.dictRetry);until=now()+15000;}
       else{typing=false;misses=0;until=0;feedback(Reply.dictTimeout);}
      }
      else if(waiting){feedback(Reply.unknown("",misses++));until=now()+15000;waiting=false;}
      continue;
     }
     if(!pendingName.isEmpty()){
      String kind=pendingName;pendingName="";waiting=false;until=now()+15000;
      if(words.equals("cancel")){feedback("Cancelled");continue;}
      if(words.equals("stop listening")){handler.post(this::stopSelf);break;}
      if(kind.equals("steps"))command("steps",words);else if(kind.equals("app"))openOther(words);else command(kind.equals("from")?"range":"click",words);
      continue;
     }
     if(typing){
      typing=false;until=now()+15000;
      if(words.equals("stop listening")){handler.post(this::stopSelf);break;}
      if(words.equals("cancel"))screenAction(words,null);
      else screenAction("",words);
      continue;
     }
     if(!live){
      String rest=LocalVoice.afterWake(words);
      if(!rest.equals(words)&&!rest.isEmpty()){
       until=now()+15000;words=rest;
      }
     }
     String cmd=WakeRules.route(words,until>0);
     if(until==0&&!cmd.equals("wake"))continue;
     if(cmd.equals("wake")&&!live){
      waiting=true;misses=0;until=now()+15000;update("Wake detected • Wait for Yes");talk("Yes?");continue;
     }
     waiting=false;
     if(!cmd.isEmpty()||VoiceMode.app(words)>=0||SearchRules.close(words)||SearchRules.submit(words)||SearchRules.dictate(words)||words.equals("cancel")||words.equals("start chat"))misses=0;
     if(cmd.equals("stop")){handler.post(this::stopSelf);break;}
     if(VoiceMode.end(words)){
      live=false;until=0;if(chat!=null)chat.memory.clear();update(idle);talk("Chat ended.");continue;
     }
     if(!live&&!AgentPlan.route(words).isEmpty()){until=0;bridge(AgentPlan.route(words));continue;}
     if(!live&&words.equals("run steps")){pendingName="steps";until=now()+15000;feedback("Say steps like swipe up then swipe left.");continue;}
     if(words.equals("scroll down"))words="swipe up";else if(words.equals("scroll up"))words="swipe down";
     String[] action=live?null:ActionWords.parse(words);
     if(action!=null){
      misses=0;until=now()+15000;
      if(action[0].equals("app")||action[0].equals("label")||action[0].equals("from")){
       pendingName=action[0];waiting=true;feedback(pendingName.equals("app")?Reply.sayApp:pendingName.equals("from")?Reply.fromLabel:Reply.sayLabel);
      }else command(action[0],action[1]);
      continue;
     }
     if(!live&&words.startsWith("open ")&&VoiceMode.app(words)<0){
      until=now()+15000;openOther(words.substring(5));continue;
     }
     if(!live&&words.startsWith("close ")&&!SearchRules.close(words)){
      int match=installed.find(words.substring(6));
      if(match<0)feedback(Reply.wrong);else command("closeNamed",installed.ids.get(match).getPackageName());
      continue;
     }
     if(!live&&!Navigation.parse(words).isEmpty()){
      misses=0;until=now()+15000;screenAction(words,null);continue;
     }
     if(!live&&SearchRules.dictate(words)){
      ScreenControl control=ScreenControl.current;
      if(control==null){feedback("Enable voice controls");continue;}
      if(!control.unlocked()){feedback("Unlock first");continue;}
      handler.post(control::beginType);typing=true;until=now()+15000;feedback(Reply.dictate);continue;
     }
     if(!live&&(SearchRules.close(words)||SearchRules.submit(words)||words.equals("cancel"))){
      until=0;screenAction(words,null);continue;
     }
     int index=VoiceMode.app(words);
     if(index>=0){
      live=false;until=now()+15000;if(chat!=null)chat.memory.clear();update("Heard • Open "+VoiceMode.names[index]);launch(index);continue;
     }
     if(words.equals("start chat")){
      if(chat==null){feedback(Reply.cloud);continue;}
      if(!ready){feedback(Reply.install);continue;}
      live=true;deadline=now()+300000;chat.memory.clear();until=now()+25000;update("Cloud chat • Listening");talk("Cloud chat on. Ask your question.");continue;
     }
     String answer;
     if(cmd.equals("time"))answer="It is "+new java.text.SimpleDateFormat("h:mm a",Locale.US).format(new Date());
     else if(cmd.equals("date"))answer=new java.text.SimpleDateFormat("EEEE, MMMM d",Locale.US).format(new Date());
     else if(cmd.equals("battery"))answer="Battery is "+getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)+" percent";
     else if(cmd.equals("help"))answer="Say open YouTube, time, battery, start chat or stop listening.";
     else if(live){
      update("Cloud chat • Waiting for reply");
      mic.stop();
      try{answer=chat.ask(words);}
      catch(Exception problem){
       if(!running)break;
       live=false;chat.memory.clear();
       answer=Reply.cloudError(problem);
      }
      if(!running)break;
      mic.startRecording();
     }else {
      String reason=Reply.unknown(words,misses++);
      until=misses>=3?0:now()+15000;
      if(until==0){misses=0;reason=Reply.quiet;}
      feedback(reason);continue;
     }
     talk(answer);until=now()+(live?25000:15000);
     update(live?"Cloud chat • Say End chat to finish":answer+" • Listening");
    }
   }
  }catch(Exception|LinkageError e){
   handler.post(()->{if(running){Toast.makeText(this,"Listening stopped. Check mic access, free space and other recording apps.",Toast.LENGTH_LONG).show();stopSelf();}});
  }finally{if(mic!=null)mic.release();}
 }
}
