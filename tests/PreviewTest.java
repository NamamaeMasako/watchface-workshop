package com.watchfacebridge.preview;
import java.io.*;import java.nio.file.*;import java.lang.reflect.*;
public class PreviewTest {
 static void ok(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[] a)throws Exception {
  Class<?> c;try{c=Class.forName("com.watchfacebridge.preview.FacePreview");}catch(ClassNotFoundException e){throw new AssertionError("Preview decoder not implemented");}
  Method m=c.getDeclaredMethod("decode",byte[].class);
  for(String p:a){byte[] f=Files.readAllBytes(Paths.get(p)); int[] pix=(int[])m.invoke(null,(Object)f);ok(pix.length==122*310,"dimensions");int unique=0;for(int i=1;i<pix.length;i++){if(pix[i]!=pix[i-1])unique++;ok((pix[i]>>>24)==255,"opaque");}ok(unique>100,"nonempty preview");byte[] bad=f.clone();int off=FaceFile.u32(bad,32)+20;bad[off]=0;try{m.invoke(null,(Object)bad);throw new AssertionError("zero run accepted");}catch(InvocationTargetException e){ok(e.getCause() instanceof IOException,"invalid preview rejected");}}
  Class<?> ui=Class.forName("com.watchfacebridge.preview.UiCopy");
  Method status=ui.getDeclaredMethod("status",String.class);ok(((String)status.invoke(null,"Sending 21%")).contains("21%"),"progress localized");ok(!((String)status.invoke(null,"PASS: new watchface ID verified in list. Current face left unchanged.")).contains("不變"),"must not falsely promise previous face");
  System.out.println("PASS: real previews, malformed RLE rejection, truthful UI status");
 }
}
