package org.example.kural;
import org.json.*;
import java.util.*;
import java.net.URI;
import java.io.IOException;

final class Gemini {
 static final String BASE="https://generativelanguage.googleapis.com/v1beta/models/";
 static final String MODEL="gemini-3.6-flash";
 static String url(String model){
  if(!model.matches("gemini-[A-Za-z0-9._-]{1,80}"))return "";
  return BASE+model+":generateContent";
 }
 static boolean active(String dest,String model){return !dest.isEmpty()&&dest.equals(url(model));}
 static boolean appearsGoogle(String key){return key.startsWith("AQ.")||key.startsWith("AIza");}
 static JSONObject parts(String s)throws JSONException{
  return new JSONObject().put("parts",new JSONArray().put(new JSONObject().put("text",s)));
 }
 static JSONObject payload(List<JSONObject> memory,String question,String prompt,boolean web)throws JSONException{
  JSONArray messages=new JSONArray();
  for(JSONObject m:memory)messages.put(parts(m.getString("content")).put("role","assistant".equals(m.getString("role"))?"model":"user"));
  messages.put(parts(question).put("role","user"));
  JSONObject body=new JSONObject().put("systemInstruction",parts(prompt)).put("contents",messages);
  if(web)body.put("tools",new JSONArray().put(new JSONObject().put("google_search",new JSONObject())));
  return body;
 }
 static String parse(Conversation c,JSONObject response)throws Exception{
  JSONArray list=response.optJSONArray("candidates");
  if(list==null||list.length()==0)throw new IOException("No candidate");
  JSONObject candidate=list.getJSONObject(0);
  JSONArray pieces=candidate.getJSONObject("content").getJSONArray("parts");
  StringBuilder answer=new StringBuilder();
  for(int i=0;i<pieces.length();i++){
   JSONObject item=pieces.getJSONObject(i);
   if(!item.optBoolean("thought",false)&&item.has("text"))answer.append(item.getString("text"));
  }
  JSONObject info=candidate.optJSONObject("groundingMetadata");
  if(info!=null){
   JSONObject widget=info.optJSONObject("searchEntryPoint");
   if(widget!=null)c.suggestions=widget.optString("renderedContent","");
   JSONArray chunks=info.optJSONArray("groundingChunks");
   c.searched=info.has("webSearchQueries")||(chunks!=null&&chunks.length()>0);
   LinkedHashSet<String> urls=new LinkedHashSet<>();
   if(chunks!=null)for(int i=0;i<chunks.length()&&urls.size()<8;i++){
    JSONObject page=chunks.getJSONObject(i).optJSONObject("web");
    if(page==null)continue;
    String link=page.optString("uri","");
    try{URI u=new URI(link);if("https".equals(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null)urls.add(link);}catch(Exception ignored){}
   }
   for(String link:urls)c.sources+=link+"\n";
  }
  return answer.toString().trim();
 }
}
