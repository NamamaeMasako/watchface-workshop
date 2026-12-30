package com.watchfacebridge.preview;
import java.io.*;import java.nio.file.*;import java.util.*;import java.lang.reflect.*;
public class ImportTest{
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{
  Class<?> c=FaceHistory.class;Method imp;
  try{imp=c.getDeclaredMethod("saveImported",byte[].class,String.class,long.class);}catch(NoSuchMethodException e){throw new AssertionError("Missing local collection method");}
  File dir=Files.createTempDirectory("watchface-import-test").toFile();FaceHistory h=new FaceHistory(dir);byte[] a=Files.readAllBytes(Paths.get(args[0]));String k=(String)imp.invoke(h,a,"收藏",1000L);Object e=h.list().get(0);Field verified=e.getClass().getDeclaredField("verified");ok(!verified.getBoolean(e),"import must not claim upload");h.saveVerified(a,"已上傳",2000);e=h.list().get(0);ok(verified.getBoolean(e),"verified upgrade");imp.invoke(h,a,"收藏",3000L);ok(verified.getBoolean(h.list().get(0)),"no downgrade");ok(h.list().size()==1&&Arrays.equals(h.read(k),a),"dedup and exact data");
  System.out.println("PASS: collection provenance, confirmed upgrade, no downgrade");
 }
}
