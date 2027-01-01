<p align="center">
  <img src="images/ui/en/hero.svg" width="100%" alt="JinkraFireworks: Drag a timeline. Put on a firework show.">
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <b>English</b> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.ja.md">日本語</a>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/btn-download-dark.svg"><img src="images/ui/en/btn-download-light.svg" width="200" alt="Download"></picture></a>
  <a href="#quick-start"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/btn-start-dark.svg"><img src="images/ui/en/btn-start-light.svg" width="200" alt="Quick start"></picture></a>
  <a href="使用说明.md"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/btn-manual-dark.svg"><img src="images/ui/en/btn-manual-light.svg" width="200" alt="Manual"></picture></a>
  <a href="https://github.com/Jinkra/jinkra-firework/issues"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/btn-issue-dark.svg"><img src="images/ui/en/btn-issue-light.svg" width="200" alt="Get help"></picture></a>
</p>

<p align="center">
  <a href="https://github.com/Jinkra/jinkra-firework/releases/latest"><img src="https://img.shields.io/github/v/release/Jinkra/jinkra-firework?label=version&color=ffc53d&labelColor=14173a&style=flat-square" alt="version"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/releases"><img src="https://img.shields.io/github/downloads/Jinkra/jinkra-firework/total?label=downloads&color=4fc79a&labelColor=14173a&style=flat-square" alt="downloads"></a>
  <a href="#quick-start"><img src="https://img.shields.io/static/v1?label=Paper&message=1.21.11&color=4fd6e2&labelColor=14173a&style=flat-square" alt="Paper 1.21.11"></a>
  <a href="https://github.com/Jinkra/jinkra-firework/commits/main"><img src="https://img.shields.io/static/v1?label=maintained&message=actively%20updated&color=238636&labelColor=14173a&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0ibm9uZSIgc3Ryb2tlPSIjZmZmIiBzdHJva2Utd2lkdGg9IjIuMiIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBzdHJva2UtbGluZWpvaW49InJvdW5kIj48cGF0aCBkPSJNMTIgMi41IDQgNS42djUuOWMwIDQuOSAzLjMgOC4zIDggMTAgNC43LTEuNyA4LTUuMSA4LTEwVjUuNnoiLz48cGF0aCBkPSJNOC4zIDEybDIuNiAyLjYgNC44LTUiLz48L3N2Zz4%3D&style=flat-square" alt="maintained: actively updated"></a>
</p>

JinkraFireworks is a firework show plugin for Minecraft servers. Drag shells onto a timeline in your browser, pick an open spot in the game, and the show starts on time by itself.

<p align="center">
  <a href="#designing-a-show"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/scene-editor-dark.svg"><img src="images/ui/en/scene-editor-light.svg" width="400" alt="Build shows in a browser: Drag shells onto a timeline and preview them live"></picture></a>
  <a href="#designing-a-show"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/scene-text-dark.svg"><img src="images/ui/en/scene-text-light.svg" width="400" alt="Write in the sky: Turn words and logo images into fireworks"></picture></a>
  <a href="#placing-a-show"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/scene-place-dark.svg"><img src="images/ui/en/scene-place-light.svg" width="400" alt="Place it in the game: The outline follows your crosshair. Left-click sets it, right-click turns it"></picture></a>
  <a href="#scheduling-and-countdowns"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/scene-exact-dark.svg"><img src="images/ui/en/scene-exact-light.svg" width="400" alt="Right on the hour: Time the first burst to midnight and let it start by itself"></picture></a>
  <a href="#letting-the-crowd-join-in"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/scene-crowd-dark.svg"><img src="images/ui/en/scene-crowd-light.svg" width="400" alt="The crowd joins in: Click or send a wish to launch a firework with your name on it"></picture></a>
  <a href="#performance"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/scene-light-dark.svg"><img src="images/ui/en/scene-light-light.svg" width="400" alt="Easy on the server: Caps rockets and bandwidth, and trims extras when the server slows"></picture></a>
