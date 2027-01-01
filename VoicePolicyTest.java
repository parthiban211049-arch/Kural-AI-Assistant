package org.example.kural;
class VoicePolicyTest {
 static void check(boolean x){if(!x)throw new AssertionError();}
 public static void main(String[] args){
  check(VoicePolicy.askBeforeListening(33,false));
  check(!VoicePolicy.askBeforeListening(33,true));
  check(!VoicePolicy.askBeforeListening(32,false));
  for(String lang:new String[]{"en","ta"}){
   check(VoicePolicy.eligible(lang,lang,false,false));
   check(!VoicePolicy.eligible(lang,lang,true,false));
   check(!VoicePolicy.eligible(lang,lang,false,true));
   check(!VoicePolicy.eligible(lang,"de",false,false));
  }
  check(VoicePolicy.reason(-1,0,0,0).contains("missing"));
  check(VoicePolicy.reason(-2,0,0,0).contains("unsupported"));
  check(VoicePolicy.reason(0,0,3,0).contains("network"));
  check(VoicePolicy.reason(0,1,0,0).contains("selection"));
  check(VoicePolicy.reason(0,0,0,0).contains("verified"));
  System.out.println("Notification warning, offline voice eligibility and failure reasons passed");
 }
}
