package org.example.kural;
class AgentTest {
 static void test(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  test(AgentPlan.route("Ask chat G P T").equals("research"));
  test(AgentPlan.route("Tamil question").equals("tamil"));
  test(AgentPlan.route("google search").equals("google"));
  test(AgentPlan.route("scan screen").equals("ocr"));
  test(AgentPlan.route("chat voice").equals("voice"));
  test(AgentPlan.route("send money").isEmpty());
  test(AgentPlan.prompt("why","Practice",true).contains("Practice"));
  test(!AgentPlan.prompt("why","",false).contains("Practice"));
  for(int count=0;count<4;count++)for(int f=0;f<8;f++)test(AgentPlan.decide((f&1)>0,count,(f&2)>0,(f&4)>0).equals("write")==(count==1&&f==7));
  test(AgentPlan.steps("swipe up apram swipe down").length==2);
  test(AgentPlan.steps("மேலே ஸ்வைப் அடுத்து கீழே ஸ்வைப்").length==2);
  test(AgentPlan.steps("swipe up then click send").length==0);
  test(AgentPlan.steps("scroll down")[0].equals("swipe up"));
  test(AgentPlan.steps("back then back then back then back then back then back").length==0);
  System.out.println("Agent routes, context opt-in, 32 draft states and bounded multilingual navigation plans passed");
 }
}
