package org.fit3.nexus;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
public final class KeyboardDraft {
 public static final int LIMIT=100; // conservative local preview limit, not wire protocol
 private String value="";
 public String value(){return value;}
 public int bytes(){return value.getBytes(StandardCharsets.UTF_8).length;}
 public boolean append(String input){if(input==null||input.isEmpty())return false;for(int i=0;i<input.length();){int c=input.codePointAt(i);if(Character.isISOControl(c)||(c>=0xd800&&c<=0xdfff))return false;i+=Character.charCount(c);}String next=Normalizer.normalize(value+input,Normalizer.Form.NFC);if(next.getBytes(StandardCharsets.UTF_8).length>LIMIT)return false;value=next;return true;}
 public void erase(){if(!value.isEmpty())value=value.substring(0,value.offsetByCodePoints(value.length(),-1));}
 public void clear(){value="";}
}
