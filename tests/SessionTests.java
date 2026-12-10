package org.fit3.nexus;
import java.io.*;import java.util.*;
public final class SessionTests {
 static int count;static void ok(boolean a){if(!a)throw new AssertionError("check "+count);count++;} interface Op{void run()throws Exception;}static void bad(Op a)throws Exception{try{a.run();throw new AssertionError("expected reject "+count);}catch(IOException|IllegalArgumentException e){count++;}}
 static byte[] cap(int m){byte[] a=new byte[105];a[0]=104;a[1]=20;a[44]=(byte)(m>>8);a[45]=(byte)m;return a;}
 static byte[] frame(int mtu,byte... body){int p=mtu<256?2:4,n=body.length;byte[] a=new byte[p+n+2];if(p==2){a[0]=a[1]=(byte)n;}else{a[0]=(byte)(n>>8);a[1]=(byte)n;int c=SapFrame.crc(a,0,2);a[2]=(byte)(c>>8);a[3]=(byte)c;}System.arraycopy(body,0,a,p,n);int c=SapFrame.crc(a,p,n);a[p+n]=(byte)(c>>8);a[p+n+1]=(byte)c;return a;}
 static byte[] part(int mtu,int... a){byte[] b=new byte[a.length];for(int i=0;i<a.length;i++)b[i]=(byte)a[i];return frame(mtu,b);}
 static SapSession ready(int m)throws IOException{SapSession s=new SapSession(517);s.capability(cap(m));s.acknowledged();return s;}
 public static void main(String[] args)throws Exception{
  bad(()->new SapSession(107));SapSession s=new SapSession(517);bad(s::battery);bad(s::acknowledged);bad(()->s.capability(cap(501)));ok(s.state()==SapSession.State.WAIT_CAPABILITY);ok(s.capability(cap(500))[1]==21);bad(s::watchInfo);s.acknowledged();ok(s.transportMtu()==500);bad(()->s.capability(cap(500)));ok(Arrays.equals(s.watchInfo(),SapFrame.watchInfo(500)));ok(Arrays.equals(s.battery(),SapFrame.battery(500)));
  byte[] b=SapFrame.encode(11,new byte[]{0x42,5,58,6,0},500);ok(SapSession.diagnostic(s.receive(b)).equals("Battery: 58% | charging state: 0"));bad(()->SapSession.diagnostic(new SapFrame.Message(11,new byte[]{0x42,5,101})));bad(()->SapSession.diagnostic(new SapFrame.Message(11,new byte[]{0x42,5})));bad(()->SapSession.diagnostic(new SapFrame.Message(11,new byte[]{0x42,5,10,5,20})));ok(SapSession.diagnostic(new SapFrame.Message(1,"AR390XXU0AZA3".getBytes("US-ASCII"))).contains("R390XXU0AZA3"));
  for(int mtu:new int[]{128,500}){SapSession f=ready(mtu);ok(f.receive(part(mtu,2,0,7,7,10,11))==null);ok(f.receive(part(mtu,4,1,12))==null);SapFrame.Message r=f.receive(part(mtu,6,2,13));ok(r.service==7&&Arrays.equals(r.payload,new byte[]{10,11,12,13}));bad(()->f.receive(part(mtu,6,2,13)));ok(f.receive(part(mtu,2,0,7,7,10))==null);bad(()->f.receive(part(mtu,6,2,13)));ok(f.receive(part(mtu,0,64,11,11,2)).service==11);ok(f.receive(part(mtu,2,32,7,7,10))==null);bad(()->f.receive(part(mtu,6,1,13)));byte[] c=part(mtu,0,64,11,11,2);c[c.length-1]^=1;bad(()->f.receive(c));}
  s.close();bad(s::battery);bad(()->s.receive(b));byte[] n=SapNotification.build(1,0,"20","Olá","Teste","Nexus","org.fit3.nexus");ok((n[0]&255)==128&&n[1]==10);ok(new String(n,"UTF-8").contains("Olá"));bad(()->SapNotification.build(0,0,"20","x","x","x","org.fit3.nexus"));bad(()->SapNotification.build(1,0,"20","é".repeat(31),"x","x","org.fit3.nexus"));ok(SapNotification.capabilityRequest()[0]==13);
  System.out.println("Session/notification: "+count+" checks passed");
 }
}
