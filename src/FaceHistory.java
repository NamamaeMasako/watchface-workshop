package com.watchfacebridge.preview;
import java.io.*;import java.nio.file.*;import java.security.*;import java.util.*;
final class FaceHistory{
 final File dir; static final int MAGIC=0x57464831;
 static final class Entry{
  final String key,id,name,model;final long time;final int size;final boolean verified;
  Entry(String key,String id,String name,long time,int size,String model){this.key=key;this.id=id;this.name=name;this.verified=time>=0;this.time=Math.abs(time);this.size=size;this.model=model;}
 }
 static final class Record{final Entry entry;final byte[] bytes;Record(Entry e,byte[] b){entry=e;bytes=b;}}
 FaceHistory(File dir){this.dir=dir;}
 static String hash(byte[] b)throws IOException{try{byte[] h=MessageDigest.getInstance("SHA-256").digest(b);StringBuilder s=new StringBuilder();for(byte x:h)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}catch(GeneralSecurityException e){throw new IOException(e);}}
 File path(String k)throws IOException{if(k==null||!k.matches("[0-9a-f]{64}"))throw new IOException("Invalid history ID");return new File(dir,k+".wfh");}
 synchronized String saveVerified(byte[] bytes,String name,long time)throws IOException{return save(bytes,name,Math.max(1,time));}
 synchronized String saveVerifiedBand7(byte[] bytes,String name,long time)throws IOException{Band7Protocol.watchfaceId(bytes);return save(bytes,name,Math.max(1,time),true);}
 synchronized String saveImported(byte[] bytes,String name,long time)throws IOException{return save(bytes,name,-Math.max(1,time));}
 private String save(byte[] bytes,String name,long time)throws IOException{return save(bytes,name,time,false);}
 private String save(byte[] bytes,String name,long time,boolean band7)throws IOException{
  MultiFace.Info info=MultiFace.inspect(bytes);if(time>0&&!info.writable(BandDevices.Model.BAND9)&&!(band7&&info.kind==MultiFace.Kind.BAND7_ZEPP))throw new IOException("Only Band 9 verified upload");String id=info.id;String k=hash(bytes);File dest=path(k);
  if(dest.exists()){Record old=open(k);if(old.entry.verified||time<0)return k;}
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("History storage unavailable");
  if(name==null)name="Watchface "+id;name=name.replaceAll("[\\p{Cntrl}]"," ").trim();if(name.isEmpty())name="Watchface "+id;if(name.length()>120)name=name.substring(0,120);
  File tmp=File.createTempFile("record-",".tmp",dir);
  try{try(FileOutputStream f=new FileOutputStream(tmp);DataOutputStream d=new DataOutputStream(f)){d.writeInt(MAGIC);d.writeUTF(id);d.writeUTF(name);d.writeLong(time);d.writeInt(bytes.length);d.write(bytes);d.flush();f.getFD().sync();}
  try{Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.REPLACE_EXISTING);}return k;
  }finally{if(tmp.exists())tmp.delete();}
 }
 Record open(String k)throws IOException{
  File f=path(k);if(!f.isFile()||f.length()>FaceFile.MAX+1024)throw new IOException("Invalid history file");
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))){if(in.readInt()!=MAGIC)throw new IOException("History header");String id=in.readUTF(),name=in.readUTF();long t=in.readLong();int n=in.readInt();if(n<300||n>FaceFile.MAX||!id.matches("[0-9]{1,12}")||name.length()>120)throw new IOException("History metadata");byte[] b=new byte[n];in.readFully(b);MultiFace.Info info=MultiFace.inspect(b);if(in.read()!=-1||!hash(b).equals(k)||!info.id.equals(id)||(t>0&&!info.writable(BandDevices.Model.BAND9)&&info.kind!=MultiFace.Kind.BAND7_ZEPP))throw new IOException("History integrity");return new Record(new Entry(k,id,name,t,n,info.label()),b);}
 }
 synchronized byte[] read(String key)throws IOException{return open(key).bytes;}
 synchronized List<Entry> list(){List<Entry> result=new ArrayList<>();File[] files=dir.listFiles((d,n)->n.matches("[0-9a-f]{64}\\.wfh"));if(files==null)return result;for(File f:files){try{result.add(open(f.getName().substring(0,64)).entry);}catch(IOException ignored){}}result.sort((a,b)->Long.compare(b.time,a.time));return result;}
}
