<div align="center">

<img src="art/banner-zh.svg" alt="OriginManager — vivo / iQOO CPU · GPU · 内存总线调频工具" width="100%">

🌐 [Tiếng Việt](README.md) · [English](README.en.md) · **中文** · [Русский](README.ru.md)

[![版本](https://img.shields.io/github/v/release/huyzxr/OriginManager?style=for-the-badge&color=6A45FF&label=%E7%89%88%E6%9C%AC)](https://github.com/huyzxr/OriginManager/releases/latest)
[![下载量](https://img.shields.io/github/downloads/huyzxr/OriginManager/total?style=for-the-badge&color=2D6BFF&label=%E4%B8%8B%E8%BD%BD%E9%87%8F)](https://github.com/huyzxr/OriginManager/releases)
[![许可证](https://img.shields.io/github/license/huyzxr/OriginManager?style=for-the-badge&color=B43CF0&label=%E8%AE%B8%E5%8F%AF%E8%AF%81)](LICENSE)
<br>
![Android 12+](https://img.shields.io/badge/Android-12%2B-34C759?style=flat-square&logo=android&logoColor=white)
![Root](https://img.shields.io/badge/Root-SukiSU%20%7C%20KernelSU%20%7C%20Magisk-FF9500?style=flat-square)
![体积](https://img.shields.io/badge/APK-~6.6%20MB-8E5CFF?style=flat-square)
![UI](https://img.shields.io/badge/UI-Glasmio%20Liquid%20Glass-2D6BFF?style=flat-square)
![语言](https://img.shields.io/badge/%E8%AF%AD%E8%A8%80-VI%20%C2%B7%20EN%20%C2%B7%20%E4%B8%AD%20%C2%B7%20RU-30B0C7?style=flat-square)

### [⬇️ 下载最新 APK](https://github.com/huyzxr/OriginManager/releases/latest) · [🌐 介绍页面](https://huyzxr.github.io/OriginManager/?lang=zh) · [🧩 Thermal Killer 模块](https://github.com/huyzxr/vivo-iqoo-thermal-killer)

</div>

---

**OriginManager** 是专为已 root 的 vivo / iQOO（OriginOS · 骁龙）设备打造的 **iOS 27 Liquid Glass（[Glasmio](https://github.com/NEORUAA/Glasmio)）** 调频与硬件监控应用。无广告，精简 SF Symbols 后体积约 **6.6 MB**。

> 📱 实测机型：**iQOO Z9 Turbo**（骁龙 8s Gen 3 · OriginOS · Android 16），使用 **SukiSU (KernelSU)**。

## ✨ 功能特性

| | |
| :--- | :--- |
| 🪟 **Glasmio Liquid Glass 界面** | 滚动自动折叠的液态玻璃底栏、大标题折叠、带折射镜头的滑块、液态变形菜单，支持跟随系统/浅色/深色、顶栏渐进模糊与降低透明度。 |
| 🧠 **分簇 CPU 与 GPU 调控** | 小核 / 大核 / 超大核与 Adreno GPU：`GlasmioSlider` + `GlasmioBottomSheet`，实时负载百分比与频率条，高下限发热/耗电提醒，自动补全最高加速频点（如 2803 / 3014 MHz）。 |
| 🎛️ **一键预设与自定义配置** | 4 套内置预设（**省电 · 流畅均衡 · 游戏 · 满血**）+ 保存/删除自定义配置；有未保存修改时底部自动浮出玻璃 **应用** 条。 |
| 📊 **实时监控与 60 秒图表** | 4 项变色温度（CPU · GPU · 机身 · 电池）、实时功耗（`W` / `mA` / `V`）、3 张纯 Canvas 60 秒曲线图、SoC / 内存 / 运行时间信息。 |
| 🪟 **游戏悬浮窗 HUD** | 小巧可拖动悬浮窗，实时显示温度、功耗、负载与频率；双击切换 **精简 ↔ 完整** 样式。 |
| ⚡ **内存总线与 Thermal Killer** | 查看 DDR · LLCC · L3 频率并一键锁定最高频；应用内直接切换 Thermal Killer **🎮 游戏 / 🔋 省电** 模式。 |
| ✅ **安全应用** | 写入后自动回读校验并提示被系统限制的档位；点击 **默认** 一键恢复完整频段。 |
| 🌐 **4 种语言 · 浅色/深色** | Tiếng Việt · English · 中文 · Русский（点击 🌐 即时切换），自动跟随系统主题，支持直链下载 GitHub 新版本 APK。 |

## 📸 界面截图

<p align="center"><img src="art/showcase.png" alt="OriginManager 界面" width="860"></p>

<table align="center">
  <tr>
    <td align="center"><img src="art/screenshots/cpu.jpg" width="270" alt="CPU"><br><sub><b>分核心簇 CPU · 实时温度</b></sub></td>
    <td align="center"><img src="art/screenshots/gpu-bus.jpg" width="270" alt="GPU 与内存总线"><br><sub><b>GPU · 内存总线 · 应用</b></sub></td>
  </tr>
</table>

## 🧩 搭配 Thermal Killer 模块使用

与 **[vivo/iQOO Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer)**（v2.9.14+）模块配合可发挥最强效果：

| 未安装模块 | 搭配模块 |
| :--- | :--- |
| 频率可以生效，但 vivo（PEM、FAS、温控等）可能会把频率拉回 | 模块关闭 vivo 限频机制，**持久保持你选择的精确频率** |
| 重启手机后失效 | 重新 root 后自动重新应用 |
| 总线锁定仅保持到重启前 | 由模块持续保持锁定，**熄屏或 🔋 省电模式下自动释放** |

点击 **应用** → 应用会将你选择的精确频率直接发送给模块（`service.sh --save-clocks`），避免误保存 vivo 触控升频临时拉高的频率下限。

## 📥 安装步骤

1. 在 [Releases](https://github.com/huyzxr/OriginManager/releases/latest) 下载 **`OriginManager-vX.Y.apk`** 并像普通应用一样安装。
2. 打开 **SukiSU / KernelSU / Magisk → 超级用户** → 为 **OriginManager** 授予 root 权限。
3. 打开应用。如提示 *未获得 root 权限*，点击 **重试** 即可。

## ❓ 常见问题

<details>
<summary><b>应用会超频超过芯片设计上限吗？</b></summary>

不会。频率表由高通官方固件提供，表中的最高档位就是芯片的设计上限。应用仅允许你在该范围内选择，并阻止系统自行降频。若要超频超过上限，需要刷入自定义内核（需解锁 Bootloader）。
</details>

<details>
<summary><b>安全吗？重启后会怎样？</b></summary>

所有更改仅存在于内存（`/sys`）中，不会写入系统分区。重启设备后即恢复默认设置——除非你搭配 Thermal Killer 模块来持续保持频率。
</details>

<details>
<summary><b>把最低频率锁定为等于最高频率会很耗电吗？</b></summary>

会的。即使在待机状态下 CPU/GPU 也会满频运行，发热量和耗电量都会明显增加。日常使用建议将最低频率设低；模块内支持一键切换 🎮 游戏模式 / 🔋 省电模式。
</details>

<details>
<summary><b>应用提示“Thermal Killer 模块 … 版本过旧”？</b></summary>

应用需要 **v2.9.14 及以上版本** 的模块才能将频率和总线锁定保存到模块中。旧版模块下应用仍可直接改频，但模块可能会把频率改回旧值。请前往 [Thermal Killer Releases](https://github.com/huyzxr/vivo-iqoo-thermal-killer/releases/latest) 下载新版或在 root 管理器中点击更新。
</details>

<details>
<summary><b>应用会收集任何数据吗？</b></summary>

不会。应用仅调用公开的 GitHub API 以获取作者头像、主页信息及最新版本。
</details>

## 🛠️ 从源码构建

需要 JDK 17+（或 21）与 Android SDK（platform 37.2，build-tools 36）：

```sh
git clone https://github.com/huyzxr/OriginManager.git
cd OriginManager
./build.sh          # → dist/OriginManager-vX.Y.apk
```

<sub>构建流程：<code>./gradlew :app:assembleRelease</code> → <code>scripts/prune_sfcompose.py</code>（精简 SF Symbols 并按 16 KB 对齐）→ <code>apksigner</code>。首次运行 <code>build.sh</code> 会自动在 <code>keystore/</code> 中生成签名密钥（已加入 <code>.gitignore</code>）。</sub>

## 👤 作者

<table>
  <tr>
    <td><a href="https://github.com/huyzxr"><img src="https://github.com/huyzxr.png?size=160" width="80" alt="huyzxr"></a></td>
    <td><b><a href="https://github.com/huyzxr">@huyzxr</a></b><br>OriginManager · <a href="https://github.com/huyzxr/vivo-iqoo-thermal-killer">vivo/iQOO Thermal Killer</a></td>
  </tr>
</table>

如果觉得好用，欢迎给仓库点一个 ⭐！

## 📄 许可证

本项目基于 [MIT](LICENSE) 许可证开源。
