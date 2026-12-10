package com.bilgepanter.deutschnivo.preview;
final class AuroraPaletteTest {
 public static void main(String[] args){
  for(String cat:new String[]{"TestDaF & bağlaçlar","Grafik & istatistik","HAWK kelime defteri"}){
   int[] c=AuroraPalette.colors(cat);
   assert AuroraPalette.contrast(c[0],0xfff8fafc)>=4.5;
   assert AuroraPalette.contrast(c[0],0xffe1eaf5)>=4.5;
   assert AuroraPalette.contrast(c[1],0xff142235)>=4.5;
   assert AuroraPalette.contrast(c[1],0xff3d4d62)>=4.5;
  }
  for(int c:new int[]{0xfff4b899,0xfff9dc88,0xff69ddb0,0xffa9c9ff,0xfff9bb19})assert AuroraPalette.contrast(c,0xff142235)>=4.5;
  assert AuroraPalette.contrast(0xfff5f2ea,0xff536078)>=4.5;
  assert AuroraPalette.contrast(0xff111925,0xffbac6d9)>=4.5;
  java.util.HashSet<Integer> unique=new java.util.HashSet<>();
  for(int i=0;i<7;i++){
   int[] c=AuroraPalette.cardColors(i,820);unique.add(c[0]);
   assert AuroraPalette.contrast(c[0],0xfff8fafc)>=4.5;
   assert AuroraPalette.contrast(c[0],0xffe1eaf5)>=4.5;
   assert AuroraPalette.contrast(c[1],0xff142235)>=4.5;
   assert AuroraPalette.contrast(c[1],0xff536078)>=4.5;
   assert AuroraPalette.contrast(c[2],0xff111925)>=4.5;
   assert java.util.Arrays.equals(c,AuroraPalette.cardColors(i+7,820));
  }
  assert unique.size()==7;
  for(int i=0;i<820;i++)assert AuroraPalette.cardColors(i,820)[0]!=AuroraPalette.cardColors((i+1)%820,820)[0];
  System.out.println("Aurora category and seven-card cycle contrast and wrap checks passed.");
 }
}
