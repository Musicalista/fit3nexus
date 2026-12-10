package org.fit3.nexus;
import android.bluetooth.*;import android.content.Context;import android.os.*;import java.io.IOException;import java.util.*;
/** Foreground, paired-only diagnostic. Serialized GATT operations, no OTA or setup mutations. */
final class BleSession implements AutoCloseable {
 private final Handler h=new Handler(Looper.getMainLooper());private final BleProbe.Result result;private BluetoothGatt g;private BluetoothGattCharacteristic tx,rx;private SapSession sap;private boolean closed,subscribed,busy;private int phase;private final ArrayDeque<byte[]> early=new ArrayDeque<>(),writes=new ArrayDeque<>();private final NotificationExchange notification;private final MediaBridge media;private final Runnable timeout=()->fail("SAP timeout (phase "+phase+")");
 BleSession(BleProbe.Result r){this(r,null,null);}
 BleSession(BleProbe.Result r,NotificationExchange n){this(r,n,null);}
 BleSession(BleProbe.Result r,NotificationExchange n,MediaBridge m){result=r;notification=n;media=m;}
 private void deadline(){h.removeCallbacks(timeout);h.postDelayed(timeout,15000);}
 private void fail(String s){if(closed)return;close();result.show(s);}
 void start(Context c,BluetoothDevice d){try{if(d.getBondState()!=BluetoothDevice.BOND_BONDED)throw new IOException("Pairing required");deadline();g=d.connectGatt(c,false,callback,BluetoothDevice.TRANSPORT_LE);if(g==null)fail("GATT unavailable");}catch(Exception e){fail(e.toString());}}
 private interface Op{void run()throws Exception;}
 private void event(BluetoothGatt x,Op op){h.post(()->{if(closed||g!=x)return;try{op.run();}catch(Exception e){fail("SAP: "+e.getMessage());}});}
 private void need(boolean b,String s)throws IOException{if(!b)throw new IOException(s);}
 private final BluetoothGattCallback callback=new BluetoothGattCallback(){
  @Override public void onConnectionStateChange(BluetoothGatt x,int status,int state){event(x,()->{need(status==0&&state!=BluetoothProfile.STATE_DISCONNECTED,"Connection closed: "+status);if(state==BluetoothProfile.STATE_CONNECTED){phase=1;deadline();need(x.requestMtu(517),"MTU refused");}});}
  @Override public void onMtuChanged(BluetoothGatt x,int mtu,int status){event(x,()->{need(phase==1&&status==0,"MTU negotiation failed");sap=new SapSession(mtu);phase=2;deadline();need(x.discoverServices(),"Discovery refused");});}
  @Override public void onServicesDiscovered(BluetoothGatt x,int status){event(x,()->{need(phase==2&&status==0,"Discovery failed");BluetoothGattService s=x.getService(BleProbe.SERVICE);need(s!=null,"SAP service missing");rx=s.getCharacteristic(BleProbe.RX);tx=s.getCharacteristic(BleProbe.TX);need(rx!=null&&tx!=null,"Characteristics missing");need((tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0,"Write with response not available");BluetoothGattDescriptor cccd=rx.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"));need(cccd!=null,"CCCD missing");need(x.setCharacteristicNotification(rx,true),"Notifications refused");phase=3;deadline();cccd.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);need(x.writeDescriptor(cccd),"Subscription refused");});}
  @Override public void onDescriptorWrite(BluetoothGatt x,BluetoothGattDescriptor d,int status){event(x,()->{need(phase==3&&status==0&&d.getCharacteristic().getUuid().equals(BleProbe.RX),"Subscription failed");subscribed=true;phase=4;deadline();drain();});}
  @Override public void onCharacteristicChanged(BluetoothGatt x,BluetoothGattCharacteristic c){byte[] a=c.getValue();if(a!=null){byte[] b=a.clone();event(x,()->{if(c.getUuid().equals(BleProbe.RX))packet(b);});}}
  /* API 33 */ public void onCharacteristicChanged(BluetoothGatt x,BluetoothGattCharacteristic c,byte[] a){byte[] b=a.clone();event(x,()->{if(c.getUuid().equals(BleProbe.RX))packet(b);});}
  @Override public void onCharacteristicWrite(BluetoothGatt x,BluetoothGattCharacteristic c,int status){event(x,()->{need(busy&&status==0&&c.getUuid().equals(BleProbe.TX),"SAP write failed");busy=false;if(phase==5){sap.acknowledged();phase=6;send(sap.watchInfo());}else {if(!writes.isEmpty())send(writes.removeFirst());else drain();}});}
 };
 private String info="";
 private void packet(byte[] b)throws IOException{
  if(phase==3||busy){need(early.size()<16&&b.length<=517,"Receive queue overflow");early.addLast(b);return;}
  if(phase==4){need(subscribed,"Not subscribed");phase=5;send(sap.capability(b));return;}
  need(phase>=6&&phase<=9,"Unexpected SAP phase");SapFrame.Message m=sap.receive(b);if(m==null)return;
  if(phase==6&&m.service==1&&m.payload.length>0&&(m.payload[0]&255)==0x41){info=SapSession.diagnostic(m);phase=7;send(sap.battery());}
  else if(phase==7&&m.service==11&&m.payload.length>0&&(m.payload[0]&255)==0x42){String battery=SapSession.diagnostic(m);if(media!=null){phase=9;h.removeCallbacks(timeout);result.show("Experimental music session active\n"+info+"\n"+battery);}else if(notification==null)fail("SAP diagnosis done\n"+info+"\n"+battery);else{phase=8;enqueue(sap.notification(notification.begin()));}}
  else if(phase==9&&m.service==9){try{result.show(media.handle(SapMedia.decode(m.payload)));}catch(IOException unsupported){result.show("Music command not recognized");}}
  else if(phase==8&&m.service==7){byte[] next=notification.receive(m.payload);if(next!=null)enqueue(sap.notification(next));else if(notification.state()==NotificationExchange.State.ACCEPTED)fail("Notification accepted by the watch (SAP ACK).");else if(notification.state()==NotificationExchange.State.REJECTED)fail("Notification refused by the watch.");}
 }
 private void drain()throws IOException{while(!closed&&!busy&&!early.isEmpty())packet(early.removeFirst());}
 private void enqueue(List<byte[]> frames)throws IOException{need(!busy&&writes.isEmpty()&&!frames.isEmpty(),"GATT queue busy");writes.addAll(frames);send(writes.removeFirst());}
 private void send(byte[] b)throws IOException{need(!busy,"GATT busy");tx.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);tx.setValue(b);busy=true;deadline();need(g.writeCharacteristic(tx),"Write refused");}
 boolean isClosed(){return closed;}
 @Override public void close(){if(closed)return;closed=true;h.removeCallbacks(timeout);if(sap!=null)sap.close();if(g!=null){try{g.disconnect();}catch(Exception ignored){}try{g.close();}catch(Exception ignored){}g=null;}early.clear();writes.clear();}
}
