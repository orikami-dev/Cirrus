<p align="center">
  <img src="docs/images/cirrus-icon.png" width="128" alt="Cirrus">
</p>

<h1 align="center">Cirrus</h1>
<p align="center">A calm, ad-free video app for Android TV.<br>by ORIKAMI</p>

<p align="center">
  <a href="https://github.com/orikami-dev/cirrus/releases/latest">⬇️ <b>Download Cirrus</b></a>
  ·
  <a href="https://github.com/orikami-dev/cirrus/releases">📦 All versions</a>
  ·
  <a href="CHANGELOG.md">📝 Changelog</a>
</p>

<p align="center">
  <img src="docs/screenshots/home.webp" width="420" alt="Home">
  <img src="docs/screenshots/library.webp" width="420" alt="Library">
  <br>
  <img src="docs/screenshots/explore.webp" width="420" alt="Explore">
  <img src="docs/screenshots/player.webp" width="420" alt="Player">
  <br>
  <img src="docs/screenshots/settings.webp" width="420" alt="Settings">
  <img src="docs/screenshots/themes.webp" width="420" alt="Themes">
  <br><sub>The videos and channels in these pictures are made up.</sub>
</p>

---

## 📺 What it is

Cirrus plays YouTube on a TV, with the interface of [Breeze](https://github.com/orikami-dev/breeze). It is a fork of [SmartTube](https://github.com/yuliskov/SmartTube) by Yuriy Liskov, under the MIT license: the playback engine, the settings and the access to YouTube are SmartTube's, the screens are new.

It is made for the remote and for TVs only, not for phones.

## ✨ Features

| | |
|---|---|
| 🏠 **Home** | The video you are on, large at the top, with its preview if you want. Under it, your videos to resume, your subscriptions and your recommendations. A menu on the left opens with the remote. |
| 🧭 **Explore** | Music, gaming, news, live, sports, shorts and kids, in a strip at the top. The videos follow at once. |
| 📁 **Library** | One page: the new videos of your subscriptions, your playlists, your videos, then each channel. |
| 🕘 **History** | One click away, in the menu. |
| ▶️ **Player** | Seven buttons, the others under "More" with their current value. Quality up to 8K, 60 fps and HDR when the TV follows, speed, subtitles, chapters, comments and live chat. |
| ⏭️ **SponsorBlock** | Skips the sponsored parts, the intros and the outros. You choose which ones. |
| 🏷️ **DeArrow** | Optional: replaces the clickbait titles and pictures. |
| ⚙️ **Settings** | Seven categories on one page, each option with its current value. The full lists of SmartTube stay under "Advanced". |
| 🎨 **Themes** | Eight themes, shown at once. The icon of the app follows. |
| 👤 **Accounts** | With or without an account. Several accounts, each with its own password if you want one. |
| 📱 **From your phone** | Send a video from the YouTube app of your phone, with a code. |
| ⬆️ **Updates** | Cirrus says when a new version exists and what is new, then installs it if you want. The file is checked first. |
| 🎵 **With Breeze** | If [Breeze](https://github.com/orikami-dev/breeze) is on the TV, "Listen in Breeze" plays the music alone, and Breeze opens its clips here. |

### 🔒 Privacy

- No ads, no analytics, no tracking, no access to the microphone.
- No server of ours is involved.
- What is sent, and to whom, is written in [PRIVACY.md](PRIVACY.md).

## 📲 Install

1. Download the file of your TV from the [latest release](https://github.com/orikami-dev/cirrus/releases/latest). Most TVs and TV boxes need `Cirrus-armeabi-v7a.apk` (32-bit). `Cirrus.apk` is for the 64-bit ones. If one will not install, take the other.
2. Open it on the TV, with a USB stick or a file manager, and allow the installation if Android asks.

Cirrus needs Android 6 or later. It installs beside SmartTube and replaces nothing.

After that, Cirrus offers its new versions itself. To look for one at any time: Settings > About.

## 🛠️ Build from source

Requires JDK 17 and the Android SDK (platform 34, build-tools 30.0.3, NDK 21.0.6113669).

```sh
git clone --recurse-submodules https://github.com/orikami-dev/cirrus.git
cd cirrus
./gradlew :smarttubetv:assembleStcirrusDebug
```

The APKs are in `smarttubetv/build/outputs/apk/stcirrus/`. Most TVs run the 32-bit one, `armeabi-v7a`. Release builds are signed with your own key: `keystore.properties` at the root, ignored by git.

| Folder | Content |
|---|---|
| `smarttubetv/src/stcirrus/` | Cirrus's own code: screens, themes, player, links with the other apps |
| `smarttubetv/src/testStcirrus/` | Tests, which also draw the screens as pictures |
| `smarttubetv/cirrus.gradle` | Version and settings of the build |
| Everything else | SmartTube's code, kept close to upstream to follow its updates |

The few places where Cirrus changes SmartTube's files are listed in [UPSTREAM-TOUCHPOINTS.md](smarttubetv/src/stcirrus/UPSTREAM-TOUCHPOINTS.md).

## 🤝 Contributing

Bug reports and ideas are welcome in [Issues](https://github.com/orikami-dev/cirrus/issues). If the same problem exists in SmartTube, it is best reported [there](https://github.com/yuliskov/SmartTube/issues) too.

## ⚖️ Credits and license

Cirrus is a modified version of [SmartTube](https://github.com/yuliskov/SmartTube) by Yuriy Liskov and its contributors, distributed like it under the MIT license (see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md)). To support SmartTube: [patreon.com/smarttube](https://www.patreon.com/smarttube).

SponsorBlock and DeArrow are made by Ajay Ramachandran and their communities.

Cirrus is not affiliated with or endorsed by SmartTube, YouTube, Google or any other service it works with.
