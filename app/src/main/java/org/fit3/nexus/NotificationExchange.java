package org.fit3.nexus;
import java.io.IOException;
/** One explicitly requested notification, one matching acknowledgement, no retries. */
public final class NotificationExchange {
 public enum State { NEW, CAPABILITY, ACK, ACCEPTED, REJECTED }
 private State state=State.NEW; private final int sequence; private final byte[] payload;
 public NotificationExchange(int seq,long time,String title,String body)throws IOException {
  sequence=seq;payload=SapNotification.build(seq,time,"20",fit(title,60),fit(body,100),"Fit3 Nexus","org.fit3.nexus");
 }
 public State state(){return state;}
 public byte[] begin()throws IOException{if(state!=State.NEW)throw new IOException("Already started");state=State.CAPABILITY;return SapNotification.capabilityRequest();}
 public byte[] receive(byte[] b)throws IOException{
  if(b==null||b.length==0)throw new IOException("Empty notification response");int h=b[0]&255;
  if(state==State.CAPABILITY){if(h!=0x4d&&h!=0xcd)return null;if(b.length<3)throw new IOException("Incomplete capability");state=State.ACK;return payload.clone();}
  if(state!=State.ACK||h!=0x40)return null;
  if(b.length!=8||b[1]!=1||b[6]!=11||(b[7]!=0&&b[7]!=1))throw new IOException("Invalid notification ACK");
  int id=(b[2]&255)|((b[3]&255)<<8)|((b[4]&255)<<16)|((b[5]&255)<<24);
  if(id==sequence)state=b[7]==1?State.ACCEPTED:State.REJECTED;return null;
 }
 public static String fit(String s,int max){if(s==null||max<0)throw new IllegalArgumentException();StringBuilder out=new StringBuilder();int used=0;for(int i=0;i<s.length();){int cp=s.codePointAt(i);if(cp>=0xd800&&cp<=0xdfff)throw new IllegalArgumentException("Invalid Unicode");int n=cp<0x80?1:cp<0x800?2:cp<0x10000?3:4;if(used+n>max)break;out.appendCodePoint(cp);used+=n;i+=Character.charCount(cp);}return out.toString();}
}
