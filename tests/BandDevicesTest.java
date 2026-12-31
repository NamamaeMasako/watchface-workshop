package com.watchfacebridge.preview;
public final class BandDevicesTest {
 static void eq(Object want,Object got,String detail){if(!want.equals(got))throw new AssertionError(detail+": "+got);}
 public static void main(String[] args){
  eq(BandDevices.Model.BAND7,BandDevices.identify("Xiaomi Smart Band 7"),"Band 7 standard");
  eq(BandDevices.Model.BAND7,BandDevices.identify("Mi Smart Band 7"),"Mi Smart Band 7");
  eq(BandDevices.Model.BAND7,BandDevices.identify("Mi Band 7"),"Mi Band 7");
  eq(BandDevices.Model.BAND9,BandDevices.identify("Xiaomi Smart Band 9"),"Band 9 standard");
  eq(BandDevices.Model.BAND9,BandDevices.identify("Xiaomi Smart Band 9 NFC"),"Band 9 NFC");
  eq(BandDevices.Model.BAND9,BandDevices.identify("Xiaomi Smart Band 9 A1B2"),"Band9 Bluetooth suffix");
  eq(BandDevices.Model.BAND9,BandDevices.identify("Xiaomi Smart Band 9 NFC A1B2"),"Band9 NFC Bluetooth suffix");
  eq(BandDevices.Model.BAND7,BandDevices.identify("Mi Band 7 1234"),"Band7 Bluetooth suffix");
  eq(BandDevices.Model.UNKNOWN,BandDevices.identify("Xiaomi Smart Band 7 Pro A1B2"),"unsupported Pro suffix");
  eq(BandDevices.Model.UNKNOWN,BandDevices.identify("Xiaomi Smart Band 9 Active A1B2"),"unsupported Active suffix");
  eq(BandDevices.Model.UNKNOWN,BandDevices.identify("Band 90 A1B2"),"unsupported family suffix");
  for(String name:new String[]{null,"Band 7 Pro","Xiaomi Smart Band 7 NFC","Xiaomi Smart Band 9 Pro","Xiaomi Smart Band 9 Active","Miband 90","Xiaomi Smart Band 8","Mi Band 70","Headphones Band9"})eq(BandDevices.Model.UNKNOWN,BandDevices.identify(name),"unsupported "+name);
  eq(false,BandDevices.canUseBand9(BandDevices.Model.BAND7,true),"no Band9 transfer to Band7");
  eq(false,BandDevices.canUseBand9(BandDevices.Model.BAND9,false),"no scan-only Band9 transfer");
  eq(false,BandDevices.authorized(BandDevices.Model.BAND9,true,"AA","BB"),"no stale auth");
  eq(true,BandDevices.authorized(BandDevices.Model.BAND9,true,"AA","AA"),"matched authorization");
  BandDevices.Roster roster=new BandDevices.Roster();
  eq(true,roster.observe("AA","Mi Smart Band 7",BandDevices.NEARBY),"nearby candidate");
  eq(true,roster.observe("AA","Xiaomi Smart Band 7",BandDevices.CONNECTED),"merge connected");
  eq(1,roster.entries().size(),"deduplicate same address");
  eq(BandDevices.NEARBY|BandDevices.CONNECTED,roster.entries().get(0).sources,"source labels");
  eq(false,roster.observe("AA","Xiaomi Smart Band 9",BandDevices.BONDED),"conflicting model");
  eq(false,roster.observe("BB",null,BandDevices.NEARBY),"unknown ignored");
  eq(true,roster.observe("CC","Xiaomi Smart Band 9",BandDevices.BONDED),"known Band9");
  eq(2,roster.entries().size(),"both families retained");
  System.out.println("PASS: Band 7 discovery-only, Band 9 eligibility, model rejection and per-target authorization");
 }
}