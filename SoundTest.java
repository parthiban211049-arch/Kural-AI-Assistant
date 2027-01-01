package org.example.kural;
import java.io.*;
import java.util.*;
class SoundTest {
 static void check(String text){
  for(String key:LocalVoice.keys(text))if(key.equals("other")||new File("clips",key+".pcm").length()<2000)throw new AssertionError(text);
 }
 public static void main(String[] ignored){
  for(int i=0;i<=100;i++)check("Battery is "+i+" percent");
  for(int h=1;h<=12;h++)for(int m=0;m<60;m++)for(String suffix:new String[]{"AM","PM"})check(String.format(Locale.US,"It is %d:%02d %s",h,m,suffix));
  Calendar day=Calendar.getInstance();for(int i=0;i<366;i++){check(new java.text.SimpleDateFormat("EEEE, MMMM d",Locale.US).format(day.getTime()));day.add(Calendar.DATE,1);}
  for(String s:new String[]{"Yes?","Test voice","Tap the notification","Opening YouTube","Say open","Chat ended.","Enable voice","Install an offline English voice."})check(s);
  for(String s:new String[]{"time","date","battery","open youtube"})if(!LocalVoice.afterWake("hey coral "+s).equals(s))throw new AssertionError();
  System.out.println("Voice assets, 1440 times, 101 battery levels, 366 dates and combined commands passed");
 }
}
