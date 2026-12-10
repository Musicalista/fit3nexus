package org.fit3.nexus;
public class MediaPolicyTests {
 public static void main(String[] args){int count=0;for(SapMedia.Action a:SapMedia.Action.values())for(boolean playing:new boolean[]{false,true})for(boolean known:new boolean[]{false,true})for(boolean adjustable:new boolean[]{false,true}){
 MediaPolicy.Operation expected=MediaPolicy.Operation.NONE;
 switch(a){case PLAY_PAUSE:if(known)expected=playing?MediaPolicy.Operation.PAUSE:MediaPolicy.Operation.PLAY;break;case STOP:expected=MediaPolicy.Operation.STOP;break;case NEXT:expected=MediaPolicy.Operation.NEXT;break;case PREVIOUS:expected=MediaPolicy.Operation.PREVIOUS;break;case VOLUME_UP:if(adjustable)expected=MediaPolicy.Operation.UP;break;case VOLUME_DOWN:if(adjustable)expected=MediaPolicy.Operation.DOWN;break;default:break;}
 if(MediaPolicy.decide(a,playing,known,adjustable)!=expected)throw new AssertionError(a);count++;}System.out.println("MediaPolicy: "+count+" passed");}
}
