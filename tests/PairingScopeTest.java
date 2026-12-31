package com.watchfacebridge.preview;
public final class PairingScopeTest {
 static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
 public static void main(String[] args){
  PairingScope s=new PairingScope();
  check(!s.permits("A"),"initial selection blocked");
  s.selectApp(PairingScope.MI_FITNESS);
  check(!s.permits(null),"no selected device blocked");
  check(s.selectDevice("A"),"new device resets selection");
  check(!s.permits("A"),"require per-device confirmation");
  s.selectApp(PairingScope.OTHER);
  check(!s.permits("A"),"Zepp Life/Zepp/other blocked");
  s.selectApp(PairingScope.MI_FITNESS);
  check(s.permits("A"),"self-confirmed Mi Fitness allowed");
  check(!s.permits("B"),"wrong target blocked");
  check(!s.selectDevice("A")&&s.permits("A"),"same device retains confirmation");
  check(s.selectDevice("B")&&!s.permits("B"),"switch device clears scope");
  s.selectApp(PairingScope.MI_FITNESS);
  check(s.permits("B"),"new device explicitly confirmed");
  s.selectApp(PairingScope.UNSET);
  check(!s.permits("B"),"clearing choice blocks");
  s.selectApp(99);
  check(!s.permits("B"),"unknown app blocked");
  s.selectDevice(null);
  check(!s.permits(null),"no target blocked");
  System.out.println("PairingScopeTest PASS");
 }
}