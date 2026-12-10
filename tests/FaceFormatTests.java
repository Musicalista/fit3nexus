package org.fit3.nexus;
import java.io.*;import java.nio.charset.StandardCharsets;
public class FaceFormatTests {
 static void put(byte[] b,int p,long v,int n){for(int i=0;i<n;i++)b[p+i]=(byte)(v>>(8*i));}
 static void str(byte[] b,int p,String s){byte[] x=s.getBytes(StandardCharsets.US_ASCII);System.arraycopy(x,0,b,p,x.length);}
 static void fix(byte[] b){put(b,16,FaceFormat.crc(b,32,b.length),2);}
 static byte[] sample(){byte[] b=new byte[106+256];str(b,0,"oppo");put(b,4,4,4);put(b,8,b.length-32,4);put(b,12,1,4);str(b,32,"./SM-R390_00046_256x402/setting.bin");put(b,96,106,4);put(b,100,256,4);str(b,106,"LQ_WF");put(b,118,0x12345678,4);str(b,122,"00046");put(b,104,FaceFormat.crc(b,106,b.length),2);fix(b);return b;}
 static void reject(byte[] b)throws Exception{try{FaceFormat.inspect(b);throw new AssertionError("accepted invalid");}catch(IOException expected){}}
 public static void main(String[] args)throws Exception{
  {int id=FaceFormat.uniqueId(sample());if(id!=46)throw new AssertionError("uniqueId "+id);System.out.println("uniqueId OK (46)");}
byte[] b=sample();if(!FaceFormat.inspect(b).contains("00046"))throw new AssertionError();byte[] c="123456789".getBytes(StandardCharsets.US_ASCII);if(FaceFormat.crc(c,0,c.length)!=0x29b1)throw new AssertionError();for(int p:new int[]{0,4,8,12,16,32,96,100,104,106,122}){b=sample();b[p]^=1;if(p>=32)fix(b);reject(b);}reject(new byte[0]);b=sample();put(b,96,0xffffffffL,4);fix(b);reject(b);System.out.println("FaceFormatTests: 15 checks OK (synthetic)");}
}
