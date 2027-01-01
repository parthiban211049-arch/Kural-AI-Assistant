package org.example.kural;
import java.util.*;
import java.util.regex.*;
public class Commands {
 static final String[][] apps={
 {"youtube|you tube|யூடியூப்|யூடியுப்|யூடியூபை|யூட்யூப்","com.google.android.youtube","https://www.youtube.com/"},
 {"whatsapp|whats app|வாட்ஸ்அப்|வாட்ஸப்","com.whatsapp","https://www.whatsapp.com/"},
 {"instagram|insta|இன்ஸ்டாகிராம்","com.instagram.android","https://www.instagram.com/"},
 {"maps|google maps|மேப்ஸ்","com.google.android.apps.maps","https://maps.google.com/"},
 {"spotify|ஸ்பாட்டிஃபை","com.spotify.music","https://open.spotify.com/"},
 {"chrome|குரோம்","com.android.chrome","https://www.google.com/"},
 {"chatgpt|chat gpt|சாட் ஜிபிடி","com.openai.chatgpt","https://chatgpt.com/"},
 {"gmail|ஜிமெயில்","com.google.android.gm","https://mail.google.com/"}};
 static String[] pair(String a,String b){return new String[]{a,b};}
 static String[] parse(String raw){
 String s=raw.trim().toLowerCase(Locale.ROOT).replaceAll("[,.!?]+$","").replaceAll("\\s+"," ");
 Matcher m=Pattern.compile("^(youtube search|search youtube|youtube|navigate to|directions to|route to|google search|search|தேடு|யூடியூப் தேடு|note|குறிப்பு) (.+)$").matcher(s);
 String simple=s.replaceFirst("^(please |kural |குரல் )+","").replaceFirst("^(open|launch|start|திற) ","").replaceFirst(" (app )?(open|திற|திறக்கவும்|ஓபன்|ஓப்பன்|start|podu)( (pannu|pannunga|panu|pannuda|பண்ணு|பண்ணுங்க|செய்))?$","").replaceFirst(" app$","");
 for(int i=0;i<apps.length;i++) if(simple.matches(apps[i][0]))return pair("app",""+i);
 if(simple.matches("camera|கேமரா"))return pair("camera","");
 if(simple.matches("settings|செட்டிங்ஸ்|அமைப்புகள்"))return pair("settings","");
 if(m.matches()){
 String key=m.group(1),q=m.group(2);
 return pair(key.contains("youtube")||key.startsWith("யூ")?"video":key.endsWith(" to")?"route":key.matches("note|குறிப்பு")?"note":"web",q);}
 m=Pattern.compile("(?:set (?:a )?)?(?:timer (?:for )?)?(\\d{1,3}) (?:min|mins|minutes?|நிமிடம்|நிமிடங்கள்)(?: timer| டைமர்)?").matcher(s);
 if(m.matches() && s.matches(".*(timer|டைமர்).*")&&Integer.parseInt(m.group(1))>0)return pair("timer",m.group(1));
 return pair("ask",raw.trim());
 }
}
