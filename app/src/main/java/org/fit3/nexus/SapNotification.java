package org.fit3.nexus;
import java.io.*;import java.nio.charset.StandardCharsets;
/** Offline service-7 payload builder. Not wired to live BLE until tested on hardware. */
public final class SapNotification {
 private static void le(ByteArrayOutputStream b,long n,int bytes){for(int i=0;i<bytes;i++)b.write((int)(n>>>(8*i))&255);}
 private static void str(ByteArrayOutputStream b,int id,String value,int limit,int lengthBytes)throws IOException{if(value==null)throw new IOException("Missing field");byte[] bytes=value.getBytes(StandardCharsets.UTF_8);if(bytes.length>limit)throw new IOException("UTF-8 field exceeds limit: "+id);b.write(id);le(b,bytes.length,lengthBytes);b.write(bytes,0,bytes.length);}
 public static byte[] build(int seq,long millis,String appId,String title,String body,String app,String pkg)throws IOException{
  if(seq<=0||millis<0||appId==null||!appId.matches("[0-9]{1,8}")||pkg==null||!pkg.matches("[A-Za-z0-9_.]{1,120}"))throw new IOException("Invalid notification metadata");
  ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(0x80);b.write(10);b.write(0);b.write(1);b.write(1);le(b,seq,4);str(b,6,appId,8,1);b.write(2);le(b,millis,8);str(b,3,title,60,1);str(b,4,body,100,2);str(b,14,app,60,1);b.write(15);b.write(1);b.write(16);b.write(0);str(b,18,pkg,120,1);return b.toByteArray();
 }
 public static byte[] capabilityRequest(){return new byte[]{13};}
}
