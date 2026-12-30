package com.watchfacebridge.preview;
import java.io.*;import java.security.*;import java.util.*;import javax.crypto.Mac;import javax.crypto.spec.SecretKeySpec;
final class VelaAuth{
 static byte[] hex(String s){if((s.length()&1)!=0)throw new IllegalArgumentException();byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(2*i,2*i+2),16);return b;}
 static byte[] cat(byte[]... a){int n=0;for(byte[] b:a)n+=b.length;byte[] out=new byte[n];int off=0;for(byte[] b:a){System.arraycopy(b,0,out,off,b.length);off+=b.length;}return out;}
 static int crc(byte[] b){int c=0;for(byte x:b){c^=x&255;for(int i=0;i<8;i++)c=(c&1)!=0?(c>>>1)^0xa001:c>>>1;}return c;}
 static byte[] frame(int type,int seq,byte[] b){if(b.length>65535)throw new IllegalArgumentException();int c=crc(b);return cat(new byte[]{(byte)0xa5,(byte)0xa5,(byte)type,(byte)seq,(byte)b.length,(byte)(b.length>>>8),(byte)c,(byte)(c>>>8)},b);}
 static final class Frame{final int type,seq;final byte[] body;Frame(int t,int s,byte[] b){type=t;seq=s;body=b;}}
 static byte[] exact(InputStream in,int n)throws IOException{byte[] b=new byte[n];int pos=0;while(pos<n){int k=in.read(b,pos,n-pos);if(k<=0)throw new EOFException();pos+=k;}return b;}
 static Frame read(InputStream in)throws IOException{byte[] h=exact(in,8);if((h[0]&255)!=165||(h[1]&255)!=165)throw new IOException("invalid frame magic");int n=(h[4]&255)|((h[5]&255)<<8);byte[] b=exact(in,n);if(crc(b)!=((h[6]&255)|((h[7]&255)<<8)))throw new IOException("frame CRC");return new Frame(h[2]&255,h[3]&255,b);}
 static byte[] var(long n){ByteArrayOutputStream b=new ByteArrayOutputStream();do{int v=(int)n&127;n>>>=7;b.write(v|(n!=0?128:0));}while(n!=0);return b.toByteArray();}
 static byte[] v(int f,int n){return cat(var(f<<3),var(n));}static byte[] b(int f,byte[] x){return cat(var((f<<3)|2),var(x.length),x);}
 static byte[] nonceCommand(byte[] phone){return cat(v(1,1),v(2,26),b(3,b(30,b(1,phone))));}
 static long getVar(byte[] a,int[] p)throws IOException{long x=0;for(int i=0;i<10;i++){if(p[0]>=a.length)throw new EOFException();int z=a[p[0]++]&255;x|=(long)(z&127)<<(i*7);if((z&128)==0)return x;}throw new IOException("protobuf varint");}
 static byte[] field(byte[] a,int f)throws IOException{int[] p={0};while(p[0]<a.length){long tag=getVar(a,p);int wire=(int)(tag&7),num=(int)(tag>>>3);if(wire==0){getVar(a,p);}else if(wire==2){long nn=getVar(a,p);if(nn<0||nn>a.length-p[0])throw new IOException("protobuf length");int n=(int)nn;byte[] x=Arrays.copyOfRange(a,p[0],p[0]+n);p[0]+=n;if(num==f)return x;}else if(wire==1||wire==5){p[0]+=wire==1?8:4;if(p[0]>a.length)throw new EOFException();}else throw new IOException("protobuf wire");}return null;}
 static byte[] hmac(byte[] key,byte[] msg)throws GeneralSecurityException{Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(key,"HmacSHA256"));return m.doFinal(msg);}
 static byte[] proof(byte[] auth,byte[] phone,byte[] watch)throws GeneralSecurityException{byte[] seed=hmac(cat(phone,watch),auth);byte[] okm=hmac(seed,cat("miwear-auth".getBytes(java.nio.charset.StandardCharsets.US_ASCII),new byte[]{1}));byte[] dec=Arrays.copyOfRange(okm,0,16);byte[] h=hmac(dec,cat(watch,phone));Arrays.fill(seed,(byte)0);Arrays.fill(okm,(byte)0);Arrays.fill(dec,(byte)0);return h;}
 static boolean verify(byte[] auth,byte[] phone,byte[] watch,byte[] actual)throws GeneralSecurityException{return auth.length==16&&phone.length==16&&watch.length==16&&actual.length==32&&MessageDigest.isEqual(proof(auth,phone,watch),actual);}
 interface Progress{void step(String s);}
 static boolean challenge(InputStream in,OutputStream out,byte[] secret,Progress p)throws Exception{
  p.step("SessionConfig");out.write(hex("a5a5020016001d4d0101030001000002020000fc03020020000402001027"));out.flush();
  boolean ready=false;for(int i=0;i<10;i++){Frame r=read(in);if(r.type==2||r.type==1){ready=true;break;}}if(!ready)throw new IOException("SessionConfig response missing");
  byte[] phone=new byte[16];new SecureRandom().nextBytes(phone);p.step("Challenge");out.write(frame(3,0,cat(new byte[]{1,1},nonceCommand(phone))));out.flush();
  for(int i=0;i<20;i++){Frame r=read(in);if(r.type!=3)continue;out.write(frame(1,r.seq,new byte[0]));out.flush();if(r.body.length<3||r.body[0]!=1||r.body[1]!=1)continue;byte[] cmd=Arrays.copyOfRange(r.body,2,r.body.length);byte[] auth=field(cmd,3);if(auth==null)continue;byte[] wn=field(auth,31);if(wn==null)continue;byte[] n=field(wn,1),h=field(wn,2);if(n==null||h==null)throw new IOException("invalid challenge");return verify(secret,phone,n,h);}
  throw new IOException("watch challenge missing");
 }
}

