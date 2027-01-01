package org.example.kural;
import org.json.*;
final class PhonePlan {
 static final String RULES="You are Kural, a friendly assistant. Understand conversational English, Tamil and Tanglish. Reply in the chosen language. Return just one JSON object with exactly five string fields: {\"action\":\"chat\",\"reply\":\"your short response\",\"app\":\"\",\"person\":\"\",\"text\":\"\"}. "+
 "For ordinary questions, ambiguous tasks or requests to do anything unsafe or unsupported, use chat with empty app, person and text. Explain limitations briefly. No live web or screen access. "+
 "For an explicit request use one action: open (app is exact English launcher name), web or youtube (text is search terms), type (app and text, opens app and fills one empty field only), whatsapp (person is a name, text is a draft). Unused fields must be empty. For a WhatsApp draft no app field. Never put a phone number in person. Preserve the requested language in the draft. If asked to revise the previous draft, return the same action and recipient with the complete revised text. No credential, payment, destructive, or permission tasks. Never send, never claim execution. These are proposals for manual review. No markdown.";
 final String action,reply,app,person,text;
 PhonePlan(String a,String r,String p,String n,String t){action=a;reply=r;app=p;person=n;text=t;}
 static String field(JSONObject o,String name,int max)throws Exception{
  if(!(o.get(name) instanceof String))throw new JSONException("String required");
  String s=o.getString(name).trim();
  if(s.length()>max||s.matches("(?s).*[\\x00-\\x08\\x0b-\\x1f\\x7f\\u202a-\\u202e\\u2066-\\u2069].*"))throw new JSONException("Invalid field");
  return s;
 }
 static PhonePlan parse(String raw){
  try{
   String s=raw.trim().replaceFirst("^\u0060\u0060\u0060(json)?\\s*","").replaceFirst("\\s*\u0060\u0060\u0060$","");
   if(!s.startsWith("{")||!s.endsWith("}"))throw new JSONException("format");
   JSONTokener tok=new JSONTokener(s);JSONObject o=new JSONObject(tok);
   if(tok.nextClean()!=0||o.length()!=5)throw new JSONException("schema");
   String a=field(o,"action",12),r=field(o,"reply",2000),p=field(o,"app",64),n=field(o,"person",80),t=field(o,"text",1200);
   if(!a.matches("chat|open|type|whatsapp|youtube|web")||r.isEmpty()||
      (a.equals("type")||a.equals("open"))!=!p.isEmpty()||
      a.equals("whatsapp")!=!n.isEmpty()||a.matches("whatsapp|web|youtube|type")!=!t.isEmpty()||
      n.matches("(?s).*[0-9+].*")||n.contains("\n")||p.contains("\n")||
      (!t.isEmpty()&&SearchRules.secret("",t)))throw new JSONException("unsupported");
   return new PhonePlan(a,r,p,n,t);
  }catch(Exception e){return new PhonePlan("chat","I couldn't prepare that safely. Please rephrase it as one short request.","","","");}
 }
 String preview(){
  if(action.equals("chat"))return reply;
  String title=action.equals("whatsapp")?"WhatsApp draft for "+person:action.equals("open")?"Open "+app:action.equals("type")?"Type in "+app:action.equals("youtube")?"YouTube search":"Google search";
  return reply+"\n\n"+title+(text.isEmpty()?"":"\n"+text);
 }
 static String number(String raw){
  String s=raw.replaceAll("[ .()\\-]","");
  if(s.matches("[6-9][0-9]{9}"))s="91"+s;
  return s.matches("[+]?[1-9][0-9]{7,14}")?s.replace("+",""):"";
 }
}
