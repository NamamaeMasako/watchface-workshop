package com.watchfacebridge.preview;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.zip.*;

// Read-only local parsing. The original FaceFile/FacePreview remain the only Band9 transfer gate.
final class MultiFace {
 enum Kind { BAND7_ZEPP, BAND8_STATIC, BAND9_LUA, BAND10_11_LUA }
 static final class Info {
  final Kind kind;final String id;final int width,height;final int[] pixels;
  Info(Kind k,String i,int w,int h,int[] p){kind=k;id=i;width=w;height=h;pixels=p;}
  String label(){switch(kind){case BAND7_ZEPP:return "Band 7 Zepp OS";case BAND8_STATIC:return "Band 8 類型靜態錶面";case BAND9_LUA:return "Band 9 Lua";default:return "Band 10／11 類型 Lua";}}
  boolean matches(BandDevices.Model m){return (kind==Kind.BAND7_ZEPP&&m==BandDevices.Model.BAND7)||(kind==Kind.BAND8_STATIC&&m==BandDevices.Model.BAND8)||(kind==Kind.BAND9_LUA&&m==BandDevices.Model.BAND9)||(kind==Kind.BAND10_11_LUA&&(m==BandDevices.Model.BAND10||m==BandDevices.Model.BAND11));}
  boolean writable(BandDevices.Model m){return kind==Kind.BAND9_LUA&&m==BandDevices.Model.BAND9;}
 }
 static void need(boolean v,String s)throws IOException{if(!v)throw new IOException(s);}
 static byte[] read(InputStream in)throws IOException{
  need(in!=null,"Missing file");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
  while((n=in.read(buf))!=-1){need(out.size()+n<=FaceFile.MAX,"8 MB limit");out.write(buf,0,n);}return out.toByteArray();
 }
 static int u16(byte[] b,int p)throws IOException{need(p>=0&&p<=b.length-2,"bounds");return(b[p]&255)|((b[p+1]&255)<<8);}
 static int u32(byte[] b,int p)throws IOException{return FaceFile.u32(b,p);}
 static long unsigned32(byte[] b,int p)throws IOException{need(p>=0&&p<=b.length-4,"bounds");return (b[p]&255L)|((b[p+1]&255L)<<8)|((b[p+2]&255L)<<16)|((b[p+3]&255L)<<24);}
 static String id(byte[] f,int width)throws IOException{String s=new String(f,40,width,StandardCharsets.US_ASCII);int zero=s.indexOf(0);if(zero>=0)s=s.substring(0,zero);need(s.matches("[0-9]{9,12}"),"invalid native ID");return s;}
 static Info inspect(byte[] f)throws IOException{
  need(f!=null&&f.length>=300&&f.length<=FaceFile.MAX,"invalid file size");
  if(f[0]=='P'&&f[1]=='K'&&f[2]==3&&f[3]==4)return zepp(f);
  need(f[0]==0x5a&&(f[1]&255)==0xa5&&f[2]==0x34&&f[3]==0x12&&u32(f,16)==0x800&&u16(f,28)==1,"unsupported native file");
  int pv=u32(f,32);need(pv>=256&&pv<=f.length-12,"preview bounds");
  int code=u32(f,pv),w=u16(f,pv+4),h=u16(f,pv+6),len=u32(f,pv+8);
  need(len==f.length-pv-12,"preview length");
  if(code==0x410&&w==122&&h==310){
   String id=FaceFile.validate(f);return new Info(Kind.BAND9_LUA,id,w,h,FacePreview.decode(f));
  }
  if(code==0x403&&w==122&&h==310)return static8(f,pv,w,h);
  if(code==0&&w==212&&h==520&&len==w*h*4)return wide(f,pv,w,h);
  throw new IOException("Unknown target preview");
 }
 // Strict subset of the Band8 native static profile produced by the skill: RGB565 RLE + static descriptor table.
 static Info static8(byte[] f,int pv,int w,int h)throws IOException{
  String id=id(f,12);need(u32(f,0xac)==pv&&u32(f,0xa8)==0x02000000,"static header");
  int end=u32(f,0xfc),cursor=256,total=0;need(end>=272&&end<=pv&&(end-256)%16==0,"static table bounds");
  for(int q=0xb0;q<=0xf8;q+=8){
   int count=u32(f,q),start=u32(f,q+4);need(count<=500&&start==cursor&&16L*count<=end-cursor,"static descriptor section");
   cursor+=16*count;total+=count;
  }
  need(cursor==end&&total>0&&u32(f,0xd8)==0,"not static profile");
  List<int[]> payloads=new ArrayList<>();
  for(int q=256;q<end;q+=16){
   int p=u32(f,q+8),n=u32(f,q+12);need(p>=end&&p<=pv&&n>0&&n<=pv-p,"static payload bounds");payloads.add(new int[]{p,n});
  }
  payloads.sort((a,b)->Integer.compare(a[0],b[0]));int prev=end;
  for(int[] r:payloads){need(r[0]>=prev,"overlapping static records");prev=r[0]+r[1];}
  need(pv+20<=f.length&&u32(f,pv+12)==0x5aa521e0&&u32(f,pv+16)==((w*h*2)<<4|2),"RGB565 RLE header");
  int[] pix=new int[w*h];int p=pv+20,j=0;
  while(p<f.length){int op=f[p++]&255,n=op&127;boolean literal=(op&128)!=0;int take=literal?n:1;need(n>0&&n<=pix.length-j&&2*take<=f.length-p,"RGB565 RLE bounds");
   if(literal){for(int i=0;i<n;i++)pix[j++]=rgb565(u16(f,p+2*i));}else {int color=rgb565(u16(f,p));Arrays.fill(pix,j,j+n,color);j+=n;}p+=2*take;
  }
  need(j==pix.length,"RGB565 decoded size");return new Info(Kind.BAND8_STATIC,id,w,h,pix);
 }
 static int rgb565(int v){int r=(v>>11)&31,g=(v>>5)&63,b=v&31;return 0xff000000|((r*255/31)<<16)|((g*255/63)<<8)|(b*255/31);}
 // No AOD/wide-only Lua starter. 10 and 11 share the binary profile; do not infer which exact target from bytes.
 static Info wide(byte[] f,int pv,int w,int h)throws IOException{
  String id=id(f,10);need(id.length()==10&&f[5]==10&&u32(f,0xac)==pv,"wide header");
  int n=u32(f,216),idx=u32(f,220);need(n>=2&&n<=500&&idx==272&&idx+16L*n+16<=pv,"wide index");
  int desc=idx+16*n,cur=desc+16;need(u32(f,desc)==0x05000000+n-1&&u32(f,desc+4)==0&&u32(f,desc+8)==0&&u32(f,desc+12)==0,"wide descriptor");
  Set<String> names=new HashSet<>();
  for(int i=0;i<n;i++){
   int q=idx+i*16,start=u32(f,q+8),l=u32(f,q+12);need(u32(f,q)==0x05000000+i&&u32(f,q+4)==0&&start==cur&&l>=21&&l<=pv-start,"wide resource bounds");
   long k=unsigned32(f,start);int length=(int)(k&0xffffff),nl=(int)(k>>>24);need(nl>0&&l==20+nl+length,"wide resource length");
   String name=new String(f,start+20,nl,StandardCharsets.US_ASCII);need(name.matches("lua/(?:[a-zA-Z0-9_-]+\\.(?:png|jpg)|main\\.lua)")&&names.add(name),"wide resource name");
   cur=start+l+(-l&3);
  }
  need(cur==pv&&names.contains("lua/main.lua"),"wide layout");
  int[] pix=new int[w*h];for(int i=0,p=pv+12;i<pix.length;i++,p+=4)pix[i]=bgra(f,p);
  return new Info(Kind.BAND10_11_LUA,id,w,h,pix);
 }
 static int bgra(byte[] data,int p){return((data[p+3]&255)<<24)|((data[p+2]&255)<<16)|((data[p+1]&255)<<8)|(data[p]&255);}
 // Bounded ZIP parser: do not extract paths, execute JS, or follow links.
 static Info zepp(byte[] f)throws IOException{
  need(f.length>=22,"ZIP size");int e=-1;for(int p=f.length-22;p>=Math.max(0,f.length-65557);p--){if(f[p]=='P'&&f[p+1]=='K'&&f[p+2]==5&&f[p+3]==6&&p+22+u16(f,p+20)==f.length){e=p;break;}}
  need(e>=0&&u16(f,e+4)==0&&u16(f,e+6)==0&&u16(f,e+8)==u16(f,e+10),"missing or split ZIP directory");
  int count=u16(f,e+10);need(count>0&&count<=512&&u32(f,e+12)+ (long)u32(f,e+16)==e,"ZIP directory bounds");
  Map<String,byte[]> files=new HashMap<>();int total=0;
  try(ZipInputStream zin=new ZipInputStream(new ByteArrayInputStream(f))){
   ZipEntry ent;byte[] buf=new byte[8192];while((ent=zin.getNextEntry())!=null){
    String name=ent.getName();need(name.length()<=180&&name.matches("[A-Za-z0-9_.\\-/]+")&&!name.startsWith("/")&&!name.contains("..")&&!name.contains("//")&&!files.containsKey(name)&&files.size()<512,"unsafe ZIP entry");
    ByteArrayOutputStream out=new ByteArrayOutputStream();int n;
    while((n=zin.read(buf))!=-1){need(total+n<=32*1024*1024&&out.size()+n<=4*1024*1024,"ZIP expansion limit");out.write(buf,0,n);total+=n;}
    files.put(name,out.toByteArray());zin.closeEntry();
   }
  }
  need(files.size()==count,"ZIP entry count mismatch");byte[] config=files.get("app.json");need(config!=null&&config.length<=65536&&files.containsKey("watchface/index.js"),"missing Zepp manifest/entry");
  Object raw=new Json(new String(config,StandardCharsets.UTF_8)).parse();
  need(raw instanceof Map,"manifest object");Map<?,?> root=(Map<?,?>)raw;
  need(root.get("app") instanceof Map&&root.get("platforms") instanceof List&&root.get("module") instanceof Map,"manifest schema");
  Map<?,?> app=(Map<?,?>)root.get("app");
  need("watchface".equals(app.get("appType"))&&app.get("appId") instanceof Long,"not a watchface");
  long appId=(Long)app.get("appId");need(appId>0&&appId<=Integer.MAX_VALUE,"Zepp ID");
  boolean target=false;for(Object p:(List<?>)root.get("platforms"))if(p instanceof Map&&Long.valueOf(260).equals(((Map<?,?>)p).get("deviceSource")))target=true;
  need(target,"not Band 7 standard device source");need(Long.valueOf(192).equals(root.get("designWidth")),"Zepp design width");
  Object mod=((Map<?,?>)root.get("module")).get("watchface");need(mod instanceof Map&&"watchface/index".equals(((Map<?,?>)mod).get("path")),"Zepp entry path");
  Object icon=app.get("icon");need(icon instanceof String,"missing icon");byte[] im=files.get("assets/"+icon);
  need(im!=null&&im.length>=64&&im[0]==46&&im[1]==0&&im[2]==2&&im[16]==32&&im[17]==32&&"SOMH".equals(new String(im,18,4,StandardCharsets.US_ASCII)),"unsupported Zepp preview encoding");
  int w=u16(im,12),h=u16(im,14);need(w==128&&h==327&&u16(im,22)==w&&im.length==64+w*h*4,"Zepp icon size");
  int[] pix=new int[w*h];for(int i=0;i<pix.length;i++)pix[i]=bgra(im,64+i*4);
  return new Info(Kind.BAND7_ZEPP,String.valueOf(appId),w,h,pix);
 }
 // Minimal strict JSON reader, bounded for untrusted manifest input; no evaluation.
 static final class Json {
  final String s;int p=0;Json(String s){this.s=s;}
  void ws(){while(p<s.length()&&Character.isWhitespace(s.charAt(p)))p++;}
  boolean take(char c){ws();if(p<s.length()&&s.charAt(p)==c){p++;return true;}return false;}
  void expect(char c)throws IOException{need(take(c),"manifest syntax");}
  Object parse()throws IOException{Object o=value(0);ws();need(p==s.length(),"trailing JSON");return o;}
  Object value(int depth)throws IOException{
   ws();need(depth<=16&&p<s.length(),"manifest depth");char c=s.charAt(p);
   if(c=='{'){p++;Map<String,Object> m=new LinkedHashMap<>();if(take('}'))return m;do{String k=string();expect(':');need(!m.containsKey(k),"duplicate manifest field");m.put(k,value(depth+1));need(m.size()<=512,"manifest fields");}while(take(','));expect('}');return m;}
   if(c=='['){p++;List<Object> a=new ArrayList<>();if(take(']'))return a;do{a.add(value(depth+1));need(a.size()<=512,"manifest array");}while(take(','));expect(']');return a;}
   if(c=='"')return string();
   if(s.startsWith("true",p)){p+=4;return Boolean.TRUE;}if(s.startsWith("false",p)){p+=5;return Boolean.FALSE;}if(s.startsWith("null",p)){p+=4;return null;}
   int a=p;if(c=='-')p++;while(p<s.length()&&Character.isDigit(s.charAt(p)))p++;need(p>a,"manifest number");
   try{return Long.valueOf(s.substring(a,p));}catch(NumberFormatException e){throw new IOException("manifest number",e);}
  }
  String string()throws IOException{
   expect('"');StringBuilder b=new StringBuilder();
   while(p<s.length()){char c=s.charAt(p++);if(c=='"')return b.toString();need(c>=32,"manifest string");if(c=='\\'){need(p<s.length(),"manifest escape");char e=s.charAt(p++);if(e=='u'){need(p+4<=s.length(),"unicode");try{c=(char)Integer.parseInt(s.substring(p,p+4),16);}catch(NumberFormatException ex){throw new IOException("unicode");}p+=4;}else{int j="\"\\/bfnrt".indexOf(e);need(j>=0,"escape");c=new char[]{'"','\\','/','\b','\f','\n','\r','\t'}[j];}}b.append(c);need(b.length()<=8192,"manifest string limit");}
   throw new IOException("unterminated string");
  }
 }
}
