package org.example.kural;
class LaunchTest {
 public static void main(String[] args){
  for(int mask=0;mask<16;mask++){
   boolean actual=LaunchPolicy.direct((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,(mask&8)!=0);
   if(actual!=(mask==5||mask==9||mask==13))throw new AssertionError(mask);
  }
  System.out.println("All 16 screen, lock, focus and permission states passed");
 }
}
