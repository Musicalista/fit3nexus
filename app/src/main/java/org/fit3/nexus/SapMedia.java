package org.fit3.nexus;
import java.io.IOException;
/** Strict offline decoder for fixed Agent 9 control commands. Never invokes Android APIs. */
public final class SapMedia {
 public enum Action { STOP, PLAY_PAUSE, PREVIOUS, NEXT, VOLUME_UP, VOLUME_DOWN, VOLUME_SET, MUTE_ON, MUTE_OFF, RELEASE }
 public static final class Command {public final Action action;public final int value;Command(Action a,int v){action=a;value=v;}}
 public static Command decode(byte[] p)throws IOException {
  if(p==null||p.length<3||p[1]!=1)throw new IOException("Media packet");int a=p[2]&255;
  if(p[0]==4){if((p.length!=3&&p.length!=5)||a<1||a>4)throw new IOException("Remote control");int key=2;if(p.length==5){if(p[3]!=2)throw new IOException("Key field");key=p[4]&255;}if(key!=1&&key!=2)throw new IOException("Key state");return new Command(key==1?Action.RELEASE:Action.values()[a-1],-1);}
  if(p[0]==7){if(a<1||a>5)throw new IOException("Volume action");if(a==1){if((p.length!=8&&p.length!=5)||p[3]!=2)throw new IOException("Volume field");long v=p[4]&255;if(p.length==8)v|=(long)(p[5]&255)<<8|(long)(p[6]&255)<<16|(long)(p[7]&255)<<24;if(v>Integer.MAX_VALUE)throw new IOException("Volume range");return new Command(Action.VOLUME_SET,(int)v);}if(p.length!=3)throw new IOException("Unexpected volume field");return new Command(a==2?Action.VOLUME_UP:a==3?Action.VOLUME_DOWN:a==4?Action.MUTE_ON:Action.MUTE_OFF,-1);}
  throw new IOException("Unsupported media opcode");
 }
}
