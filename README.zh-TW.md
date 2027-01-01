<p align="center">
  <img src="images/ui/zh-TW/hero.svg" width="100%" alt="JinkraFireworks：拖曳時間軸，編排一場煙火秀。">
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <a href="README.en.md">English</a> · <b>繁體中文</b> · <a href="README.ja.md">日本語</a>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/btn-download-dark.svg"><img src="images/ui/zh-TW/btn-download-light.svg" width="200" alt="下載最新版"></picture></a>
  <a href="#快速開始"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/btn-start-dark.svg"><img src="images/ui/zh-TW/btn-start-light.svg" width="200" alt="快速開始"></picture></a>
  <a href="使用说明.md"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/btn-manual-dark.svg"><img src="images/ui/zh-TW/btn-manual-light.svg" width="200" alt="使用說明"></picture></a>
  <a href="https://github.com/Jinkra/jinkra-firework/issues"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/btn-issue-dark.svg"><img src="images/ui/zh-TW/btn-issue-light.svg" width="200" alt="回報問題"></picture></a>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><img src="https://img.shields.io/github/v/release/Jinkra/jinkra-firework?label=%E7%89%88%E6%9C%AC&color=ffc53d&labelColor=14173a&style=flat-square" alt="版本"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/releases"><img src="https://img.shields.io/github/downloads/Jinkra/jinkra-firework/total?label=%E4%B8%8B%E8%BC%89&color=4fc79a&labelColor=14173a&style=flat-square" alt="下載"></a>
  <a href="#快速開始"><img src="https://img.shields.io/static/v1?label=Paper&message=1.21.11&color=4fd6e2&labelColor=14173a&style=flat-square" alt="Paper 1.21.11"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/commits/main"><img src="https://img.shields.io/static/v1?label=%E9%95%B7%E6%9C%9F%E7%B6%AD%E8%AD%B7&message=%E6%8C%81%E7%BA%8C%E6%9B%B4%E6%96%B0%E4%B8%AD&color=238636&labelColor=14173a&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0ibm9uZSIgc3Ryb2tlPSIjZmZmIiBzdHJva2Utd2lkdGg9IjIuMiIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBzdHJva2UtbGluZWpvaW49InJvdW5kIj48cGF0aCBkPSJNMTIgMi41IDQgNS42djUuOWMwIDQuOSAzLjMgOC4zIDggMTAgNC43LTEuNyA4LTUuMSA4LTEwVjUuNnoiLz48cGF0aCBkPSJNOC4zIDEybDIuNiAyLjYgNC44LTUiLz48L3N2Zz4%3D&style=flat-square" alt="長期維護：持續更新中"></a>
</p>

JinkraFireworks 是 Minecraft 伺服器的煙火秀外掛。在瀏覽器裡把煙火彈拖到時間軸上，進遊戲選一塊空地，時間到就會自動施放。

<p align="center">
  <a href="#編排煙火"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/scene-editor-dark.svg"><img src="images/ui/zh-TW/scene-editor-light.svg" width="400" alt="在網頁上編排：把煙火彈拖到時間軸上，瀏覽器裡即時預覽"></picture></a>
  <a href="#編排煙火"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/scene-text-dark.svg"><img src="images/ui/zh-TW/scene-text-light.svg" width="400" alt="煙火寫字：文字和 LOGO 圖片，都能在天上炸開"></picture></a>
  <a href="#選點和朝向"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/scene-place-dark.svg"><img src="images/ui/zh-TW/scene-place-light.svg" width="400" alt="在遊戲裡選點：範圍框跟著準星走，左鍵確認，右鍵旋轉"></picture></a>
  <a href="#定時和倒數"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/scene-exact-dark.svg"><img src="images/ui/zh-TW/scene-exact-light.svg" width="400" alt="整點炸開：第一發可以對準零點爆炸，時間到自動施放"></picture></a>
  <a href="#觀眾互動"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/scene-crowd-dark.svg"><img src="images/ui/zh-TW/scene-crowd-light.svg" width="400" alt="觀眾也能放：點左鍵或發祝福，放出帶自己名字的煙火"></picture></a>
  <a href="#效能"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/scene-light-dark.svg"><img src="images/ui/zh-TW/scene-light-light.svg" width="400" alt="不拖累伺服器：限制數量和頻寬，伺服器變慢時自動減少點綴"></picture></a>
</p>

