package org.fit3.nexus;
import android.app.*;import android.content.*;import android.os.*;import android.bluetooth.*;import android.media.session.MediaSession;
/** Explicitly started, non-exported, non-sticky connection owner. */
public final class MusicService extends Service {
 private static final String CHANNEL="fit3_connection"; private static final int ID=317;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private BleSession session; private BluetoothDevice device; private MediaSession.Token token;
 private ReconnectPolicy retry; private long generation; private boolean running;
 @Override public IBinder onBind(Intent i){return null;}
 static void begin(Context c,BluetoothDevice d,MediaBridge m){Intent i=new Intent(c,MusicService.class).putExtra("device",d).putExtra("token",m.token());c.startForegroundService(i);}
 private Notification notification(String s){PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,MusicService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Fit3 Nexus • music").setContentText(s).setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"Disconnect",stop).build()).build();}
 private void status(String s){getSystemService(NotificationManager.class).notify(ID,notification(s));}
 private void cancel(){running=false;generation++;handler.removeCallbacksAndMessages(null);if(retry!=null)retry.stop();if(session!=null){session.close();session=null;}}
 private void connect(){if(!running)return;try{if(device.getBondState()!=BluetoothDevice.BOND_BONDED){stopSelf();return;}final long id=++generation;session=new BleSession(s->{if(!running||id!=generation)return;if(session!=null&&session.isClosed()){generation++;session=null;long delay=-1;try{BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();delay=retry.next(ReconnectPolicy.retryable(s),device.getBondState()==BluetoothDevice.BOND_BONDED,a!=null&&a.isEnabled());}catch(Exception ignored){}if(delay<0){stopSelf();return;}status("Reconnecting in "+(delay/1000)+" s");final long pending=generation;handler.postDelayed(()->{if(running&&generation==pending)connect();},delay);return;}status(s);},null,new MediaBridge(this,token));session.start(this,device);}catch(Exception e){stopSelf();}}
 @Override public int onStartCommand(Intent i,int flags,int id){cancel();if(i==null||"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}try{getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL,"Fit3 connection",NotificationManager.IMPORTANCE_LOW));startForeground(ID,notification("Connecting…"));device=i.getParcelableExtra("device");token=i.getParcelableExtra("token");if(device==null||token==null||device.getBondState()!=BluetoothDevice.BOND_BONDED){stopSelf();return START_NOT_STICKY;}retry=new ReconnectPolicy();running=true;connect();}catch(Exception e){stopSelf();}return START_NOT_STICKY;}
 @Override public void onDestroy(){cancel();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
