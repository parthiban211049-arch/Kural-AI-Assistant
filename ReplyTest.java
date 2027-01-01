package org.example.kural;
import java.io.*;
import java.net.*;
import java.lang.reflect.*;
class ReplyTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] a)throws Exception{
  int total=0;
  for(Field f:Reply.class.getDeclaredFields()){
   if(f.getType()!=String.class)continue;
   String line=(String)f.get(null);
   String clip=LocalVoice.keys(line)[0];
   check(clip.equals(f.getName()));
   for(String lang:new String[]{"","ta_"}){
    check(new File("clips",lang+clip+".pcm").length()>3200);total++;
   }
  }
  check(Reply.unknown("[unk]",0).equals(Reply.repeat));
  check(Reply.unknown("open [unk]",0).equals(Reply.appName));
  check(Reply.unknown("go [unk]",1).equals(Reply.examples));
  check(Reply.cloudError(new UnknownHostException()).equals(Reply.network));
  check(Reply.cloudError(new SocketTimeoutException()).equals(Reply.timeout));
  check(Reply.cloudError(new IOException("HTTP 401")).equals(Reply.auth));
  check(Reply.cloudError(new IOException("HTTP 429")).equals(Reply.limit));
  check(Reply.cloudError(new IOException("HTTP 500")).equals(Reply.provider));
  System.out.println(total+" bilingual clips and reply routing passed");
 }
}
