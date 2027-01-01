package org.example.kural;
import org.json.*;
class PhonePlanTest {
 static void check(boolean good){if(!good)throw new AssertionError();}
 static String make(String action,String app,String person,String text)throws Exception{
  return new JSONObject().put("action",action).put("person",person).put("app",app).put("text",text).put("reply","Seri da").toString();
 }
 public static void main(String[] args)throws Exception{
  String draft=make("whatsapp","","Alex","Inniku late ah varuven");
  String revised=make("whatsapp","","Alex","நண்பா, இன்னிக்கு கொஞ்சம் தாமதமாக வரும். நீங்க சாப்பிடுங்க.");
  check(PhonePlan.parse(draft).preview().contains("Alex"));
  check(PhonePlan.parse(revised).preview().contains("நண்பா"));
  check(PhonePlan.parse(make("open","Notes","","")).action.equals("open"));
  check(PhonePlan.parse(make("type","ChatGPT","","explain gravity")).action.equals("type"));
  for(String a:new String[]{"web","youtube"})check(PhonePlan.parse(make(a,"","","sample quiz")).action.equals(a));
  for(String raw:new String[]{draft+draft,"{}","send now",make("send","","Alex","hi"),make("whatsapp","","12345","ok"),make("whatsapp","","","hello"),make("type","Notes","","OTP 000000"),make("type","","","hi"),make("open","App","","hidden"),make("type","Notes","","unsafe\u202e"),make("pay","","","")})check(PhonePlan.parse(raw).action.equals("chat"));
  String mock="9"+new String(new char[9]).replace((char)0, (char)48);
  check(PhonePlan.number(mock).equals("91"+mock));
  check(PhonePlan.number("+44 "+mock).equals("44"+mock));
  check(PhonePlan.number("123?text=x").isEmpty());
  for(String endpoint:new String[]{Gemini.url(Gemini.MODEL),Conversation.ROUTER,"https://example.org/api"}){
   Conversation c=new Conversation(endpoint,Gemini.MODEL,"");c.phone=true;c.language="Tanglish";
   c.memory.add(c.msg("user","Alex ku draft"));c.memory.add(c.msg("assistant",draft));
   String body=c.request("konjam polite ah maathu",false).toString();
   check(body.contains("Tanglish")&&body.contains("late ah varuven")&&body.contains("konjam polite ah maathu")&&body.contains("whatsapp")&&!body.contains("tools"));
  }
  System.out.println("Phone plan checks passed: draft revision context across three providers, action validation and phone formats");
 }
}
