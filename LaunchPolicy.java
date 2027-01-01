package org.example.kural;
final class LaunchPolicy {
 static boolean direct(boolean interactive, boolean locked, boolean focused, boolean specialAccess){
  return interactive && !locked && (focused || specialAccess);
 }
}
