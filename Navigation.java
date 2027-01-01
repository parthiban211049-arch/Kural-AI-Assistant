package org.example.kural;

final class Navigation {
 static String parse(String text){
  switch(text){
   case "swipe up":return "up";
   case "swipe down":return "down";
   case "swipe left":return "left";
   case "swipe right":return "right";
   case "go back":case "back":case "backward":case "backwards":case "go backward":case "go backwards":return "back";
   case "go forward":case "forward":return "forward";
   default:return "";
  }
 }
 static float[] path(String direction,int x,int y,int w,int h){
  if(w<100||h<100)return null;
  float cx=x+w*.5f,cy=y+h*.5f;
  switch(direction){
   case "up":return new float[]{cx,y+h*.76f,cx,y+h*.26f};
   case "down":return new float[]{cx,y+h*.26f,cx,y+h*.76f};
   case "left":return new float[]{x+w*.8f,cy,x+w*.2f,cy};
   case "right":return new float[]{x+w*.2f,cy,x+w*.8f,cy};
   default:return null;
  }
 }
 static boolean navigationForward(String pkg,String id,String desc){
  if(pkg.isEmpty())return false;
  if(pkg.equals(SearchRules.CHROME))return chromeForward(id,desc);
  return id.equals(pkg+":id/navigate_forward")||id.equals(pkg+":id/go_forward")
   ||id.equals(pkg+":id/navigation_forward")||id.equals(pkg+":id/browser_forward")
   ||desc.equalsIgnoreCase("Navigate forward")||desc.equalsIgnoreCase("Go forward in history");
 }
 static boolean chromeForward(String id,String desc){
  return id.equals("com.android.chrome:id/forward_menu_id")||id.equals("com.android.chrome:id/forward_button")
    ||id.equals("com.android.chrome:id/forward")||desc.equalsIgnoreCase("Forward")||desc.equalsIgnoreCase("Go forward");
 }
}
