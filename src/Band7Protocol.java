package com.watchfacebridge.preview;
import java.io.*;
import java.math.BigInteger;
import java.util.*;
import java.util.zip.*;
import java.nio.*;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/** Experimental, watchface-only Zepp OS 1 / Band 7 wire protocol.
 * NIST B-163 (SEC 2 sect163r2) parameters; fresh ephemeral scalar per session.
 * Protocol facts from public Gadgetbridge documentation/reference, independent implementation.
 */
final class Band7Protocol {
 static final int AUTH=0x82,SERVICES=0,WATCH=0x23;
 static final int MAX_MESSAGE=65536;
 static final BigInteger ONE=BigInteger.ONE,ZERO=BigInteger.ZERO;
 static final BigInteger POLY=ONE.shiftLeft(163).setBit(7).setBit(6).setBit(3).setBit(0);
 static final BigInteger B=new BigInteger("20a601907b8c953ca1481eb10512f78744a3205fd",16);
 static final BigInteger N=new BigInteger("40000000000000000000292fe77e70c12a4234c33",16);
 static final Point G=new Point(new BigInteger("3f0eba16286a2d57ea0991168d4994637e8343e36",16),new BigInteger("d51fbc6c71a0094fa2cdd545b11c5c0c797324f1",16));
 static class Point {final BigInteger x,y;Point(BigInteger x,BigInteger y){this.x=x;this.y=y;}}
 static void require(boolean ok,String msg)throws IOException{if(!ok)throw new IOException(msg);}
 static int u(byte b){return b&255;}
 static int get16(byte[] b,int o){return u(b[o])|(u(b[o+1])<<8);}
 static int get32(byte[] b,int o){return ByteBuffer.wrap(b,o,4).order(ByteOrder.LITTLE_ENDIAN).getInt();}
 static ByteBuffer le(int n){return ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN);}
 static BigInteger reduce(BigInteger v){while(v.bitLength()>163)v=v.xor(POLY.shiftLeft(v.bitLength()-164));return v;}
 static BigInteger product(BigInteger a,BigInteger b){BigInteger v=ZERO;for(int i=0;i<b.bitLength();i++)if(b.testBit(i))v=v.xor(a.shiftLeft(i));return reduce(v);}
 static BigInteger inverse(BigInteger x){if(x.signum()==0)throw new ArithmeticException("zero inverse");BigInteger a=x,c=POLY,s=ONE,t=ZERO;while(!a.equals(ONE)){int k=a.bitLength()-c.bitLength();if(k<0){BigInteger v=a;a=c;c=v;v=s;s=t;t=v;k=-k;}a=a.xor(c.shiftLeft(k));s=s.xor(t.shiftLeft(k));}return reduce(s);}
 static BigInteger div(BigInteger x,BigInteger y){return product(x,inverse(y));}
 static BigInteger square(BigInteger x){return product(x,x);}
 static Point add(Point p,Point q){if(p==null)return q;if(q==null)return p;BigInteger l,x,y;
  if(p.x.equals(q.x)){if(!p.y.equals(q.y)||p.x.signum()==0)return null;l=p.x.xor(div(p.y,p.x));x=square(l).xor(l).xor(ONE);y=square(p.x).xor(product(l.xor(ONE),x));}
  else{l=div(p.y.xor(q.y),p.x.xor(q.x));x=square(l).xor(l).xor(p.x).xor(q.x).xor(ONE);y=product(l,p.x.xor(x)).xor(x).xor(p.y);}
  return new Point(x,y);
 }
 static Point mul(Point p,BigInteger k){Point result=null;for(int i=k.bitLength()-1;i>=0;i--){result=add(result,result);if(k.testBit(i))result=add(result,p);}return result;}
 static boolean onCurve(Point p){return p!=null&&p.x.bitLength()<=163&&p.y.bitLength()<=163&&square(p.y).xor(product(p.x,p.y)).equals(product(square(p.x),p.x).xor(square(p.x)).xor(B));}
 static byte[] raw(Point p){byte[] out=new byte[48];putCoord(out,0,p.x);putCoord(out,24,p.y);return out;}
 static void putCoord(byte[] out,int off,BigInteger v){byte[] big=v.toByteArray();for(int i=0;i<big.length&&i<24;i++)out[off+i]=big[big.length-1-i];}
 static BigInteger coord(byte[] p,int off){byte[] v=new byte[24];for(int i=0;i<24;i++)v[23-i]=p[off+i];return new BigInteger(1,v);}
 static byte[] publicPoint(BigInteger k)throws IOException{require(k.signum()>0&&k.compareTo(N)<0,"invalid scalar");return raw(mul(G,k));}
 static byte[] sharedPoint(BigInteger k,byte[] peer)throws IOException{require(peer.length==48&&k.signum()>0&&k.compareTo(N)<0,"invalid ECDH input");Point p=new Point(coord(peer,0),coord(peer,24));require(onCurve(p)&&mul(p,N)==null,"invalid peer point");Point q=mul(p,k);require(q!=null,"invalid shared point");return raw(q);}
 static byte[] aes(byte[] b,byte[] k,int mode)throws IOException{try{Cipher c=Cipher.getInstance("AES/ECB/NoPadding");c.init(mode,new SecretKeySpec(k,"AES"));return c.doFinal(b);}catch(Exception e){throw new IOException("AES failed");}}
 static byte[] messageKey(byte[] key,int handle){byte[] k=key.clone();for(int i=0;i<k.length;i++)k[i]^=(byte)handle;return k;}
 static int crc(byte[] data,int n){CRC32 c=new CRC32();c.update(data,0,n);return (int)c.getValue();}
 static List<byte[]> frame(int endpoint,int handle,int mtu,byte[] payload,byte[] key,int seq)throws IOException{
  require(payload.length>0&&payload.length<=MAX_MESSAGE&&mtu>=23&&mtu<=517&&endpoint>=0&&endpoint<=65535,"frame bounds");
  byte[] data=payload;boolean enc=key!=null;
  if(enc){require(key.length==16,"session key");byte[] padded=new byte[(payload.length+8+15)&~15];System.arraycopy(payload,0,padded,0,payload.length);ByteBuffer.wrap(padded).order(ByteOrder.LITTLE_ENDIAN).putInt(payload.length,seq).putInt(payload.length+4,crc(padded,payload.length+4));byte[] k=messageKey(key,handle);try{data=aes(padded,k,Cipher.ENCRYPT_MODE);}finally{Arrays.fill(k,(byte)0);Arrays.fill(padded,(byte)0);}}
  List<byte[]> out=new ArrayList<>();int off=0,index=0;
  while(off<data.length){boolean first=off==0;int h=first?11:5,n=Math.min(data.length-off,mtu-3-h);require(index<=255&&n>0,"too many fragments");boolean last=off+n==data.length;ByteBuffer b=le(h+n);b.put((byte)3).put((byte)((first?1:0)|(last?6:0)|(enc?8:0))).put((byte)0).put((byte)handle).put((byte)index++);if(first)b.putInt(payload.length).putShort((short)endpoint);b.put(data,off,n);out.add(b.array());off+=n;}
  return out;
 }
 static final class Message {final int endpoint,handle,index;final boolean encrypted,ack;final byte[] payload;Message(int e,int h,int i,boolean enc,boolean ack,byte[] p){endpoint=e;handle=h;index=i;encrypted=enc;this.ack=ack;payload=p;}}
 static final class Assembler {
  ByteArrayOutputStream body;int handle,endpoint,length,index,expected;boolean encrypted;
  Message accept(byte[] b,byte[] key)throws IOException{
   require(b.length>=5&&u(b[0])==3&&b[2]==0,"bad fragment");int flags=u(b[1]),h=u(b[3]),i=u(b[4]);int start=5;require((flags&~15)==0,"bad flags");
   if((flags&1)!=0){require(body==null&&b.length>=11&&i==0,"unexpected first fragment");length=get32(b,5);endpoint=get16(b,9);handle=h;index=0;encrypted=(flags&8)!=0;require(length>0&&length<=MAX_MESSAGE,"message length");expected=encrypted?(length+23)&~15:length;body=new ByteArrayOutputStream(expected);start=11;}
   require(body!=null&&h==handle&&i==index++&&encrypted==((flags&8)!=0)&&b.length>start&&body.size()+b.length-start<=expected,"fragment sequence");body.write(b,start,b.length-start);
   if((flags&2)==0){require((flags&4)==0,"early ACK request");return null;}
   require(body.size()==expected,"truncated payload");byte[] data=body.toByteArray();body=null;
   if(encrypted){require(key!=null&&key.length==16,"missing session key");byte[] k=messageKey(key,h);try{data=aes(data,k,Cipher.DECRYPT_MODE);}finally{Arrays.fill(k,(byte)0);}require(get32(data,length+4)==crc(data,length+4),"encrypted CRC");}
   return new Message(endpoint,h,i,encrypted,(flags&4)!=0,Arrays.copyOf(data,length));
  }
 }
 static final class Auth implements AutoCloseable{
  private BigInteger scalar;private byte[] session;int seq;boolean confirmed;
  Auth(){SecureRandom r=new SecureRandom();do{scalar=new BigInteger(162,r);}while(scalar.signum()==0);}
  Auth(BigInteger k){scalar=k;}
  byte[] hello()throws IOException{return le(52).put(new byte[]{4,2,0,2}).put(publicPoint(scalar)).array();}
  byte[] respond(byte[] response,byte[] ownerKey)throws IOException{
   require(response.length==67&&u(response[0])==16&&response[1]==4&&response[2]==1&&ownerKey.length==16,"authentication challenge rejected");
   byte[] shared=sharedPoint(scalar,Arrays.copyOfRange(response,19,67));scalar=null;seq=get32(shared,0);session=new byte[16];for(int i=0;i<16;i++)session[i]=(byte)(shared[i+8]^ownerKey[i]);Arrays.fill(shared,(byte)0);
   byte[] nonce=Arrays.copyOfRange(response,3,19);return le(33).put((byte)5).put(aes(nonce,ownerKey,Cipher.ENCRYPT_MODE)).put(aes(nonce,session,Cipher.ENCRYPT_MODE)).array();
  }
  void confirm(byte[] r)throws IOException{require(session!=null&&Arrays.equals(r,new byte[]{16,5,1}),"authentication rejected");confirmed=true;}
  byte[] key(){return session;}
  @Override public void close(){scalar=null;if(session!=null)Arrays.fill(session,(byte)0);session=null;confirmed=false;}
 }
 static byte[] parseKey(CharSequence text)throws IOException{require(text!=null&&text.length()==32,"key must be 32 hexadecimal characters");byte[] key=new byte[16];for(int i=0;i<16;i++){int a=Character.digit(text.charAt(2*i),16),b=Character.digit(text.charAt(2*i+1),16);if(a<0||b<0){Arrays.fill(key,(byte)0);throw new IOException("invalid key");}key[i]=(byte)(a*16+b);}return key;}
 static int watchfaceId(byte[] data)throws IOException{
  MultiFace.Info info=MultiFace.inspect(data);require(info.kind==MultiFace.Kind.BAND7_ZEPP,"not Band 7 watchface");
  try(ZipInputStream z=new ZipInputStream(new ByteArrayInputStream(data))){for(ZipEntry e;(e=z.getNextEntry())!=null;){String n=e.getName();require(n.equals("app.js")||n.equals("app.json")||n.startsWith("assets/")||n.startsWith("watchface/"),"unexpected watchface entry");}}
  return Integer.parseInt(info.id);
 }
 static byte[] metadata(byte[] data,int chunk)throws IOException{watchfaceId(data);require(chunk>=1&&chunk<=65535,"invalid chunk size");return le(14).put((byte)0xd2).put((byte)8).putInt(data.length).putInt(crc(data,data.length)).putShort((short)chunk).put((byte)0).put((byte)255).array();}
 static byte[] progress(int at){return le(6).put((byte)16).put((byte)0xd4).putInt(at).array();}
 static final class Step{final byte[] control,data;final boolean done;Step(byte[] c,byte[] d,boolean end){control=c;data=d;done=end;}}
 static final class Transfer{
  final byte[] file;int state=0,chunk,offset;
  Transfer(byte[] b)throws IOException{watchfaceId(b);file=b.clone();}
  byte[] start()throws IOException{require(state==0,"transfer already started");state=0xd0;return new byte[]{(byte)0xd0};}
  Step reply(byte[] r)throws IOException{
   require(r.length>=3&&u(r[0])==16&&u(r[1])==state,"unexpected transfer response");
   if(state==0xd4){require(r.length==6&&get32(r,2)==offset,"unexpected transfer offset");if(offset==file.length){state=0xd5;return cmd(0xd5);}return next();}
   require(r[2]==1,"transfer rejected "+u(r[2]));
   switch(state){
    case 0xd0:require(r.length>=6,"missing transfer capability");chunk=get16(r,4);require(chunk>0,"invalid chunk size");state=0xd2;return new Step(metadata(file,chunk),null,false);
    case 0xd2:state=0xd3;return new Step(new byte[]{(byte)0xd3,1},null,false);
    case 0xd3:state=0xd4;return next();
    case 0xd5:state=0xd6;return cmd(0xd6);
    case 0xd6:state=-1;return new Step(null,null,true);
    default:throw new IOException("invalid transfer state");
   }
  }
  Step next(){int n=Math.min(chunk,file.length-offset);byte[] b=Arrays.copyOfRange(file,offset,offset+n);offset+=n;return new Step(null,b,false);}
  Step cmd(int c){return new Step(new byte[]{(byte)c},null,false);}
 }
 static Set<Integer> watchList(byte[] r)throws IOException{require(r.length>=3&&r[0]==6&&r[1]==1&&r.length==3+4*u(r[2]),"invalid watchface list");Set<Integer> s=new HashSet<>();for(int i=3;i<r.length;i+=4)require(s.add(get32(r,i)),"duplicate watchface ID");return s;}
 static boolean watchEncrypted(byte[] r)throws IOException{require(r.length>=3&&r[0]==4&&r.length==3+3*get16(r,1),"invalid service list");Boolean enc=null;for(int i=3;i<r.length;i+=3)if(get16(r,i)==WATCH){require(enc==null&&(r[i+2]==0||r[i+2]==1),"ambiguous watchface service");enc=r[i+2]==1;}require(enc!=null,"no watchface service");return enc;}
}
