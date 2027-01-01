package org.example.kural;
class ControlTest {
 static void check(boolean x){if(!x)throw new AssertionError();}
 public static void main(String[] args){
  for(String s:new String[]{"copy","paste","select all","record","click search","capture","stop recording","record screen","open app","tap","copy text","screen shot","screenshot"})check(ActionWords.parse(s)!=null);
  check(ActionWords.parse("stop recording")[0].equals("stop"));
  check(ActionWords.parse("open app")[0].equals("app"));
  check(ActionWords.parse("click home")[1].equals("home"));
  check(ActionWords.parse("don't record")==null);
  check(ActionWords.parse("send a message")==null);
  check(ActionWords.code(102).equals("one zero two"));
  check(ActionWords.normalize("Play Store").equals("playstore"));
  for(String s:new String[]{"Send","Pay now","Delete","Allow","Confirm","Buy","OTP","PIN","Share","Install","Submit"})check(ActionWords.manual(s));
  for(String s:new String[]{"search","pause","play","home","profile","Next"})check(!ActionWords.manual(s));
  System.out.println("App names, numbers, screen commands and manual-action checks passed");
 }
}
