package org.example.kural;
import java.io.*;
import java.net.*;
import org.json.*;
class FriendTest {
 static void ok(boolean test){if(!test)throw new AssertionError();}
 static int turn;
 public static void main(String[] args)throws Exception{
  URL.setURLStreamHandlerFactory(p->new URLStreamHandler(){
   protected URLConnection openConnection(URL uri){return new HttpURLConnection(uri){
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    public boolean usingProxy(){return false;}
    public void connect(){}
    public void disconnect(){}
    public OutputStream getOutputStream(){return out;}
    public int getResponseCode(){return 200;}
    public InputStream getInputStream()throws IOException{
     JSONObject req=new JSONObject(out.toString("UTF-8"));
     ok(!req.getBoolean("store")&&req.getString("instructions").contains("Tamil script"));
     ok(req.has("tools")== (turn==1));ok(req.getJSONArray("input").length()==(turn==1?3:1));
     if(turn==1)ok(req.getJSONArray("tools").getJSONObject(0).getString("type").equals("openrouter:web_search"));
     JSONArray notes=new JSONArray();
     if(turn==1)for(String url:new String[]{"https://example.org/news","javascript:alert(1)","https://example.org/news"})
      notes.put(new JSONObject().put("type","url_citation").put("url",url));
     JSONObject part=new JSONObject().put("type","output_text").put("text","பதில் "+turn).put("annotations",notes);
     JSONObject msg=new JSONObject().put("type","message").put("content",new JSONArray().put(part));
     return new ByteArrayInputStream(new JSONObject().put("output",new JSONArray().put(msg)).toString().getBytes("UTF-8"));
    }
   };}
  });
  Conversation c=new Conversation(Conversation.ROUTER,Conversation.DEFAULT_MODEL,"test");c.language="Tamil";
  for(turn=0;turn<3;turn++){
   if(turn==2)c.memory.clear();c.useWeb=turn==1;
   ok(c.ask("Question"+turn).equals("பதில் "+turn));
   ok(c.sources.equals(turn==1?"https://example.org/news\n":""));
  }
  System.out.println("Simulated OpenRouter Tamil replies, web settings, history, filtering and reset passed");
 }
}
