package com.watchfacebridge.preview;
import java.io.*;import java.util.*;import java.util.zip.*;
public class DirectTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 static InputStream zip(String s)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(b)){z.putNextEntry(new ZipEntry("test.log"));z.write(s.getBytes("UTF-8"));z.closeEntry();}return new ByteArrayInputStream(b.toByteArray());}
 public static void main(String[] args)throws Exception{
  String mac="12:34:56:78:9A:BC", a="00112233445566778899aabbccddeeff", b="112233445566778899aabbccddeeff00";
  ok(Arrays.equals(LogKey.find(zip("device mac="+mac+"\nencryptKey="+a+"\nauthKey=null\n"),mac),VelaAuth.hex(a)));
  ok(Arrays.equals(LogKey.find(zip("device suffix=9ABC\nencryptKey="+a+"\n"),mac),VelaAuth.hex(a)));
  ok(LogKey.find(zip("random example 9ABC\nencryptKey="+a+"\n"),mac)==null);
  ok(LogKey.find(zip("device mac=00:11:22:33:44:55\nencryptKey="+a+"\n"),mac)==null);
  ok(LogKey.find(zip("device mac="+mac+"\nencryptKey="+a+"\nencryptKey="+b+"\n"),mac)==null);
  ok(LogKey.find(zip("device mac="+mac+"\nencryptKey=00000000000000000000000000000000\n"),mac)==null);
  ok(VelaAuth.crc("123456789".getBytes("UTF-8"))==0xbb3d);
  byte[] cfg=VelaAuth.hex("a5a5020016001d4d0101030001000002020000fc03020020000402001027");
  VelaAuth.Frame f=VelaAuth.read(new ByteArrayInputStream(cfg));ok(f.type==2 && f.body.length==22);
  ok(Arrays.equals(cfg,VelaAuth.frame(2,0,f.body)));
  byte[] phone=new byte[16], watch=new byte[16];Arrays.fill(watch,(byte)7);byte[] auth=VelaAuth.hex(a);
  byte[] proof=VelaAuth.proof(auth,phone,watch);
  ok(VelaAuth.verify(auth,phone,watch,proof));proof[0]^=1;ok(!VelaAuth.verify(auth,phone,watch,proof));
  System.out.println("PASS: bounded ZIP device matching, ambiguous/zero rejection, CRC/frame, nonce verification");
 }
}

