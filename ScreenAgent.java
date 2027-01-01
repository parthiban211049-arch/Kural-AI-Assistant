package org.example.kural;
import android.accessibilityservice.AccessibilityService;
import android.app.*;
import android.view.*;
import android.view.accessibility.*;
import android.graphics.*;
import android.os.*;
import android.hardware.HardwareBuffer;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;
import java.util.*;
final class ScreenAgent {
 final Wake w;final ScreenControl sc;
 ScreenAgent(Wake service,ScreenControl control){w=service;sc=control;}
 boolean live(){return w.running&&sc!=null&&sc==ScreenControl.current&&sc.unlocked();}
 String app(){return ScreenControl.owner(sc.getRootInActiveWindow());}
 boolean safe(String pkg){
  if(!live()||pkg.isEmpty()||pkg.equals(sc.getPackageName())||pkg.matches(".*(systemui|permissioncontroller|packageinstaller|bank|wallet|keyguard|password).*"))return false;
  AccessibilityNodeInfo root=sc.getRootInActiveWindow();if(!pkg.equals(ScreenControl.owner(root)))return false;
  for(AccessibilityNodeInfo n:ScreenControl.nodes(root,pkg))if(n.isVisibleToUser()&&(ScreenControl.sensitive(n)||n.isEditable()&&ScreenControl.privateInput(n)))return false;
  return true;
 }
 void confirm(String title,String message,Runnable ok){
  if(!live())return;
  if(w.dialog!=null)w.dialog.dismiss();
  AlertDialog a=new AlertDialog.Builder(sc,android.R.style.Theme_Material_Dialog_Alert).setTitle(title).setMessage(message)
   .setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,x)->sc.handler.postDelayed(()->{if(live())ok.run();},450)).create();
  a.getWindow().setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY);
  a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  w.dialog=a;a.show();sc.handler.postDelayed(()->{if(a.isShowing())a.dismiss();},25000);
 }
 int stamp(){
  AccessibilityNodeInfo r=sc.getRootInActiveWindow();if(r==null)return 0;
  String p=ScreenControl.owner(r);int hash=Objects.hash(p,r.getWindowId());Rect rect=new Rect();
  for(AccessibilityNodeInfo n:ScreenControl.nodes(r,p)){
   if(!n.isVisibleToUser()||ScreenControl.sensitive(n))continue;
   n.getBoundsInScreen(rect);hash=31*hash+Objects.hash(rect,n.isChecked(),n.isSelected(),ScreenControl.str(n.getText()),ScreenControl.str(n.getContentDescription()));
  }
  return hash;
 }
 void plan(String s){
  String[] a=AgentPlan.steps(s);String pkg=app();
  if(a.length==0||!safe(pkg)){w.feedback("Try swipe up then swipe left on an unlocked screen.");return;}
  confirm("Review navigation",pkg+"\n"+String.join(" → ",a),()->step(pkg,a,0,++w.planId));
 }
 void step(String pkg,String[] a,int index,int id){
  if(!live()||id!=w.planId)return;
  if(!safe(pkg)){w.feedback("Screen changed. Stopped.");return;}
  int before=stamp();
  sc.navigate(Navigation.parse(a[index]),line->{
   if(!live()||id!=w.planId)return;
   if(Reply.clip(line)!=null){w.feedback(line);return;}
   verify(before,0,id,()->{
    if(index+1==a.length)w.feedback("Screen changes detected. Check the result.");
    else step(pkg,a,index+1,id);
   });
  });
 }
 void verify(int before,int pass,int id,Runnable changed){
  sc.handler.postDelayed(()->{
   if(!live()||id!=w.planId)return;
   try{
    int after=stamp();
    if(after!=0&&after!=before){changed.run();return;}
    if(pass<2)verify(before,pass+1,id,changed);
    else w.feedback("No visible change detected. I stopped without repeating the action.");
   }catch(RuntimeException e){w.feedback(Reply.screenFail);}
  },500);
 }
 void scan(){
  if(Build.VERSION.SDK_INT<30){w.feedback("Screen scan needs Android eleven or later.");return;}
  String pkg=app();if(!safe(pkg)){w.feedback(Reply.touch);return;}
  int window=sc.getRootInActiveWindow().getWindowId();
  confirm("Read screen image aloud?","Check for private details first. Kural will scan this screen locally once. No image is saved or uploaded.",()->{
   if(!safe(pkg)||sc.getRootInActiveWindow().getWindowId()!=window||w.scanning){w.feedback(Reply.noRead);return;}
   w.scanning=true;w.update("Scanning on device…");
   try{sc.takeScreenshot(Display.DEFAULT_DISPLAY,sc.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
    public void onFailure(int error){w.scanning=false;w.feedback(Reply.noRead);}
    public void onSuccess(AccessibilityService.ScreenshotResult result){
     try(HardwareBuffer buffer=result.getHardwareBuffer()){
      if(!safe(pkg)){onFailure(0);return;}
      Bitmap b=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());
      Bitmap copy=b.copy(Bitmap.Config.ARGB_8888,false);b.recycle();
      new Thread(()->ocr(copy,pkg),"LocalOCR").start();
     }catch(RuntimeException e){onFailure(0);}
    }
   });}catch(RuntimeException e){w.scanning=false;w.feedback(Reply.noRead);}
  });
 }
 static synchronized File dataDir(android.content.Context ctx)throws IOException{
   File dir=new File(ctx.getFilesDir(),"vision"),data=new File(dir,"tessdata");data.mkdirs();
   for(String lang:new String[]{"eng","tam"}){
    String name=lang+".traineddata";File f=new File(data,name);
    if(f.exists())continue;
    File tmp=new File(data,name+".part");
    try(InputStream in=ctx.getAssets().open(name);OutputStream out=new FileOutputStream(tmp)){
     byte[] buf=new byte[65536];int n;
     while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();out.write(buf,0,n);}
    }
    if(!tmp.renameTo(f))throw new IOException();
   }
   return dir;
 }
 void ocr(Bitmap bitmap,String pkg){
  TessBaseAPI api=null;
  try{
   File dir=dataDir(sc);
   if(!w.running)return;
   api=new TessBaseAPI();if(!api.init(dir.getAbsolutePath()+"/","eng+tam",1))throw new IOException();
   api.setImage(bitmap);String s=api.getUTF8Text().replace(String.valueOf((char)8204),"").trim();
   sc.handler.post(()->{
    if(!live())return;
    if(!safe(pkg)||s.isEmpty()||SearchRules.secret("",s)){w.feedback(Reply.noRead);return;}
    w.update("Reading scan • Stop to interrupt");w.talk(s.substring(0,Math.min(s.length(),900)));
   });
  }catch(Exception|LinkageError e){sc.handler.post(()->w.feedback(Reply.noRead));}
  finally{w.scanning=false;bitmap.recycle();if(api!=null)api.recycle();}
 }
}
