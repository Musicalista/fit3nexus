package org.fit3.nexus;
import java.io.*;import java.util.*;
public class FaceResourcesTests {
 public static void main(String[] args)throws Exception{byte[] b=FaceFormatTests.sample();List<FaceResources.Entry> e=FaceResources.list(b);if(e.size()!=1||!e.get(0).name.equals("setting.bin")||e.get(0).size!=256)throw new AssertionError();byte[] x=FaceResources.extract(b,"setting.bin");if(!Arrays.equals(x,Arrays.copyOfRange(b,106,b.length)))throw new AssertionError();x[0]=0;if(b[106]!='L')throw new AssertionError();try{FaceResources.extract(b,"../setting.bin");throw new AssertionError();}catch(IOException expected){}b[106]^=1;try{FaceResources.list(b);throw new AssertionError();}catch(IOException expected){}System.out.println("FaceResourcesTests: 5 checks OK");}
}
