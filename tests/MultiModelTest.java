package com.watchfacebridge.preview;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
public class MultiModelTest {
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 static void fail(IO action,String detail)throws Exception {try {action.run();throw new AssertionError(detail);}catch(IOException expected){}}
 interface IO {void run()throws Exception;}
 static byte[] fixture(String name)throws IOException{return Files.readAllBytes(Paths.get("fixtures/multimodel",name));}
 public static void main(String[]args)throws Exception{
   for(int i=7;i<=11;i++){String n="Xiaomi Smart Band "+i+" A1B2";ok(BandDevices.identify(n).name().equals("BAND"+i),"model "+n);}
   for(String n:new String[]{"Xiaomi Smart Band 7 Pro","Band 8 Active","Band 10 Pro","Band 11 Active","Band 111","Mi Band 9 Pro"})ok(BandDevices.identify(n)==BandDevices.Model.UNKNOWN,"wrong variant "+n);
   byte[] f7=fixture("band7.bin"),f8=fixture("band8.face"),f9=Files.readAllBytes(Paths.get("fixtures/space-orbit.face")),f10=fixture("band10.face"),f11=fixture("band11.face");
   MultiFace.Info[] metas=new MultiFace.Info[5];byte[][] fixtures={f7,f8,f9,f10,f11};String[] kinds={"BAND7_ZEPP","BAND8_STATIC","BAND9_LUA","BAND10_11_LUA","BAND10_11_LUA"};
   for(int i=0;i<5;i++){
    MultiFace.Info info=MultiFace.inspect(fixtures[i]);metas[i]=info;ok(info.kind.toString().equals(kinds[i]),"format "+(i+7));
    int w=info.width,h=info.height;ok(w==(i==0?128:i<=2?122:212)&&h==(i==0?327:i<=2?310:520),"preview dims "+(i+7));
    ok(info.pixels.length==w*h,"preview decoded "+(i+7));
    for(int model=7;model<=11;model++){
     BandDevices.Model m=BandDevices.Model.valueOf("BAND"+model);
     ok(info.matches(m)==(model==i+7||(i>=3&&model>=10)),"candidate matching "+(i+7)+"->"+model);
     ok(info.writable(m)==(i==2&&model==9),"exact write gating "+(i+7)+"->"+model);
    }
    ok(!info.writable(BandDevices.Model.UNKNOWN),"no unknown write");
   }
   for(byte[] f:fixtures){byte[] trunc=Arrays.copyOf(f,f.length-40);fail(()->MultiFace.inspect(trunc),"truncated package must fail");}
   byte[] bad8=f8.clone();bad8[0]=0;fail(()->MultiFace.inspect(bad8),"bad magic");
   byte[] wide=f10.clone();wide[5]=12;fail(()->MultiFace.inspect(wide),"wrong wide ID width");
   ByteArrayOutputStream tmp=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(tmp)){z.putNextEntry(new ZipEntry("../escape"));byte[] noise=new byte[400];new Random(123).nextBytes(noise);z.write(noise);z.closeEntry();}
   byte[] unsafe=tmp.toByteArray();fail(()->MultiFace.inspect(unsafe),"unsafe archive");
   FaceHistory history=new FaceHistory(Files.createTempDirectory("multi-history").toFile());
   for(int i=0;i<5;i++){String k=history.saveImported(fixtures[i],"fixture "+(i+7),100+i);ok(Arrays.equals(history.read(k),fixtures[i]),"history "+i);if(i!=2){final byte[] b=fixtures[i];fail(()->history.saveVerified(b,"forbidden",500),"non-band9 verified");}}
   ok(history.list().size()==5,"all formats in history");
   for(byte[] f:new byte[][]{f7,f8,f10,f11})fail(()->FaceFile.validate(f),"non-band9 transfer parser must still reject");
   System.out.println("PASS: all five models, format families, preview, history, hard Band9 transfer boundary");
 }
}
