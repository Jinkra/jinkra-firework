<p align="center">
  <img src="images/ui/zh-CN/hero.svg" width="100%" alt="JinkraFireworks：拖动时间线，编排一场烟花秀。">
</p>

<p align="center">
  <b>简体中文</b> · <a href="README.en.md">English</a> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.ja.md">日本語</a>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/btn-download-dark.svg"><img src="images/ui/zh-CN/btn-download-light.svg" width="200" alt="下载最新版"></picture></a>
  <a href="#快速开始"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/btn-start-dark.svg"><img src="images/ui/zh-CN/btn-start-light.svg" width="200" alt="快速开始"></picture></a>
  <a href="使用说明.md"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/btn-manual-dark.svg"><img src="images/ui/zh-CN/btn-manual-light.svg" width="200" alt="使用说明"></picture></a>
  <a href="https://github.com/Jinkra/jinkra-firework/issues"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/btn-issue-dark.svg"><img src="images/ui/zh-CN/btn-issue-light.svg" width="200" alt="反馈问题"></picture></a>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><img src="https://img.shields.io/github/v/release/Jinkra/jinkra-firework?label=%E7%89%88%E6%9C%AC&color=ffc53d&labelColor=14173a&style=flat-square" alt="版本"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/releases"><img src="https://img.shields.io/github/downloads/Jinkra/jinkra-firework/total?label=%E4%B8%8B%E8%BD%BD&color=4fc79a&labelColor=14173a&style=flat-square" alt="下载"></a>
  <a href="#快速开始"><img src="https://img.shields.io/static/v1?label=Paper&message=1.21.11&color=4fd6e2&labelColor=14173a&style=flat-square" alt="Paper 1.21.11"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/commits/main"><img src="https://img.shields.io/static/v1?label=%E9%95%BF%E6%9C%9F%E7%BB%B4%E6%8A%A4&message=%E6%8C%81%E7%BB%AD%E6%9B%B4%E6%96%B0%E4%B8%AD&color=238636&labelColor=14173a&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0ibm9uZSIgc3Ryb2tlPSIjZmZmIiBzdHJva2Utd2lkdGg9IjIuMiIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBzdHJva2UtbGluZWpvaW49InJvdW5kIj48cGF0aCBkPSJNMTIgMi41IDQgNS42djUuOWMwIDQuOSAzLjMgOC4zIDggMTAgNC43LTEuNyA4LTUuMSA4LTEwVjUuNnoiLz48cGF0aCBkPSJNOC4zIDEybDIuNiAyLjYgNC44LTUiLz48L3N2Zz4%3D&style=flat-square" alt="长期维护：持续更新中"></a>
</p>

JinkraFireworks 是 Minecraft 服务器的烟花秀插件。在浏览器里把烟花弹拖到时间线上，进游戏选一块空地，到点就会自动燃放。

<p align="center">
  <a href="#编排烟花"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/scene-editor-dark.svg"><img src="images/ui/zh-CN/scene-editor-light.svg" width="400" alt="在网页上编排：把烟花弹拖到时间线上，浏览器里实时预览"></picture></a>
  <a href="#编排烟花"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/scene-text-dark.svg"><img src="images/ui/zh-CN/scene-text-light.svg" width="400" alt="烟花写字：文字和 LOGO 图片，都能在天上炸开"></picture></a>
  <a href="#选点和朝向"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/scene-place-dark.svg"><img src="images/ui/zh-CN/scene-place-light.svg" width="400" alt="在游戏里选点：范围框跟着准星走，左键确认，右键旋转"></picture></a>
  <a href="#定时和倒计时"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/scene-exact-dark.svg"><img src="images/ui/zh-CN/scene-exact-light.svg" width="400" alt="整点炸开：第一发可以对准零点爆炸，到点自动燃放"></picture></a>
  <a href="#观众互动"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/scene-crowd-dark.svg"><img src="images/ui/zh-CN/scene-crowd-light.svg" width="400" alt="观众也能放：点左键或发祝福，放出带自己名字的烟花"></picture></a>
  <a href="#性能"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/scene-light-dark.svg"><img src="images/ui/zh-CN/scene-light-light.svg" width="400" alt="不拖累服务器：限制数量和带宽，服务器变慢时自动减少点缀"></picture></a>
