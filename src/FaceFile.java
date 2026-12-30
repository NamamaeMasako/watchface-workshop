package com.watchfacebridge.preview;
import java.io.*;import java.nio.*;import java.nio.charset.StandardCharsets;import java.util.*;
final class FaceFile{
 static final int MAX=8*1024*1024;
 static int u32(byte[] b,int o)throws IOException{if(o<0||o+4>b.length)throw new IOException("header bounds");long x=ByteBuffer.wrap(b,o,4).order(ByteOrder.LITTLE_ENDIAN).getInt()&0xffffffffL;if(x>Integer.MAX_VALUE)throw new IOException("header value");return(int)x;}
 static byte[] read(InputStream in)throws IOException{if(in==null)throw new IOException("file missing");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>MAX)throw new IOException("8 MB limit");out.write(b,0,n);}byte[] f=out.toByteArray();validate(f);return f;}
 static String validate(byte[] f)throws IOException{
  if(f==null||f.length<300||f.length>MAX||f[0]!=0x5a||(f[1]&255)!=0xa5||f[2]!=0x34||f[3]!=0x12||u32(f,16)!=0x800||f[28]!=1)throw new IOException("Not supported Band9 Lua face");
  String id=new String(f,40,12,StandardCharsets.US_ASCII);if(!id.matches("[0-9]{12}"))throw new IOException("Invalid face ID");
  int pv=u32(f,32),count=u32(f,0xd8),table=u32(f,0xdc);
  if(count<1||count>500||table!=0x110||pv!=u32(f,0xac)||pv+20>f.length||u32(f,pv)!=0x410)throw new IOException("Invalid native resource table");
  int w=(f[pv+4]&255)|((f[pv+5]&255)<<8),h=(f[pv+6]&255)|((f[pv+7]&255)<<8);
  if(w!=122||h!=310||u32(f,pv+8)!=f.length-pv-12||u32(f,pv+12)!=0x5aa521e0||u32(f,pv+16)!=((1024+w*h)<<4|1))throw new IOException("Not Band 9 preview");
  int props=table+16*count,cursor=props+16,entry=u32(f,props);if(cursor>=pv)throw new IOException("invalid entries");
  boolean main=false;Set<String> names=new HashSet<>();
  for(int i=0;i<count;i++){
   int d=table+16*i,ix=u32(f,d),off=u32(f,d+8),len=u32(f,d+12);
   if(ix!=0x05000000+i||u32(f,d+4)!=0||off!=cursor||len<21||len>pv-off)throw new IOException("resource bounds");
   int tag=ByteBuffer.wrap(f,off,4).order(ByteOrder.LITTLE_ENDIAN).getInt(),nl=tag>>>24,n=tag&0xffffff;
   if(nl<1||len!=20+nl+n)throw new IOException("resource length");
   String name=new String(f,off+20,nl,StandardCharsets.US_ASCII);
   if(!name.matches("lua/(?:[a-zA-Z0-9_-]+\\.png|main\\.lua)")||!names.add(name))throw new IOException("resource name");
   if(ix==entry&&name.equals("lua/main.lua"))main=true;
   cursor=off+len+(-len&3);
  }
  if(!main||cursor!=pv)throw new IOException("invalid main resource");return id;
 }
}
