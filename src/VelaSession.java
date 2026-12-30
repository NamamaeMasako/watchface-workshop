package com.watchfacebridge.preview;
import java.io.*;import java.nio.*;import java.nio.charset.StandardCharsets;import java.security.*;import java.util.*;import java.util.zip.*;import javax.crypto.*;import javax.crypto.spec.*;
final class VelaSession implements AutoCloseable{
 static byte[] cat(byte[]...a){return VelaAuth.cat(a);}static byte[] v(int f,int n){return VelaAuth.v(f,n);}static byte[] b(int f,byte[] a){return VelaAuth.b(f,a);}static byte[] txt(int f,String s){return b(f,s.getBytes(StandardCharsets.UTF_8));}
 static byte[] cmd(int type,int sub){return cat(v(1,type),v(2,sub));}
 static byte[] le(int n){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(n).array();}
 static byte[] u16(int n){return new byte[]{(byte)n,(byte)(n>>>8)};}
 static byte[] prepare(String id,int size){return cat(cmd(4,4),b(6,b(6,cat(txt(1,id),v(2,size)))));}
 static int number(byte[] a,int f,int absent)throws IOException{if(a==null)return absent;int[] p={0};while(p[0]<a.length){long t=VelaAuth.getVar(a,p);int wire=(int)t&7,num=(int)(t>>>3);if(wire==0){long x=VelaAuth.getVar(a,p);if(num==f)return(int)x;}else if(wire==2){long n=VelaAuth.getVar(a,p);if(n<0||n>a.length-p[0])throw new IOException("protobuf bounds");p[0]+=(int)n;}else if(wire==1||wire==5){p[0]+=wire==1?8:4;if(p[0]>a.length)throw new EOFException();}else throw new IOException("protobuf wire");}return absent;}
 static List<byte[]> fields(byte[] a,int f)throws IOException{List<byte[]> q=new ArrayList<>();if(a==null)return q;int[] p={0};while(p[0]<a.length){long t=VelaAuth.getVar(a,p);int wire=(int)t&7,num=(int)(t>>>3);if(wire==0)VelaAuth.getVar(a,p);else if(wire==2){long n=VelaAuth.getVar(a,p);if(n<0||n>a.length-p[0])throw new IOException("protobuf bounds");int len=(int)n;if(num==f)q.add(Arrays.copyOfRange(a,p[0],p[0]+len));p[0]+=len;}else if(wire==1||wire==5){p[0]+=wire==1?8:4;if(p[0]>a.length)throw new EOFException();}else throw new IOException("protobuf wire");}return q;}
 static byte[] mass(byte[] face)throws Exception{byte[] md5=MessageDigest.getInstance("MD5").digest(face);byte[] x=cat(new byte[]{0,16},md5,le(face.length),face);CRC32 crc=new CRC32();crc.update(x);return cat(x,le((int)crc.getValue()));}
 static byte[] ccm(byte[] key,byte[] nonce,byte[] plain)throws GeneralSecurityException{
  if(key.length!=16||nonce.length!=12||plain.length>0xffffff)throw new GeneralSecurityException("CCM parameters");
  Cipher aes=Cipher.getInstance("AES/ECB/NoPadding");aes.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"));byte[] init=new byte[16];init[0]=0x0a;System.arraycopy(nonce,0,init,1,12);put3(init,13,plain.length);byte[] mac=aes.doFinal(init);
  for(int off=0;off<plain.length;off+=16){byte[] blk=new byte[16];int m=Math.min(16,plain.length-off);System.arraycopy(plain,off,blk,0,m);for(int j=0;j<16;j++)blk[j]^=mac[j];mac=aes.doFinal(blk);}
  byte[] ctr=new byte[16];ctr[0]=2;System.arraycopy(nonce,0,ctr,1,12);byte[] s0=aes.doFinal(ctr);byte[] out=new byte[plain.length+4];for(int off=0,i=1;off<plain.length;off+=16,i++){put3(ctr,13,i);byte[] keyStream=aes.doFinal(ctr);for(int j=0;j<Math.min(16,plain.length-off);j++)out[off+j]=(byte)(plain[off+j]^keyStream[j]);}for(int j=0;j<4;j++)out[plain.length+j]=(byte)(mac[j]^s0[j]);return out;
 }
 static void put3(byte[] a,int o,int n){a[o]=(byte)(n>>>16);a[o+1]=(byte)(n>>>8);a[o+2]=(byte)n;}
 static byte[] ctr(byte[] key,byte[] m)throws GeneralSecurityException{Cipher c=Cipher.getInstance("AES/CTR/NoPadding");c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new IvParameterSpec(key));return c.doFinal(m);}
 final InputStream in;final OutputStream out;byte[] enc,dec;int seq=2; String activeId=null;final ArrayDeque<byte[]> received=new ArrayDeque<>();interface Progress{void step(String s);}
 VelaSession(InputStream i,OutputStream o){in=i;out=o;}
 void send(int type,int s,byte[] payload)throws IOException{out.write(VelaAuth.frame(type,s,payload));out.flush();}
 VelaAuth.Frame read(long deadline)throws IOException{
  InputStream timed=new InputStream(){public int read()throws IOException{byte[] x=new byte[1];int n=read(x,0,1);return n<0?-1:x[0]&255;}
   public int read(byte[] a,int o,int len)throws IOException{while(in.available()==0){if(System.currentTimeMillis()>=deadline)throw new java.net.SocketTimeoutException("response timeout");try{Thread.sleep(10);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("interrupted");}}return in.read(a,o,Math.min(len,in.available()));}};
  return VelaAuth.read(timed);
 }
 void auth(byte[] secret,int sdk,String model,String region,Progress p)throws Exception{
  p.step("SPP session configuration");out.write(VelaAuth.hex("a5a5020016001d4d0101030001000002020000fc03020020000402001027"));out.flush();
  VelaAuth.Frame cfg=read(System.currentTimeMillis()+8000);if(cfg.type!=1&&cfg.type!=2)throw new IOException("Unexpected session response");
  byte[] phone=new byte[16];new SecureRandom().nextBytes(phone);send(3,0,cat(new byte[]{1,1},VelaAuth.nonceCommand(phone)));
  byte[] watch=null,proof=null;long end=System.currentTimeMillis()+10000;
  while(watch==null){VelaAuth.Frame q=read(end);if(q.type!=3)continue;send(1,q.seq,new byte[0]);if(q.body.length<3||q.body[0]!=1||q.body[1]!=1)continue;byte[] auth=VelaAuth.field(Arrays.copyOfRange(q.body,2,q.body.length),3);if(auth==null)continue;byte[] wn=VelaAuth.field(auth,31);if(wn==null)continue;watch=VelaAuth.field(wn,1);proof=VelaAuth.field(wn,2);}
  if(watch==null||proof==null||!VelaAuth.verify(secret,phone,watch,proof))throw new GeneralSecurityException("Watch HMAC mismatch");
  byte[] seed=VelaAuth.hmac(cat(phone,watch),secret),info="miwear-auth".getBytes(StandardCharsets.US_ASCII);
  byte[] k1=VelaAuth.hmac(seed,cat(info,new byte[]{1})),k2=VelaAuth.hmac(seed,cat(k1,info,new byte[]{2}));dec=Arrays.copyOfRange(k1,0,16);enc=Arrays.copyOfRange(k1,16,32);byte[] nonce=cat(Arrays.copyOfRange(k2,4,8),new byte[8]);
  byte[] device=cat(v(1,0),new byte[]{0x15},le(Float.floatToIntBits((float)sdk)),txt(3,model),v(4,224),txt(5,region));
  byte[] confirm=VelaAuth.hmac(enc,cat(phone,watch));byte[] payload=cat(cmd(1,27),b(3,b(32,cat(b(1,confirm),b(2,ccm(enc,nonce,device))))));
  p.step("HMAC verified, completing encrypted session");send(3,1,cat(new byte[]{1,1},payload));end=System.currentTimeMillis()+10000;
  while(true){VelaAuth.Frame q=read(end);if(q.type!=3)continue;send(1,q.seq,new byte[0]);if(q.body.length<3||q.body[0]!=1)continue;byte[] resp=Arrays.copyOfRange(q.body,2,q.body.length);if(q.body[1]==2)resp=ctr(dec,resp);if(number(resp,1,-1)==1&&number(resp,2,-1)==27){if(number(resp,100,0)!=0)throw new IOException("Session declined");break;}}
  Arrays.fill(seed,(byte)0);Arrays.fill(k1,(byte)0);Arrays.fill(k2,(byte)0);Arrays.fill(confirm,(byte)0);
 }
 byte[] plain(VelaAuth.Frame f)throws Exception{if(f.type!=3)return null;send(1,f.seq,new byte[0]);if(f.body.length<3||f.body[0]!=1)return null;byte[] p=Arrays.copyOfRange(f.body,2,f.body.length);return f.body[1]==2?ctr(dec,p):p;}
 void command(byte[] p)throws Exception{send(3,seq++&255,cat(new byte[]{1,2},ctr(enc,p)));}
 byte[] response(int type,int sub,long timeout)throws Exception{long end=System.currentTimeMillis()+timeout;while(true){for(Iterator<byte[]> it=received.iterator();it.hasNext();){byte[] p=it.next();if(number(p,1,-1)==type&&number(p,2,-1)==sub){it.remove();return p;}}byte[] p=plain(read(end));if(p==null)continue;if(number(p,1,-1)==type&&number(p,2,-1)==sub)return p;}}
 Set<String> list()throws Exception{command(cmd(4,0));byte[] p=response(4,0,12000);byte[] wf=VelaAuth.field(p,6);if(wf==null)throw new IOException("list payload missing");byte[] l=VelaAuth.field(wf,1);if(l==null)throw new IOException("list missing");Set<String> ids=new HashSet<>();activeId=null;for(byte[] f:fields(l,1)){byte[] id=VelaAuth.field(f,1);if(id!=null){String value=new String(id,StandardCharsets.US_ASCII);ids.add(value);if(number(f,3,0)==1)activeId=value;}}return ids;}
 void ack(int s)throws Exception{long end=System.currentTimeMillis()+5000;while(true){VelaAuth.Frame f=read(end);if(f.type==1&&f.seq==s)return;byte[] p=plain(f);if(p!=null&&received.size()<16)received.addLast(p);}}
 boolean install(byte[] face,Progress p)throws Exception{
  String id=FaceFile.validate(face);Set<String> before=list();p.step("Encrypted watchface list verified ("+before.size()+" faces).");
  if(before.contains(id))throw new IOException("Face ID already installed; no write");
  command(prepare(id,face.length));byte[] r=response(4,4,10000);byte[] wf=VelaAuth.field(r,6);int status=number(wf,5,-1);if(status!=0)throw new IOException("Watchface prepare rejected: "+status);
  byte[] md5=MessageDigest.getInstance("MD5").digest(face);command(cat(cmd(22,0),b(24,b(1,cat(v(1,16),b(2,md5),v(3,face.length))))));r=response(22,0,10000);byte[] a=VelaAuth.field(VelaAuth.field(r,24),2);
  if(a==null||number(a,2,0)!=0||number(a,4,0)!=0||!Arrays.equals(md5,VelaAuth.field(a,1)))throw new IOException("Data upload rejected");
  int chunk=number(a,5,2048);if(chunk<64)throw new IOException("Invalid negotiated chunk");int frag=Math.min(800,chunk-6);byte[] mass=mass(face);int total=(mass.length+frag-1)/frag;if(total>65535)throw new IOException("Too many fragments");
  for(int i=0;i<total;i++){int s=seq++&255;send(3,s,cat(new byte[]{2,1},u16(total),u16(i+1),Arrays.copyOfRange(mass,i*frag,Math.min(mass.length,(i+1)*frag))));ack(s);if(i%10==0||i==total-1)p.step("Sending "+(100*(i+1)/total)+"%");}
  p.step("Transfer acknowledged; awaiting watchface list confirmation.");Thread.sleep(2200);Set<String> after=list();return after.contains(id);
 }
 boolean activate(String id)throws Exception{if(!list().contains(id))return false;command(cat(cmd(4,1),b(6,txt(2,id))));response(4,1,10000);Thread.sleep(800);list();return id.equals(activeId);}
 @Override public void close(){if(enc!=null)Arrays.fill(enc,(byte)0);if(dec!=null)Arrays.fill(dec,(byte)0);}
}

