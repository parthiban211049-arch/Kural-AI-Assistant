package org.example.kural;
import java.util.*;
final class DiagnosticReport {
 enum State {PASS,FAIL,SKIP}
 private final List<String> rows=new ArrayList<>();
 int pass,fail,skip;
 synchronized void add(State state,String name,String note){
  if(state==State.PASS)pass++;else if(state==State.FAIL)fail++;else skip++;
  rows.add(state.name()+"   "+name+"\n"+note);
 }
 synchronized String report(String version,int sdk,boolean done){
  return "Kural Agent "+version+" • Android API "+sdk+"\n"+(done?"Complete":"Partial")+" • "+pass+" passed, "+fail+" failed, "+skip+" skipped\n\n"+String.join("\n\n",rows)+"\n\nLocal checks only. No private screens, messages, account data, audio or transcripts included. No online requests or background launch tests.";
 }
 static boolean match(String s,boolean wake){
  String t=AgentPlan.normalize(s);
  return wake?WakeRules.route(t,false).equals("wake")||!LocalVoice.afterWake(t).equals(t):WakeRules.route(t,true).equals("battery");
 }
 static boolean sound(short[] buffer,int count){
  long sum=0;for(int i=0;i<count;i++)sum+=(long)buffer[i]*buffer[i];
  return count>0&&sum/count>=220L*220;
 }
 static String error(Throwable e){
  if(e instanceof SecurityException)return "Permission denied. Check app permissions.";
  if(e instanceof java.io.IOException)return "Could not load or read local data. Check storage.";
  if(e instanceof LinkageError)return "Native component unavailable. Check ARM64 installation.";
  if(e instanceof java.util.concurrent.TimeoutException)return "Timed out. Return to Kural and retry.";
  return "Check interrupted ("+e.getClass().getSimpleName()+"). Retry with other apps closed.";
 }
}
