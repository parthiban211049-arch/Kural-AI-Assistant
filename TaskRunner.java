package org.example.kural;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.*;
final class TaskRunner {
 final Friend ui;
 PhonePlan current,picking;
 String known="",digits="",name="";
 int ticket;
 boolean needsReview;
 TaskRunner(Friend f){ui=f;}
 void reset(){needsReview=false;ticket++;current=picking=null;known=digits=name="";ui.runTask.setVisibility(8);}
 void offer(PhonePlan p){
  current=p;
  ui.runTask.setVisibility(p==null||p.action.equals("chat")?8:0);
  if(p!=null)ui.runTask.setText(p.action.equals("whatsapp")?"Review WhatsApp draft":"Review phone task");
 }
 boolean unlocked(){return !ui.getSystemService(KeyguardManager.class).isKeyguardLocked()&&ui.getSystemService(PowerManager.class).isInteractive();}
 void review(){
  PhonePlan p=current;
  if(p==null||!ui.foreground||ui.busy||!unlocked())return;
  ui.endLoop();if(ui.tts!=null)ui.tts.stop();
  if(p.action.equals("whatsapp")&&!known.equals(p.person)){pick(p);return;}
  boolean wa=p.action.equals("whatsapp");
  AlertDialog.Builder b=new AlertDialog.Builder(ui).setTitle(wa?"Check recipient and draft":"Review task")
   .setMessage((wa?name+"  +"+digits+"\n\n":"")+p.preview()+(wa?"\n\nCheck the chat before sending manually.":p.action.equals("type")?"\n\nOnly use this if the app will open on the intended empty field. Apps may sync drafts.":""))
   .setNegativeButton("Cancel",null).setPositiveButton(wa?"Open draft":"Run",(d,w)->launch(p));
  if(wa)b.setNeutralButton("Change contact",(d,w)->pick(p));
  b.show();
 }
 void pick(PhonePlan p){
  picking=p;
  try{ui.startActivityForResult(new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI),42);}
  catch(Exception e){picking=null;ui.state.setText("No phone contact picker. Copy the draft manually.");}
 }
 void picked(int result,Intent data){
  PhonePlan p=picking;picking=null;
  if(p==null||p!=current||result!=Activity.RESULT_OK||data==null||data.getData()==null)return;
  try(android.database.Cursor c=ui.getContentResolver().query(data.getData(),new String[]{Phone.DISPLAY_NAME,Phone.NUMBER},null,null,null)){
   if(c==null||!c.moveToFirst())throw new Exception();
   String num=PhonePlan.number(c.getString(1));if(num.isEmpty())throw new Exception();
   name=c.getString(0);digits=num;known=p.person;
   needsReview=true;ui.state.post(this::resumeReview);
  }catch(Exception e){ui.state.setText("Choose a contact with a valid international phone number.");}
 }
 void resumeReview(){if(needsReview&&ui.foreground){needsReview=false;review();}}
 void launch(PhonePlan p){
  if(ui.reviewOnly&&Wake.status.equals("Off")){ui.finish();return;}
  if(!ui.foreground||current!=p||!unlocked()||ui.busy)return;
  try{
   Intent intent;String pkg="";
   switch(p.action){
    case "whatsapp":
     if(digits.isEmpty()||!known.equals(p.person))return;
     intent=new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+digits+"?text="+Uri.encode(p.text))).setPackage("com.whatsapp");break;
    case "youtube":case "web":
     intent=new Intent(Intent.ACTION_VIEW,Uri.parse((p.action.equals("youtube")?"https://www.youtube.com/results?search_query=":"https://www.google.com/search?q=")+Uri.encode(p.text)));break;
    case "open":case "type":
     Installed apps=new Installed(ui);int index=apps.find(p.app);
     if(index<0||!ActionWords.normalize(p.app).equals(ActionWords.normalize(apps.labels.get(index)))){ui.state.setText("No unique match. Say the exact name shown in My apps.");return;}
     pkg=apps.ids.get(index).getPackageName();
     if(p.action.equals("type")&&pkg.startsWith("com.whatsapp")){ui.state.setText("Ask for a WhatsApp draft with a recipient name.");return;}
     if(p.action.equals("type")&&ScreenControl.current==null){ui.state.setText("Enable Kural Agent controls for typing.");return;}
     intent=apps.target(index);break;
    default:return;
   }
   ui.startActivity(intent);offer(null);
   ui.state.setText("App requested. Check the result in the app.");
   if(p.action.equals("type"))waitForApp(pkg,p.text,++ticket,0);
  }catch(Exception e){ui.state.setText("Could not open the app. Check installation or copy the draft.");}
 }
 void report(String line){
  if(ui.isDestroyed())return;
  ui.state.setText(line);Toast.makeText(ui,line,Toast.LENGTH_LONG).show();
 }
 void waitForApp(String pkg,String text,int id,int step){
  new Handler(Looper.getMainLooper()).postDelayed(()->{
   if(id!=ticket||ui.isDestroyed()||(ui.reviewOnly&&Wake.status.equals("Off")))return;
   try{
    ScreenControl sc=ScreenControl.current;
    if(sc==null||!sc.unlocked()){report("Unlock and enable screen controls.");return;}
    AccessibilityNodeInfo root=sc.getRootInActiveWindow();
    String active=ScreenControl.owner(root);
    if(!pkg.equals(active)){
     if(step<8&&(active.isEmpty()||active.equals(ui.getPackageName())))waitForApp(pkg,text,id,step+1);
     else report("App changed. Nothing typed.");
     return;
    }
    AccessibilityNodeInfo target=null;
    for(AccessibilityNodeInfo n:ScreenControl.nodes(root,pkg)){
     if(!n.isVisibleToUser()||!n.isEditable())continue;
     if(target!=null||!ScreenControl.editable(n,pkg)||!ScreenControl.value(n).isEmpty()){report("Need one empty, non-private field. Nothing typed.");return;}
     target=n;
    }
    if(target==null){
     if(step<8)waitForApp(pkg,text,id,step+1);else report("No editable field found. Copy the draft manually.");
     return;
    }
    AccessibilityNodeInfo box=target;
    if(!box.refresh()||!ScreenControl.editable(box,pkg)||!ScreenControl.value(box).isEmpty()||!sc.unlocked()||!pkg.equals(ScreenControl.owner(sc.getRootInActiveWindow()))){report("Field changed. Nothing typed.");return;}
    Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
    if(!box.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args)){report("App did not allow typing.");return;}
    sc.handler.postDelayed(()->{
     if(id!=ticket)return;
     try{report(sc.unlocked()&&box.refresh()&&ScreenControl.editable(box,pkg)&&text.equals(ScreenControl.value(box))?"Text verified. Review before sending.":"Could not verify. Check the draft.");}
     catch(Exception e){report("Check the draft.");}
    },300);
   }catch(Exception e){report("Could not verify the field. Check the app.");}
  },step==0?700:350);
 }
}
