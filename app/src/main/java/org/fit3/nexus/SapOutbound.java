package org.fit3.nexus;
import java.io.IOException;import java.util.*;
/** Outbound fragments respect negotiated SAP and ATT limits. */
public final class SapOutbound {
 public static List<byte[]> encode(int service,byte[] data,int mtu,int attLimit)throws IOException{
  if(service<1||service>31||data==null||data.length<1||data.length>4096||mtu<109||mtu>500||attLimit<105||attLimit>514)throw new IOException("Invalid outbound fields");
  int limit=Math.min(mtu,attLimit),p=mtu<256?2:4,first=limit-p-6,more=limit-p-4;
  if(data.length<=first)return Collections.singletonList(SapFrame.encode(service,data,mtu));
  List<byte[]> out=new ArrayList<>();int off=0;
  while(off<data.length){int i=out.size();if(i>=16)throw new IOException("Too many outbound fragments");boolean start=i==0;int take=Math.min(data.length-off,start?first:more),n=take+(start?4:2);byte[] b=new byte[p+n+2];
   if(p==2)b[0]=b[1]=(byte)n;else{put(b,0,n);put(b,2,SapFrame.crc(b,0,2));}
   b[p]=(byte)(start?2:off+take==data.length?6:4);b[p+1]=(byte)(0x40|i);if(start)b[p+2]=b[p+3]=(byte)service;
   System.arraycopy(data,off,b,p+(start?4:2),take);put(b,p+n,SapFrame.crc(b,p,n));out.add(b);off+=take;
  }return out;
 }
 private static void put(byte[] b,int i,int n){b[i]=(byte)(n>>8);b[i+1]=(byte)n;}
}