</p>

<p align="center">
  <a href="#命令"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/nav-commands-dark.svg"><img src="images/ui/zh-CN/nav-commands-light.svg" width="130" alt="命令"></picture></a>
  <a href="#性能"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/nav-speed-dark.svg"><img src="images/ui/zh-CN/nav-speed-light.svg" width="130" alt="性能"></picture></a>
  <a href="#工作方式"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/nav-how-dark.svg"><img src="images/ui/zh-CN/nav-how-light.svg" width="130" alt="工作方式"></picture></a>
  <a href="#更新"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/nav-update-dark.svg"><img src="images/ui/zh-CN/nav-update-light.svg" width="130" alt="更新"></picture></a>
  <a href="#常见问题"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/nav-faq-dark.svg"><img src="images/ui/zh-CN/nav-faq-light.svg" width="130" alt="常见问题"></picture></a>
  <a href="#版权"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/nav-copyright-dark.svg"><img src="images/ui/zh-CN/nav-copyright-light.svg" width="130" alt="版权"></picture></a>
</p>

## 快速开始

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/steps-1-dark.svg"><img src="images/ui/zh-CN/steps-1-light.svg" width="264" alt="1. 放进 plugins：下载 jar，重启一次服务器"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/steps-2-dark.svg"><img src="images/ui/zh-CN/steps-2-light.svg" width="264" alt="2. 选一块空地：输入 /jfw place demo，左键确认"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/steps-3-dark.svg"><img src="images/ui/zh-CN/steps-3-light.svg" width="264" alt="3. 放给大家看：输入 /jfw play demo，或者定好时间"></picture>
</p>

**你需要**：Paper 1.21.11 或它的分支，Java 21 以上，以及 OP 或权限 `jinkrafireworks.admin`。插件在 Leaf 1.21.11 上测试过，不依赖其他插件。

