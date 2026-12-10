package org.fit3.nexus;
import java.io.IOException;
/** Offline equal-length resource replacement; does not validate resource semantics. */
public final class FaceEdit {
 static void put16(byte[] b,int p,int v){b[p]=(byte)v;b[p+1]=(byte)(v>>>8);}
 public static byte[] replace(byte[] original,String name,byte[] replacement)throws IOException{
  FaceFormat.inspect(original);
  FaceFormat.require(name!=null && !name.equals("setting.bin"),"Protected setting");
  FaceFormat.require(replacement!=null,"Resource missing");
  int count=(int)FaceFormat.u32(original,12);
  java.util.List<FaceResources.Entry> entries=FaceResources.list(original);
  for(int i=0;i<count;i++)if(entries.get(i).name.equals(name)){
   int p=32+74*i,off=(int)FaceFormat.u32(original,p+64),size=entries.get(i).size;
   FaceFormat.require(size==replacement.length,"The resource must keep its original size");
   byte[] result=original.clone();System.arraycopy(replacement,0,result,off,size);
   put16(result,p+72,FaceFormat.crc(result,off,off+size));put16(result,16,FaceFormat.crc(result,32,result.length));
   FaceFormat.inspect(result);return result;
  }
  throw new IOException("Resource not found");
 }
}
