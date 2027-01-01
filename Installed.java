package org.example.kural;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.widget.*;
import java.util.*;
import org.json.JSONArray;
final class Installed {
 final List<String> labels=new ArrayList<>();
 final List<ComponentName> ids=new ArrayList<>();
 static Intent launchable(){return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);}
 Installed(Context c){
  PackageManager pm=c.getPackageManager();
  List<ResolveInfo> matches=pm.queryIntentActivities(launchable(),0);
  Collections.sort(matches,new ResolveInfo.DisplayNameComparator(pm));
  for(ResolveInfo r:matches){
   ActivityInfo a=r.activityInfo;if(a==null||!a.exported||!a.enabled||a.packageName.equals(c.getPackageName()))continue;
   ComponentName id=new ComponentName(a.packageName,a.name);if(ids.contains(id))continue;
   ids.add(id);labels.add(r.loadLabel(pm).toString());
  }
 }
 Intent target(int i){return launchable().setComponent(ids.get(i)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);}
 int find(String s){
  int found=-1;
  for(int i=0;i<labels.size();i++){
   if(s.equals("app "+ActionWords.code(i+1))||s.equals("app "+(i+1)))return i;
   if(!ActionWords.normalize(s).isEmpty()&&ActionWords.normalize(s).equals(ActionWords.normalize(labels.get(i)))){
    if(found>=0)return -1;found=i;
   }
  }
  return found;
 }
 String grammar(boolean includeNames)throws Exception{
  JSONArray list=new JSONArray(VoiceMode.grammar);
  for(String item:"research|research online|ask chat|ask chat g p t|ask a question|chat voice|chat g p t voice|web search|google search|you tube search|youtube search|speak tamil|tamil question|scan screen|read image|personal memory|run steps|scroll up|scroll down|read screen|read text|read the text|can you read the text|can you read the text in the picture|select from|select from voice selection|can you select from the voice selection|capture|take screenshot|screen shot|screenshot|take a screen shot|record|record screen|start recording|screen recording|stop recording|stop record|copy|copy text|paste|paste text|select all|open app|click|tap|click search|click home|click next|click play|click pause|click menu|click settings|click profile".split("\\|"))list.put(item);
  for(int i=0;i<labels.size();i++){
   list.put("open app "+ActionWords.code(i+1));
   if(!includeNames)continue;
   String label=labels.get(i).toLowerCase(Locale.ROOT).replaceAll("[^a-z ]"," ").trim();
   if(label.length()>1&&label.length()<48){list.put("open "+label);list.put("close "+label);}
  }
  return list.toString();
 }
 void show(Main a){
  String[] choices=new String[labels.size()];
  for(int i=0;i<labels.size();i++)choices[i]=labels.get(i)+"   •   Open app "+ActionWords.code(i+1);
  new AlertDialog.Builder(a).setTitle("Launchable apps ("+labels.size()+")").setItems(choices,(d,i)->{
   if(!a.go(target(i)))Toast.makeText(a,"App unavailable",1).show();
  }).setNegativeButton("Close",null).show();
 }
}
