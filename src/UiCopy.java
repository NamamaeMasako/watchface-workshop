package com.watchfacebridge.preview;
final class UiCopy {
 static String status(String s){
  if(s.equals("HISTORY SAVED"))return "安裝成功！已加入我的錶面，請恢復小米健康同步。";if(s.equals("HISTORY SAVE FAILED"))return "手環安裝成功，但手機錶面庫保存失敗。";if(s.equals("HISTORY APPLIED"))return "已確認手環套用舊錶面，未重複傳輸。";if(s.equals("HISTORY APPLY UNCONFIRMED"))return "未能確認已切換到舊錶面，請查看手環。";if(s.startsWith("Stopped at ACTIVATE"))return "未確認切換成功，請查看手環。";if(s.contains("Face ID already installed"))return "手環已有相同編號的錶面；請從我的錶面選用已知舊款，或為新款使用不同編號。";if(s.startsWith("Sending "))return "正在傳輸錶面："+s.substring(8);
  if(s.startsWith("PASS: new watchface ID verified"))return "安裝成功！已在手環錶面清單確認新錶面。手環將自動套用，請恢復小米健康連線。";
  if(s.startsWith("PASS: authenticated encrypted session"))return "藍牙連線與認證成功，已讀取手環錶面清單。";
  if(s.startsWith("Opening secure"))return "正在建立安全藍牙連線…";
  if(s.startsWith("Checking ZIP"))return "正在本機確認授權檔案…";
  if(s.startsWith("No unique"))return "找不到與所選手環相符的授權資料，請重新匯出紀錄。";
  if(s.startsWith("Transfer acknowledged"))return "已傳輸，但尚未確認手環收到錶面；請勿重複安裝，先查看手環清單。";
  if(s.startsWith("Stopped at RFCOMM"))return "藍牙連線失敗。請暫停小米健康、等候約 15 秒後再試。";
  if(s.startsWith("Stopped at AUTH"))return "手環認證失敗，請確認授權檔案及手環。";
  if(s.startsWith("Stopped at LIST"))return "無法讀取手環錶面清單，請重新連線。";
  if(s.startsWith("Stopped at INSTALL"))return "錶面安裝未確認，請先查看手環清單及可用空間。";
  if(s.startsWith("Stopped at"))return "操作未完成，請檢查所選檔案或連線。";
  if(s.startsWith("Select a paired"))return "請先選擇已配對的 Band 9。";
  return "正在處理手環資料，請稍候…";
 }
}

