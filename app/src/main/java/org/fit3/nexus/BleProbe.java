package org.fit3.nexus;
import android.bluetooth.*;import android.content.Context;import android.os.*;import java.util.UUID;
/** Discover the SAP service without writing characteristics, descriptors or firmware. */
final class BleProbe implements AutoCloseable {
 static final UUID SERVICE=UUID.fromString("00001a1a-0000-1000-8000-00805f9b34fb"), RX=UUID.fromString("797ae4e9-2e58-4fe8-b48d-b5c79599fb9b"), TX=UUID.fromString("63e30bad-4206-4596-839f-e47cbf7a4b5d");
 interface Result{void show(String s);}
 private final Handler h=new Handler(Looper.getMainLooper());private BluetoothGatt g;private boolean closed;private final Result result;private final Runnable timeout=()->finish("BLE: timeout; nothing written.");
 BleProbe(Result r){result=r;}
 void start(Context c,BluetoothDevice d){try{g=d.connectGatt(c,false,new BluetoothGattCallback(){
  @Override public void onConnectionStateChange(BluetoothGatt x,int status,int state){h.post(()->{if(closed||g!=x)return;try{if(status!=BluetoothGatt.GATT_SUCCESS||state==BluetoothProfile.STATE_DISCONNECTED)finish("BLE disconnected: "+status);else if(state==BluetoothProfile.STATE_CONNECTED&&!x.discoverServices())finish("Discovery refused");}catch(Exception e){finish(e.toString());}});}
  @Override public void onServicesDiscovered(BluetoothGatt x,int status){h.post(()->{if(closed||g!=x)return;try{BluetoothGattService s=x.getService(SERVICE);StringBuilder b=new StringBuilder("BLE GATT status: "+status+"\n");if(s!=null){b.append("SAP 0x1A1A found\nRX: ").append(s.getCharacteristic(RX)!=null).append("\nTX: ").append(s.getCharacteristic(TX)!=null);}else b.append("SAP not found");for(BluetoothGattService svc:x.getServices())b.append("\n").append(svc.getUuid());finish(b.toString());}catch(Exception e){finish(e.toString());}});}
 },BluetoothDevice.TRANSPORT_LE);if(g==null)finish("BLE unavailable");else h.postDelayed(timeout,15000);}catch(Exception e){finish(e.toString());}}
 private void finish(String s){if(closed)return;close();result.show(s);}
 public void close(){closed=true;h.removeCallbacks(timeout);if(g!=null){try{g.disconnect();}catch(Exception ignored){}try{g.close();}catch(Exception ignored){}g=null;}}
}
