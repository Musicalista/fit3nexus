package org.fit3.nexus;
import java.io.IOException;
import java.util.Arrays;
/** Single-message SAP framing; no authentication or transport state implied. */
public final class SapFrame {
 public static int crc(byte[] a,int off,int n){int c=0;for(int i=off;i<off+n;i++){c^=a[i]&255;for(int k=0;k<8;k++)c=(c>>>1)^((c&1)!=0?0xa001:0);}return c;}
 private static int u(byte b){return b&255;}
 private static int be(byte[] a,int p){return (u(a[p])<<8)|u(a[p+1]);}
 private static void put(byte[] a,int p,int v){a[p]=(byte)(v>>>8);a[p+1]=(byte)v;}
 private static void req(boolean b,String msg)throws IOException{if(!b)throw new IOException(msg);}
 public static byte[] encode(int service,byte[] payload,int mtu)throws IOException{
  req(service>0&&service<=255&&payload!=null&&payload.length<=4096,"SAP fields");req(mtu>=23&&mtu<=65535,"MTU");int n=payload.length+4,p=mtu<256?2:4;req(n+p+2<=mtu&& (p==4||n<=255),"Frame too large; fragmentation not implemented");byte[] a=new byte[p+n+2];if(p==2){a[0]=a[1]=(byte)n;}else{put(a,0,n);put(a,2,crc(a,0,2));}a[p+1]=0x40;a[p+2]=a[p+3]=(byte)service;System.arraycopy(payload,0,a,p+4,payload.length);put(a,p+n,crc(a,p,n));return a;
 }
 public static final class Message{public final int service;public final byte[] payload;Message(int s,byte[] d){service=s;payload=d;}}
 public static Message decode(byte[] a,int mtu)throws IOException{
  req(mtu>=23&&mtu<=65535,"MTU");int p=mtu<256?2:4;req(a!=null&&a.length>=p+6&&a.length<=mtu,"Length");int n=p==2?u(a[0]):be(a,0);req(p==2?a[0]==a[1]:be(a,2)==crc(a,0,2),"Prefix");req(n>=4&&n<=4100&&a.length==p+n+2,"Body length");req(be(a,p+n)==crc(a,p,n),"Body CRC");req(a[p]==0&&a[p+1]==0x40&&a[p+2]==a[p+3]&&a[p+2]!=0,"Unsupported fragment/header");return new Message(u(a[p+2]),Arrays.copyOfRange(a,p+4,p+n));
 }
 public static byte[] capabilityReply(byte[] a)throws IOException{req(a!=null&&a.length==105&&u(a[0])==104&&u(a[1])==0x14,"Capability request");req(be(a,44)>=109,"Capability MTU");byte[] r=a.clone();r[1]=0x15;return r;}
 public static byte[] watchInfo(int mtu)throws IOException{return encode(1,new byte[]{1,4,2,0,0,0,5,0,14},mtu);}
 public static byte[] battery(int mtu)throws IOException{return encode(11,new byte[]{2},mtu);}
}
