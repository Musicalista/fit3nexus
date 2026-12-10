package org.fit3.nexus;
import java.io.*;import java.security.*;import java.util.*;
/** Opaque local archive, not a format validator or installer. */
public final class FaceLibrary {
 public static final int MAX=4*1024*1024;
 public static byte[] read(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(n==0)throw new IOException("Read made no progress");if(n>MAX-out.size())throw new IOException("4 MiB limit");out.write(b,0,n);}if(out.size()==0)throw new IOException("Empty file");return out.toByteArray();}
 public static String hash(byte[] b){try{StringBuilder s=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}}
 public static File save(File dir,byte[] b)throws IOException{if(b.length==0||b.length>MAX)throw new IOException("Invalid size");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Library unavailable");File dest=new File(dir,hash(b)+".bin");if(dest.exists()){try(InputStream in=new FileInputStream(dest)){if(Arrays.equals(b,read(in)))return dest;}throw new IOException("Existing copy differs");}File tmp=File.createTempFile("face-",".tmp",dir);try{try(FileOutputStream out=new FileOutputStream(tmp)){out.write(b);out.getFD().sync();}if(!tmp.renameTo(dest))throw new IOException("Save failed");return dest;}finally{tmp.delete();}}
}
