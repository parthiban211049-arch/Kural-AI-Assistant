package org.example.kural;
final class VoiceMode {
 static final String[] names={"YouTube","WhatsApp","Instagram","Maps","Spotify","Chrome","ChatGPT","Gmail","Camera","Settings"};
 static final String grammar=WakeRules.grammar.substring(0,WakeRules.grammar.length()-1)+
 ",\"start chat\",\"end chat\",\"open youtube\",\"open you tube\",\"open whats app\",\"open instagram\",\"open maps\",\"open spotify\",\"open chrome\",\"open chat g p t\",\"open gmail\",\"open camera\",\"open settings\",\"close\", \"close app\", \"close the app\", \"close this app\", \"go home\", \"close chrome\", \"close youtube\", \"close you tube\", \"close whats app\", \"close instagram\", \"close maps\", \"close spotify\", \"close chat g p t\", \"close gmail\", \"close camera\", \"close settings\", \"type\", \"type text\", \"type here\", \"start typing\", \"type search\", \"search bar\", \"search\", \"search now\", \"cancel\",\"swipe up\", \"swipe down\", \"swipe left\", \"swipe right\", \"back\", \"go back\", \"backward\", \"backwards\", \"go backward\", \"go backwards\", \"forward\", \"go forward\"]";
 static int app(String text){
  if(!text.startsWith("open "))return -1;
  String key=text.substring(5).replace(" ","");
  if(key.equals("what'sapp")||key.equals("whatapp")||key.equals("whatsapp"))return 1;
  for(int i=0;i<names.length;i++)if(names[i].equalsIgnoreCase(key))return i;
  return -1;
 }
 static boolean end(String s){return s.matches("(end|stop|exit|close) (chat|chatting|the chat)|goodbye|good bye");}
}
