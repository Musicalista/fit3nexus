package org.fit3.nexus;
import android.content.*;import android.media.*;import android.media.session.*;import java.util.*;
/** Only the explicitly selected active media session can receive commands. */
final class MediaBridge {
 private final Context context;private final MediaSession.Token token;
 MediaBridge(Context c,MediaSession.Token t){context=c.getApplicationContext();token=t;}
 MediaSession.Token token(){return token;}
 static List<MediaController> players(Context c){return c.getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(c,Notifications.class));}
 String handle(SapMedia.Command command){try{MediaController player=null;for(MediaController c:players(context))if(token.equals(c.getSessionToken())){player=c;break;}if(player==null)return "Selected player unavailable";
 PlaybackState state=player.getPlaybackState();MediaController.PlaybackInfo info=player.getPlaybackInfo();boolean playing=state!=null&&(state.getState()==PlaybackState.STATE_PLAYING||state.getState()==PlaybackState.STATE_BUFFERING);boolean known=state!=null&&(playing||state.getState()==PlaybackState.STATE_PAUSED||state.getState()==PlaybackState.STATE_STOPPED);long mask=state==null?0:state.getActions();MediaController.TransportControls t=player.getTransportControls();
 switch(MediaPolicy.decide(command.action,playing,known,info!=null&&info.getVolumeControl()!=VolumeProvider.VOLUME_CONTROL_FIXED)){
 case PLAY:if((mask&PlaybackState.ACTION_PLAY)==0)break;t.play();return "Play requested";
 case PAUSE:if((mask&PlaybackState.ACTION_PAUSE)==0)break;t.pause();return "Pause requested";
 case STOP:if((mask&PlaybackState.ACTION_STOP)==0)break;t.stop();return "Stop requested";
 case NEXT:if((mask&PlaybackState.ACTION_SKIP_TO_NEXT)==0)break;t.skipToNext();return "Next requested";
 case PREVIOUS:if((mask&PlaybackState.ACTION_SKIP_TO_PREVIOUS)==0)break;t.skipToPrevious();return "Previous requested";
 case UP:player.adjustVolume(AudioManager.ADJUST_RAISE,0);return "Volume + requested";
 case DOWN:player.adjustVolume(AudioManager.ADJUST_LOWER,0);return "Volume − requested";
 default:break;}return "Command ignored: "+command.action;
 }catch(Exception e){return "Media unavailable: "+e.getClass().getSimpleName();}}
}
