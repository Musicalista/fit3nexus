package org.fit3.nexus;
import java.util.Arrays;import java.io.IOException;
public class FaceEditTests {
 static byte[] sample(){byte[] old=FaceFormatTests.sample(), b=new byte[440];System.arraycopy(old,0,b,0,106);System.arraycopy(old,106,b,180,256);FaceFormatTests.put(b,8,b.length-32,4);FaceFormatTests.put(b,12,2,4);FaceFormatTests.put(b,96,180,4);FaceFormatTests.str(b,106,"./SM-R390_00046_256x402/image.bin");FaceFormatTests.put(b,170,436,4);FaceFormatTests.put(b,174,4,4);FaceFormatTests.put(b,178,FaceFormat.crc(b,436,440),2);FaceFormatTests.fix(b);return b;}
 static void reject(byte[] b,String n,byte[] r)throws Exception{try{FaceEdit.replace(b,n,r);throw new AssertionError();}catch(IOException expected){}}
 public static void main(String[] args)throws Exception{byte[] b=sample(), orig=b.clone(), r={1,2,3,4};byte[] edited=FaceEdit.replace(b,"image.bin",r);if(!Arrays.equals(b,orig))throw new AssertionError();if(!Arrays.equals(FaceResources.extract(edited,"image.bin"),r))throw new AssertionError();if(!Arrays.equals(FaceResources.extract(edited,"setting.bin"),FaceResources.extract(b,"setting.bin")))throw new AssertionError();FaceFormat.inspect(edited);reject(b,"setting.bin",new byte[256]);reject(b,"image.bin",new byte[3]);reject(b,"missing.bin",r);reject(b,"image.bin",null);b[0]=0;reject(b,"image.bin",r);System.out.println("FaceEditTests: 9 checks OK");}
}
