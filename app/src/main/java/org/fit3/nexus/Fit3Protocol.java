package org.fit3.nexus;
import java.io.*;import java.nio.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.zip.CRC32;
/** RFCOMM file protocol restricted to F3X slots. */
public final class Fit3Protocol {
 public static final UUID SERVICE=UUID.fromString("db764ac8-4b08-7f25-aafe-59d03c27bae3");
 static String path(int slot){if(slot<0||slot>15)throw new IllegalArgumentException("Slot 0–15");return String.format(Locale.ROOT,"/user/hub/a%02d.f3x",slot);}
 static byte[] ascii(String s){return s.getBytes(StandardCharsets.US_ASCII);}
 static void send(OutputStream out,String s)throws IOException{out.write(ascii(s));out.flush();}
 static byte[] take(InputStream in,int n)throws IOException{byte[] b=new byte[n];int p=0;while(p<n){int k=in.read(b,p,n-p);if(k<=0)throw new EOFException("Answer interrupted");p+=k;}return b;}
 static int be(byte[] b,int p){return ByteBuffer.wrap(b,p,4).getInt();}
 static byte[] intBytes(int v,ByteOrder o){return ByteBuffer.allocate(4).order(o).putInt(v).array();}
 static void waitMs(long n)throws IOException{try{Thread.sleep(n);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("Cancelled",e);}}
 public static byte[] readSlot(InputStream in,OutputStream out,int slot)throws IOException{
  send(out,"061"+path(slot)+"\0");byte[] h=take(in,5);
  if(h[0]!=0x40){if(new String(h,0,5,StandardCharsets.US_ASCII).equals("AT^FI"))return null;throw new IOException("Unknown header");}
  int length=be(h,1);if(length<0||length>F3x.MAX)throw new IOException("Remote size out of range; session aborted");
  ByteArrayOutputStream data=new ByteArrayOutputStream(length);boolean checksumOk=true;
  while(data.size()<length){waitMs(250);send(out,"062");h=take(in,5);int n=be(h,1);if(h[0]!=0x40||n<=0||n>length-data.size())throw new IOException("Invalid remote block");byte[] block=take(in,n);int sum=0;for(byte v:block)sum+=v&255;if(sum!=be(take(in,4),0))checksumOk=false;data.write(block);}
  waitMs(250);send(out,"062");waitMs(100);if(!checksumOk)throw new IOException("Invalid remote checksum");return data.toByteArray();
 }
 static void expect(InputStream in,String ack)throws IOException{if(!Arrays.equals(take(in,ack.length()),ascii(ack)))throw new IOException("Unexpected answer: expected "+ack);}
 static void uploadSlot(InputStream in,OutputStream out,F3x app,int slot)throws IOException{
  String target=path(slot);byte[] data=F3x.parse(app.bytes()).bytes();
  send(out,"300");expect(in,"300");send(out,"33bin,"+target+","+data.length);expect(in,"330");
  for(int p=0;p<data.length;p+=39600){byte[] block=Arrays.copyOfRange(data,p,Math.min(data.length,p+39600));CRC32 crc=new CRC32();crc.update(block);out.write(block);out.write(intBytes((int)crc.getValue(),ByteOrder.LITTLE_ENDIAN));out.flush();expect(in,"310");}
  send(out,"32");expect(in,"320");waitMs(250);send(out,"34");expect(in,"340");
 }
 interface Link extends AutoCloseable {InputStream input()throws IOException;OutputStream output()throws IOException;void close()throws IOException;}
 interface Connector {Link open()throws IOException;}
 public static void installEmpty(Connector connector,F3x app,int slot)throws IOException{
  path(slot);F3x.parse(app.bytes());
  try(Link link=connector.open()){byte[] old=readSlot(link.input(),link.output(),slot);if(old!=null&&old.length!=0)throw new IOException("Slot in use: nothing written");}
  waitMs(2200);
  try(Link link=connector.open()){uploadSlot(link.input(),link.output(),app,slot);}
  waitMs(2200);
  try(Link link=connector.open()){byte[] actual=readSlot(link.input(),link.output(),slot);if(!Arrays.equals(app.bytes(),actual))throw new IOException("Read-back mismatch; do not open the app on the watch");}
 }
 interface Progress {void update(String message);}
 static int findFree(Connector connector, F3x app, Progress progress, long delay)throws IOException{
  F3x.parse(app.bytes());
  for(int slot=0;slot<16;slot++){
   progress.update("Looking for a free slot: "+(slot+1)+" of 16");
   byte[] old;try(Link link=connector.open()){old=readSlot(link.input(),link.output(),slot);}
   if(old==null||old.length==0)return slot;
   if(Arrays.equals(old,app.bytes()))throw new IOException("App already installed");
   if(slot<15)waitMs(delay);
  }
  throw new IOException("No free slot on the watch");
 }
 public static int installAuto(Connector connector,F3x app,Progress progress)throws IOException{
  int slot=findFree(connector,app,progress,2200);
  waitMs(2200);progress.update("Slot found. Checking again and transferring…");
  installEmpty(connector,app,slot);return slot;
 }
 // No Bluetooth socket, stream or arbitrary path can enter this simulator.
 public static String simulate(F3x app,int slot)throws IOException{
  MockWatch w=new MockWatch();w.start("300");w.announce("33bin,"+path(slot)+","+app.bytes().length,slot);byte[] data=app.bytes();
  for(int p=0;p<data.length;p+=39600){byte[] block=Arrays.copyOfRange(data,p,Math.min(data.length,p+39600));CRC32 crc=new CRC32();crc.update(block);w.block(block,intBytes((int)crc.getValue(),ByteOrder.LITTLE_ENDIAN));}
  w.end("32");w.close("34");byte[] received=w.read();if(!Arrays.equals(data,received))throw new IOException("Read-back mismatch");return "Simulation OK • "+path(slot)+" • "+received.length+" bytes • block CRC and read-back checked. Nothing sent to the watch.";
 }
 static final class MockWatch {
  int state,length;ByteArrayOutputStream data=new ByteArrayOutputStream();
  void require(boolean b)throws IOException{if(!b)throw new IOException("Mock: invalid sequence/CRC");}
  void start(String c)throws IOException{require(state==0&&c.equals("300"));state=1;}
  void announce(String c,int slot)throws IOException{String prefix="33bin,"+path(slot)+",";require(state==1&&c.startsWith(prefix));length=Integer.parseInt(c.substring(prefix.length()));require(length>0&&length<=F3x.MAX);state=2;}
  void block(byte[] b,byte[] checksum)throws IOException{CRC32 c=new CRC32();c.update(b);require(state==2&&b.length>0&&b.length<=39600&&data.size()+b.length<=length&&Arrays.equals(checksum,intBytes((int)c.getValue(),ByteOrder.LITTLE_ENDIAN)));data.write(b);}
  void end(String c)throws IOException{require(state==2&&c.equals("32")&&data.size()==length);state=3;}
  void close(String c)throws IOException{require(state==3&&c.equals("34"));state=4;}
  byte[] read()throws IOException{require(state==4);return data.toByteArray();}
 }
}
