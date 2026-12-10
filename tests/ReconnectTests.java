package org.fit3.nexus;
public class ReconnectTests {
 static int n; static void check(boolean b){if(!b)throw new AssertionError("check "+n);n++;}
 public static void main(String[] a){ReconnectPolicy p=new ReconnectPolicy();check(p.next(true,true,true)==2000);check(p.next(true,true,true)==5000);check(p.next(true,true,true)==15000);check(p.next(true,true,true)==-1);p=new ReconnectPolicy();check(p.next(false,true,true)==-1);check(p.next(true,false,true)==-1);check(p.next(true,true,false)==-1);check(p.next(true,true,true)==2000);p.stop();check(p.next(true,true,true)==-1);check(ReconnectPolicy.retryable("Connection closed: 133"));check(ReconnectPolicy.retryable("SAP timeout (phase 1)"));check(!ReconnectPolicy.retryable("SAP: invalid CRC"));check(!ReconnectPolicy.retryable(null));System.out.println("ReconnectTests: "+n+" passed");}
}
