package com.watchfacebridge.preview;
import java.io.*;import java.nio.file.*;import java.nio.*;import java.util.*;import java.util.zip.*;
public class TransferTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  byte[] k=VelaAuth.hex("000102030405060708090A0B0C0D0E0F"), n=VelaAuth.hex("101112131415161718191A1B"), p=VelaAuth.hex("202122232425262728292A2B2C2D2E2F3031");
  ok(Arrays.equals(VelaSession.ccm(k,n,p),VelaAuth.hex("03949B8366D10B95228555EB5849F5A94B86C729F85B")));
  byte[] data=new byte[]{1,2,3,4,5};byte[] mass=VelaSession.mass(data);ok(mass.length==31&&mass[0]==0&&mass[1]==16&&ByteBuffer.wrap(mass,18,4).order(ByteOrder.LITTLE_ENDIAN).getInt()==5);
  CRC32 c=new CRC32();c.update(mass,0,mass.length-4);ok((int)c.getValue()==ByteBuffer.wrap(mass,mass.length-4,4).order(ByteOrder.LITTLE_ENDIAN).getInt());
  byte[] valid=Files.readAllBytes(Paths.get(args[0]));ok(FaceFile.validate(valid).length()==12);
  byte[] bad=valid.clone();bad[0]=0;try{FaceFile.validate(bad);throw new AssertionError();}catch(IOException expected){}
  bad=valid.clone();bad[32]=0;bad[33]=0;bad[34]=0;bad[35]=0;try{FaceFile.validate(bad);throw new AssertionError();}catch(IOException expected){}
  byte[] req=VelaSession.prepare("120930123101",100);ok(VelaSession.number(req,1,-1)==4&&VelaSession.number(req,2,-1)==4);byte[] sub=VelaAuth.field(VelaAuth.field(req,6),6);ok(VelaSession.number(sub,2,-1)==100);
  System.out.println("PASS: independent CCM vector, mass length/CRC, native face validation, watchface prepare message");
 }
}

