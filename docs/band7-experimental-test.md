# Band 7 標準版 v0.6.1 開發／驗收說明

**尚未在實體 Band 7 上驗證傳輸。不要當作正式支援。** 目標為 Zepp OS 標準版（deviceSource 260），不是 Band 7 Pro，也不是 Band 9 的 Vela 協定。

**驗收範圍限已透過小米運動健康（Mi Fitness）配對的 Band 7 標準版。Zepp Life／Zepp 路線暫不支援；不要要求原本使用其他 App 的使用者解除配對或轉移帳號來測試。**

1. 確認既有 Mi Fitness 配對並同步健康資料。不要解除配對或刷韌體。若兩個 App 會搶藍牙連線，請使用者自行暫停原廠 App 的附近裝置連線，結束後恢復。
2. 開啟錶面工坊，更新已配對裝置或唯讀掃描，選確切的標準 Band 7。
3. 先選「Band 7 測試連線（不寫入）」；使用者必須先取得自己裝置的 32 位十六進位授權金鑰，僅輸入手機本機密碼欄。先前 Band9 官方 ZIP 方式尚未證明適用 Band7（含 Mi Fitness 配對的 Band 7），請勿分享金鑰、帳號、完整紀錄，不要猜測或自動擷取金鑰。若無合法金鑰，停止在此。
4. 製作型號相符的 Skill v0.2 Band7 .bin 錶面。匯入、預覽後確認開始實驗傳輸。使用獨特新 appId；如同 ID 已出現在清單，停止，不覆蓋。
5. 依序等待授權、服務清單、傳輸 ACK 及最終手環錶面清單查回結果。只有最終新 ID 在清單才記錄已上傳；畫面顯示及手環實際套用由測試者確認。異常時停止，不重設、不重試、恢復原廠 App 同步。
6. 測試者僅回報型號、韌體、出錯階段／錯誤碼、是否顯示及可否套用；請勿提供任何金鑰或私人紀錄。

離線測試：B-163 SEC2 生成點及 OpenSSL scalar=2 獨立向量、合成 ECDH/AES challenge、分片組裝與 CRC、服務／清單截斷、拒絕錯型號、type08／長度／CRC、逐段 ACK、拒絕錯 offset/低電量狀態、歷史標記。Android GATT 呼叫已編譯，尚未證明真實韌體的通知行為與 auth 互通。

協定參考（原始程式獨立撰寫，未將第三方源碼納入）：[Gadgetbridge Huami Zepp OS](https://github.com/Freeyourgadget/Gadgetbridge/tree/master/app/src/main/java/nodomain/freeyourgadget/gadgetbridge/service/devices/huami/zeppos)、[公開 Zepp OS 支援資訊](https://gadgetbridge.org/basics/topics/zeppos/)、[配對限制](https://gadgetbridge.org/basics/pairing/huami-xiaomi-server/)。只使用 watchface 類型 08 的原生傳輸流程，不支援任意 firmware 操作。B-163 係標準曲線；此相容性實作仍是未經實機及獨立安全審查的 beta。