</p>

<p align="center">
  <a href="#commands"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/nav-commands-dark.svg"><img src="images/ui/en/nav-commands-light.svg" width="130" alt="Commands"></picture></a>
  <a href="#performance"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/nav-speed-dark.svg"><img src="images/ui/en/nav-speed-light.svg" width="130" alt="Performance"></picture></a>
  <a href="#how-it-works"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/nav-how-dark.svg"><img src="images/ui/en/nav-how-light.svg" width="130" alt="How it works"></picture></a>
  <a href="#updating"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/nav-update-dark.svg"><img src="images/ui/en/nav-update-light.svg" width="130" alt="Updating"></picture></a>
  <a href="#faq"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/nav-faq-dark.svg"><img src="images/ui/en/nav-faq-light.svg" width="130" alt="FAQ"></picture></a>
  <a href="#copyright"><picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/nav-copyright-dark.svg"><img src="images/ui/en/nav-copyright-light.svg" width="130" alt="Copyright"></picture></a>
</p>

## Quick start

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/steps-1-dark.svg"><img src="images/ui/en/steps-1-light.svg" width="264" alt="1. Drop it in plugins: Download the jar and restart the server once"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/steps-2-dark.svg"><img src="images/ui/en/steps-2-light.svg" width="264" alt="2. Pick an open spot: Run /jfw place demo and left-click"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/steps-3-dark.svg"><img src="images/ui/en/steps-3-light.svg" width="264" alt="3. Start the show: Run /jfw play demo or set a time"></picture>
</p>

**You need** Paper 1.21.11 or a fork of it, Java 21 or later, and OP or the `jinkrafireworks.admin` permission. The plugin is tested on Leaf 1.21.11 and needs no other plugins. The editor and in-game text are in Simplified Chinese.

