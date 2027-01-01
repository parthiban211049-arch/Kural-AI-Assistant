package org.example.kural;
public class WakeTest {
 static void check(String text,boolean listening,String expected){
  if(!WakeRules.route(text,listening).equals(expected))throw new AssertionError(text);
 }
 public static void main(String[] args){
  for(String w:new String[]{"hey coral","hey curl","hey rural","hey core all","hey cruel"})check(w,false,"wake");
  for(String w:new String[]{"hey google","hey","[unk]","stop listening","time","battery","date","open youtube"})check(w,false,"");
  for(String w:new String[]{"battery","time","help","date"})check(w,true,w);
  check("what time is it",true,"time");check("stop listening",true,"stop");check("open youtube",true,"");
  System.out.println("20 wake tests passed");
 }
}
