package com.watchfacebridge.preview;

import android.bluetooth.*;
import android.content.Context;
import android.os.Build;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** One foreground, explicitly authorized Band 7 BLE session. No pairing, firmware, or health operations. */
final class Band7Gatt implements AutoCloseable {
 static UUID uuid(String prefix){return UUID.fromString(prefix+"-0000-3512-2118-0009af100700");}
 static final UUID TX=uuid("00000016"),RX=uuid("00000017"),CTRL=uuid("00001531"),DATA=uuid("00001532");
 static final UUID CCCD=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
 final Context context;final BluetoothDevice device;final Band7Protocol.Auth auth=new Band7Protocol.Auth();
 final BlockingQueue<Event> ops=new LinkedBlockingQueue<>(), notices=new LinkedBlockingQueue<>(256);
 volatile BluetoothGatt gatt;volatile boolean closed,failed,connected;int mtu=23,handle=0,seq;
 BluetoothGattCharacteristic tx,rx,ctrl,data;final Band7Protocol.Assembler decoder=new Band7Protocol.Assembler();
 static final class Event{final String name;final UUID id;final int status,value;final byte[] bytes;Event(String name,UUID id,int status,int value,byte[] bytes){this.name=name;this.id=id;this.status=status;this.value=value;this.bytes=bytes;}}
 Band7Gatt(Context c,BluetoothDevice d){context=c.getApplicationContext();device=d;}
 final BluetoothGattCallback cb=new BluetoothGattCallback(){
  @Override public void onConnectionStateChange(BluetoothGatt g,int status,int state){connected=status==BluetoothGatt.GATT_SUCCESS&&state==BluetoothProfile.STATE_CONNECTED;if(!connected)failed=true;ops.offer(new Event("connect",null,status,state,null));}
  @Override public void onServicesDiscovered(BluetoothGatt g,int status){ops.offer(new Event("services",null,status,0,null));}
  @Override public void onMtuChanged(BluetoothGatt g,int value,int status){ops.offer(new Event("mtu",null,status,value,null));}
  @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic ch,int status){ops.offer(new Event("write",ch.getUuid(),status,0,null));}
  @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){ops.offer(new Event("descriptor",d.getCharacteristic().getUuid(),status,0,null));}
  void notice(UUID id,byte[] b){if(RX.equals(id)||CTRL.equals(id)){if(b==null||!notices.offer(new Event("notice",id,0,0,b.clone())))failed=true;}}
  @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic ch){notice(ch.getUuid(),ch.getValue());}
  @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic ch,byte[] value){notice(ch.getUuid(),value);}
 };
 void alive()throws IOException{if(closed||failed||!connected)throw new IOException("BLE disconnected");}
 Event waitOp(String name,UUID id,int seconds,boolean requireSuccess)throws IOException{
  long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(seconds);
  try{while(System.nanoTime()<end){if(closed||failed)throw new IOException("BLE disconnected");Event e=ops.poll(200,TimeUnit.MILLISECONDS);if(e==null)continue;if(name.equals(e.name)&&Objects.equals(id,e.id)){if(requireSuccess&&e.status!=0)throw new IOException(name+" failed "+e.status);return e;}if(e.name.equals("connect")&&e.value!=BluetoothProfile.STATE_CONNECTED)throw new IOException("BLE disconnected");}}
  catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("interrupted");}throw new IOException(name+" timeout");
 }
 Event notification(long end)throws IOException{try{while(System.nanoTime()<end){alive();Event e=notices.poll(200,TimeUnit.MILLISECONDS);if(e!=null)return e;}}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("interrupted");}throw new IOException("notification timeout");}
 BluetoothGattCharacteristic find(UUID id)throws IOException{BluetoothGattCharacteristic found=null;for(BluetoothGattService s:gatt.getServices()){BluetoothGattCharacteristic c=s.getCharacteristic(id);if(c!=null){if(found!=null)throw new IOException("ambiguous GATT characteristic");found=c;}}if(found==null)throw new IOException("missing Band 7 GATT service");return found;}
 void connect()throws IOException{
  if(closed)throw new IOException("closed");
  gatt=device.connectGatt(context,false,cb,BluetoothDevice.TRANSPORT_LE);
  if(gatt==null)throw new IOException("BLE connect failed");
  Event e=waitOp("connect",null,20,true);if(e.value!=BluetoothProfile.STATE_CONNECTED)throw new IOException("BLE connection failed");
  if(gatt.requestMtu(247)){Event m=waitOp("mtu",null,10,false);if(m.status==0&&m.value>=23&&m.value<=517)mtu=m.value;}
  if(!gatt.discoverServices())throw new IOException("service discovery failed");waitOp("services",null,15,true);
  tx=find(TX);rx=find(RX);ctrl=find(CTRL);data=find(DATA);subscribe(rx);
 }
 void subscribe(BluetoothGattCharacteristic ch)throws IOException{
  alive();int props=ch.getProperties();byte[] value;
  if((props&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0)value=BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE;
  else if((props&BluetoothGattCharacteristic.PROPERTY_INDICATE)!=0)value=BluetoothGattDescriptor.ENABLE_INDICATION_VALUE;
  else throw new IOException("no notification characteristic");
  BluetoothGattDescriptor d=ch.getDescriptor(CCCD);if(d==null||!gatt.setCharacteristicNotification(ch,true))throw new IOException("notification setup failed");
  if(Build.VERSION.SDK_INT>=33){if(gatt.writeDescriptor(d,value)!=BluetoothStatusCodes.SUCCESS)throw new IOException("descriptor rejected");}
  else {d.setValue(value);if(!gatt.writeDescriptor(d))throw new IOException("descriptor rejected");}
  waitOp("descriptor",ch.getUuid(),10,true);
 }
 void write(BluetoothGattCharacteristic ch,byte[] b)throws IOException{
  alive();if(b.length>mtu-3||b.length==0)throw new IOException("GATT packet length");
  int props=ch.getProperties(),type;
  if((props&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0)type=BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT;
  else if((props&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0)type=BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
  else throw new IOException("not writable");
  if(Build.VERSION.SDK_INT>=33){if(gatt.writeCharacteristic(ch,b,type)!=BluetoothStatusCodes.SUCCESS)throw new IOException("GATT write rejected");}
  else {ch.setWriteType(type);ch.setValue(b);if(!gatt.writeCharacteristic(ch))throw new IOException("GATT write rejected");}
  waitOp("write",ch.getUuid(),10,true);
 }
 void send(int endpoint,byte[] payload,boolean encrypted)throws IOException{
  if(encrypted&&!auth.confirmed)throw new IOException("not authenticated");
  int h=(++handle)&255;for(byte[] b:Band7Protocol.frame(endpoint,h,mtu,payload,encrypted?auth.key():null,encrypted?seq++:0))write(tx,b);
 }
 Band7Protocol.Message receive(int endpoint,int opcode,int seconds)throws IOException{
  long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(seconds);
  while(System.nanoTime()<end){Event e=notification(end);if(!RX.equals(e.id))throw new IOException("unexpected transfer notification");if(e.bytes.length==0)throw new IOException("empty notification");if(e.bytes[0]==4)continue;
   Band7Protocol.Message m=decoder.accept(e.bytes,auth.key());if(m==null)continue;
   if(m.ack)write(rx,new byte[]{4,0,(byte)m.handle,1,(byte)m.index});
   if(m.endpoint==endpoint){if(endpoint==Band7Protocol.WATCH&&(m.payload[0]&255)==255)continue;if(m.payload[0]!=(byte)opcode)throw new IOException("unexpected endpoint response");return m;}
  }throw new IOException("endpoint timeout");
 }
 byte[] controlReply(int seconds)throws IOException{
  long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(seconds);
  while(System.nanoTime()<end){Event e=notification(end);if(CTRL.equals(e.id))return e.bytes; // Ignore unrelated notifications only; never send another command.
  }throw new IOException("transfer ACK timeout");
 }
 boolean watchCrypto;
 void authenticate(byte[] ownerKey)throws IOException{
  send(Band7Protocol.AUTH,auth.hello(),false);
  byte[] reply=receive(Band7Protocol.AUTH,16,20).payload;
  byte[] response=auth.respond(reply,ownerKey);
  try{send(Band7Protocol.AUTH,response,false);}finally{Arrays.fill(response,(byte)0);}
  auth.confirm(receive(Band7Protocol.AUTH,16,15).payload);seq=auth.seq;
  send(Band7Protocol.SERVICES,new byte[]{3},false);watchCrypto=Band7Protocol.watchEncrypted(receive(Band7Protocol.SERVICES,4,15).payload);
 }
 Set<Integer> list()throws IOException{if(!auth.confirmed)throw new IOException("not authenticated");send(Band7Protocol.WATCH,new byte[]{5},watchCrypto);return Band7Protocol.watchList(receive(Band7Protocol.WATCH,6,15).payload);}
 boolean install(byte[] file,Consumer<String> progress)throws IOException{
  if(!auth.confirmed)throw new IOException("not authenticated");
  int id=Band7Protocol.watchfaceId(file);if(list().contains(id))throw new IOException("watchface ID already exists");
  subscribe(ctrl);Band7Protocol.Transfer transfer=new Band7Protocol.Transfer(file);
  write(ctrl,transfer.start());long end=System.nanoTime()+TimeUnit.MINUTES.toNanos(10);
  while(System.nanoTime()<end){Band7Protocol.Step s=transfer.reply(controlReply(30));if(s.done)return list().contains(id);
   if(s.control!=null)write(ctrl,s.control);else if(s.data!=null){for(int i=0;i<s.data.length;i+=mtu-3)write(data,Arrays.copyOfRange(s.data,i,Math.min(s.data.length,i+mtu-3)));progress.accept("Band 7 傳輸中 "+(transfer.offset*100L/file.length)+"%");}
  }throw new IOException("transfer time limit");
 }
 @Override public void close(){closed=true;auth.close();BluetoothGatt g=gatt;gatt=null;if(g!=null){try{g.disconnect();}catch(Exception ignored){}try{g.close();}catch(Exception ignored){}}ops.clear();notices.clear();}
}
