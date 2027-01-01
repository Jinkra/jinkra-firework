<p align="center">
  <img src="images/ui/ja/hero.svg" width="100%" alt="JinkraFireworks：タイムラインに並べて、花火ショーを作ろう。">
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <a href="README.en.md">English</a> · <a href="README.zh-TW.md">繁體中文</a> · <b>日本語</b>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/btn-download-dark.svg"><img src="images/ui/ja/btn-download-light.svg" width="200" alt="ダウンロード"></picture></a>
  <a href="#クイックスタート"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/btn-start-dark.svg"><img src="images/ui/ja/btn-start-light.svg" width="200" alt="クイックスタート"></picture></a>
  <a href="使用说明.md"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/btn-manual-dark.svg"><img src="images/ui/ja/btn-manual-light.svg" width="200" alt="使い方"></picture></a>
  <a href="https://github.com/Jinkra/jinkra-firework/issues"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/btn-issue-dark.svg"><img src="images/ui/ja/btn-issue-light.svg" width="200" alt="問題を報告"></picture></a>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><img src="https://img.shields.io/github/v/release/Jinkra/jinkra-firework?label=%E3%83%90%E3%83%BC%E3%82%B8%E3%83%A7%E3%83%B3&color=ffc53d&labelColor=14173a&style=flat-square" alt="バージョン"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/releases"><img src="https://img.shields.io/github/downloads/Jinkra/jinkra-firework/total?label=%E3%83%80%E3%82%A6%E3%83%B3%E3%83%AD%E3%83%BC%E3%83%89&color=4fc79a&labelColor=14173a&style=flat-square" alt="ダウンロード"></a>
  <a href="#クイックスタート"><img src="https://img.shields.io/static/v1?label=Paper&message=1.21.11&color=4fd6e2&labelColor=14173a&style=flat-square" alt="Paper 1.21.11"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/commits/main"><img src="https://img.shields.io/static/v1?label=%E9%95%B7%E6%9C%9F%E3%83%A1%E3%83%B3%E3%83%86%E3%83%8A%E3%83%B3%E3%82%B9&message=%E7%B6%99%E7%B6%9A%E7%9A%84%E3%81%AB%E6%9B%B4%E6%96%B0%E4%B8%AD&color=238636&labelColor=14173a&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0ibm9uZSIgc3Ryb2tlPSIjZmZmIiBzdHJva2Utd2lkdGg9IjIuMiIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBzdHJva2UtbGluZWpvaW49InJvdW5kIj48cGF0aCBkPSJNMTIgMi41IDQgNS42djUuOWMwIDQuOSAzLjMgOC4zIDggMTAgNC43LTEuNyA4LTUuMSA4LTEwVjUuNnoiLz48cGF0aCBkPSJNOC4zIDEybDIuNiAyLjYgNC44LTUiLz48L3N2Zz4%3D&style=flat-square" alt="長期メンテナンス：継続的に更新中"></a>
</p>

JinkraFireworks は、Minecraft サーバー用の花火ショープラグインです。ブラウザーで花火玉をタイムラインに並べ、ゲーム内で空き地を選べば、時間になると自動で始まります。

<p align="center">
  <a href="#ショーを編成する"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/scene-editor-dark.svg"><img src="images/ui/ja/scene-editor-light.svg" width="400" alt="ブラウザーで編成：花火玉をタイムラインに並べ、その場でプレビュー"></picture></a>
  <a href="#ショーを編成する"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/scene-text-dark.svg"><img src="images/ui/ja/scene-text-light.svg" width="400" alt="空に文字を描く：文字もロゴ画像も、花火にして打ち上げ"></picture></a>
  <a href="#場所と向きを決める"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/scene-place-dark.svg"><img src="images/ui/ja/scene-place-light.svg" width="400" alt="ゲーム内で場所を選ぶ：枠が照準についてくる。左クリックで決定、右で回転"></picture></a>
  <a href="#予約とカウントダウン"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/scene-exact-dark.svg"><img src="images/ui/ja/scene-exact-light.svg" width="400" alt="時刻ぴったりに開く：最初の一発を 0 時ちょうどに。時間になれば自動で開始"></picture></a>
  <a href="#観客の参加"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/scene-crowd-dark.svg"><img src="images/ui/ja/scene-crowd-light.svg" width="400" alt="観客も参加：クリックやお祝いの言葉で、自分の名前入りの花火を"></picture></a>
  <a href="#性能"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/scene-light-dark.svg"><img src="images/ui/ja/scene-light-light.svg" width="400" alt="サーバーに優しい：発数と帯域に上限。重くなると飾りを自動で減らす"></picture></a>
