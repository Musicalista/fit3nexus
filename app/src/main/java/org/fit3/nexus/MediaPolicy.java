package org.fit3.nexus;
/** Pure policy: no implicit player selection or absolute volume scale guesses. */
public final class MediaPolicy {
 public enum Operation { NONE, PLAY, PAUSE, STOP, NEXT, PREVIOUS, UP, DOWN }
 public static Operation decide(SapMedia.Action a, boolean playing, boolean known, boolean adjustable){
 switch(a){case PLAY_PAUSE:return !known?Operation.NONE:playing?Operation.PAUSE:Operation.PLAY;case STOP:return Operation.STOP;case NEXT:return Operation.NEXT;case PREVIOUS:return Operation.PREVIOUS;case VOLUME_UP:return adjustable?Operation.UP:Operation.NONE;case VOLUME_DOWN:return adjustable?Operation.DOWN:Operation.NONE;default:return Operation.NONE;}
 }
}
