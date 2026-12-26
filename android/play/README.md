# Google Play 上架資料

## 商店文案（繁體中文，預設語言）

**App 名稱**（上限 30 字）

蘭亭練習帖

**簡短說明**（上限 80 字）

跟著王羲之〈蘭亭序〉練毛筆字。支援 S Pen 懸浮下筆、筆壓與傾斜，八種毛筆、紅紙金墨自由寫。

**完整說明**（上限 4000 字）

把〈蘭亭序〉三百二十四個字，一字一字寫進手裡。

「蘭亭練習帖」是一本會回應筆勢的毛筆字帖。落筆的輕重、快慢、傾斜，都會變成筆畫的粗細、乾濕和飛白。

◆ 懸浮下筆
使用支援懸浮感應的觸控筆（例如 S Pen）時，筆還沒碰到螢幕，筆毫就先碰到紙：越低越粗，提高就離紙。起筆、收筆、牽絲都能用提按做出來。平板架斜寫字時，也會參考重力方向判斷直筆與斜筆。

◆ 逐字臨帖
・全文 324 字，依原帖順序練習
・描紅、字解、評分，並可和原帖對照
・把練過的字依原帖行款排成全篇

◆ 八種毛筆
斗筆、茅龍、長鋒、羊毫、兼毫、狼毫、鼠鬚、紫毫，各有彈性、蓄墨和鋒利程度，也能自己調整壓力曲線。

◆ 自由寫
・宣紙、灑金宣、春聯紅紙、紅紙金粉、黑紙金粉等多種紙
・黑墨與有光澤的金墨
・紙面可以上下左右延伸，全螢幕只留下紙
・作品存成圖片或 SVG

◆ 安靜地寫字
沒有廣告，不用註冊，不連網路，不需要任何權限。你寫的字只留在自己的裝置上。

沒有觸控筆也可以用手指寫。懸浮下筆需要裝置和筆支援懸浮感應；需要 Android 10 以上。

## English (en-US)

**Name:** Lanting Calligraphy Practice

**Short description:** Brush calligraphy with Wang Xizhi's Lanting Preface. S Pen hover, tilt, pressure

**Full description:**

Practise the 324 characters of Wang Xizhi's Preface to the Poems Composed at the Orchid Pavilion, one by one.

Strokes respond to pressure, speed and tilt, with wet and dry ink. With a stylus that supports hover, such as the S Pen, the brush touches the paper just before the pen touches the screen: lower is thicker, higher lifts off.

• Trace, study, score and compare with the original
• Eight traditional brushes and an adjustable pressure curve
• Free writing on rice, red and black papers, with black or gold ink
• Export as an image or SVG
• No ads, no account, no internet, no permissions

The interface is in Traditional Chinese. Hover needs a compatible device and pen. Android 10 or later.

## 圖片（`graphics/`）

| 欄位 | 檔案 |
|---|---|
| 應用程式圖示 512×512 | `icon-512.png` |
| 主題圖片 1024×500 | `feature-1024x500.png` |
| 手機螢幕截圖 1080×1920 | `phone-1`～`phone-5.jpg` |
| 7 吋、10 吋平板螢幕截圖 2560×1440 | `tablet-1`～`tablet-5.jpg` |

截圖用 App 裡同一份頁面拍攝，筆跡由模擬的筆寫出。

## Play Console 表單怎麼填

| 項目 | 填寫 |
|---|---|
| 應用程式或遊戲、免費或付費 | 應用程式；免費（發布成免費後不能改成付費） |
| 類別 | 教育（或「藝術與設計」） |
| 隱私權政策 | `https://fatfudo-sys.github.io/PEN/privacy.html`（要先放上 main） |
| 應用程式存取權 | 所有功能都不需要特別存取權 |
| 廣告 | 沒有廣告 |
| 內容分級 | 工具／教育類；暴力、色情、賭博、使用者互動、分享位置都選「否」 |
| 目標對象 | 建議 13 歲以上（包含 13 歲以下時，要另外符合兒童家庭政策） |
| 資料安全性 | 不蒐集、不分享任何使用者資料 |
| 廣告 ID | 不使用 |
| 政府、金融、健康功能 | 都沒有 |

## 發布檔

`../build.sh` 會產生 `.aab`（上傳到 Play）和 `.apk`（自己安裝測試）。每次上傳都要把 `build.sh` 裡的 `code` 加 1。
套件名稱 `io.github.fatfudosys.lanting` 第一次上傳後就不能再改。