</p>

<p align="center">
  <a href="#コマンド"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/nav-commands-dark.svg"><img src="images/ui/ja/nav-commands-light.svg" width="130" alt="コマンド"></picture></a>
  <a href="#性能"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/nav-speed-dark.svg"><img src="images/ui/ja/nav-speed-light.svg" width="130" alt="性能"></picture></a>
  <a href="#仕組み"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/nav-how-dark.svg"><img src="images/ui/ja/nav-how-light.svg" width="130" alt="仕組み"></picture></a>
  <a href="#更新"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/nav-update-dark.svg"><img src="images/ui/ja/nav-update-light.svg" width="130" alt="更新"></picture></a>
  <a href="#よくある質問"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/nav-faq-dark.svg"><img src="images/ui/ja/nav-faq-light.svg" width="130" alt="よくある質問"></picture></a>
  <a href="#著作権"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/nav-copyright-dark.svg"><img src="images/ui/ja/nav-copyright-light.svg" width="130" alt="著作権"></picture></a>
</p>

## クイックスタート

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/steps-1-dark.svg"><img src="images/ui/ja/steps-1-light.svg" width="264" alt="1. plugins に入れる：jar をダウンロードし、サーバーを一度再起動"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/steps-2-dark.svg"><img src="images/ui/ja/steps-2-light.svg" width="264" alt="2. 空き地を選ぶ：/jfw place demo を実行し、左クリックで決定"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/steps-3-dark.svg"><img src="images/ui/ja/steps-3-light.svg" width="264" alt="3. みんなに見せる：/jfw play demo を実行、または時刻を予約"></picture>
</p>

**必要なもの**：Paper 1.21.11 またはその派生版、Java 21 以降、OP または権限 `jinkrafireworks.admin`。Leaf 1.21.11 で動作を確認しています。ほかのプラグインは不要です。エディターとゲーム内の表示は簡体字中国語です。

