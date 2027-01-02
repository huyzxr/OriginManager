<div align="center">

<img src="art/banner-en.png" alt="OriginManager — CPU · GPU · memory bus clock tuner for vivo / iQOO" width="100%">

🌐 [Tiếng Việt](README.md) · **English** · [中文](README.zh.md) · [Русский](README.ru.md)

[![Release](https://img.shields.io/github/v/release/huyzxr/OriginManager?style=for-the-badge&color=6A45FF)](https://github.com/huyzxr/OriginManager/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/huyzxr/OriginManager/total?style=for-the-badge&color=2D6BFF)](https://github.com/huyzxr/OriginManager/releases)
[![License](https://img.shields.io/github/license/huyzxr/OriginManager?style=for-the-badge&color=B43CF0)](LICENSE)
<br>
![Android 12+](https://img.shields.io/badge/Android-12%2B-34C759?style=flat-square&logo=android&logoColor=white)
![Root](https://img.shields.io/badge/Root-SukiSU%20%7C%20KernelSU%20%7C%20Magisk-FF9500?style=flat-square)
![Size](https://img.shields.io/badge/APK-~6.6%20MB-8E5CFF?style=flat-square)
![UI](https://img.shields.io/badge/UI-Glasmio%20Liquid%20Glass-2D6BFF?style=flat-square)
![Languages](https://img.shields.io/badge/Languages-VI%20%C2%B7%20EN%20%C2%B7%20%E4%B8%AD%20%C2%B7%20RU-30B0C7?style=flat-square)

### [⬇️ Download latest APK](https://github.com/huyzxr/OriginManager/releases/latest) · [🌐 Website](https://huyzxr.github.io/OriginManager/?lang=en) · [🧩 Thermal Killer module](https://github.com/huyzxr/vivo-iqoo-thermal-killer)

</div>

---

**OriginManager** is an **iOS 27 Liquid Glass ([Glasmio](https://github.com/NEORUAA/Glasmio))** clock tuner and live hardware monitor for rooted vivo / iQOO phones running OriginOS (Snapdragon). No ads, ~**6.6 MB** APK (with pruned SF Symbols).

> 📱 Tested on **iQOO Z9 Turbo** (Snapdragon 8s Gen 3 · OriginOS · Android 16) with **SukiSU (KernelSU)**.

## ✨ Features

| | |
| :--- | :--- |
| 🪟 **Glasmio Liquid Glass UI** | Floating refracting bottom bar that collapses on scroll, collapsing large titles, refractive sliders, liquid morph menus, System/Light/Dark mode, Progressive Blur & Reduce Transparency toggles. |
| 🧠 **Per-cluster CPU & GPU** | Little / big / Prime clusters & Adreno GPU: `GlasmioSlider` + `GlasmioBottomSheet`, live `%` load & clock bar, smart heat/drain warning for high floors. Auto-adds top boost steps (e.g. 2803 / 3014 MHz). |
| 🎛️ **One-tap presets & profiles** | 4 built-in presets (**Saver · Smooth · Gaming · Max**) + save/delete custom profiles. Floating glass **Apply** pill rises automatically when changes are pending. |
| 📊 **Live monitor & 60s charts** | Color-coded temperatures (CPU · GPU · skin · battery), live battery power (`W` / `mA` / `V`), 3 pure-Canvas 60s sparklines, SoC / RAM / uptime info. |
| 🪟 **Floating gaming HUD** | Draggable overlay showing temps, watts, load & clocks; double-tap to switch **Compact ↔ Detailed**. |
| ⚡ **Memory bus & Thermal Killer** | Live DDR · LLCC · L3 speeds, **lock bus at max**, plus one-tap **🎮 Gaming / 🔋 Power saving** Thermal Killer switcher right in the app. |
| ✅ **Safe apply** | Reads back after writing and reports any level held by the system; **Default** reopens the full range. |
| 🌐 **4 languages · Light / dark** | Tiếng Việt · English · 中文 · Русский (instant switch via 🌐), follows system theme, direct APK update button from GitHub. |

## 📸 Screenshots

<p align="center"><img src="art/showcase.png" alt="OriginManager UI" width="860"></p>

<table align="center">
  <tr>
    <td align="center"><img src="art/screenshots/cpu.jpg" width="270" alt="CPU"><br><sub><b>Per-cluster CPU · live temperatures</b></sub></td>
    <td align="center"><img src="art/screenshots/gpu-bus.jpg" width="270" alt="GPU and memory bus"><br><sub><b>GPU · memory bus · Apply</b></sub></td>
  </tr>
</table>

## 🧩 Works best with the Thermal Killer module

Pair OriginManager with **[vivo/iQOO Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer)** (v2.9.14+):

| Without the module | With the module |
| :--- | :--- |
| Clocks apply, but vivo (PEM, FAS, thermal…) may pull them back | The module disables vivo's throttling and **keeps exactly your clocks** |
| Lost after a reboot | Re-applied after re-rooting |
| Bus lock lasts until reboot | Bus lock kept by the module, **released while the screen is off** and in 🔋 Power saving mode |

Tap **Apply** → the app sends your exact values to the module (`service.sh --save-clocks`), so floors temporarily raised by vivo's touch boost are never saved by mistake.

## 📥 Install

1. Download **`OriginManager-vX.Y.apk`** from [Releases](https://github.com/huyzxr/OriginManager/releases/latest) and install it.
2. Open **SukiSU / KernelSU / Magisk → Superuser** → grant root to **OriginManager**.
3. Open the app. If it says *No root access*, tap **Retry**.

## ❓ FAQ

<details>
<summary><b>Does it overclock beyond the chip's limits?</b></summary>

No. The frequency table comes from Qualcomm firmware; its top step is the chip's design limit. The app lets you pick within that range and stops the system from lowering it. Going beyond requires a custom kernel (unlocked bootloader).
</details>

<details>
<summary><b>Is it safe? What happens after a reboot?</b></summary>

All changes live in RAM (`/sys`) — nothing is written to system partitions. A reboot restores defaults, unless the Thermal Killer module keeps your clocks.
</details>

<details>
<summary><b>Does locking Minimum = Maximum drain the battery?</b></summary>

Yes. CPU/GPU run flat out even when idle, so the phone gets warmer and drains much faster. Keep the minimum low for daily use; the module has a quick 🎮 Gaming / 🔋 Power saving switch.
</details>

<details>
<summary><b>The app says "Thermal Killer module … is outdated"?</b></summary>

The app needs module **v2.9.14 or newer** to save clocks and the bus lock into the module. With an older module the app still sets clocks directly, but the module may pull them back. Get the new module from the [Thermal Killer releases](https://github.com/huyzxr/vivo-iqoo-thermal-killer/releases/latest) or tap update in your root manager.
</details>

<details>
<summary><b>Does the app collect any data?</b></summary>

No. It only calls the public GitHub API to fetch the avatar, author info and latest release.
</details>

## 🛠️ Build from source

Requires JDK 17+ (or 21) and Android SDK (platform 37.2, build-tools 36):

```sh
git clone https://github.com/huyzxr/OriginManager.git
cd OriginManager
./build.sh          # → dist/OriginManager-vX.Y.apk
```

<sub>Pipeline: <code>./gradlew :app:assembleRelease</code> → <code>scripts/prune_sfcompose.py</code> (prunes unused SF Symbols & 16 KB aligns) → <code>apksigner</code>. On first run <code>build.sh</code> creates a signing key in <code>keystore/</code> (git-ignored).</sub>

## 👤 Author

<table>
  <tr>
    <td><a href="https://github.com/huyzxr"><img src="https://github.com/huyzxr.png?size=160" width="80" alt="huyzxr"></a></td>
    <td><b><a href="https://github.com/huyzxr">@huyzxr</a></b><br>OriginManager · <a href="https://github.com/huyzxr/vivo-iqoo-thermal-killer">vivo/iQOO Thermal Killer</a></td>
  </tr>
</table>

If you find it useful, please give the repo a ⭐!

## 📄 License

Released under the [MIT](LICENSE) license.
