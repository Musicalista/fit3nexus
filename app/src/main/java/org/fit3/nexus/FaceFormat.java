package org.fit3.nexus;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
/** Conservative outer-container check only; not a renderer or install authorization. */
public final class FaceFormat {
 public static int crc(byte[] b,int start,int end){int c=65535;for(int i=start;i<end;i++){c^=(b[i]&255)<<8;for(int j=0;j<8;j++)c=((c<<1)^((c&32768)!=0?0x1021:0))&65535;}return c;}
 static long u32(byte[] b,int p){return (b[p]&255L)|((b[p+1]&255L)<<8)|((b[p+2]&255L)<<16)|((b[p+3]&255L)<<24);}
 static int u16(byte[] b,int p){return (b[p]&255)|((b[p+1]&255)<<8);}
 static void require(boolean ok,String message)throws IOException{if(!ok)throw new IOException(message);}
 /** the face's id: the 5 digits of "./SM-R390_<id>_256x402/" in its first entry (the firmware names faces wf_name-%05d) */
 public static int uniqueId(byte[] b)throws IOException{inspect(b);int k=0;while(k<64&&b[32+k]!=0)k++;String path=new String(b,32,k,StandardCharsets.US_ASCII);return Integer.parseInt(path.substring(path.indexOf("SM-R390_")+8,path.indexOf("SM-R390_")+13));}
 public static String inspect(byte[] b)throws IOException{
 require(b.length>=32&&b.length<=FaceLibrary.MAX,"Invalid size");
 require(b[0]=='o'&&b[1]=='p'&&b[2]=='p'&&b[3]=='o'&&u32(b,4)==4,"OPPO v4 format expected");
 require(u32(b,8)==b.length-32,"Declared size mismatch");
 long count=u32(b,12);require(count>0&&count<=(b.length-32)/74,"Invalid directory");
 require(crc(b,32,b.length)==u16(b,16),"Container CRC mismatch");
 long next=32+74*count;String base=null;boolean setting=false;HashSet<String> names=new HashSet<>();
 for(int i=0;i<count;i++){int p=32+74*i,k=0;while(k<64&&b[p+k]!=0)k++;require(k<64,"Name without terminator");for(int j=k;j<64;j++)require(b[p+j]==0,"Invalid padding");String path=new String(b,p,k,StandardCharsets.US_ASCII);require(path.matches("\\./SM-R390_[0-9]{5}_256x402/[A-Za-z0-9_]+\\.bin"),"Unsupported path");String dir=path.substring(0,path.lastIndexOf('/'));if(base==null)base=dir;require(base.equals(dir)&&names.add(path),"Mixed or duplicate directory");long off=u32(b,p+64),size=u32(b,p+68);require(off==next&&size>0&&size<=b.length-off,"Invalid range");next=off+size;require(crc(b,(int)off,(int)next)==u16(b,p+72),"Entry CRC mismatch");if(path.endsWith("/setting.bin")){require(size==256,"Invalid setting.bin");int a=(int)off;require(new String(b,a,5,StandardCharsets.US_ASCII).equals("LQ_WF")&&u32(b,a+12)==0x12345678L,"Invalid setting marker");String id=dir.substring(10,15);require(new String(b,a+16,5,StandardCharsets.US_ASCII).equals(id),"ID mismatch");setting=true;}}
 require(next==b.length&&setting,"Incomplete container");return base.substring(2)+" · "+count+" entries · CRC valid";
 }
}
