package org.example.kural;
import java.util.*;
class LocalVoice {
 static String[] keys(String text){
  String reason=Reply.clip(text);if(reason!=null)return new String[]{reason};
  String s="other";
  if(text.equals("Yes?"))s="yes";
  else if(text.startsWith("Battery is "))s="battery "+text.split(" ")[2]+" percent";
  else if(text.startsWith("It is ")){
   String[] parts=text.substring(6).split("[: ]");
   int minute=Integer.parseInt(parts[1]);
   s="time "+parts[0]+(minute==0?"":(minute<10?" oh ":" ")+minute)+" "+parts[2].toLowerCase(Locale.US);
  }else if(text.matches("[A-Za-z]+, [A-Za-z]+ [0-9]+"))s=text.replace(",","");
  else if(text.startsWith("Tap the notification"))s="tap";
  else if(text.startsWith("Opening "))s="opening";
  else if(text.startsWith("Say open"))s="help";
  else if(text.startsWith("Enable voice"))s="cloud";
  else if(text.startsWith("Install an"))s="install";
  else if(text.startsWith("Chat ended"))s="ended";
  else if(text.equals("Test voice"))s="test";
  else if(text.equals("Home"))s="goHome";
  else if(text.equals("Try again"))s="tryAgain";
  else if(text.equals("Enable voice controls"))s="access";
  else if(text.equals("Unlock first"))s="unlock";
  else if(text.equals("Different app"))s="wrong";

  else if(text.equals("Check text and say Search"))s="check";


  else if(text.equals("Say Type first"))s="first";
  else if(text.equals("Searching"))s="find";
  else if(text.equals("Tap the keyboard search key"))s="key";
  else if(text.equals("Cancelled"))s="cancel";
  return s.split(" ");
 }
 static String afterWake(String words){
  return words.replaceFirst("^hey (coral|curl|cruel|core all|rural)( |$)","");
 }
}
