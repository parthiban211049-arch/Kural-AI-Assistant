package org.example.kural;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.os.*;
import android.view.accessibility.*;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.*;

public class ScreenControl extends AccessibilityService {
 static volatile ScreenControl current;
 final Handler handler=new Handler(Looper.getMainLooper());
 String pending="",pkg="";
 int window=-1;
 AccessibilityNodeInfo field;
 final Runnable clear=this::forget;
 protected void onServiceConnected(){current=this;}
 public void onAccessibilityEvent(AccessibilityEvent event){}
 public void onInterrupt(){forget();}
 public void onDestroy(){if(current==this)current=null;forget();super.onDestroy();}
 void forget(){handler.removeCallbacks(clear);pending="";field=null;window=-1;pkg="";}
 boolean unlocked(){
  KeyguardManager k=getSystemService(KeyguardManager.class);
  return getSystemService(PowerManager.class).isInteractive()&&!k.isKeyguardLocked()&&!k.isDeviceLocked();
 }
 static String str(CharSequence c){return c==null?"":c.toString();}
 static String owner(AccessibilityNodeInfo n){return n==null?"":str(n.getPackageName());}
 static boolean sensitive(AccessibilityNodeInfo n){
  int type=n.getInputType()&0xfff;
  return n.isPassword()||type==129||type==145||type==225||type==18;
 }
 static String label(AccessibilityNodeInfo n){
  return str(n.getHintText())+" "+str(n.getContentDescription())+" "+(n.isShowingHintText()?str(n.getText()):"");
 }
 static boolean valid(AccessibilityNodeInfo n,String p){
  return n!=null&&p.equals(owner(n))&&n.isVisibleToUser()&&n.isEnabled()&&!sensitive(n);
 }
 static List<AccessibilityNodeInfo> nodes(AccessibilityNodeInfo root,String p){
  List<AccessibilityNodeInfo> found=new ArrayList<>();found.add(root);
  for(int i=0;i<found.size()&&found.size()<400;i++){
   AccessibilityNodeInfo n=found.get(i);
   if(!owner(n).equals(p)||sensitive(n))continue;
   for(int j=0;j<n.getChildCount()&&found.size()<400;j++){
    AccessibilityNodeInfo child=n.getChild(j);if(child!=null)found.add(child);
   }
  }
  return found;
 }
 String operate(String kind,String label){
  if(!unlocked())return Reply.unlock;
  if(kind.equals("capture"))return Build.VERSION.SDK_INT>=28&&performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)?"Screenshot requested":Reply.captureFail;
  AccessibilityNodeInfo root=getRootInActiveWindow();
  String app=owner(root);
  if(root==null||app.isEmpty()||app.contains("permissioncontroller")||app.contains("systemui")||app.contains("packageinstaller")||app.contains("settings")||app.equals(getPackageName()))return Reply.touch;
  AccessibilityNodeInfo focus=root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
  if(focus!=null&&sensitive(focus))return Reply.touch;
  if(kind.equals("paste")){
   if(!valid(focus,app)||!focus.isFocused()||!focus.isEditable())return Reply.pasteFail;
   return focus.performAction(AccessibilityNodeInfo.ACTION_PASTE)?"Pasted":Reply.pasteFail;
  }
  if(kind.equals("select all")){
   if(!valid(focus,app)||!focus.isEditable()||focus.getText()==null)return Reply.focus;
   Bundle b=new Bundle();b.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT,0);
   b.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT,focus.getText().length());
   return focus.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION,b)?"Text selected":Reply.focus;
  }
  if(kind.equals("copy")){
   AccessibilityNodeInfo selected=null;
   for(AccessibilityNodeInfo n:nodes(root,app)){
    if(valid(n,app)&&n.getTextSelectionStart()>=0&&n.getTextSelectionStart()!=n.getTextSelectionEnd()&&n.getTextSelectionEnd()>=0){
     if(selected!=null&&!selected.equals(n))return Reply.copyFail;
     selected=n;
    }
   }
   return selected!=null&&selected.performAction(AccessibilityNodeInfo.ACTION_COPY)?"Copied":Reply.copyFail;
  }
  if(!kind.equals("click")||ActionWords.manual(label)||ActionWords.normalize(label).isEmpty())return Reply.touch;
  AccessibilityNodeInfo match=null;
  for(AccessibilityNodeInfo n:nodes(root,app)){
   if(!valid(n,app)||n.isEditable())continue;
   String target=ActionWords.normalize(label);
   if(!target.equals(ActionWords.normalize(str(n.getText())))&&!target.equals(ActionWords.normalize(str(n.getContentDescription()))))continue;
   AccessibilityNodeInfo button=n;
   for(int i=0;i<3&&button!=null&&!button.isClickable();i++)button=button.getParent();
   if(!valid(button,app)||!button.isClickable()||button.isEditable())continue;
   if(ActionWords.manual(str(button.getContentDescription()))||ActionWords.manual(str(button.getText()))||ActionWords.manual(str(button.getViewIdResourceName())))return Reply.touch;
   if(match!=null&&!match.equals(button))return Reply.ambiguous;
   match=button;
  }
  if(match==null||!match.refresh()||!valid(match,app)||!unlocked())return Reply.noButton;
  return match.performAction(AccessibilityNodeInfo.ACTION_CLICK)?"Clicked":Reply.noButton;
 }
 int navigationId;
 void navigate(String action,Result done){
  if(!unlocked()){done.send(Reply.unlock);return;}
  forget();
  final int ticket=++navigationId;
  if(action.equals("back")){
   done.send(performGlobalAction(GLOBAL_ACTION_BACK)?"Back requested":Reply.backFailed);
   return;
  }
  if(action.equals("forward")){forward(ticket,0,done);return;}
  AccessibilityNodeInfo root=getRootInActiveWindow();
  if(root==null){done.send(Reply.swipeFailed);return;}
  android.graphics.Rect area=new android.graphics.Rect();
  root.getBoundsInScreen(area);
  android.util.DisplayMetrics size=getResources().getDisplayMetrics();
  if(!area.intersect(0,0,size.widthPixels,size.heightPixels)){done.send(Reply.swipeFailed);return;}
  float[] xy=Navigation.path(action,area.left,area.top,area.width(),area.height());
  if(xy==null){done.send(Reply.swipeFailed);return;}
  android.graphics.Path line=new android.graphics.Path();
  line.moveTo(xy[0],xy[1]);line.lineTo(xy[2],xy[3]);
  android.accessibilityservice.GestureDescription gesture=new android.accessibilityservice.GestureDescription.Builder()
   .addStroke(new android.accessibilityservice.GestureDescription.StrokeDescription(line,0,340)).build();
  boolean sent=dispatchGesture(gesture,new GestureResultCallback(){
   public void onCompleted(android.accessibilityservice.GestureDescription g){
    if(ticket==navigationId)done.send("Swiped "+action);
   }
   public void onCancelled(android.accessibilityservice.GestureDescription g){
    if(ticket==navigationId)done.send(Reply.swipeFailed);
   }
  },handler);
  if(!sent)done.send(Reply.swipeFailed);
 }
 // Inspect only browser controls. Never click links in web content or a message-forwarding button.
 void forward(int ticket,int attempt,Result done){
  if(ticket!=navigationId||current!=this||Wake.status.equals("Off"))return;
  if(!unlocked()){done.send(Reply.unlock);return;}
  try{
   AccessibilityNodeInfo root=getRootInActiveWindow();
   String active=owner(root);
   boolean chrome=SearchRules.CHROME.equals(active);
   if(active.isEmpty()||(!chrome&&attempt>0)){done.send(Reply.chromeOnly);return;}
   ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();
   queue.add(root);
   AccessibilityNodeInfo menu=null;
   int seen=0;
   while(!queue.isEmpty()&&seen++<200){
    AccessibilityNodeInfo n=queue.removeFirst();
    if(!owner(n).equals(active)||sensitive(n)||str(n.getClassName()).contains("WebView"))continue;
    String id=str(n.getViewIdResourceName()),desc=str(n.getContentDescription()).trim();
    if(n.isVisibleToUser()&&Navigation.navigationForward(active,id,desc)){
     if(!n.isEnabled()){done.send(chrome?Reply.noForward:Reply.chromeOnly);return;}
     if(n.isClickable()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK)){done.send("Forward requested");return;}
    }
    if(id.equals("com.android.chrome:id/menu_button")&&valid(n,SearchRules.CHROME)&&n.isClickable())menu=n;
    for(int j=0;j<n.getChildCount()&&queue.size()<200;j++){
     AccessibilityNodeInfo child=n.getChild(j);if(child!=null)queue.add(child);
    }
   }
   if(!chrome){done.send(Reply.chromeOnly);return;}
   if(attempt==0&&(menu==null||!menu.performAction(AccessibilityNodeInfo.ACTION_CLICK))){done.send(Reply.noForward);return;}
   if(attempt>=4){done.send(Reply.noForward);return;}
   handler.postDelayed(()->forward(ticket,attempt+1,done),180);
  }catch(RuntimeException e){done.send(Reply.noForward);}
 }
 String home(String command){
  if(!unlocked())return "Unlock first";
  int i=SearchRules.named(command);
  if(i>=0){
   String app=owner(getRootInActiveWindow());
   if(i<Commands.apps.length&&!Commands.apps[i][1].equals(app))return "Different app";
   if(i==8&&!app.contains("camera")||i==9&&!app.contains("settings"))return "Different app";
  }
  forget();
  return performGlobalAction(GLOBAL_ACTION_HOME)?"Home":"Try again";
 }
 interface Result{void send(String line);}
 String startApp="";
 int startWindow=-1;
 AccessibilityNodeInfo startFocus;
 void beginType(){
  forget();startApp="";startFocus=null;
  try{
   AccessibilityNodeInfo r=getRootInActiveWindow();
   if(r==null||!unlocked())return;
   startWindow=r.getWindowId();
   AccessibilityNodeInfo f=r.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
   if(f!=null&&(f.isEditable()||sensitive(f)))startFocus=f;
   startApp=owner(r);
  }catch(RuntimeException ignored){}
 }
 static boolean privateInput(AccessibilityNodeInfo n){
  return sensitive(n)||SearchRules.secret(str(n.getViewIdResourceName()),label(n));
 }
 static boolean editable(AccessibilityNodeInfo n,String p){
  return valid(n,p)&&n.isEditable()&&!privateInput(n)&&n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT);
 }
 static int searchRank(AccessibilityNodeInfo n,String p){
  return SearchRules.rank(p,str(n.getViewIdResourceName()),label(n),n.isFocused(),privateInput(n));
 }
 static String value(AccessibilityNodeInfo n){return n.isShowingHintText()?"":str(n.getText());}
 static boolean select(AccessibilityNodeInfo n,int a,int b){
  Bundle args=new Bundle();
  args.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT,a);
  args.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT,b);
  return n.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION,args);
 }
 void type(String text,Result result){
  AccessibilityNodeInfo focus=startFocus;startFocus=null;
  String app=startApp;startApp="";
  putText(text,result,app,startWindow,focus,0);
 }
 void putText(String words,Result result,String app,int win,AccessibilityNodeInfo original,int attempt){
  try{
   if(current!=this||!unlocked()){result.send(Reply.unlock);return;}
   AccessibilityNodeInfo root=getRootInActiveWindow();
   if(app.isEmpty()||!app.equals(owner(root))||win!=root.getWindowId()){result.send(Reply.moved);return;}
   AccessibilityNodeInfo focus=root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
   if(original!=null&&!original.equals(focus)){result.send(Reply.moved);return;}
   AccessibilityNodeInfo target=null,icon=null;
   if(focus!=null&&(focus.isEditable()||sensitive(focus))){
    if(privateInput(focus)){result.send(Reply.privateField);return;}
    if(!editable(focus,app)){result.send(Reply.noEdit);return;}
    target=focus;
   }else{
    int count=0,highest=0;boolean tied=false;
    AccessibilityNodeInfo only=null;
    for(AccessibilityNodeInfo n:nodes(root,app)){
     if(!valid(n,app))continue;
     if(n.isEditable()){
      count++;only=n;
      if(!editable(n,app))continue;
      int rank=searchRank(n,app);
      if(rank>highest){target=n;highest=rank;tied=false;}
      else if(rank>0&&rank==highest)tied=true;
     }else if(SearchRules.shortcut(app)&&n.isClickable()){
      String id=str(n.getViewIdResourceName());
      if(id.matches(".*:id/(search_box_text|search_box|url_bar|search_button)")||
        (app.equals(SearchRules.YT)&&str(n.getContentDescription()).equalsIgnoreCase("search")))icon=n;
     }
    }
    if(tied||count>1){result.send(Reply.miss);return;}
    if(count==1&&target==null&&attempt==0){
     if(privateInput(only)){result.send(Reply.privateField);return;}
     if(!editable(only,app)){result.send(Reply.noEdit);return;}
     if(value(only).isEmpty())target=only;
    }
    if(target==null&&count==0&&attempt==0&&icon!=null&&icon.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
     handler.postDelayed(()->{if(!Wake.status.equals("Off"))putText(words,result,app,win,null,1);},450);return;
    }
   }
   if(target==null||!target.refresh()||!editable(target,app)||!unlocked()){result.send(Reply.miss);return;}
   boolean search=searchRank(target,app)>0;
   if(attempt>0&&!search){result.send(Reply.miss);return;}
   String old=value(target);
   if(!target.isFocused()&&!search&&!old.isEmpty()){result.send(Reply.miss);return;}
   if(!target.isFocused())target.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
   if(!target.refresh()||!editable(target,app)||!old.equals(value(target))||!unlocked()||
      (searchRank(target,app)>0)!=search){result.send(Reply.moved);return;}
   String[] parts=SearchRules.edit(old,words,target.getTextSelectionStart(),target.getTextSelectionEnd(),search);
   String text=parts[0]+parts[1];
   Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
   if(!target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args)){result.send(Reply.noEdit);return;}
   AccessibilityNodeInfo written=target;
   handler.postDelayed(()->{
    try{
     if(current!=this||Wake.status.equals("Off"))return;
     if(!unlocked()||!written.refresh()||!editable(written,app)||!text.equals(value(written))){result.send(Reply.verifyEdit);return;}
     if(search){
      pkg=app;pending=text;window=win;field=written;
      handler.postDelayed(clear,30000);result.send("Check text and say Search");
     }else{
      if(written.isFocused()&&!parts[1].isEmpty())select(written,parts[0].length(),parts[0].length());
      result.send(Reply.typed);
     }
    }catch(RuntimeException e){result.send(Reply.verifyEdit);}
   },220);
  }catch(RuntimeException e){result.send(Reply.screenFail);}
 }
 String visibleText(String from){
  if(!unlocked())return "";
  AccessibilityNodeInfo r=getRootInActiveWindow();
  String app=owner(r);
  if(app.isEmpty()||app.contains("permissioncontroller")||app.contains("systemui")||app.equals(getPackageName()))return "";
  AccessibilityNodeInfo f=r.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
  if(f!=null&&privateInput(f))return "";
  StringBuilder lines=new StringBuilder();
  AccessibilityNodeInfo match=null;int offset=-1;
  java.util.regex.Pattern phrase=java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(from),java.util.regex.Pattern.CASE_INSENSITIVE);
  for(AccessibilityNodeInfo n:nodes(r,app)){
   if(!valid(n,app)||privateInput(n)||n.isShowingHintText())continue;
   String s=str(n.getText());
   if(s.trim().isEmpty()||SearchRules.secret("",s))continue;
   if(from.isEmpty()){
    if(n.isEditable())continue;
    if(lines.length()>0)lines.append(". ");
    lines.append(s.trim());if(lines.length()>600)break;
   }else{
    java.util.regex.Matcher m=phrase.matcher(s);
    if(!m.find())continue;
    if(match!=null)return "";
    match=n;offset=m.start();if(m.find())return "";
   }
  }
  if(!unlocked())return "";
  if(from.isEmpty())return lines.substring(0,Math.min(600,lines.length()));
  if(match==null||!match.refresh()||!valid(match,app)||privateInput(match))return "";
  String s=str(match.getText());
  return s.regionMatches(true,offset,from,0,from.length())&&select(match,offset,s.length())?"Text selected":"";
 }
 String submit(){
  if(!unlocked()){forget();return "Unlock first";}
  AccessibilityNodeInfo root=getRootInActiveWindow(),n=field;
  if(n==null||root==null||!n.refresh()||!editable(n,pkg)||!n.isFocused()||searchRank(n,pkg)==0||
     !SearchRules.matches(pending,str(n.getText()),window,root.getWindowId(),pkg,owner(root))){
   String reason=n==null?Reply.first:Reply.changed;forget();return reason;
  }
  boolean address=str(n.getViewIdResourceName()).endsWith(":id/url_bar");
  String query=pending,p=pkg;
  forget();
  if(Build.VERSION.SDK_INT>=30&&n.isFocused()&&n.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId()))return "Searching";
  if(address&&p.equals(SearchRules.CHROME)){
   Intent search=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.google.com/search?q="+android.net.Uri.encode(query)));
   search.setPackage(p).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   try{startActivity(search);return "Searching";}catch(RuntimeException ignored){}
  }
  AccessibilityNodeInfo parent=n;
  for(int i=0;i<3;i++){
   parent=parent.getParent();if(parent==null)break;
   for(int j=0;j<parent.getChildCount();j++){
    AccessibilityNodeInfo button=parent.getChild(j);
    if(!valid(button,p)||!button.isClickable()||button.isEditable())continue;
    String title=str(button.getContentDescription()).trim();
    if(title.isEmpty())title=str(button.getText()).trim();
    if(title.matches("(?i)search|google search|submit search|தேடு")&&button.performAction(AccessibilityNodeInfo.ACTION_CLICK))return "Searching";
   }
  }
  return "Tap the keyboard search key";
 }
}
