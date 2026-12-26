# 蘭亭臨帖 Android App

把同一份 `index.html` 包進 Android App，並補上瀏覽器拿不到的資料：S Pen 離螢幕的高度、每個原始取樣、平板的重力方向。
App 不連網路、不需要任何權限；練字紀錄存在 App 裡（和瀏覽器版分開）。需要 Android 10 以上。

## 懸浮下筆

設定 → 握筆 → 懸浮下筆：

| 方式 | 作用 |
|---|---|
| 懸空下筆（預設） | 筆降到「下筆高度」以下，筆毫就碰到紙；越低越粗，提高就離紙。碰到螢幕後由壓力接著加粗 |
| 順勢起收 | 碰到螢幕才有墨；落筆前、提筆後那一小段空中筆勢變成起筆和收筆的尖 |
| 關閉 | 和網頁版相同 |

- 各機種的高度讀數單位和範圍不同，所以第一次要先把筆從高處慢慢碰一下螢幕，App 會自己學。
- 懸浮時按住側鍵不會有墨；按住側鍵碰一下螢幕是復原。
- 重力感測：平板架斜時，筆桿保持鉛直也算「直落筆」。

## 程式

- `src/…/PenWebView.java`：讀 `MotionEvent`（含 `AXIS_DISTANCE`、`AXIS_TILT` 和歷史取樣），依序交給網頁的 `__spen()`
- `src/…/PenStream.java`：打包與排隊（純 Java，測試在 `test/`）
- `src/…/GravityFeed.java`：重力方向
- `src/…/FileSaver.java`、`MainActivity.java`：存圖、分享、匯入、全螢幕、返回鍵
- 網頁端的處理在 `index.html` 的「Android App：S Pen 懸浮高度下筆」一段，沒有 `window.LTApp` 時不作用

## 建立

```bash
android/build.sh 金鑰檔.jks 金鑰密碼檔 輸出.apk
```

需要的 Ubuntu 套件寫在 `build.sh` 開頭。金鑰不在版本庫裡，請自行保管：換了金鑰就不能直接覆蓋安裝舊版。
更新版本時，要把 `build.sh` 裡的 `code` 加 1。
