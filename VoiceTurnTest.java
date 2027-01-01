package org.example.kural;
import org.json.*;
import java.util.*;
class VoiceTurnTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  byte[] wav=VoiceTurn.wav(new short[]{1,-1,2},2);
  ok(wav.length==48&&wav[0]=='R'&&wav[8]=='W'&&wav[44]==1&&wav[47]==-1);
  Conversation c=new Conversation(Gemini.url(Gemini.MODEL),Gemini.MODEL,"dummy");
  c.memory.add(c.msg("user","draft to Alex"));c.memory.add(c.msg("assistant","late"));
  String body=VoiceTurn.audioRequest(c.memory,wav,true).toString();
  ok(body.contains("draft to Alex")&&body.contains("audio/wav")&&body.contains("google_search")&&!body.contains("dummy"));
  JSONObject o=new JSONObject().put("action","control").put("app","").put("person","").put("text","go back").put("heard","பின்னாடி போ").put("reply","சரி");
  ok(VoiceTurn.decode(o.toString()).control.equals("go back"));
  ok(VoiceTurn.decode(o.put("text","swipe up then swipe left").toString()).control.endsWith("left"));
  for(String bad:new String[]{"click send","click buy","click delete","pay","permission","click allow"}){
   boolean blocked=false;try{VoiceTurn.decode(o.put("text",bad).toString());}catch(Exception e){blocked=true;}ok(blocked);
  }
  o.put("action","whatsapp").put("person","Alex").put("text","நண்பா நான் வரேன்");
  ok(VoiceTurn.decode(o.toString()).plan.action.equals("whatsapp"));
  ok(VoiceTurn.speech("Hello").toString().contains("Achernar"));
  JSONObject item=new JSONObject().put("type","audio").put("data",Base64.getEncoder().encodeToString(wav));
  JSONObject step=new JSONObject().put("type","model_output").put("content",new JSONArray().put(item));
  ok(Arrays.equals(wav,VoiceTurn.sound(new JSONObject().put("steps",new JSONArray().put(step)))));
  ok(VoiceTurn.alternate(c.memory,wav).toString().contains("audio/wav"));
  item.put("type","text").put("text","hello");
  ok(VoiceTurn.answer(new JSONObject().put("steps",new JSONArray().put(step))).equals("hello"));
  System.out.println("Voice audio format, request history, Tamil, blocked actions, WhatsApp drafts and mock voice output passed");
 }
}
