package org.fit3.nexus;
import java.io.*;import java.util.*;import java.util.zip.CRC32;
public class InstallTests {
 public static void main(String[] args)throws Exception{
  F3x app=F3x.parse(CoreTests.sample());ByteArrayOutputStream out=new ByteArrayOutputStream();
  Fit3Protocol.uploadSlot(new ByteArrayInputStream(Fit3Protocol.ascii("300330310320340")),out,app,3);
  ByteArrayOutputStream expected=new ByteArrayOutputStream();byte[] data=app.bytes();CRC32 crc=new CRC32();crc.update(data);expected.write(Fit3Protocol.ascii("30033bin,/user/hub/a03.f3x,"+data.length));expected.write(data);expected.write(Fit3Protocol.intBytes((int)crc.getValue(),java.nio.ByteOrder.LITTLE_ENDIAN));expected.write(Fit3Protocol.ascii("3234"));if(!Arrays.equals(expected.toByteArray(),out.toByteArray()))throw new AssertionError("wire");
  out.reset();try{Fit3Protocol.uploadSlot(new ByteArrayInputStream(Fit3Protocol.ascii("300331")),out,app,3);throw new AssertionError();}catch(IOException ok){}if(out.size()!=Fit3Protocol.ascii("30033bin,/user/hub/a03.f3x,"+data.length).length)throw new AssertionError("sent after rejection");
  final int[] opens={0};try{Fit3Protocol.installEmpty(()->{opens[0]++;return new Fit3Protocol.Link(){public InputStream input()throws IOException{try{return new ByteArrayInputStream(CoreTests.readResponse(data,false));}catch(Exception e){throw new IOException(e);}}public OutputStream output(){return new ByteArrayOutputStream();}public void close(){}};},app,3);throw new AssertionError();}catch(IOException ok){}if(opens[0]!=1)throw new AssertionError("overwrites");
  System.out.println("PASS: 3 install checks (wire, rejected ACK, occupied slot)");
 }
}
