# 錶面工坊 Watchface Workshop
Android 本機錶面安裝工具，搭配 [AI 錶面製作 Skill](https://github.com/NamamaeMasako/band9-watchface-skill) 使用，不需要 Notify、網路權限或開發者選項。

## 下載 Android 測試版
[**下載 v0.5.1 Beta APK**](https://github.com/NamamaeMasako/watchface-workshop/releases/download/v0.5.1-beta/WatchfaceWorkshop-v0.5.1.apk) · [版本說明、SHA256](https://github.com/NamamaeMasako/watchface-workshop/releases/tag/v0.5.1-beta)
這是預覽版，使用獨立的本機測試簽章；尚未上架應用程式商店。Android 8.0+ 手機可嘗試安裝；只實測 Pixel 10。從 GitHub 下載後由 Android 系統確認安裝。若系統要求允許該來源安裝，請核對下載來源，並由使用者本人決定。不要停用安全保護或強行繞過系統限制。
首次使用：官方 App 配對並匯出自己這台手環的官方紀錄；在錶面工坊本機選擇 ZIP，匯入 AI 製作的 .face，檢查預覽並確認安裝。傳輸前暫停小米健康的附近裝置連線，安裝後恢復。關閉 App 後可能需重新選擇授權紀錄。請勿將官方紀錄、授權金鑰或私人健康資料交給 AI、GitHub 或其他人。

## 給使用者的 AI 助手
先閱讀並依你的 AI 平台安裝／使用 [band9-watchface-skill](https://github.com/NamamaeMasako/band9-watchface-skill)（[SKILL.md](https://github.com/NamamaeMasako/band9-watchface-skill/blob/main/SKILL.md)）。
1. 先確認使用者的手環品牌、確切型號/代數、韌體及需求；目前僅 Band 9 NFC 2.3.98 已實機驗證。
2. 使用 Skill 的編譯器產生原生 .face、預覽與格式驗證；不要把 Band 9 格式套用到 Band 7 或其他尚未支援的手環。
3. 將 .face 交給錶面工坊 Android App。本 repo 安裝流程取代舊版 Skill 參考的 Notify 路徑，不需要 Notify 或 Android 偵錯。
4. 使用者自行完成官方配對、本機授權檔選擇及安裝確認。不要取得或轉傳私人授權金鑰、勿刷韌體或解除配對。
5. 請以真實手環顯示結果驗收，不能把離線編譯稱作實機成功。
## 目前版本 0.5.1 (測試版)
- 實機驗證：Xiaomi Smart Band 9 NFC，韌體 2.3.98；原生 Lua .face，192×490。
- Band 7 為下一優先研究對象（Zepp OS .bin），尚未支援。其他代數、Pro/Active 和韌體未驗證，請勿安裝。
- v0.3 的獨立藍牙認證、清單與 40 KB 錶面傳輸已在實體 Band 9 驗證，裝置自動套用。
- v0.4 繁中介面及原生縮圖，v0.5/0.5.1 本機錶面庫與收藏已驗證，成功傳輸後自動記錄尚待實機回歸。
- 不主動刪除、不刷韌體、不解除配對。請保留原廠健康 App；有連線衝突時於 Android 設定暫停其附近裝置連線、等候後安裝，再恢復原權限。
- 只在手機本機讀取使用者選定官方紀錄；不記錄、上傳或保存金鑰。收藏只在 App 私有資料目錄。

## 開發
Windows PowerShell、JDK 17、Android SDK Platform 34、Build Tools 37.0.0。設定 JAVA_HOME 和 ANDROID_HOME（或 ANDROID_SDK_ROOT），然後：
- pwsh -File test.ps1
- pwsh -File build.ps1
無簽章參數只生成未簽署 APK。需要簽署時提供自己的 keystore 和 alias，透過環境變數 WORKSHOP_KS_PASSWORD、WORKSHOP_KEY_PASSWORD，執行：
- pwsh -File build.ps1 -SigningKeystore C:\path\release.jks -KeyAlias myalias
不要提交 keystore 或密碼；保留相同簽章才能升級同套件。測試版套件名稱 com.watchfacebridge.preview，正式名稱與簽章另行定案。

本 repo 公開測試版原始碼，不含私人角色美術、手環授權紀錄、實際帳號資料或簽章金鑰。fixtures/space-orbit.face 是通用幾何測試素材，不是私人錶面。



