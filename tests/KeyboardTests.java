package org.fit3.nexus;
public class KeyboardTests {
 static int n;static void check(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 public static void main(String[] args){KeyboardDraft d=new KeyboardDraft();check(d.bytes()==0);check(d.append("olá"));check(d.bytes()==4);check(d.append("🙂"));check(d.bytes()==8);d.erase();check(d.value().equals("olá"));d.clear();check(d.append("a\u0303"));check(d.value().equals("ã"));check(d.bytes()==2);check(!d.append("\n"));check(!d.append("\ud800"));d.clear();for(int i=0;i<50;i++)check(d.append("é"));check(d.bytes()==100);check(!d.append("a"));check(d.bytes()==100);d.erase();check(d.bytes()==98);check(d.append("ab"));check(d.bytes()==100);d.clear();d.erase();check(d.value().isEmpty());System.out.println("Keyboard: "+n+" checks passed");}
}
