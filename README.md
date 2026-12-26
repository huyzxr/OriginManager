# OriginManager

<p align="center"><img src="art/icon-preview.png" width="320" alt="OriginManager icon"></p>

App chỉnh xung nhịp CPU/GPU **đơn giản nhất** cho máy vivo / iQOO chạy OriginOS (Snapdragon) đã root — một màn hình, không quảng cáo, không thư viện ngoài (~40 KB).

> Thử nghiệm trên **iQOO Z9 Turbo (Snapdragon 8s Gen 3, OriginOS)** với SukiSU (KernelSU). Cần quyền root.

## Tính năng

- **CPU theo từng cụm** (tiết kiệm / hiệu năng / Prime): xung hiện tại cập nhật mỗi giây, chọn **Tối đa / Tối thiểu / Governor**. Tự bổ sung mức boost cao nhất (vd. 2803 / 3014 MHz) vốn không nằm trong `scaling_available_frequencies`.
- **GPU Adreno**: Tối đa / Tối thiểu.
- **Bus bộ nhớ** (DDR / LLCC / L3): xem tốc độ hiện tại, công tắc **khóa ở mức cao nhất** (không ép xung — vẫn trong dải chip cho phép).
- Nhiệt độ CPU / GPU / vỏ máy / pin trực tiếp.
- Nút **Áp dụng** (đọc lại để báo mức nào bị hệ thống chặn) và **Mặc định**.
- Thẻ **Tác giả** (avatar GitHub tự đồng bộ) và **Nguồn GitHub** (báo khi có bản mới).
- Giao diện sáng / tối theo hệ thống.

## Dùng cùng module Thermal Killer

Khi cài module [vivo/iQOO Thermal Killer](https://github.com/huyzxr/vivo-iqoo-thermal-killer) (v2.9.14+):

- Bấm **Áp dụng** → app gửi đúng mức bạn chọn cho module (`service.sh --save-clocks`) → module **giữ đúng mức đó**, kể cả sau khi root lại. Không còn lưu nhầm sàn min bị vivo nâng tạm khi chạm màn hình.
- **Khóa bus bộ nhớ** do module giữ (`--bus-lock`): tự thả khi tắt màn hình và ở chế độ 🔋 Tiết kiệm.

Không có module: mức xung vẫn áp dụng được nhưng về mặc định sau khi khởi động lại.

## Cài đặt

1. Tải `OriginManager-vX.Y.apk` ở [Releases](https://github.com/huyzxr/OriginManager/releases) và cài.
2. Mở **SukiSU / KernelSU / Magisk → Siêu người dùng** → cấp root cho **OriginManager**.
3. Mở app (nếu báo chưa có root thì bấm **Thử lại**).

## Build

Không cần Gradle — chỉ cần JDK 17+ và Android SDK (build-tools 36, platform 36 + 28):

```sh
./build.sh          # → dist/OriginManager-vX.Y.apk
```

Lần đầu `build.sh` tự tạo khóa ký trong `keystore/` (đã nằm trong `.gitignore`, **giữ lại** để các bản sau cài đè được).

## Tác giả

**[@huyzxr](https://github.com/huyzxr)** · Giấy phép [MIT](LICENSE)
