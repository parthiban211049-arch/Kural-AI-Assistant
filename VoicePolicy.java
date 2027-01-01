package org.example.kural;
final class VoicePolicy {
 static boolean eligible(String requested,String actual,boolean network,boolean missing){
  return requested.equals(actual)&&!network&&!missing;
 }
 static String reason(int available,int local,int remote,int missing){
  if(local>0)return "Offline voice found but selection failed. Switch the preferred engine and retry.";
  if(missing>0||available==-1)return "Voice data missing. Download this language in Voice setup.";
  if(remote>0)return "Only network voices found. Install offline voice data.";
  if(available==-2)return "Language unsupported by this engine. Try another engine.";
  return "No verified offline voice. Check the engine and downloaded languages.";
 }
 static boolean askBeforeListening(int sdk,boolean notifications){return sdk>=33&&!notifications;}
}
