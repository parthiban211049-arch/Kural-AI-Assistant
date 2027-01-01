package org.example.kural;
import java.net.*;
import java.io.*;
import org.json.*;
class GeminiTest {
 static int received;
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  check(Gemini.url("gemini-foo/../?").isEmpty());
  URL.setURLStreamHandlerFactory(scheme->new URLStreamHandler(){
   protected URLConnection openConnection(URL url){
    check(url.toString().equals("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.6-flash:generateContent"));
    received++;
    return new HttpURLConnection(url){
     ByteArrayOutputStream data=new ByteArrayOutputStream();
     public void connect(){}
     public void disconnect(){}
     public boolean usingProxy(){return false;}
     public OutputStream getOutputStream(){return data;}
     public int getResponseCode(){return 200;}
     public InputStream getInputStream()throws IOException{
      check("dummy".equals(getRequestProperty("x-goog-api-key"))&&!getInstanceFollowRedirects());
      check(getRequestProperty("Authorization")==null);
      JSONObject request=new JSONObject(data.toString("UTF-8"));
      check(request.has("tools")==(received==1));
      check(!request.toString().contains("dummy"));
      check(request.has("systemInstruction"));
      if(received==2)check(request.getJSONArray("contents").getJSONObject(1).getString("role").equals("model"));
      JSONObject text=new JSONObject().put("text","வணக்கம்");
      JSONObject candidate=new JSONObject().put("content",new JSONObject().put("parts",new JSONArray().put(new JSONObject().put("thought",true).put("text","skip")).put(text)));
      if(received==1)candidate.put("groundingMetadata",new JSONObject().put("groundingChunks",new JSONArray().put(new JSONObject().put("web",new JSONObject().put("uri","https://example.org")))));
      return new ByteArrayInputStream(new JSONObject().put("candidates",new JSONArray().put(candidate)).toString().getBytes("UTF-8"));
     }
    };
   }
  });
  Conversation c=new Conversation(Gemini.url(Gemini.MODEL),Gemini.MODEL,"dummy");c.useWeb=true;
  check(c.ask("hello").equals("வணக்கம்")&&c.searched&&c.sources.contains("example.org"));
  c.useWeb=false;check(c.ask("follow up").equals("வணக்கம்")&&!c.searched&&c.sources.isEmpty());
  try{new Conversation(Conversation.ROUTER,"model","AQ.invalid").ask("test");throw new AssertionError();}catch(IOException ok){}
  check(received==2);System.out.println("Mock Gemini routing, header isolation, Tamil, search switch, sources, memory and provider mismatch passed");
 }
}
