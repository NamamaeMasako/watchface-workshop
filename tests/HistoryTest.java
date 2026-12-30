package com.watchfacebridge.preview;
import java.io.*;import java.nio.file.*;import java.util.*;import java.lang.reflect.*;
public class HistoryTest{
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{
  Class<?> c;try{c=Class.forName("com.watchfacebridge.preview.FaceHistory");}catch(ClassNotFoundException e){throw new AssertionError("Missing history store");}
  File dir=Files.createTempDirectory("watchface-history-test").toFile();Object h=c.getDeclaredConstructor(File.class).newInstance(dir);
  Method list=c.getDeclaredMethod("list"),save=c.getDeclaredMethod("saveVerified",byte[].class,String.class,long.class),read=c.getDeclaredMethod("read",String.class);
  ok(((List<?>)list.invoke(h)).isEmpty(),"empty history");
  byte[] a=Files.readAllBytes(Paths.get(args[0])), b=Files.readAllBytes(Paths.get(args[1]));
  String key=(String)save.invoke(h,a,"Orbit.face",1000L);
  ok(key.matches("[0-9a-f]{64}"),"content key");
  save.invoke(h,a,"Orbit face duplicate.face",2000L);ok(((List<?>)list.invoke(h)).size()==1,"dedup");
  ok(Arrays.equals(a,(byte[])read.invoke(h,key)),"identical bytes");
  save.invoke(h,b,"Sleep.face",3000L);Object h2=c.getDeclaredConstructor(File.class).newInstance(dir);ok(((List<?>)list.invoke(h2)).size()==2,"restart persistence");
  byte[] bad=a.clone();bad[0]=0;try{save.invoke(h,bad,"bad.face",4000L);throw new AssertionError("invalid file recorded");}catch(InvocationTargetException e){ok(e.getCause() instanceof IOException,"invalid rejected");}
  ok(((List<?>)list.invoke(h)).size()==2,"invalid not added");
  try{read.invoke(h,"../outside");throw new AssertionError("unsafe path");}catch(InvocationTargetException e){ok(e.getCause() instanceof IOException,"unsafe key rejected");}
  System.out.println("PASS: history persistence, exact file, duplicate and malformed rejection");
 }
}
