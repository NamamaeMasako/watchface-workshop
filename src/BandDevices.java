package com.watchfacebridge.preview;
import java.util.*;
final class BandDevices {
 enum Model { BAND7, BAND8, BAND9, BAND10, BAND11, UNKNOWN }
 static final int BONDED=1, CONNECTED=2, NEARBY=4;
 static Model identify(String name) {
  if(name==null)return Model.UNKNOWN;
  String low=name.toLowerCase(Locale.ROOT).replaceFirst("\\s+[0-9a-f]{4}$","").replaceAll("[\\s_-]+","");
  if(low.matches("(xiaomi|mi)?(smart)?band7"))return Model.BAND7;
  if(low.matches("(xiaomi|mi)?(smart)?band8"))return Model.BAND8;
  if(low.matches("(xiaomi|mi)?(smart)?band9(nfc)?"))return Model.BAND9;
  if(low.matches("(xiaomi|mi)?(smart)?band10"))return Model.BAND10;
  if(low.matches("(xiaomi|mi)?(smart)?band11"))return Model.BAND11;
  return Model.UNKNOWN;
 }
 static String label(Model m){return m==Model.UNKNOWN?"未知型號":m.name().replace("BAND","Band ");}
 static boolean canUseBand9(Model model, boolean bonded) {return model==Model.BAND9 && bonded;}
 static boolean authorized(Model model, boolean bonded, String selected, String verified) {return canUseBand9(model,bonded)&&selected!=null&&selected.equals(verified);}
 static final class Candidate {
  final String address,name;final Model model;final int sources;
  Candidate(String address,String name,Model model,int sources){this.address=address;this.name=name;this.model=model;this.sources=sources;}
  String stateLabel(){StringBuilder s=new StringBuilder();if((sources&BONDED)!=0)s.append("已配對");if((sources&CONNECTED)!=0){if(s.length()>0)s.append("／");s.append("系統 BLE 已連線");}if((sources&NEARBY)!=0){if(s.length()>0)s.append("／");s.append("附近");}return s.toString();}
 }
 static final class Roster {
  private final LinkedHashMap<String,Candidate> map=new LinkedHashMap<>();
  void clear(){map.clear();}
  boolean observe(String address,String name,int sources){
   Model m=identify(name);if(address==null||address.isEmpty()||m==Model.UNKNOWN||sources==0)return false;
   Candidate old=map.get(address);
   if(old!=null){if(old.model!=m)return false;map.put(address,new Candidate(address,old.name,m,old.sources|sources));}
   else map.put(address,new Candidate(address,name,m,sources));return true;
  }
  List<Candidate> entries(){return new ArrayList<>(map.values());}
 }
}
