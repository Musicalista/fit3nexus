package org.fit3.nexus;
import java.io.*;import java.util.*;import java.nio.charset.StandardCharsets;
/** Read-only resource extraction from a validated container. */
public final class FaceResources {
 public static final class Entry {public final String name;public final int size;private final int offset;Entry(String n,int o,int s){name=n;offset=o;size=s;}}
 public static List<Entry> list(byte[] b)throws IOException{FaceFormat.inspect(b);List<Entry> r=new ArrayList<>();int count=(int)FaceFormat.u32(b,12);for(int i=0;i<count;i++){int p=32+74*i,k=0;while(b[p+k]!=0)k++;String path=new String(b,p,k,StandardCharsets.US_ASCII);r.add(new Entry(path.substring(path.lastIndexOf('/')+1),(int)FaceFormat.u32(b,p+64),(int)FaceFormat.u32(b,p+68)));}return Collections.unmodifiableList(r);}
 public static byte[] extract(byte[] b,String name)throws IOException{for(Entry e:list(b))if(e.name.equals(name))return Arrays.copyOfRange(b,e.offset,e.offset+e.size);throw new IOException("Resource missing");}
}