<p align="center">
  <a href="#指令"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/nav-commands-dark.svg"><img src="images/ui/zh-TW/nav-commands-light.svg" width="130" alt="指令"></picture></a>
  <a href="#效能"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/nav-speed-dark.svg"><img src="images/ui/zh-TW/nav-speed-light.svg" width="130" alt="效能"></picture></a>
  <a href="#運作方式"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/nav-how-dark.svg"><img src="images/ui/zh-TW/nav-how-light.svg" width="130" alt="運作方式"></picture></a>
  <a href="#更新"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/nav-update-dark.svg"><img src="images/ui/zh-TW/nav-update-light.svg" width="130" alt="更新"></picture></a>
  <a href="#常見問題"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/nav-faq-dark.svg"><img src="images/ui/zh-TW/nav-faq-light.svg" width="130" alt="常見問題"></picture></a>
  <a href="#版權"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/nav-copyright-dark.svg"><img src="images/ui/zh-TW/nav-copyright-light.svg" width="130" alt="版權"></picture></a>
</p>

## 快速開始

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/steps-1-dark.svg"><img src="images/ui/zh-TW/steps-1-light.svg" width="264" alt="1. 放進 plugins：下載 jar，重新啟動一次伺服器"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/steps-2-dark.svg"><img src="images/ui/zh-TW/steps-2-light.svg" width="264" alt="2. 選一塊空地：輸入 /jfw place demo，左鍵確認"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/steps-3-dark.svg"><img src="images/ui/zh-TW/steps-3-light.svg" width="264" alt="3. 放給大家看：輸入 /jfw play demo，或者排好時間"></picture>
</p>

**你需要**：Paper 1.21.11 或它的分支，Java 21 以上，以及 OP 或權限 `jinkrafireworks.admin`。外掛在 Leaf 1.21.11 上測試過，不依賴其他外掛。遊戲內文字和編輯器介面是簡體中文。

