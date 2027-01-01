package org.example.kural;
import java.util.*;
final class AgentPlan {
 static final String GPT="com.openai.chatgpt";
 static String normalize(String s){return s.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
 static String route(String input){
  String s=normalize(input);
  if(s.matches("ask chat g p t|ask chat|research|research online|ask a question|analyze|analyse"))return "research";
  if(s.matches("chat g p t voice|chat voice|talk to chat g p t"))return "voice";
  if(s.matches("google search|search online|web search|search google"))return "google";
  if(s.matches("you tube search|youtube search|search you tube"))return "youtube";
  if(s.matches("tamil|speak tamil|tamil question|tamil search"))return "tamil";
  if(s.matches("scan screen|scan the screen|read picture|read image"))return "ocr";
  if(s.matches("personal memory|my memory|remember this"))return "memory";
  return "";
 }
 static String prompt(String q,String context,boolean tamil){
  String intro=tamil?"எளிய பேச்சுத் தமிழில் பதில் சொல்லு. ":"Answer clearly and briefly. ";
  return intro+"For current information, check primary sources and cite links. Say if a fact cannot be verified. "+
    (context.isEmpty()?"":"My optional context is "+context+"\n")+"Question: "+q.trim();
 }
 static String decide(boolean sameApp,int count,boolean empty,boolean safe){
  if(!sameApp)return "wait";
  if(!safe||count>1||count==1&&!empty)return "manual";
  return count==1?"write":"wait";
 }
 static String[] steps(String s){
  String[] a=normalize(s).replace("மேலே ஸ்வைப்","swipe up").replace("கீழே ஸ்வைப்","swipe down")
    .replace("திரும்பி போ","go back").replace("அடுத்து","then").replace("apram","then").split(" (?:and )?then ",-1);
  if(a.length>5)return new String[0];
  for(int i=0;i<a.length;i++){
   a[i]=a[i].replace("scroll down","swipe up").replace("scroll up","swipe down").replace("swipe up pannu","swipe up").replace("swipe down pannu","swipe down");
   if(Navigation.parse(a[i]).isEmpty()||Navigation.parse(a[i]).equals("forward"))return new String[0];
  }
  return a;
 }
}