1. Download `JinkraFireworks.jar` from [Releases](https://github.com/Jinkra/jinkra-firework/releases/latest), put it in `plugins` and restart the server.
2. A 35-second sample show called `demo` is included. Run `/jfw place demo`, look at an open spot and left-click.
3. Watch it yourself first, then play it for everyone:

   ```text
   /jfw test demo      only you can see it
   /jfw play demo      everyone can see it
   ```

4. To make it your own, run `/jfw web`, click to copy the link and open it in a browser.

> [!NOTE]
> By default the editor only opens on the server machine itself. For a remote server, start an SSH tunnel on your computer, keep that window open, then open the link:
>
> ```bash
> ssh -N -L 8766:127.0.0.1:8766 user@server-address
> ```

## Designing a show

<p align="center">
  <img src="images/editor.webp" width="100%" alt="The web editor, with the preview on top and the timeline below">
</p>

Drag a shell from the left onto the timeline, adjust it on the right, and see the result above. If the load bar at the bottom turns red, spread the fireworks out a little.

- **Shapes**: fans, sequences, giant balls and giant rings, with several layers of changing color. Shells can also leave a colored trail as they rise.
- **Works offline**: drafts are kept in your browser, so you can save them after reconnecting. Without a server, open `core/resources/editor.html` directly and export or import the file.
- **Move it anywhere**: all positions are relative, so the same show can be placed and turned wherever you like.

<p align="center">
  <img src="images/text.webp" width="100%" alt="HELLO written in fireworks">
</p>

**Text and logos** come in two styles. Real fireworks burst a small shell at each dot and fade in about 2.5 seconds. Particles are sharper and can stay for a few seconds. For logos, use an image with a transparent or plain background.

The browser preview is an approximation, so always check the show in the game. There are more tips in the [manual (Chinese)](使用说明.md#二编排).

## Placing a show

Run `/jfw place <show>` and an outline follows your crosshair.

| Action | Result |
|---|---|
| Left-click | Confirm |
| Right-click | Turn 15°, or the other way while sneaking |
| Sneak + left-click | Cancel |

The gold arrow points away from the audience, and sea lanterns mark the launch points. To change only the direction, stand where the audience will be, look toward the show and run `/jfw face <show>`. Text will then face you.

## Scheduling and countdowns

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/timing-1-dark.svg"><img src="images/ui/en/timing-1-light.svg" width="264" alt="Timed to the burst: The first shell bursts on the second, Beijing time"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/timing-2-dark.svg"><img src="images/ui/en/timing-2-light.svg" width="264" alt="Survives a restart: Up to 60 seconds late, it picks up at the right point"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/timing-3-dark.svg"><img src="images/ui/en/timing-3-light.svg" width="264" alt="Night falls: The sky slides to midnight, then time moves on"></picture>
</p>

```text
/jfw schedule demo 2027-12-31 00:00:00
```

- Times are always in **Beijing time (UTC+8)**, whatever the server’s time zone. By default the first shell **bursts** at that moment. Add `launch` at the end to have it **lift off** then instead.
- The show is loaded about 30 seconds before it starts. Later edits won’t apply.
- Chat announces 10, 5, 3, 2 and 1 seconds to go. For an immediate countdown, use `/jfw countdown <show>`.
- If the server comes back up to 60 seconds late, the show continues from the right point. Any later and it’s skipped, and admins are told.

You can change the announcement text, the countdown and the switch to midnight in `config.yml`.

## Letting the crowd join in

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/crowd-1-dark.svg"><img src="images/ui/en/crowd-1-light.svg" width="264" alt="Click to launch: Look at the sky and click. It bursts right there"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/crowd-2-dark.svg"><img src="images/ui/en/crowd-2-light.svg" width="264" alt="Send a wish: Say a wish word in chat for a firework with your name"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="images/ui/en/crowd-3-dark.svg"><img src="images/ui/en/crowd-3-light.svg" width="264" alt="Roll call: Everyone present goes up one by one"></picture>
</p>

A show can have time slots where the audience takes part. Every firework carries the player’s name, and each player keeps one color. There are at most 12 a second across the server, so the wait between shots grows with the crowd.

Time slots go under `crowd` in the show file, as described in the [manual (Chinese)](使用说明.md#七观众互动). Wish words and the roll call title are in `config.yml`. To turn it all off, set `interactive` to `false`.

## Helping players see the show

At 30, 10, 2 and 1 minutes before a scheduled show, the plugin checks each player’s render distance and particle setting. Anyone who needs to change something sees a panel that’s visible only to them, and each item is ticked off once it’s fixed.

Run `/jfw tips` to remind everyone at any time. Players can open their own panel with `/jfw check`. The server can’t read cloud or volume settings, so players need to check those themselves.

Clouds can hide high fireworks. To remove them from the overworld, install the `jinkra-no-clouds.zip` data pack from Releases. It’s for 1.21.11 only.

## Commands

Everyone can use `help`, `info`, `check` and `quality`. The rest need permission.

| Command | What it does |
|---|---|
| `/jfw help` | Help, with clickable commands |
| `/jfw web` | Link to the editor |
| `/jfw list` | List shows |
| `/jfw place ID`, `/jfw face ID` | Choose a spot, change the direction |
| `/jfw test ID [second]` | Play it just for you |
| `/jfw play ID [second]` | Play it for everyone |
| `/jfw countdown ID [seconds]` | Count down, then play. 10 seconds by default |
| `/jfw schedule ID date time` | Schedule a show |
| `/jfw schedule list`, `/jfw unschedule number` | View or cancel schedules |
| `/jfw stop [ID]` | Stop now, or stop everything without an ID |
| `/jfw tips`, `/jfw check` | Remind everyone, or open your own panel |
| `/jfw quality 高\|中\|低\|关` | Your own quality: high, medium, low or off. Medium by default |
| `/jfw status` | View the load |
| `/jfw reload` | Reload the core and config |

## Performance

Shows are built from vanilla firework rockets, whose bursts are drawn by each player’s own computer. Particles are only used for extras.

| Limit | Default | Setting |
|---|---|---|
| Rockets at once | 150 | `max-rockets` |
| Total particle upload | 40 Mbps | `max-mbps` |
| Extras cut in half | Over 35 ms per tick | `soft-mspt` |
| Main fireworks only | Over 45 ms per tick | `hard-mspt` |

Players whose game stutters can run `/jfw quality 低` (low) to see fewer fireworks. Text stays visible. Rehearse before the real show and check the load with `/jfw status`.

## How it works

<p align="center">
  <img src="images/ui/en/arch.svg" width="100%" alt="Web editor → Show file → Placement / Schedule / Crowd → Launch → Game client">
</p>

- **Shows** are saved as `plugins/JinkraFireworks/shows/<show>.json`.
- **The plugin has two parts**: a thin loader and a core that can be swapped while the server runs, so updating the core needs no restart.
- **The editor** only listens on the server machine, and its link contains a token. Anyone who has the link and can reach the server can control the fireworks, so keep it private.

The [design notes (Chinese)](设计方案.md) explain the structure and the trade-offs.

## Client versions

The same version as the server works best. With ViaVersion and ViaBackwards, older clients can watch too:

| Client | What they see |
|---|---|
| 1.21.4 and later | Everything |
| 1.19.4 to 1.21.3 | Vanilla fireworks as normal. Particle text and 3D patterns become plain dust |
| Before 1.19.4, and Bedrock | Only vanilla fireworks and chat messages are reliable |

## Updating

- **Core only**: replace `plugins/JinkraFireworks/core.jar` with the new one and run `/jfw reload`. No restart needed.
- **Full update**: replace `plugins/JinkraFireworks.jar` and restart. Do this when the release notes say “加载器有改动” (the loader has changed).

Shows, placements, schedules and settings are kept. If the new core can’t load, the old one keeps running. See the [changelog (Chinese)](CHANGELOG.md) for each version.

## FAQ

<details open>
<summary><b>The editor link won’t open</b></summary>

If the server isn’t on your computer, you need an SSH tunnel first. See [Quick start](#quick-start). You can also turn on HTTPS sign-in to open it from the internet, as described in the [manual (Chinese)](使用说明.md#不用隧道从外网直接打开默认关闭).

</details>

<details open>
<summary><b>The text is backwards</b></summary>

Stand where the audience will be, look toward the show and run `/jfw face <show>`.

</details>

<details open>
<summary><b>Someone can’t see the fireworks</b></summary>

Ask them to run `/jfw check` to check their render distance and particles, then `/jfw quality` to make sure quality isn’t set to 关 (off).

</details>

<details open>
<summary><b>The outline says a path is blocked</b></summary>

Pick another open spot, or lower the height in the editor.

</details>

## Building from source

<details open>
<summary><b>Build and folders</b></summary>

You need Windows, JDK 21 or later, and a Paper or Leaf 1.21.11 server that has been started once. The build uses its `libraries` folder.

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1 -Server "server folder" -Jdk "JDK folder"
```

The results are in `dist`: `JinkraFireworks.jar` is the full plugin and `core.jar` is the swappable core.

| Folder | Contents |
|---|---|
| `loader/` | The loader. Changes need a restart |
| `core/` | The core and the web editor, both swappable |
| `datapack/` | Optional data pack that removes overworld clouds |
| `test/probe/` | Probe plugin for testing |
| `images/ui/build.py` | Generates the graphics on this page |

</details>

## Feedback

Please open an [issue](https://github.com/Jinkra/jinkra-firework/issues) with the plugin version, the server version and any console errors. Don’t post the editor link, because it contains a token.

## Copyright

Copyright © 2026-2027 Jinkra. All rights reserved. This repository doesn’t include an open source license. This plugin is not an official Minecraft product and has no connection with Mojang or Microsoft.

<p align="center">© Made by <a href="https://github.com/Jinkra">Jinkra</a></p>