1. 從 [Releases](https://github.com/Jinkra/jinkra-firework/releases/latest) 下載 `JinkraFireworks.jar`，放進 `plugins`，重新啟動伺服器。
2. 外掛內建一場 35 秒的範例 `demo`。輸入 `/jfw place demo`，看向一塊空地，左鍵確認。
3. 先自己看一遍，再放給所有人：

   ```text
   /jfw test demo      只放給自己看
   /jfw play demo      放給所有人
   ```

4. 想改成自己的樣子，輸入 `/jfw web`，點擊複製連結，在瀏覽器裡開啟。

> [!NOTE]
> 編輯器預設只能在伺服器本機開啟。伺服器在遠端時，先在自己的電腦上建立 SSH 通道，保持視窗開啟，再開啟連結：
>
> ```bash
> ssh -N -L 8766:127.0.0.1:8766 使用者名稱@伺服器位址
> ```

## 編排煙火

<p align="center">
  <img src="images/editor.webp" width="100%" alt="網頁編輯器：上方預覽，下方是時間軸">
</p>

把左側的煙火彈拖到時間軸上想要的時刻，右側調參數，上方馬上看到效果。底部的負載條變紅時，把煙火錯開一些。

- **造型**：扇形、依序施放、巨型球和巨型環，可以多層變色，升空時還能拖出彩色光柱。
- **斷線也能編輯**：草稿自動存在瀏覽器裡，重新連線後再儲存。沒有伺服器時，直接開啟 `core/resources/editor.html` 也能用，再匯出、匯入檔案。
- **換地方不用重做**：座標都是相對的，同一場演出可以換位置、換朝向。

<p align="center">
  <img src="images/text.webp" width="100%" alt="用煙火寫出 HELLO">
</p>

**文字和 LOGO** 有兩種放法。真煙火是每個點炸開一發小煙火，約 2.5 秒散去；粒子更清晰，可以停留幾秒。文字支援中文，LOGO 選透明底或純色底的圖片。

網頁預覽是近似效果，以遊戲內試放為準。更多技巧見 [使用說明（簡體中文）](使用说明.md#二编排)。

## 選點和朝向

輸入 `/jfw place 演出ID`，範圍框會跟著準星走。

| 操作 | 作用 |
|---|---|
| 左鍵 | 確認 |
| 右鍵 | 旋轉 15°，潛行時反向 |
| 潛行 + 左鍵 | 取消 |

金色箭頭指向遠離觀眾的方向，海燈籠是發射點。只想改方向時，站在觀眾的位置看向煙火，輸入 `/jfw face 演出ID`，文字就會正對你。

## 定時和倒數

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/timing-1-dark.svg"><img src="images/ui/zh-TW/timing-1-light.svg" width="264" alt="對準爆炸時刻：按北京時間，第一發準點炸開"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/timing-2-dark.svg"><img src="images/ui/zh-TW/timing-2-light.svg" width="264" alt="重啟接著放：晚 60 秒以內，從對應進度繼續"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/timing-3-dark.svg"><img src="images/ui/zh-TW/timing-3-light.svg" width="264" alt="自動入夜：開場前滑到午夜，放完時間繼續走"></picture>
</p>

```text
/jfw schedule demo 2027-12-31 00:00:00
```

- 時間按**北京時間（UTC+8）**，和伺服器時區無關。預設是第一發在這一刻**爆炸**，結尾加 `launch` 就改成在這一刻**升空**。
- 開始前約 30 秒讀取演出內容，之後再改就不生效了。
- 聊天欄預設在剩 10、5、3、2、1 秒時播報。立即倒數用 `/jfw countdown 演出ID`。
- 伺服器晚 60 秒以內恢復，會從對應進度接著放；更晚就不放，並通知管理員。

播報文字、倒數秒數和午夜鎖定都可以在 `config.yml` 裡改。

## 觀眾互動

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/crowd-1-dark.svg"><img src="images/ui/zh-TW/crowd-1-light.svg" width="264" alt="點左鍵放煙火：看向哪片夜空，就在哪裡炸開"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/crowd-2-dark.svg"><img src="images/ui/zh-TW/crowd-2-light.svg" width="264" alt="聊天發祝福：說出祝福詞，開一朵帶名字的煙火"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-TW/crowd-3-dark.svg"><img src="images/ui/zh-TW/crowd-3-light.svg" width="264" alt="點名：在場的人逐個上天，不用操作"></picture>
</p>

演出可以指定幾個時段讓觀眾參與，每一發都帶著玩家的名字，每人顏色固定。全場每秒最多 12 發，人多時每人的間隔自動變長。

時段寫在演出檔的 `crowd` 裡，寫法見 [使用說明（簡體中文）](使用说明.md#七观众互动)。祝福詞和點名時的文字在 `config.yml` 裡改，不需要就把 `interactive` 設為 `false`。

## 提醒觀眾調畫面

定時施放前 30、10、2、1 分鐘，外掛會檢查每個人的顯示距離和粒子設定。沒調好的人面前會展開一塊只有自己看得到的面板，改好後自動變成「完成」。

隨時可以用 `/jfw tips` 提醒所有人，玩家用 `/jfw check` 開啟自己的面板。雲和音量伺服器讀不到，要玩家自己看一眼。

雲會擋住高空的煙火。想直接去掉主世界的雲，可以裝 Releases 裡的 `jinkra-no-clouds.zip` 資料包，只適合 1.21.11。

## 指令

`help`、`info`、`check`、`quality` 所有人可用，其餘需要權限。

| 指令 | 作用 |
|---|---|
| `/jfw help` | 說明，點指令就能用 |
| `/jfw web` | 編輯器連結 |
| `/jfw list` | 演出清單 |
| `/jfw place ID`、`/jfw face ID` | 選點、改朝向 |
| `/jfw test ID [第幾秒]` | 只給自己看 |
| `/jfw play ID [第幾秒]` | 放給所有人 |
| `/jfw countdown ID [秒數]` | 倒數後施放，預設 10 秒 |
| `/jfw schedule ID 日期 時間` | 定時施放 |
| `/jfw schedule list`、`/jfw unschedule 編號` | 查看、取消定時 |
| `/jfw stop [ID]` | 立即停止，不帶 ID 時全部停止 |
| `/jfw tips`、`/jfw check` | 提醒所有人、開啟自己的畫面面板 |
| `/jfw quality 高\|中\|低\|关` | 自己的畫質：高、中、低、關，預設「中」 |
| `/jfw status` | 查看負載 |
| `/jfw reload` | 重新載入核心和設定 |

## 效能

主體用原版煙火火箭，爆炸由玩家自己的電腦渲染，粒子只做點綴。

| 限制 | 預設值 | 設定項 |
|---|---|---|
| 同時存在的火箭 | 150 | `max-rockets` |
| 粒子總上行頻寬 | 40 Mbps | `max-mbps` |
| 點綴減半 | 每 tick 超過 35 毫秒 | `soft-mspt` |
| 只放主體 | 每 tick 超過 45 毫秒 | `hard-mspt` |

玩家覺得卡時，可以自己輸入 `/jfw quality 低`，會少放一部分煙火，文字不受影響。正式施放前先彩排一次，用 `/jfw status` 看實際負載。

## 運作方式

<p align="center">
  <img src="images/ui/zh-TW/arch.svg" width="100%" alt="網頁編輯器 → 演出檔 → 選點 / 定時 / 互動 → 施放 → 玩家用戶端">
</p>

- **演出**存成 `plugins/JinkraFireworks/shows/演出ID.json`。
- **外掛分兩層**：很薄的載入器，加上可以熱替換的核心，更新核心不用重新啟動。
- **編輯器**只監聽伺服器本機，連結裡帶權杖。拿到連結又能連上伺服器的人就能控制施放，不要外傳。

結構和取捨見 [設計方案（簡體中文）](设计方案.md)。

## 用戶端版本

建議和伺服器同版本。裝了 ViaVersion 和 ViaBackwards 時，舊版用戶端也能看：

| 用戶端 | 效果 |
|---|---|
| 1.21.4 以上 | 完整 |
| 1.19.4 ～ 1.21.3 | 原版煙火正常，粒子文字和立體圖案簡化成粉塵 |
| 1.19.4 以下、基岩版 | 只有原版煙火和聊天提示可靠 |

## 更新

- **只更新核心**：用新的 `core.jar` 覆蓋 `plugins/JinkraFireworks/core.jar`，輸入 `/jfw reload`，不用重新啟動。
- **完整更新**：更換 `plugins/JinkraFireworks.jar` 並重新啟動。更新說明寫了「加载器有改动」時用這種方式。

演出、選點、定時和設定都會保留。新核心載入失敗時，會繼續用舊的。每個版本的變化見 [更新日誌（簡體中文）](CHANGELOG.md)。

## 常見問題

<details open>
<summary><b>連結打不開？</b></summary>

伺服器不在你的電腦上時，要先建立 SSH 通道，見 [快速開始](#快速開始)。也可以開啟 HTTPS 登入，從外網直接開啟，見 [使用說明（簡體中文）](使用说明.md#不用隧道从外网直接打开默认关闭)。

</details>

<details open>
<summary><b>文字是反的？</b></summary>

站在觀眾的位置看向煙火，輸入 `/jfw face 演出ID`。

</details>

<details open>
<summary><b>有人看不到煙火？</b></summary>

請對方輸入 `/jfw check`，檢查顯示距離和粒子設定，再用 `/jfw quality` 確認畫質沒有選「关」。

</details>

<details open>
<summary><b>範圍框提示路線被擋住？</b></summary>

換一塊空地，或者在編輯器裡調低高度。

</details>

## 從原始碼編譯

<details open>
<summary><b>編譯和目錄</b></summary>

需要 Windows、JDK 21 以上，和一個啟動過一次的 Paper 或 Leaf 1.21.11 伺服器，編譯時會借用其中的 `libraries`。

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1 -Server "伺服器資料夾" -Jdk "JDK 資料夾"
```

成品在 `dist`：`JinkraFireworks.jar` 是完整外掛，`core.jar` 是可以熱替換的核心。

| 目錄 | 內容 |
|---|---|
| `loader/` | 載入器，改動後要重新啟動 |
| `core/` | 核心和網頁編輯器，可以熱替換 |
| `datapack/` | 可選的資料包，去掉主世界的雲 |
| `test/probe/` | 測試用的探針外掛 |
| `images/ui/build.py` | 產生本頁的配圖 |

</details>

## 回報問題

遇到問題請提 [Issue](https://github.com/Jinkra/jinkra-firework/issues)，寫上外掛版本、伺服器版本和主控台裡的錯誤訊息。不要貼出編輯器連結，裡面有權杖。

## 版權

版權所有 © 2026-2027 Jinkra。本儲存庫沒有附帶開放原始碼授權。本外掛不是 Minecraft 官方產品，與 Mojang 和 Microsoft 沒有關聯。

<p align="center">© Made by <a href="https://github.com/Jinkra">Jinkra</a></p>
