package org.example.kural;
class DiagnosticTest {
 static void ok(boolean x){if(!x)throw new AssertionError();}
 public static void main(String[] args){
  DiagnosticReport report=new DiagnosticReport();
  report.add(DiagnosticReport.State.PASS,"A","Done");
  report.add(DiagnosticReport.State.SKIP,"B","Unavailable");
  report.add(DiagnosticReport.State.FAIL,"C",DiagnosticReport.error(new IllegalStateException("sensitive-example")));
  String text=report.report("5.2",33,true);
  ok(!text.contains("sensitive-example"));ok(text.contains("1 passed, 1 failed, 1 skipped"));
  ok(report.report("5.2",33,false).contains("Partial"));
  ok(DiagnosticReport.match("hey coral",true));ok(DiagnosticReport.match("hey curl",true));
  ok(!DiagnosticReport.match("hey google",true));ok(!DiagnosticReport.match("",true));
  ok(DiagnosticReport.match("Battery",false));ok(!DiagnosticReport.match("time",false));
  ok(DiagnosticReport.sound(new short[]{-32768,32767},2));ok(!DiagnosticReport.sound(new short[]{1,1},2));
  ok(!DiagnosticReport.sound(new short[]{},0));ok(!DiagnosticReport.sound(new short[]{0,3000},1));
  System.out.println("Diagnostic report states, sanitized error output, wake aliases, command matching and audio threshold passed");
 }
}
