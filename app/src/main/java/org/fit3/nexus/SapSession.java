package org.fit3.nexus;
import java.io.*;import java.util.*;import java.nio.charset.StandardCharsets;
/** Independent implementation of the documented SAP wire format. Diagnostic requests only. */
public final class SapSession {
 public enum State { WAIT_CAPABILITY, ACK_PENDING, READY, CLOSED }
 private State state=State.WAIT_CAPABILITY; private int mtu,limit; private final int attPayload; private final Fragments fragments=new Fragments();
 public SapSession(int attMtu){if(attMtu<108||attMtu>517)throw new IllegalArgumentException("ATT MTU insufficient");attPayload=attMtu-3;}
 public State state(){return state;} public int transportMtu(){return mtu;}
 public byte[] capability(byte[] b)throws IOException{require(state==State.WAIT_CAPABILITY,"Unexpected capability");byte[] reply=SapFrame.capabilityReply(b);int m=((b[44]&255)<<8)|(b[45]&255);require(m<=500,"Unsupported SAP MTU");mtu=m;limit=Math.min(m,attPayload);state=State.ACK_PENDING;return reply;}
 public void acknowledged()throws IOException{require(state==State.ACK_PENDING,"Unexpected write completion");state=State.READY;}
 public byte[] watchInfo()throws IOException{return request(1,new byte[]{1,4,2,0,0,0,5,0,14});}
 public java.util.List<byte[]> notification(byte[] data)throws IOException{require(state==State.READY,"Session not ready");return SapOutbound.encode(7,data,mtu,attPayload);}
 public byte[] battery()throws IOException{return request(11,new byte[]{2});}
 private byte[] request(int service,byte[] data)throws IOException{require(state==State.READY,"Session not ready");byte[] b=SapFrame.encode(service,data,mtu);require(b.length<=limit,"ATT payload exceeded");return b;}
 public SapFrame.Message receive(byte[] a)throws IOException{require(state==State.READY,"Session not ready");try{return fragments.receive(a,mtu,limit);}catch(IOException e){fragments.reset();throw e;}}
 public void close(){state=State.CLOSED;fragments.reset();}
 static void require(boolean b,String s)throws IOException{if(!b)throw new IOException(s);}
 static int u(byte b){return b&255;} static int be(byte[] a,int p){return (u(a[p])<<8)|u(a[p+1]);}
 static final class Fragments {
  ByteArrayOutputStream out;int service,stream,next;long started;
  void reset(){out=null;next=0;}
  SapFrame.Message receive(byte[] a,int mtu,int limit)throws IOException{
   int p=mtu<256?2:4;require(a!=null&&a.length>=p+4&&a.length<=limit,"Frame size");int n=p==2?u(a[0]):be(a,0);
   require(p==2?a[0]==a[1]:be(a,2)==SapFrame.crc(a,0,2),"Prefix CRC");require(n>=2&&a.length==p+n+2,"Body length");require(be(a,p+n)==SapFrame.crc(a,p,n),"Body CRC");
   int flag=u(a[p]),seq=u(a[p+1]);require((flag&~6)==0&&(seq&16)==0,"Unsupported flags");int kind=flag>>1,number=seq&15,channel=seq>>5;
   if(out!=null&&System.nanoTime()-started>5_000_000_000L){reset();throw new IOException("Fragment timeout");}
   if(kind<=1){require(out==null,"Interleaved messages");require(n>=5&&a[p+2]==a[p+3]&&u(a[p+2])>=1&&u(a[p+2])<=31,"Service header");require(number==0,"Initial sequence");int svc=u(a[p+2]);if(kind==0)return new SapFrame.Message(svc,Arrays.copyOfRange(a,p+4,p+n));out=new ByteArrayOutputStream();service=svc;stream=channel;next=1;started=System.nanoTime();out.write(a,p+4,n-4);return null;}
   require(out!=null&&stream==channel&&number==next&&n>2,"Fragment order");require(out.size()+n-2<=4096,"Message too large");out.write(a,p+2,n-2);next++;if(kind==3){SapFrame.Message m=new SapFrame.Message(service,out.toByteArray());reset();return m;}require(next<16,"Too many fragments");return null;
  }
 }
 public static String diagnostic(SapFrame.Message m)throws IOException{
  byte[] p=m.payload; if(p.length==0)return "Empty response";
  if(m.service==11&&u(p[0])==0x42){int level=-1,charge=-1;for(int i=1;i<p.length;){require(i+1<p.length,"Truncated battery field");int id=u(p[i++]),value=u(p[i++]);if(id==5){require(level<0&&value<=100,"Battery level");level=value;}else if(id==6){require(charge<0&&value<=3,"Charging state");charge=value;}else throw new IOException("Unknown battery field");}require(level>=0,"No battery level");return "Battery: "+level+"%"+(charge<0?"":" | charging state: "+charge);}
  if(m.service==1&&u(p[0])==0x41){String s=new String(p,StandardCharsets.ISO_8859_1);java.util.regex.Matcher match=java.util.regex.Pattern.compile("R390[A-Z0-9]{8,14}").matcher(s);return match.find()?"Reported firmware: "+match.group():"WatchInfo received; version not identified";}
  return "SAP service "+m.service+" | opcode "+Integer.toHexString(u(p[0]))+" | "+p.length+" bytes";
 }
}
