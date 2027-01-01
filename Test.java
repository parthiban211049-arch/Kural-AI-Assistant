package org.example.kural;
public class Test {
 public static void main(String[] args){
 String[][] cases={{"YouTube open pannu","app","0"},{"யூடியூப் ஓபன் பண்ணு","app","0"},{"Open YouTube","app","0"},{"You Tube","app","0"},{"WhatsApp open pannu","app","1"},{"camera","camera",""},{"Settings","settings",""},{"timer 10 minutes","timer","10"},{"0 minutes timer","ask","0 minutes timer"},{"YouTube search Practice maths Tamil","video","practice maths tamil"},{"Directions to Museum","route","museum"},{"Search Practice notifications","web","practice notifications"},{"Note revise percentages","note","revise percentages"},{"What is GST?","ask","What is GST?"},{"delete all notes","ask","delete all notes"},{"Open Google Maps","app","3"}};
 for(String[] c:cases){String[] a=Commands.parse(c[0]);if(!a[0].equals(c[1])||!a[1].equals(c[2]))throw new AssertionError(c[0]);}
 System.out.println(cases.length+" tests passed");}}
