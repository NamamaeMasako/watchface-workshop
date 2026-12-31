# Band 7 detection test v0.5.2 (not yet transfer-compatible)
APK SHA256: 88C6DC449CDC900653F1B037EE719B0661AFFAB26772AFCFE4702DAB49AA568C
Test target: Xiaomi Smart Band 7 standard, firmware 2.2.1.1, Zepp Life 6.17.1.
1. Keep Zepp Life installed and paired. Install the signed v0.5.2 test APK over v0.5.1 if already installed. No developer settings required.
2. Open Watchface Workshop. Grant Nearby Devices permission when prompted. Tap Find paired device; look for Band 7 in the device selector. If absent, tap Scan nearby bands (read-only) and wait 8 seconds.
3. Report the exact displayed device name, the status label (bonded / system BLE connected / nearby / absent), and Android major version. Mask the address tail in any screenshot if wanted; never send account info, health data, full Bluetooth address or logs/keys.
4. Band 7 must show detection-only. Auth ZIP, connection test and install remain disabled. Do not unpair, change firmware, stop Zepp Life, or upload a Band 9 .face.
5. Band 9 regression: confirm existing paired Band 9 appears, existing collection still present, no watchface transferred; installation remains gated by authorized local ZIP.
Offline suite: six successful test entry points; APK built and v2/v3 verified, same signing certificate as v0.5.1. Actual Band 7 display and Pixel 10 runtime still require hardware tests. Android <12 uses system device list only.