1. [Releases](https://github.com/Jinkra/jinkra-firework/releases/latest) から `JinkraFireworks.jar` をダウンロードし、`plugins` に入れてサーバーを再起動します。
2. 35 秒の見本 `demo` が入っています。`/jfw place demo` を実行し、空き地を見て左クリックします。
3. まず自分だけで確認し、それから全員に見せます。

   ```text
   /jfw test demo      自分だけに表示
   /jfw play demo      全員に表示
   ```

4. 自分好みに変えるには `/jfw web` を実行し、クリックしてリンクをコピーし、ブラウザーで開きます。

> [!NOTE]
> 標準では、エディターはサーバー本体でしか開けません。離れたサーバーの場合は、自分のパソコンで SSH トンネルを作り、その画面を開いたままリンクを開いてください。
>
> ```bash
> ssh -N -L 8766:127.0.0.1:8766 ユーザー名@サーバーのアドレス
> ```

## ショーを編成する

<p align="center">
  <img src="images/editor.webp" width="100%" alt="ウェブエディター。上がプレビュー、下がタイムライン">
</p>

左の花火玉をタイムラインに置き、右で調整すると、上ですぐに確認できます。下の負荷バーが赤くなったら、花火の間隔を少し空けてください。

- **形**：扇形、順番の打ち上げ、巨大な球と輪。何層もの色の変化や、上昇中の色つきの光の筋も使えます。
- **切断されても編集できる**：下書きはブラウザーに残るので、再接続してから保存できます。サーバーがなくても `core/resources/editor.html` を直接開いて編集し、ファイルを書き出し、読み込みできます。
- **場所を変えても作り直し不要**：座標はすべて相対的なので、同じショーの位置や向きを変えられます。

<p align="center">
  <img src="images/text.webp" width="100%" alt="花火で書いた HELLO">
</p>

**文字とロゴ**には 2 つの方法があります。本物の花火は、点ごとに小さな花火が開き、約 2.5 秒で消えます。パーティクルはよりはっきり見え、数秒間残せます。ロゴには、背景が透明か単色の画像を使ってください。

ブラウザーのプレビューは近似です。最後はゲーム内で確認してください。詳しいコツは[使い方（中国語）](使用说明.md#二编排)にあります。

## 場所と向きを決める

`/jfw place ショーID` を実行すると、枠が照準についてきます。

| 操作 | 動作 |
|---|---|
| 左クリック | 決定 |
| 右クリック | 15° 回転。スニーク中は逆回り |
| スニーク + 左クリック | 取り消し |

金色の矢印は観客から離れる方向、シーランタンは発射位置です。向きだけを変えるには、観客の位置に立って花火の方向を見て `/jfw face ショーID` を実行します。文字が自分のほうを向きます。

## 予約とカウントダウン

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/timing-1-dark.svg"><img src="images/ui/ja/timing-1-light.svg" width="264" alt="開く瞬間に合わせる：北京時間で、最初の一発がちょうどに開く"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/timing-2-dark.svg"><img src="images/ui/ja/timing-2-light.svg" width="264" alt="再起動しても続きから：60 秒以内の遅れなら、進んだ位置から再開"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/timing-3-dark.svg"><img src="images/ui/ja/timing-3-light.svg" width="264" alt="自動で夜になる：開演前に真夜中へ。終わると時間が進む"></picture>
</p>

```text
/jfw schedule demo 2027-12-31 00:00:00
```

- 時刻はサーバーのタイムゾーンに関係なく、**北京時間**（UTC+8、日本時間より 1 時間遅い）です。標準では、最初の一発がこの時刻に**開きます**。末尾に `launch` を付けると、この時刻に**打ち上がります**。
- 開始の約 30 秒前にショーを読み込みます。その後の変更は反映されません。
- チャットでは残り 10、5、3、2、1 秒に告知します。すぐにカウントダウンするには `/jfw countdown ショーID` を使います。
- サーバーの復帰の遅れが 60 秒以内なら、進んだ位置から続きます。それより遅いと中止し、管理者に知らせます。

告知の文章、カウントダウンの秒数、真夜中への切り替えは `config.yml` で変更できます。

## 観客の参加

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/crowd-1-dark.svg"><img src="images/ui/ja/crowd-1-light.svg" width="264" alt="左クリックで打ち上げ：夜空を見てクリック。その場所で開く"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/crowd-2-dark.svg"><img src="images/ui/ja/crowd-2-light.svg" width="264" alt="チャットでお祝い：お祝いの言葉を送ると、名前入りの花火が開く"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/ja/crowd-3-dark.svg"><img src="images/ui/ja/crowd-3-light.svg" width="264" alt="点呼：その場の全員の名前が順番に空へ"></picture>
</p>

観客が参加できる時間帯を、ショーに設定できます。どの花火にもプレイヤーの名前が付き、色は人ごとに決まっています。全体で毎秒 12 発までなので、人数が多いと一人あたりの間隔が自動で長くなります。

時間帯はショーのファイルの `crowd` に書きます。書き方は[使い方（中国語）](使用说明.md#七观众互动)をご覧ください。お祝いの言葉と点呼の文章は `config.yml` で変更できます。不要なら `interactive` を `false` にします。

## 観客の画面設定を確認する

予約したショーの 30、10、2、1 分前に、全員の描画距離とパーティクルの設定を調べます。直す必要がある人の前には、本人にだけ見えるパネルが開き、直すと自動で完了になります。

`/jfw tips` でいつでも全員に知らせられます。プレイヤーは `/jfw check` で自分のパネルを開けます。雲と音量はサーバーから読み取れないので、各自で確認してください。

雲は高い花火を隠すことがあります。オーバーワールドの雲を消すには、Releases にあるデータパック `jinkra-no-clouds.zip` を入れてください。1.21.11 専用です。

## コマンド

`help`、`info`、`check`、`quality` は全員が使えます。ほかは権限が必要です。

| コマンド | 内容 |
|---|---|
| `/jfw help` | ヘルプ。コマンドをクリックして使える |
| `/jfw web` | エディターのリンク |
| `/jfw list` | ショーの一覧 |
| `/jfw place ID`、`/jfw face ID` | 場所を選ぶ、向きを変える |
| `/jfw test ID [秒]` | 自分だけに表示 |
| `/jfw play ID [秒]` | 全員に表示 |
| `/jfw countdown ID [秒数]` | カウントダウン後に開始。標準は 10 秒 |
| `/jfw schedule ID 日付 時刻` | 予約 |
| `/jfw schedule list`、`/jfw unschedule 番号` | 予約の確認、取り消し |
| `/jfw stop [ID]` | すぐに停止。ID なしですべて停止 |
| `/jfw tips`、`/jfw check` | 全員に知らせる、自分のパネルを開く |
| `/jfw quality 高\|中\|低\|关` | 自分の画質。順に高、中、低、オフ。標準は中 |
| `/jfw status` | 負荷を見る |
| `/jfw reload` | コアと設定を再読み込み |

## 性能

主役は通常のロケット花火で、爆発は各プレイヤーのパソコンが描画します。パーティクルは飾りだけに使います。

| 上限 | 標準 | 設定項目 |
|---|---|---|
| 同時に存在するロケット | 150 | `max-rockets` |
| パーティクルの送信帯域の合計 | 40 Mbps | `max-mbps` |
| 飾りを半分にする | 1 tick が 35 ミリ秒を超えた時 | `soft-mspt` |
| 主役だけにする | 1 tick が 45 ミリ秒を超えた時 | `hard-mspt` |

動作が重いプレイヤーは `/jfw quality 低` で花火の数を減らせます。文字はそのまま見えます。本番の前に一度リハーサルし、`/jfw status` で負荷を確認してください。

## 仕組み

<p align="center">
  <img src="images/ui/ja/arch.svg" width="100%" alt="ウェブエディター → ショーのファイル → 場所 / 予約 / 参加 → 打ち上げ → クライアント">
</p>

- **ショー**は `plugins/JinkraFireworks/shows/ショーID.json` に保存されます。
- **プラグインは 2 層**で、薄いローダーと、動作中に差し替えられるコアに分かれています。コアの更新に再起動は不要です。
- **エディター**はサーバー本体だけで待ち受け、リンクにはトークンが入っています。リンクを持ち、サーバーに接続できる人は花火を操作できるので、公開しないでください。

構造と設計の理由は[設計メモ（中国語）](设计方案.md)にあります。

## クライアントのバージョン

サーバーと同じバージョンをおすすめします。ViaVersion と ViaBackwards があれば、古いクライアントでも見られます。

| クライアント | 見え方 |
|---|---|
| 1.21.4 以降 | すべて表示 |
| 1.19.4 ～ 1.21.3 | 通常の花火は正常。パーティクルの文字と立体模様は簡単な粒になる |
| 1.19.4 より前、統合版 | 確実なのは通常の花火とチャットだけ |

## 更新

- **コアだけ**：新しい `core.jar` で `plugins/JinkraFireworks/core.jar` を上書きし、`/jfw reload` を実行します。再起動は不要です。
- **全体**：`plugins/JinkraFireworks.jar` を入れ替えて再起動します。更新内容に「加载器有改动」（ローダーの変更）とある時は、この方法を使います。

ショー、場所、予約、設定はそのまま残ります。新しいコアを読み込めない時は、古いコアで動き続けます。各バージョンの変更は[更新履歴（中国語）](CHANGELOG.md)をご覧ください。

## よくある質問

<details open>
<summary><b>リンクが開けない</b></summary>

サーバーが自分のパソコンにない場合は、先に SSH トンネルが必要です。[クイックスタート](#クイックスタート)をご覧ください。HTTPS ログインを有効にして、外部から直接開くこともできます。手順は[使い方（中国語）](使用说明.md#不用隧道从外网直接打开默认关闭)にあります。

</details>

<details open>
<summary><b>文字が裏返しになる</b></summary>

観客の位置に立って花火の方向を見て、`/jfw face ショーID` を実行します。

</details>

<details open>
<summary><b>花火が見えない人がいる</b></summary>

その人に `/jfw check` で描画距離とパーティクルを確認してもらい、`/jfw quality` で画質が「关」（オフ）になっていないか見てもらってください。

</details>

<details open>
<summary><b>経路がふさがっていると表示される</b></summary>

別の空き地を選ぶか、エディターで高さを下げてください。

</details>

## ソースからビルド

<details open>
<summary><b>ビルドとフォルダー</b></summary>

Windows、JDK 21 以降、一度起動した Paper または Leaf 1.21.11 のサーバーが必要です。ビルドではその `libraries` を使います。

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1 -Server "サーバーのフォルダー" -Jdk "JDK のフォルダー"
```

`dist` に、プラグイン本体の `JinkraFireworks.jar` と、差し替え用コアの `core.jar` ができます。

| フォルダー | 内容 |
|---|---|
| `loader/` | ローダー。変更後は再起動が必要 |
| `core/` | コアとウェブエディター。動作中に差し替え可能 |
| `datapack/` | オーバーワールドの雲を消す任意のデータパック |
| `test/probe/` | テスト用のプラグイン |
| `images/ui/build.py` | このページの図を作るスクリプト |

</details>

## フィードバック

問題があれば [Issue](https://github.com/Jinkra/jinkra-firework/issues) を作り、プラグインとサーバーのバージョン、コンソールのエラーを書いてください。エディターのリンクにはトークンが入っているので、載せないでください。

## 著作権

Copyright © 2026-2027 Jinkra. All rights reserved. このリポジトリにオープンソースライセンスは付いていません。このプラグインは Minecraft の公式製品ではなく、Mojang や Microsoft とは関係ありません。

<p align="center">© Made by <a href="https://github.com/Jinkra">Jinkra</a></p>
