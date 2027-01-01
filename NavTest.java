package org.example.kural;
class NavTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  for(String dir:new String[]{"up","down","left","right"}){
   String cmd="swipe "+dir;
   check(VoiceMode.grammar.contains("\""+cmd+"\""));
   check(Navigation.parse(LocalVoice.afterWake("hey coral "+cmd)).equals(dir));
   for(int[] dim:new int[][]{{1080,2400},{2400,1080},{540,750}}){
    float[] p=Navigation.path(dir,30,100,dim[0],dim[1]);
    for(int i=0;i<4;i+=2)check(p[i]>30&&p[i]<dim[0]+30&&p[i+1]>100&&p[i+1]<dim[1]+100);
    float dx=p[2]-p[0],dy=p[3]-p[1];
    check(dir.equals("up")?dy<0&&dx==0:dir.equals("down")?dy>0&&dx==0:dir.equals("left")?dx<0&&dy==0:dx>0&&dy==0);
   }
  }
  for(String s:new String[]{"back","backward","backwards","go back","go backward","go backwards","go forward","forward"}){
   check(VoiceMode.grammar.contains("\""+s+"\""));
   check(Navigation.parse(s).equals(s.contains("back")?"back":"forward"));
  }
  check(Navigation.parse("go back [unk]").isEmpty());
  check(Navigation.parse("swipe").isEmpty());
  check(Navigation.path("down",0,0,1,1)==null);
  check(Navigation.navigationForward(SearchRules.CHROME,"com.android.chrome:id/forward_menu_id",""));
  check(Navigation.navigationForward("app","app:id/navigate_forward",""));
  check(!Navigation.navigationForward("chat","chat:id/forward","Forward"));
  check(!Navigation.navigationForward("chat","chat:id/forward","Forward message"));
  System.out.println("Navigation grammar, paths, aliases and Forward filtering passed");
 }
}
