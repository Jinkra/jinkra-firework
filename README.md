# JinkraFireworks

Minecraft 烟花秀插件：在网页时间线上编排，到点自动燃放。

![网页编辑器](docs/editor.png)

## 功能

- **网页编辑器**：把烟花弹拖到时间线上，浏览器里实时预览。支持巨型烟花、多层变色、文字和 LOGO 图片，断线也能继续编辑。
- **游戏内选点**：范围框跟着准星走，左键确认，右键旋转。同一场演出可以换位置、换朝向。
- **准点燃放**：第一发爆炸可以对准整点；服务器中途重启，能从对应进度接着放。
- **倒计时和播报**：聊天栏全局播报，燃放时天色自动滑到午夜，放完从午夜继续。
- **观众互动**：观众点左键、发祝福就能放出带自己名字的烟花，还可以给在场的人点名。
- **画面设置提醒**：开场前检测每个人的渲染距离和粒子设置，没调好的弹出面板，教他怎么调。
- **不拖累服务器**：以原版烟花为主，限制火箭数量和带宽，服务器变慢时自动减少点缀。玩家可以自选画质。
- **热重载**：更新核心用 `/jfw reload`，不用重启。

## 要求

- 服务端：Paper 1.21.11 或它的分支。在 Leaf 1.21.11 上测试过，只用了 Paper 的公开接口。
- Java 21 以上。
- 不依赖其他插件。装了 ViaVersion 时，旧版客户端也能看，效果差别见[使用说明](使用说明.md#九客户端版本)。

## 安装

1. 从 [Releases](https://github.com/Jinkra/jinkra-firework/releases) 下载 `JinkraFireworks.jar`，放进 `plugins`，重启服务器。
2. 给自己 OP 或权限 `jinkrafireworks.admin`。

## 放第一场烟花

插件自带一场 35 秒的示例 `demo`：

1. `/jfw place demo`，看向一块空地，左键确认。
2. `/jfw test demo`，只放给自己看。
3. `/jfw web`，点击复制链接，在浏览器里改成你想要的样子。编辑器默认只能在服务器本机打开，服务器在远处时[先建立 SSH 隧道](使用说明.md#一打开网页编辑器)。
4. `/jfw play demo` 放给所有人，或者定时：

```
/jfw schedule demo 2027-01-01 00:00:00
```

时间按北京时间。全部命令、编排技巧、互动和性能设置见[使用说明](使用说明.md)，更新内容见[更新日志](CHANGELOG.md)。

## 编译

需要 Windows、JDK 21 以上，和一个启动过一次的 Paper 或 Leaf 1.21.11 服务端（借用其中的 `libraries`）：

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1 -Server "服务端文件夹" -Jdk "JDK 文件夹"
```

成品在 `dist`：`JinkraFireworks.jar` 是完整插件，`core.jar` 是可以热替换的核心。

| 目录 | 内容 |
|---|---|
| `loader/` | 很薄的加载器，改动后要重启 |
| `core/` | 核心和网页编辑器，可以热替换 |
| `datapack/` | 可选的数据包，去掉主世界的云 |
| `test/probe/` | 测试用的探针插件，记录爆炸时刻和资源占用 |

结构和取舍见[设计方案](设计方案.md)。

© Made by [Jinkra](https://jinkra.slatt.cn)
