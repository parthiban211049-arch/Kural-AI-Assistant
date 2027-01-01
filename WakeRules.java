package org.example.kural;
class WakeRules {
 static final String grammar="[\"hey coral\",\"hey curl\",\"hey cruel\",\"hey core all\",\"hey rural\",\"hey google\",\"time\",\"battery\",\"date\",\"stop listening\",\"what time is it\",\"help\",\"[unk]\"]";
 static String route(String s,boolean active){
  if(s.matches("hey (coral|curl|cruel|core all|rural)"))return "wake";
  if(!active)return "";
  if(s.equals("what time is it"))return "time";
  if(s.equals("stop listening"))return "stop";
  return s.matches("time|date|battery|help")?s:"";
 }
}
