package com.watchfacebridge.preview;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.regex.*;import java.util.zip.*;
final class LogKey {
 private static final long LIMIT=160L*1024*1024;
 private static final Pattern KEY=Pattern.compile("(?i)\\bencryptKey[\\s\\x22\\x27=:]{1,12}(?:0x)?([0-9a-f]{32})(?![0-9a-f])");
 private static final Pattern MAC=Pattern.compile("(?i)(?<![0-9a-f])[0-9a-f]{2}(?:[:_-][0-9a-f]{2}){5}(?![0-9a-f])");
 static String normalize(String s){return s.replaceAll("[:_-]","").toLowerCase(Locale.ROOT);}
 static byte[] find(InputStream input,String address)throws IOException{
  if(input==null||address==null||!normalize(address).matches("[0-9a-f]{12}"))throw new IOException("invalid device selection");
  String target=normalize(address);Set<String> found=new HashSet<>();long total=0;int entries=0;
  try(ZipInputStream zip=new ZipInputStream(input)){
   for(ZipEntry e;(e=zip.getNextEntry())!=null;zip.closeEntry()){
    if(++entries>250)throw new IOException("archive entry limit");
    if(e.isDirectory()||!e.getName().toLowerCase(Locale.ROOT).endsWith(".log")){continue;}
    ArrayDeque<String> window=new ArrayDeque<>();BufferedReader r=new BufferedReader(new InputStreamReader(zip,StandardCharsets.UTF_8));
    String line;boolean first=true;
    while((line=r.readLine())!=null){
     total+=line.length()+1L;if(total>LIMIT||line.length()>1000000)throw new IOException("archive size limit");
     window.addLast(line);if(window.size()>=7){if(first){for(int j=0;j<3;j++)analyze(window,j,target,found);first=false;}analyze(window,3,target,found);window.removeFirst();}
    }
    // Handle end of entry without reading through a different file's context.
    for(int i=0;i<window.size();i++)analyze(window,i,target,found);
   }
  }
  if(found.size()!=1)return null;return VelaAuth.hex(found.iterator().next());
 }
 private static void analyze(ArrayDeque<String> buf,int center,String target,Set<String> out){
  String[] lines=buf.toArray(new String[0]);String s=lines[center];Matcher k=KEY.matcher(s);if(!k.find())return;
  String value=k.group(1).toLowerCase(Locale.ROOT);if(value.matches("0{32}"))return;
  boolean own=false,other=false,masked=false; String tail=target.substring(8);Pattern suffix=Pattern.compile("(?i)(?<![0-9a-f])"+tail.substring(0,2)+"[:_-]?"+tail.substring(2)+"(?![0-9a-f])");
  for(int i=Math.max(0,center-3);i<=Math.min(lines.length-1,center+3);i++){
   Matcher m=MAC.matcher(lines[i]);
   while(m.find()){if(normalize(m.group()).equals(target))own=true;else other=true;}
   if(lines[i].toLowerCase(Locale.ROOT).contains(target))own=true; if(i!=center && suffix.matcher(lines[i]).find() && lines[i].toLowerCase(Locale.ROOT).matches(".*(?:device|mac|address|model|band|wear|bluetooth|ble|spp).*") && !KEY.matcher(lines[i]).find())masked=true;
  }
  // Ambiguous multiple-device contexts must not choose a key.
  if((own||masked)&&!other)out.add(value);
 }
}

