# 墨山河 ChineseArtworkApp

「墨山河」的 Android App，以 Kotlin 與 Jetpack Compose 開發。功能與設計對應
[iOS App](https://github.com/AnthonyFuFu/chinese_artwork) 與網站前端
[chinese-artwork](https://github.com/AnthonyFuFu/chinese-artwork)。

## 功能

| 分頁 | 內容 |
| --- | --- |
| 首頁 | 輪播、最新消息、精選專題；文章可點進詳細頁 |
| 藝術家 | 藝術家名錄，可依古代／近現代／當代篩選 |
| 藝術品 | 藝術品收藏，可依作品分類篩選 |
| 字典 › 字典 | 輸入一句話，為每個字挑字形，排進直書的集字格（十字格、九宮格、無框）或春聯（三聯、二聯、四字） |
| 字典 › 部首 | 康熙 214 部首與字典收錄的字；收集要寫的字後帶到字典 |
| 字典 › 詩詞 | 依朝代 → 作者選一首名詩，把整首的字帶到字典 |
| 字典 › 春聯 | 用關鍵字或類別查春聯、橫批與四字吉語，可另選橫批；點一副就換成合適的春聯紙 |
| 搜尋 | 以姓名、作品、朝代、典藏地找藝術家與藝術品 |

右上角頭像可進入個人資料與帳號設定（七種色調、集字格預設值），右下角是客服對話；頁尾可開啟關於、聯繫、隱私與條款。

## 開始開發

需要 Android Studio（JDK 17 以上），支援 Android 9（API 28）以上的手機與平板。

1. 用 Android Studio 開啟這個資料夾，等 Gradle 同步完成。
2. 選一個模擬器或接上手機，按 ▶︎ 執行。

也可以用指令：

```bash
./gradlew assembleDebug            # 產生 app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest        # 單元測試
./gradlew connectedDebugAndroidTest # 畫面測試，需要模擬器或手機，並能連上後端
```

畫面測試包含版面檢查（標題對齊、整張紙是否看得見），改版面後請在小手機與平板的模擬器各跑一次，也把系統字級調到最大再跑一次。
左右留白一律用 `Gutter`，不要另外寫數字。

## AI 協作（MCP）

`.mcp.json` 設定了 [mobile-mcp](https://github.com/mobile-next/mobile-mcp)，讓 Claude Code 能操作模擬器或手機、截圖與看紀錄。
需要 Node.js 20 以上、`adb` 在 PATH 裡，並先開好模擬器。

## 專案結構

```
app/src/main/java/com/anthonyfu/
├── model/          # 資料模型、站內搜尋與集字格的規則
├── data/           # 後端 API，以及各畫面共用的狀態
├── ui/             # 各分頁與頁面；ArtApp 是導覽與主畫面
│   ├── dictionary/ # 字典、部首、詩詞、春聯與集字格
│   ├── components/ # 共用元件：卡片、選項列、橫幅…
│   └── theme/      # 色調、字體與背景
├── App             # 持有共用的狀態
└── MainActivity    # 進入點
```

色票在 `ui/theme/Palette.kt`，每個色調一組；畫面用 `LocalPalette.current` 取色，不寫死顏色。

## 資料來源

- **文章、輪播、藝術家、藝術品、字形圖片、部首、詩詞、春聯**：來自後端 API，網址在 `data/ApiClient.kt`。
- **關於、聯繫、隱私與條款**：`app/src/main/res/raw/site_pages.json`，三個專案各放一份相同的檔案，修改時要一起更新。
- **客服回覆**：與網站相同，為模擬回覆。
- **個人資料、色調、集字格預設值**：存在這台裝置。

> 後端（ASP.NET Core）在 [ChineseArtwork](https://github.com/AnthonyFuFu/ChineseArtwork)。

## 字體授權

Noto Serif TC：SIL Open Font License 1.1，見 `licenses/NotoSerifTC-OFL.txt`。字體檔只保留 Big5 用字以縮小體積。
