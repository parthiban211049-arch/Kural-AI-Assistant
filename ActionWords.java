package org.example.kural;
import java.util.*;
class ActionWords {
 static final String[] digits={"zero","one","two","three","four","five","six","seven","eight","nine"};
 static String normalize(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]","");}
 static String code(int n){StringBuilder b=new StringBuilder();for(char c:String.valueOf(n).toCharArray())b.append(digits[c-'0']).append(' ');return b.toString().trim();}
 static String[] parse(String s){
  if(s.matches("(can you )?read (screen|the screen|text|the text|the text in the picture)"))return new String[]{"read",""};
  if(s.equals("select from"))return new String[]{"from",""};
  if(s.matches("(can you )?select from .+"))return new String[]{"range",s.replaceFirst("^(can you )?select from (the )?","")};
  if(s.matches("capture|take screenshot|screen shot|screenshot|take a screen shot"))return new String[]{"capture",""};
  if(s.matches("record|start recording|record screen|screen recording"))return new String[]{"record",""};
  if(s.matches("stop recording|stop record"))return new String[]{"stop",""};
  if(s.matches("copy|copy text|paste|paste text|select all"))return new String[]{s.replace(" text",""),""};
  if(s.matches("click|tap|open app"))return new String[]{s.equals("open app")?"app":"label",""};
  if(s.startsWith("click ")||s.startsWith("tap "))return new String[]{"click",s.substring(s.indexOf(' ')+1)};
  return null;
 }
 static boolean manual(String label){
  String key=normalize(label);
  return key.matches(".*(confirm|delete|remove|uninstall|factoryreset|allow|permission|purchase|pay|transfer|send|share|post|buy|checkout|accept|subscribe|approve|install|submit|login|signin|password|passcode|authorize|pin|verify|otp|startnow|record|அனுப்பு|நீக்கு|அனுமதி).*")||key.matches("yes|ok|continue|agree|done|unlock|save|[0-9]+");
 }
}
