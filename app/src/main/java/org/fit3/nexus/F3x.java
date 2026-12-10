package org.fit3.nexus;
import java.io.*;
import java.nio.*;
import java.util.zip.CRC32;
import java.security.MessageDigest;
/** Independent implementation of the published F3X1 format. Structural checks are not a code audit. */
public final class F3x {
 public static final int MAX=2176+32768+8192;
 public static final String FW="R390XXU0AZA3";
 public final String name, sha256; public final int image, relocations; private final byte[] data;
 private F3x(String n,int i,int r,byte[] d) throws IOException {name=n;image=i;relocations=r;data=d.clone();try{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(d))s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));sha256=s.toString();}catch(Exception e){throw new IOException(e);}}
 public byte[] bytes(){return data.clone();}
 static void check(boolean b,String s)throws IOException{if(!b)throw new IOException(s);}
 public static F3x read(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(n==0)throw new IOException("Read made no progress");check(out.size()+n<=MAX,"File too large");out.write(b,0,n);}return parse(out.toByteArray());}
 public static F3x parse(byte[] input)throws IOException{
  check(input.length>=2192&&input.length<=MAX,"Invalid F3X size");byte[] d=input.clone();ByteBuffer b=ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN);
  check(b.getInt(0)==0x31583346,"F3X1 magic missing");check(b.getShort(4)==1&&b.getShort(6)==0,"Incompatible version/flags");check(b.getInt(8)==0xdf60a3cc,"Incompatible firmware: only "+FW);
  int size=b.getInt(12),entry=b.getInt(16),rl=b.getInt(20);check(size>=16&&size<=32768&&size%4==0,"Invalid image");check(entry>=0&&entry%4==0&&entry<=size-20,"App struct outside the image");check(rl>=0&&rl<=8192&&2176+size+rl==d.length,"Invalid relocation size");
  CRC32 crc=new CRC32();crc.update(d,64,d.length-64);check((int)crc.getValue()==b.getInt(24),"CRC32 mismatch");int end=28;while(end<52&&d[end]!=0){check(d[end]>=32&&d[end]<=126,"Name is not ASCII");end++;}check(end>28&&end<52,"Invalid name");for(int p=end;p<64;p++)check(d[p]==0,"Padding/reserved not zero");
  int p=2176+size,count=0;long pos=0;while(p<d.length){long gap=0;int shift=0,x;do{check(p<d.length&&shift<=28,"Invalid varint");x=d[p++]&255;gap|=(long)(x&127)<<shift;shift+=7;}while((x&128)!=0);check(count==0||gap>0,"Duplicate relocation");pos+=gap*4;check(pos<=size-4,"Relocation outside the image");long ptr=b.getInt(2176+(int)pos)&0xffffffffL;check(ptr>=0x40000000L&&ptr<0x40000000L+size,"Invalid relocation pointer");count++;}
  return new F3x(new String(d,28,end-28,java.nio.charset.StandardCharsets.US_ASCII),size,count,d);
 }
 public String description(){return name+"\nFirmware: "+FW+"\nCode: "+image+" bytes\nRelocations: "+relocations+"\nSHA-256: "+sha256+"\nValid structure; native code not audited.";}
}
