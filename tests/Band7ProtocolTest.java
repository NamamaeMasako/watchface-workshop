package com.watchfacebridge.preview;
import java.io.*;import java.nio.*;import java.nio.file.*;import java.util.*;import java.math.BigInteger;import java.util.zip.CRC32;
public class Band7ProtocolTest {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 static byte[] hex(String s){byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
 static byte[] le(String s){byte[] x=hex(s), b=new byte[24];for(int i=0;i<x.length;i++)b[i]=x[x.length-1-i];return b;}
 static byte[] join(byte[] a,byte[] b){byte[] c=Arrays.copyOf(a,a.length+b.length);System.arraycopy(b,0,c,a.length,b.length);return c;}
 static void reject(Throwing x,String why)throws Exception{try{x.run();throw new AssertionError(why);}catch(IOException expected){}}
 interface Throwing{void run()throws Exception;}
 public static void main(String[] args)throws Exception{
  byte[] file=Files.readAllBytes(Paths.get("fixtures/multimodel/band7.bin"));
  // Reflection checks the initial missing production class (red before implementation).
  Class.forName("com.watchfacebridge.preview.Band7Protocol");
  byte[] gx=le("03f0eba16286a2d57ea0991168d4994637e8343e36"),gy=le("00d51fbc6c71a0094fa2cdd545b11c5c0c797324f1");
  check(Arrays.equals(Band7Protocol.publicPoint(BigInteger.ONE),join(gx,gy)),"SEC2 G");
  check(Arrays.equals(Band7Protocol.publicPoint(BigInteger.TWO),join(le("01aeb33fed9c49e0200a0c561ea66d5ab85bd4c2d4"),le("0530608192cd47d0c24c20076475fd625cc82895e8"))),"OpenSSL scalar 2 vector");
  check(Arrays.equals(Band7Protocol.sharedPoint(BigInteger.valueOf(3),Band7Protocol.publicPoint(BigInteger.valueOf(2))),Band7Protocol.publicPoint(BigInteger.valueOf(6))),"ECDH agreement");
  reject(()->Band7Protocol.sharedPoint(BigInteger.TWO,new byte[48]),"invalid peer point");
  byte[] key=hex("00112233445566778899aabbccddeeff"), plain=hex("000102030405060708090a0b0c0d0e0f");
  List<byte[]> fragments=Band7Protocol.frame(0x82,5,23,plain,null,0);
  check(fragments.size()==2 && Arrays.equals(fragments.get(0),hex("0301000500100000008200000102030405060708")),"plain first fragment");
  Band7Protocol.Assembler a=new Band7Protocol.Assembler();Band7Protocol.Message m=null;for(byte[] f:fragments)m=a.accept(f,null);
  check(m!=null&&m.endpoint==0x82&&Arrays.equals(m.payload,plain)&&m.ack,"plain reassembly");
  a=new Band7Protocol.Assembler();m=null;for(byte[] f:Band7Protocol.frame(0x23,7,23,plain,key,42))m=a.accept(f,key);
  check(m!=null&&m.encrypted&&Arrays.equals(m.payload,plain),"encrypted round trip");
    try(Band7Protocol.Auth auth=new Band7Protocol.Auth(BigInteger.TWO)){
   check(auth.hello().length==52,"auth hello");
   byte[] challenge=join(join(hex("100401"),plain),Band7Protocol.publicPoint(BigInteger.valueOf(3)));
   byte[] reply=auth.respond(challenge,key);
   check(reply.length==33&&reply[0]==5&&!auth.confirmed,"challenge reply");
   reject(()->auth.confirm(hex("100525")),"auth reject");
   auth.confirm(hex("100501"));check(auth.confirmed&&auth.key().length==16,"auth accepted");
  }
  check(Arrays.equals(key,Band7Protocol.parseKey("00112233445566778899aabbccddeeff")),"manual key");
  reject(()->Band7Protocol.parseKey("abc"),"short key");
  reject(()->Band7Protocol.parseKey("00112233445566778899aabbccddeefg"),"bad hex");
  check(Band7Protocol.watchEncrypted(hex("040100230001")),"service crypto flag");
  reject(()->Band7Protocol.watchEncrypted(hex("040100240001")),"missing watch endpoint");
  check(Band7Protocol.watchfaceId(file)==291182545,"fixture ID");
  reject(()->Band7Protocol.watchfaceId(Files.readAllBytes(Paths.get("fixtures/space-orbit.face"))),"Band9 blocked");
  byte[] info=Band7Protocol.metadata(file,1024);CRC32 crc=new CRC32();crc.update(file);
  ByteBuffer b=ByteBuffer.wrap(info).order(ByteOrder.LITTLE_ENDIAN);
  check((b.get()&255)==0xd2&&b.get()==8&&b.getInt()==file.length&&Integer.toUnsignedLong(b.getInt())==crc.getValue()&&b.getShort()==1024,"metadata only type 08");
  Band7Protocol.Transfer t=new Band7Protocol.Transfer(file);
  check(Arrays.equals(t.start(),hex("d0")),"request parameters");
  Band7Protocol.Step step=t.reply(hex("10d001000004"));check(Arrays.equals(step.control,info),"metadata");
  step=t.reply(hex("10d201"));check(Arrays.equals(step.control,hex("d301")),"start");
  step=t.reply(hex("10d301"));check(step.data.length==1024,"initial data");
  final Band7Protocol.Transfer first=t;reject(()->first.reply(hex("10d400000000")),"nonadvancing progress");
  t=new Band7Protocol.Transfer(file);t.start();t.reply(hex("10d001000004"));t.reply(hex("10d201"));step=t.reply(hex("10d301"));
  int p=step.data.length;while(p<file.length){step=t.reply(Band7Protocol.progress(p));p+=step.data.length;}
  step=t.reply(Band7Protocol.progress(p));check(Arrays.equals(step.control,hex("d5")),"complete command");
  step=t.reply(hex("10d501"));check(Arrays.equals(step.control,hex("d6")),"finalize command");
  step=t.reply(hex("10d601"));check(step.done,"final ack");
  check(Band7Protocol.watchList(hex("060101d15be711")).contains(0x11e75bd1),"list parsing");
  reject(()->Band7Protocol.watchList(hex("060102d15be711")),"truncated list");
    Band7Protocol.Transfer rejected=new Band7Protocol.Transfer(file);rejected.start();
  reject(()->rejected.reply(hex("10d022000004")),"capability error");
  reject(()->Band7Protocol.metadata(file,0),"zero chunk");
  File hist=Files.createTempDirectory("band7-test").toFile();FaceHistory h=new FaceHistory(hist);
  String k7=h.saveImported(file,"fixture",1);check(!h.open(k7).entry.verified,"import not verified");
  reject(()->h.saveVerified(file,"fixture",2),"Band9-only verified path");
  h.saveVerifiedBand7(file,"fixture",2);check(h.open(k7).entry.verified,"explicit Band7 verified path");
  check(Arrays.equals(h.read(k7),file),"verified history intact");
  for(File f:hist.listFiles())f.delete();hist.delete();
  System.out.println("Band7ProtocolTest PASS");
 }
}
