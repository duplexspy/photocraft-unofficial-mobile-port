# PhotoCraft Pocket

<p align="center">
  <img src="packaging/android/app/src/main/assets/web/icon-256.png" width="128" height="128" alt="PhotoCraft Pocket Logo">
</p>

<p align="center">
  <b>Unofficial Mobile Port for Android</b><br>
  <i>Desktop-grade professional photo and raster editing in your pocket</i>
</p>

<p align="center">
  <a href="https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/latest"><img src="https://img.shields.io/github/v/release/duplexspy/photocraft-unofficial-mobile-port?style=for-the-badge&logo=android&label=Release&color=blue&cacheSeconds=300" alt="Latest Release"></a>
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B-green?style=for-the-badge&logo=android" alt="Android">
  <img src="https://img.shields.io/badge/Port%20By-duplexspy-purple?style=for-the-badge" alt="duplexspy">
  <img src="https://img.shields.io/badge/License-MIT%20%2F%20Apache--2.0-orange?style=for-the-badge" alt="License">
</p>

<p align="center">
  <a href="https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases"><img src="https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/total?style=for-the-badge&logo=github&label=Total%20Downloads&color=brightgreen&cacheSeconds=300" alt="Total Lifetime Downloads"></a>
  <a href="https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/latest"><img src="https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/latest/total?style=for-the-badge&label=Latest%20Downloads&color=007ec6&cacheSeconds=300" alt="Latest Release Downloads"></a>
</p>

<p align="center">
  <a href="https://discord.gg/xyTRSa9SK"><img src="https://img.shields.io/badge/Discord-Join%20Community-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Discord"></a>
  <a href="https://t.me/+hAhK5AnoAvI3Y2U1"><img src="https://img.shields.io/badge/Telegram-Join%20Chat-24A1DE?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram"></a>
</p>

---

## 📱 About PhotoCraft Pocket

**PhotoCraft Pocket** is an independent, unofficial mobile port of PhotoCraft created by **duplexspy**. It brings desktop-class photo manipulation, layer-based compositing, and raster graphics directly to Android smartphones and tablets with a tailored mobile touch interface, dynamic vertical/portrait mode, and a custom on-screen laptop chiclet keyboard.

---

## ✨ Features Added in the Mobile Port

### 🔄 Dynamic Vertical (Portrait) & Landscape Mode
* **Full Orientation Support (`fullSensor`)**: Unlike standard desktop ports locked to landscape, PhotoCraft Pocket dynamically adapts to both **vertical portrait mode** on handheld smartphones and **horizontal landscape mode** on tablets and foldables.
* **Responsive Canvas & UI**: Tool palettes, layers panel, and canvas automatically adjust to vertical mobile screen aspect ratios.
* **Dynamic DPI Scaling Modal**: Switch scaling on the fly (100%, 125%, 150%, 175%, 200%) via long-press on Back or touch header controls.

### 🖼️ Magic-Byte Sniffing & MediaStore Export Fixes
* **Photoshop PSD Project Sniffing**: Automatically identifies native layered project files (`8BPS` magic bytes) and assigns `.psd` (`image/vnd.adobe.photoshop`), preventing corrupted file errors when viewing saved files in Android image galleries.
* **Accurate Image Exporting**: Flattens and registers PNG, JPG, WebP, and GIF exports with correct system MIME types and filenames directly into Android's public `Downloads` directory.

### ⌨️ Chiclet Virtual Laptop Keyboard
Because touchscreens lack physical keyboards essential for professional Photoshop-style shortcuts, a floating chiclet virtual keyboard was designed specifically for PhotoCraft:
* **Dedicated Photo Tools Palette**: 1-touch hotkeys for Move (`V`), Marquee (`M`), Lasso (`L`), Magic Wand (`W`), Crop (`C`), Eyedropper (`I`), Brush (`B`), Eraser (`E`), Paint Bucket / Gradient (`G`), Pen (`P`), Horizontal Type (`T`), Hand/Pan (`H`), Zoom (`Z`), Brush sizing (`[` and `]`), Color Swap (`X`), and Default Colors (`D`).
* **Quick Macro Actions**: Single-tap execution of `Undo` (Ctrl+Z), `Redo` (Ctrl+Y), `Duplicate Layer` (Ctrl+J), `Deselect` (Ctrl+D), `Free Transform` (Ctrl+T), `Fit on Screen` (Ctrl+0), `100% Zoom` (Ctrl+1), `New Layer` (Ctrl+Shift+N), and `Merge Down` (Ctrl+E).
* **Full Laptop QWERTY Mode**: Latched/locked modifiers (`Ctrl`, `Alt`, `Shift`, `Meta`, `Caps`), function keys (`F1`–`F12`), number row, arrow keys, and full text typing.
* **Draggable Floating Toggle**: A persistent button that can be positioned anywhere on screen and toggles the virtual keyboard with a tap.

