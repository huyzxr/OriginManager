<div align="center">

<img src="art/banner.png" alt="OriginManager — chỉnh xung CPU · GPU · Bus bộ nhớ cho vivo / iQOO" width="100%">

🌐 **Tiếng Việt** · [English](README.en.md) · [中文](README.zh.md) · [Русский](README.ru.md)

[![Phiên bản](https://img.shields.io/github/v/release/huyzxr/OriginManager?style=for-the-badge&color=6A45FF&label=Phi%C3%AAn%20b%E1%BA%A3n)](https://github.com/huyzxr/OriginManager/releases/latest)
[![Lượt tải](https://img.shields.io/github/downloads/huyzxr/OriginManager/total?style=for-the-badge&color=2D6BFF&label=L%C6%B0%E1%BB%A3t%20t%E1%BA%A3i)](https://github.com/huyzxr/OriginManager/releases)
[![Giấy phép](https://img.shields.io/github/license/huyzxr/OriginManager?style=for-the-badge&color=B43CF0&label=Gi%E1%BA%A5y%20ph%C3%A9p)](LICENSE)
<br>
![Android 11+](https://img.shields.io/badge/Android-11%2B-34C759?style=flat-square&logo=android&logoColor=white)
![Root](https://img.shields.io/badge/Root-SukiSU%20%7C%20KernelSU%20%7C%20Magisk-FF9500?style=flat-square)
![Dung lượng](https://img.shields.io/badge/APK-~49%20KB-8E5CFF?style=flat-square)
![Ngôn ngữ](https://img.shields.io/badge/Ng%C3%B4n%20ng%E1%BB%AF-VI%20%C2%B7%20EN%20%C2%B7%20%E4%B8%AD%20%C2%B7%20RU-30B0C7?style=flat-square)

### [⬇️ Tải APK mới nhất](https://github.com/huyzxr/OriginManager/releases/latest) · [🌐 Trang giới thiệu](https://huyzxr.github.io/OriginManager/?lang=vi) · [🧩 Module Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer)

</div>

---

**OriginManager** là app chỉnh xung nhịp **đơn giản nhất** cho máy vivo / iQOO chạy OriginOS (Snapdragon) đã root. Một màn hình duy nhất, không quảng cáo, không thư viện ngoài, chỉ khoảng **49 KB**.

> 📱 Thử nghiệm trên **iQOO Z9 Turbo** (Snapdragon 8s Gen 3 · OriginOS · Android 16) với **SukiSU (KernelSU)**.

## ✨ Tính năng

| | |
| :--- | :--- |
| 🧠 **CPU theo từng cụm** | Cụm tiết kiệm / hiệu năng / Prime: xung hiện tại cập nhật mỗi giây, chọn **Tối đa · Tối thiểu · Governor**. Tự bổ sung mức boost cao nhất (vd. 2803 / 3014 MHz) vốn không có trong `scaling_available_frequencies`. |
| 🎮 **GPU Adreno** | Tối đa / Tối thiểu theo bảng xung của GPU. |
| ⚡ **Bus bộ nhớ** | Xem tốc độ RAM (DDR), bộ đệm LLCC và L3. Công tắc **khoá ở mức cao nhất** để khung hình đều hơn — không ép xung, vẫn trong dải chip cho phép. |
| 🌡️ **Nhiệt độ trực tiếp** | CPU · GPU · vỏ máy · pin. |
| ✅ **Áp dụng an toàn** | Đọc lại sau khi ghi và báo mức nào bị hệ thống chặn; nút **Mặc định** mở lại toàn bộ dải xung. |
| 🌐 **4 ngôn ngữ** | Tiếng Việt · English · 中文 · Русский — đổi ngay bằng nút 🌐, tự chọn theo ngôn ngữ máy. |
| 👤 **Tác giả & nguồn** | Avatar GitHub tự đồng bộ, báo khi có bản mới. |
| 🌓 **Sáng / tối** | Theo giao diện hệ thống. |

## 📸 Ảnh chụp

<p align="center"><img src="art/showcase.png" alt="Giao diện OriginManager" width="860"></p>

<table align="center">
  <tr>
    <td align="center"><img src="art/screenshots/cpu.jpg" width="270" alt="CPU"><br><sub><b>CPU theo cụm · nhiệt độ trực tiếp</b></sub></td>
    <td align="center"><img src="art/screenshots/gpu-bus.jpg" width="270" alt="GPU và bus bộ nhớ"><br><sub><b>GPU · bus bộ nhớ · Áp dụng</b></sub></td>
  </tr>
</table>

## 🧩 Dùng cùng module Thermal Killer

OriginManager phát huy tối đa khi cài cùng module **[vivo/iQOO Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer)** (v2.9.14+):

| Không có module | Có module |
| :--- | :--- |
| Mức xung áp dụng được nhưng vivo (PEM, FAS, thermal…) có thể kéo lại | Module tắt các cơ chế bóp xung của vivo và **giữ đúng mức bạn chọn** |
| Mất sau khi khởi động lại | Tự áp lại sau khi root lại |
| Khoá bus chỉ giữ tới khi khởi động lại | Khoá bus do module giữ, **tự thả khi tắt màn hình** và ở chế độ 🔋 Tiết kiệm |

Bấm **Áp dụng** → app gửi đúng mức bạn chọn cho module (`service.sh --save-clocks`), không còn lưu nhầm sàn xung bị vivo nâng tạm khi chạm màn hình.

## 📥 Cài đặt

1. Tải **`OriginManager-vX.Y.apk`** ở [Releases](https://github.com/huyzxr/OriginManager/releases/latest) và cài như app thường.
2. Mở **SukiSU / KernelSU / Magisk → Siêu người dùng** → cấp quyền root cho **OriginManager**.
3. Mở app. Nếu báo *Chưa có quyền root* thì bấm **Thử lại**.

## ❓ Câu hỏi thường gặp

<details>
<summary><b>App có ép xung vượt mức của chip không?</b></summary>

Không. Bảng xung do firmware Qualcomm cấp; mức cao nhất trong bảng là mức thiết kế của chip. App chỉ cho bạn chọn trong dải đó và không cho hệ thống tự hạ xuống. Muốn vượt mức phải có kernel riêng (cần mở khoá bootloader).
</details>

<details>
<summary><b>Có an toàn không? Khởi động lại thì sao?</b></summary>

Mọi thay đổi chỉ nằm trong RAM (`/sys`), không ghi vào phân vùng hệ thống. Khởi động lại máy là về mặc định — trừ khi bạn dùng module Thermal Killer để giữ mức xung.
</details>

<details>
<summary><b>Khoá Tối thiểu = Tối đa có tốn pin không?</b></summary>

Có. CPU/GPU luôn chạy hết công suất kể cả khi để không, máy nóng và tốn pin hơn nhiều. Nên để Tối thiểu thấp khi dùng hằng ngày; module có nút chuyển nhanh 🎮 Chơi game / 🔋 Tiết kiệm.
</details>

<details>
<summary><b>App báo "Module Thermal Killer … đã cũ"?</b></summary>

App cần module **v2.9.14 trở lên** để lưu mức xung và khoá bus vào module. Với module cũ hơn, app vẫn chỉnh xung trực tiếp nhưng module có thể kéo xung về mức cũ. Tải module mới ở [Releases của Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer/releases/latest) hoặc bấm cập nhật trong trình quản lý root.
</details>

<details>
<summary><b>App có thu thập dữ liệu không?</b></summary>

Không. App chỉ gọi GitHub API công khai để lấy avatar, thông tin tác giả và bản phát hành mới nhất.
</details>

## 🛠️ Build từ mã nguồn

Không cần Gradle — chỉ cần JDK 17+ và Android SDK (build-tools 36, platform 36 + 28):

```sh
git clone https://github.com/huyzxr/OriginManager.git
cd OriginManager
./build.sh          # → dist/OriginManager-vX.Y.apk
```

<sub>Quy trình: <code>aapt2</code> → <code>javac</code> → <code>d8</code> → <code>apksigner</code>. Lần đầu <code>build.sh</code> tự tạo khóa ký trong <code>keystore/</code> (đã nằm trong <code>.gitignore</code>).</sub>

## 👤 Tác giả

<table>
  <tr>
    <td><a href="https://github.com/huyzxr"><img src="https://github.com/huyzxr.png?size=160" width="80" alt="huyzxr"></a></td>
    <td><b><a href="https://github.com/huyzxr">@huyzxr</a></b><br>OriginManager · <a href="https://github.com/huyzxr/vivo-iqoo-thermal-killer">vivo/iQOO Thermal Killer</a></td>
  </tr>
</table>

Nếu thấy hữu ích, hãy tặng repo một ⭐ nhé!

## 📄 Giấy phép

Phát hành theo giấy phép [MIT](LICENSE).
