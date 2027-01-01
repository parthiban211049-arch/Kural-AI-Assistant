package org.example.kural;
import java.util.Locale;
final class SearchRules {
 static final String CHROME="com.android.chrome",YT="com.google.android.youtube";
 static boolean shortcut(String pkg){return CHROME.equals(pkg)||YT.equals(pkg);}
 static int rank(String pkg,String id,String description,boolean focused,boolean sensitive){
  if(pkg.isEmpty()||sensitive||secret(id,description))return 0;
  String label=(id.substring(id.lastIndexOf('/')+1)+" "+description).toLowerCase(Locale.ROOT);
  if(label.matches(".*(password|passwd|passcode|credit card|one.time|otp|verification code|pin code|security code|email address|message|comment).*"))return 0;
  if(CHROME.equals(pkg)&&(id.endsWith(":id/url_bar")||id.endsWith(":id/search_box_text")||label.contains("search or type web address")))return focused?4:1;
  String name=id.substring(id.lastIndexOf('/')+1).toLowerCase(Locale.ROOT);
  String hint=description.trim().toLowerCase(Locale.ROOT);
  if(name.matches("search|searchbox|searchview|search_(bar|box|input|field|edit_text|src_text|query)|q")||
     hint.matches("search([ .…].*)?|தேடு.*"))return focused?5:3;
  return 0;
 }
 static boolean secret(String id,String hint){
  String s=(id.substring(id.lastIndexOf('/')+1)+" "+hint).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ");
  return s.matches(".*(password|passwd|passcode|one time|onetime|verification code|verificationcode|security code|credit card|card number|api key|secret key|otpinput|pincode|pinentry).*")||
   (" "+s+" ").matches(".* (otp|pin|cvv|cvc|2fa|totp) .*")||hint.contains("கடவுச்சொல்");
 }
 static String[] edit(String old,String words,int a,int b,boolean search){
  if(search)return new String[]{words,""};
  if(a<0||b<0||Math.max(a,b)>old.length())a=b=old.length();
  String left=old.substring(0,Math.min(a,b)),right=old.substring(Math.max(a,b));
  if(!left.isEmpty()&&Character.isLetterOrDigit(left.codePointBefore(left.length())))left+=" ";
  if(!right.isEmpty()&&Character.isLetterOrDigit(right.codePointAt(0)))right=" "+right;
  return new String[]{left+words,right};
 }
 static boolean close(String s){return s.matches("close|close app|close the app|go home|close this app")||named(s)>=0;}
 static int named(String s){return s.startsWith("close ")?VoiceMode.app("open "+s.substring(6)):-1;}
 static boolean dictate(String s){return s.matches("type|type text|type here|start typing|type search|search bar");}
 static boolean submit(String s){return s.equals("search")||s.equals("search now");}
 static boolean matches(String oldText,String current,int window,int now,String pkg,String currentPkg){
  return !pkg.isEmpty()&&pkg.equals(currentPkg)&&window==now&&!oldText.isEmpty()&&oldText.equals(current);
 }
}
