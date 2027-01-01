package org.example.kural;
import java.net.*;
import java.io.*;
import org.json.*;
public class ChatTest {
 static void check(boolean x){if(!x)throw new AssertionError();}
 static int count;
 public static void main(String[] args)throws Exception{
  check(!Conversation.valid("http://host.invalid/chat","ai"));
  check(!Conversation.valid("https://user@host.invalid/chat","ai"));
  check(!Conversation.valid("https://host.invalid/chat",""));
  for(int i=0;i<VoiceMode.names.length;i++)check(VoiceMode.app("open "+VoiceMode.names[i])==i);
  check(VoiceMode.app("open you tube")==0);check(VoiceMode.app("open whats app")==1);
  check(VoiceMode.app("open unknown")==-1);check(VoiceMode.app("don't open youtube")==-1);
  check(VoiceMode.end("end chat"));check(VoiceMode.end("goodbye"));
  URL.setURLStreamHandlerFactory(protocol->new URLStreamHandler(){
   protected URLConnection openConnection(URL url){return new HttpURLConnection(url){
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    public boolean usingProxy(){return false;}
    public void connect(){}
    public void disconnect(){}
    public OutputStream getOutputStream(){return bytes;}
    public int getResponseCode(){return 200;}
    public InputStream getInputStream()throws IOException{
     check(!getInstanceFollowRedirects());check("Bearer test".equals(getRequestProperty("Authorization")));
     JSONArray history=new JSONObject(bytes.toString("UTF-8")).getJSONArray("messages");
     check(history.length()==2+2*Math.min(count,4));
     check(history.getJSONObject(history.length()-1).getString("content").equals("Q"+count));
     if(count>0)check(history.getJSONObject(history.length()-2).getString("content").equals("A"+(count-1)));
     return new ByteArrayInputStream(("{\"choices\":[{\"message\":{\"content\":\"A"+count+"\"}}]}").getBytes("UTF-8"));
    }
   };}
  });
  Conversation c=new Conversation("https://host.invalid/v1/chat/completions","model","test");
  for(count=0;count<7;count++)check(c.ask("Q"+count).equals("A"+count));
  check(c.memory.size()==8);c.memory.clear();count=0;check(c.ask("Q0").equals("A0"));
  c.cancel();try{c.ask("test");throw new AssertionError();}catch(IOException ok){}
  System.out.println("App routes, validation, 8 simulated AI exchanges, bounded memory, reset and cancellation passed");
 }
}