1. 从 [Releases](https://github.com/Jinkra/jinkra-firework/releases/latest) 下载 `JinkraFireworks.jar`，放进 `plugins`，重启服务器。
2. 插件自带一场 35 秒的示例 `demo`。输入 `/jfw place demo`，看向一块空地，左键确认。
3. 先自己看一遍，再放给所有人：

   ```text
   /jfw test demo      只放给自己看
   /jfw play demo      放给所有人
   ```

4. 想改成自己的样子，输入 `/jfw web`，点击复制链接，在浏览器里打开。

> [!NOTE]
> 编辑器默认只能在服务器本机打开。服务器在远处时，先在自己的电脑上建立 SSH 隧道，保持窗口打开，再打开链接：
>
> ```bash
> ssh -N -L 8766:127.0.0.1:8766 用户名@服务器地址
> ```

## 编排烟花

<p align="center">
  <img src="images/editor.webp" width="100%" alt="网页编辑器：上方预览，下方是时间线">
</p>

把左侧的烟花弹拖到时间线上想要的时刻，右侧调参数，上方马上看到效果。底部的负载条变红时，把烟花错开一些。

- **造型**：扇形、依次燃放、巨型球和巨型环，可以多层变色，升空时还能拖出彩色光柱。
- **断线也能编辑**：草稿自动存在浏览器里，重连后再保存。没有服务器时，直接打开 `core/resources/editor.html` 也能用，再导出、导入文件。
- **换地方不用重做**：坐标都是相对的，同一场演出可以换位置、换朝向。

<p align="center">
  <img src="images/text.webp" width="100%" alt="用烟花写出 HELLO">
</p>

**文字和 LOGO** 有两种放法。真烟花是每个点炸开一发小烟花，约 2.5 秒散去；粒子更清晰，可以停留几秒。文字支持中文，LOGO 选透明底或纯色底的图片。

网页预览是近似效果，以游戏内试放为准。更多技巧见 [使用说明](使用说明.md#二编排)。

## 选点和朝向

输入 `/jfw place 演出ID`，范围框会跟着准星走。

| 操作 | 作用 |
|---|---|
| 左键 | 确认 |
| 右键 | 旋转 15°，潜行时反向 |
| 潜行 + 左键 | 取消 |

金色箭头指向远离观众的方向，海晶灯是发射点。只想改方向时，站在观众的位置看向烟花，输入 `/jfw face 演出ID`，文字就会正对你。

## 定时和倒计时

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/timing-1-dark.svg"><img src="images/ui/zh-CN/timing-1-light.svg" width="264" alt="对准爆炸时刻：按北京时间，第一发准点炸开"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/timing-2-dark.svg"><img src="images/ui/zh-CN/timing-2-light.svg" width="264" alt="重启接着放：晚 60 秒以内，从对应进度继续"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/timing-3-dark.svg"><img src="images/ui/zh-CN/timing-3-light.svg" width="264" alt="自动入夜：开场前滑到午夜，放完时间继续走"></picture>
</p>

```text
/jfw schedule demo 2027-12-31 00:00:00
```

- 时间按**北京时间**，和服务器时区无关。默认是第一发在这一刻**爆炸**，末尾加 `launch` 就改成在这一刻**升空**。
- 开始前约 30 秒读取演出内容，之后再改就不生效了。
- 聊天栏默认在剩 10、5、3、2、1 秒时播报。立即倒计时用 `/jfw countdown 演出ID`。
- 服务器晚 60 秒以内恢复，会从对应进度接着放；更晚就不放，并通知管理员。

播报文字、倒计时秒数和午夜锁定都可以在 `config.yml` 里改。

## 观众互动

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/crowd-1-dark.svg"><img src="images/ui/zh-CN/crowd-1-light.svg" width="264" alt="点左键放烟花：看向哪片夜空，就在哪里炸开"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/crowd-2-dark.svg"><img src="images/ui/zh-CN/crowd-2-light.svg" width="264" alt="聊天发祝福：说出祝福词，开一朵带名字的烟花"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/zh-CN/crowd-3-dark.svg"><img src="images/ui/zh-CN/crowd-3-light.svg" width="264" alt="点名：在场的人逐个上天，不用操作"></picture>
</p>

演出可以指定几个时段让观众参与，每一发都带着玩家的名字，每人颜色固定。全场每秒最多 12 发，人多时每人的间隔自动变长。

时段写在演出文件的 `crowd` 里，写法见 [使用说明](使用说明.md#七观众互动)。祝福词和点名时的文字在 `config.yml` 里改，不需要就把 `interactive` 设为 `false`。

## 提醒观众调画面

定时燃放前 30、10、2、1 分钟，插件会检查每个人的渲染距离和粒子设置。没调好的人面前会展开一块只有自己看得到的面板，改好后自动变成“完成”。

随时可以用 `/jfw tips` 提醒所有人，玩家用 `/jfw check` 打开自己的面板。云和音量服务器读不到，要玩家自己看一眼。

云会挡住高空的烟花。想直接去掉主世界的云，可以装 Releases 里的 `jinkra-no-clouds.zip` 数据包，只适合 1.21.11。

## 命令

`help`、`info`、`check`、`quality` 所有人可用，其余需要权限。

| 命令 | 作用 |
|---|---|
| `/jfw help` | 帮助，点指令就能用 |
| `/jfw web` | 编辑器链接 |
| `/jfw list` | 演出列表 |
| `/jfw place ID`、`/jfw face ID` | 选点、改朝向 |
| `/jfw test ID [第几秒]` | 只给自己看 |
| `/jfw play ID [第几秒]` | 放给所有人 |
| `/jfw countdown ID [秒数]` | 倒计时后燃放，默认 10 秒 |
| `/jfw schedule ID 日期 时间` | 定时燃放 |
| `/jfw schedule list`、`/jfw unschedule 编号` | 查看、取消定时 |
| `/jfw stop [ID]` | 立即停止，不带 ID 时全部停止 |
| `/jfw tips`、`/jfw check` | 提醒所有人、打开自己的画面面板 |
| `/jfw quality 高\|中\|低\|关` | 自己的画质，默认“中” |
| `/jfw status` | 查看负载 |
| `/jfw reload` | 重载核心和配置 |

## 性能

主体用原版烟花火箭，爆炸由玩家自己的电脑渲染，粒子只做点缀。

| 限制 | 默认值 | 配置项 |
|---|---|---|
| 同时存在的火箭 | 150 | `max-rockets` |
| 粒子总上行带宽 | 40 Mbps | `max-mbps` |
| 点缀减半 | 每 tick 超过 35 毫秒 | `soft-mspt` |
| 只放主体 | 每 tick 超过 45 毫秒 | `hard-mspt` |

玩家觉得卡时，可以自己输入 `/jfw quality 低`，会少放一部分烟花，文字不受影响。正式燃放前先彩排一次，用 `/jfw status` 看实际负载。

## 工作方式

<p align="center">
  <img src="images/ui/zh-CN/arch.svg" width="100%" alt="网页编辑器 → 演出文件 → 选点 / 定时 / 互动 → 燃放 → 玩家客户端">
</p>

- **演出**存成 `plugins/JinkraFireworks/shows/演出ID.json`。
- **插件分两层**：很薄的加载器，加上可以热替换的核心，更新核心不用重启。
- **编辑器**只监听服务器本机，链接里带令牌。拿到链接又能连上服务器的人就能控制燃放，不要外传。

结构和取舍见 [设计方案](设计方案.md)。

## 客户端版本

推荐和服务端同版本。装了 ViaVersion 和 ViaBackwards 时，旧版客户端也能看：

| 客户端 | 效果 |
|---|---|
| 1.21.4 及以上 | 完整 |
| 1.19.4 ～ 1.21.3 | 原版烟花正常，粒子文字和立体图案简化成粉尘 |
| 1.19.4 以下、基岩版 | 只有原版烟花和聊天提示可靠 |

## 更新

- **只更新核心**：用新的 `core.jar` 覆盖 `plugins/JinkraFireworks/core.jar`，输入 `/jfw reload`，不用重启。
- **完整更新**：更换 `plugins/JinkraFireworks.jar` 并重启。更新说明写了“加载器有改动”时用这种方式。

演出、选点、定时和配置都会保留。新核心加载失败时，会继续用旧的。每个版本的变化见 [更新日志](CHANGELOG.md)。

## 常见问题

<details open>
<summary><b>链接打不开？</b></summary>

服务器不在你的电脑上时，要先建立 SSH 隧道，见 [快速开始](#快速开始)。也可以开启 HTTPS 登录，从外网直接打开，见 [使用说明](使用说明.md#不用隧道从外网直接打开默认关闭)。

</details>

<details open>
<summary><b>文字是反的？</b></summary>

站在观众的位置看向烟花，输入 `/jfw face 演出ID`。

</details>

<details open>
<summary><b>有人看不到烟花？</b></summary>

让他输入 `/jfw check`，检查渲染距离和粒子设置，再用 `/jfw quality` 确认画质没有选“关”。

</details>

<details open>
<summary><b>范围框提示路线被挡住？</b></summary>

换一块空地，或者在编辑器里调低高度。

</details>

## 从源码编译

<details open>
<summary><b>编译和目录</b></summary>

需要 Windows、JDK 21 以上，和一个启动过一次的 Paper 或 Leaf 1.21.11 服务端，编译时会借用其中的 `libraries`。

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1 -Server "服务端文件夹" -Jdk "JDK 文件夹"
```

成品在 `dist`：`JinkraFireworks.jar` 是完整插件，`core.jar` 是可以热替换的核心。

| 目录 | 内容 |
|---|---|
| `loader/` | 加载器，改动后要重启 |
| `core/` | 核心和网页编辑器，可以热替换 |
| `datapack/` | 可选的数据包，去掉主世界的云 |
| `test/probe/` | 测试用的探针插件 |
| `images/ui/build.py` | 生成本页的配图 |

</details>

## 反馈

遇到问题请提 [Issue](https://github.com/Jinkra/jinkra-firework/issues)，写上插件版本、服务端版本和控制台里的报错。不要发编辑器链接，里面有令牌。

## 版权

版权所有 © 2026-2027 Jinkra。本仓库没有附带开源许可证。本插件不是 Minecraft 官方产品，与 Mojang 和 Microsoft 没有关联。

<p align="center">© Made by <a href="https://github.com/Jinkra">Jinkra</a></p>