### 📂 Native Android File Chooser & Storage Access
* Seamlessly integrates with the Android system document provider (`ACTION_GET_CONTENT` / `ACTION_OPEN_DOCUMENT`).
* Directly open and export `.psd`, `.png`, `.jpg`, `.svg`, `.tiff`, `.webp`, `.ora`, and `.pcraft` documents from device storage, SD cards, or cloud drives.

### ⚡ 100% Offline Standalone WebAssembly Engine
* **Hardware-Accelerated WebGL2 Surface**: Renders smoothly through an optimized WebGL2 canvas embedded inside Android WebView.
* **Zero Cloud Dependence**: Self-contained APK packaging all WebAssembly runtime modules, shaders, and UI assets locally. No internet connection required.

---

## 📥 Downloads

Download the latest pre-built signed APK directly from this repository:

* 📱 **[PhotoCraft-v0.23.1-release.apk](release/PhotoCraft-v0.23.1-release.apk)**: Latest signed standalone release installer.
* 📦 You can also view previous builds in the [Releases](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases) section.

### 📊 Total Lifetime Downloads (All Releases)

<p>
  <a href="https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases"><img src="https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/total?style=for-the-badge&logo=github&label=All%20Releases%20Total&color=brightgreen&cacheSeconds=300" alt="All Releases Lifetime Downloads"></a>
</p>

| Version | Release Tag | Package | Total Downloads |
| :--- | :--- | :--- | :--- |
| **Latest (Auto-Redirect)** | [`releases/latest`](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/latest) | [Open Latest Release](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/latest) | ![Latest downloads](https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/latest/total?style=flat-square&color=007ec6&label=latest&cacheSeconds=300) |
| **v0.23.2** | [`v0.23.2-pocket`](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/tag/v0.23.2-pocket) | [`photocraft-pocket-v0.23.2.apk`](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/download/v0.23.2-pocket/photocraft-pocket-v0.23.2.apk) | ![v0.23.2 downloads](https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/v0.23.2-pocket/total?style=flat-square&color=blue&label=downloads&cacheSeconds=300) |
| **v0.23.1** | [`v0.23.1-pocket`](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/tag/v0.23.1-pocket) | [`PhotoCraft-v0.23.1-release.apk`](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/download/v0.23.1-pocket/PhotoCraft-v0.23.1-release.apk) | ![v0.23.1 downloads](https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/v0.23.1-pocket/total?style=flat-square&color=blue&label=downloads&cacheSeconds=300) |
| **v0.6.0** | [`v0.6.0-pocket`](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/tag/v0.6.0-pocket) | [`photocraft-pocket.apk`](https://github.com/duplexspy/photocraft-unofficial-mobile-port/releases/download/v0.6.0-pocket/photocraft-pocket.apk) | ![v0.6.0 downloads](https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/v0.6.0-pocket/total?style=flat-square&color=blue&label=downloads&cacheSeconds=300) |
| **Lifetime Total (Every Release)** | All Tags | Combined Releases | ![Total lifetime downloads](https://img.shields.io/github/downloads/duplexspy/photocraft-unofficial-mobile-port/total?style=flat-square&color=brightgreen&label=total&cacheSeconds=300) |

### System Requirements
* **OS**: Android 8.0 (Oreo) or newer
* **Architecture**: ARM64 / AArch64 / x86_64
* **Storage**: ~75 MB free space

---

## 💬 Community & Support

Join the community to get updates, report bugs, or share your work:

* 🎮 **Discord Server**: [discord.gg/xyTRSa9SK](https://discord.gg/xyTRSa9SK)
* ✈️ **Telegram Group**: [t.me/+hAhK5AnoAvI3Y2U1](https://t.me/+hAhK5AnoAvI3Y2U1)
* 👤 **Direct Contact**: Discord `@duplexspy`

---

## 📜 Credits

* **Mobile Port & Virtual Keyboard**: Ported, adapted, and maintained by **duplexspy**.
* **Original Engine**: Desktop engine based on ArtCraft's PhotoCraft by Storyteller (`storytold`).
