# 錶面工坊 Watchface Workshop
Android 本機錶面安裝工具，搭配 [AI 錶面製作 Skill](https://github.com/NamamaeMasako/band9-watchface-skill) 使用，不需要 Notify、網路權限或開發者選項。

## 相容範圍
目前錶面安裝的支援與驗收範圍限於已使用官方 **小米運動健康（Mi Fitness）** 配對的裝置；不支援 Zepp Life／Zepp 配對路線，也不要求既有使用者為了測試解除配對或遷移健康資料。僅 Band 9 已有實機傳輸證據；即使同樣使用 Mi Fitness，其他代數仍須分別驗證授權與傳輸。

## v0.6.2 Mi Fitness 配對限定 Beta

**[下載 v0.6.2 Beta APK](https://github.com/NamamaeMasako/watchface-workshop/releases/download/v0.6.2-beta/WatchfaceWorkshop-v0.6.2-mifitness-beta.apk)**（新增既有配對 App 選擇，僅 Mi Fitness 開放後續授權和安裝；新版已完成 Pixel 10 UI 與既有收藏回歸測試，未重新寫入手環）。[Release 驗收說明](docs/mifitness-scope-v062-test.md)。
7–11 代標準版可進行裝置辨識，匯入對應的 .bin／.face 格式、預覽以及收藏。**Band 9 為已實機驗證；Band 7 有實驗性 BLE 傳輸程式（尚未實機驗證）**。Band 7 僅限已由 Mi Fitness 配對、且使用者自行合法持有授權金鑰的實驗驗收；目前尚無已驗證的 Mi Fitness Band 7 授權匯入方式。8、10、11 仍只支援本機格式，不開放安裝。參考 [Band 7 實驗版驗收說明](docs/band7-experimental-test.md)。參考 [相容性測試規格](docs/multimodel-v060-test.md)。

既往 [v0.6.1 Beta APK](https://github.com/NamamaeMasako/watchface-workshop/releases/tag/v0.6.1-beta) 為 Band 7 實驗傳輸版，保留回退。既往 [v0.5.3 Beta APK](https://github.com/NamamaeMasako/watchface-workshop/releases/tag/v0.5.3-beta) 是 Band 7 裝置辨識專用測試版；舊版沒有 Band 7 .bin 匯入或傳輸能力。正式測試版請以 Releases 中清楚標示的版本為準。Android 8.0+，不需要 Notify、USB／Wi-Fi 偵錯或額外網路權限。

## 給使用者的 AI 助手
先閱讀並依你的 AI 平台安裝／使用 [band9-watchface-skill](https://github.com/NamamaeMasako/band9-watchface-skill)（[SKILL.md](https://github.com/NamamaeMasako/band9-watchface-skill/blob/main/SKILL.md)）。
1. 先確認確切品牌、型號、代數、韌體、現有配對 App 是否為 Mi Fitness 及使用者需求；Skill v0.2 Beta 已有 7–11 代原生產檔路徑。
2. 使用 Skill 對應各代編譯器；7 為 Zepp OS .bin、8 為靜態 .face、9 為 Lua .face、10/11 為共享寬版 Lua 檔案家族。不可只改副檔名。
3. 將原生檔交給 App 進行本機匯入、預覽及收藏。10/11 不可僅憑二進位推定確切型號。
4. Band 9 維持既有官方 ZIP 授權；Band 7 僅限 Mi Fitness 已配對裝置的實驗傳輸，需使用者在手機本機輸入自己手環的 32 位十六進位金鑰，先唯讀測試。8、10、11 待逐代完成。
5. 不擷取或轉傳金鑰、勿刷韌體或解除配對。離線格式通過不等於實機成功。

## 開發
Windows PowerShell、JDK 17、Android SDK Platform 34、Build Tools 37.0.0。設定 JAVA_HOME 和 ANDROID_HOME（或 ANDROID_SDK_ROOT），然後：
- pwsh -File test.ps1
- pwsh -File build.ps1
無簽章參數只生成未簽署 APK。需要簽署時提供自己的 keystore 和 alias，透過環境變數 WORKSHOP_KS_PASSWORD、WORKSHOP_KEY_PASSWORD，執行：
- pwsh -File build.ps1 -SigningKeystore C:\path\release.jks -KeyAlias myalias
不要提交 keystore 或密碼；保留相同簽章才能升級同套件。測試版套件名稱 com.watchfacebridge.preview，正式名稱與簽章另行定案。

本 repo 公開測試版原始碼，不含私人角色美術、手環授權紀錄、實際帳號資料或簽章金鑰。fixtures/space-orbit.face 是通用幾何測試素材，不是私人錶面。
