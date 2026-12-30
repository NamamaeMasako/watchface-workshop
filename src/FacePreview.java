package com.watchfacebridge.preview;
import java.io.*;
final class FacePreview {
 static int[] decode(byte[] f)throws IOException{
  FaceFile.validate(f);int o=FaceFile.u32(f,32)+20;byte[] raw=new byte[1024+122*310];int j=0;
  while(o<f.length){int op=f[o++]&255,n=op&127;if(n==0||n>raw.length-j)throw new IOException("Invalid preview run");int take=(op&128)!=0?n:1;if(take>f.length-o)throw new IOException("Truncated preview");if(take==n)System.arraycopy(f,o,raw,j,n);else java.util.Arrays.fill(raw,j,j+n,f[o]);o+=take;j+=n;}
  if(j!=raw.length)throw new IOException("Invalid preview size");int[] pix=new int[122*310];for(int i=0;i<pix.length;i++){int p=4*(raw[1024+i]&255);pix[i]=((raw[p+3]&255)<<24)|((raw[p+2]&255)<<16)|((raw[p+1]&255)<<8)|(raw[p]&255);}return pix;
 }
}
