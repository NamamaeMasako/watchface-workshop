package com.watchfacebridge.preview;
import java.util.Objects;
/** Self-declared existing companion app, scoped to the selected device for this session. Not proof of vendor authorization. */
final class PairingScope {
 static final int UNSET=0, MI_FITNESS=1, OTHER=2;
 private String device;
 private int app=UNSET;
 boolean selectDevice(String address){
  if(Objects.equals(device,address))return false;
  device=address;app=UNSET;return true;
 }
 void selectApp(int choice){app=device!=null&&choice==MI_FITNESS?MI_FITNESS:choice==OTHER?OTHER:UNSET;}
 boolean permits(String address){return app==MI_FITNESS&&address!=null&&Objects.equals(device,address);}
}