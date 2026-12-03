# personalDNSfilter-K

Bản tùy biến từ [personalDNSfilter](http://www.zenz-solutions.de/personaldnsfilter), được tối ưu để **chạy ổn định, hạn chế tối đa tình trạng bị kill ngầm** trên điện thoại Xiaomi / Redmi / POCO chạy **HyperOS 3 Global**, đồng thời tương thích tốt với **Android 15 – 17**.

A customized fork of [personalDNSfilter](http://www.zenz-solutions.de/personaldnsfilter), optimized to **stay alive and prevent background killing** on Xiaomi / Redmi / POCO devices running **HyperOS 3 Global**, and works smoothly on **Android 15 – 17**.

---

## Tiếng Việt

### Các điểm tối ưu chính
- **Chống tắt ngầm trên HyperOS 3 Global & Android mới (15–17):**
  - Ưu tiên `FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED` cho `VpnService` trên thiết bị Xiaomi/HyperOS.
  - Bổ sung quyền bỏ qua tối ưu pin (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) và `stopWithTask="false"`.
  - **Hybrid Watchdog:** Lưu trạng thái đang bật của VPN và tự động khởi động lại khi bị hệ thống (`lmkd`/`powerkeeper`) kill ngầm thông qua `onTaskRemoved`, `JobScheduler` định kỳ và `AlarmManager` fallback.
- **Checklist thiết lập nhanh cho Xiaomi:**
  - Tự động hiển thị bảng hướng dẫn ở lần mở đầu tiên (hỗ trợ tốt cả Light & Dark Mode) với các nút mở thẳng: **Tắt tối ưu pin Android**, **Tự khởi chạy (Autostart)**, **Tiết kiệm pin Xiaomi (Không hạn chế)** và **Always-on VPN**.
- **Bộ lọc quảng cáo Việt Nam (ABPVN) mặc định:**
  - Tích hợp sẵn danh sách lọc `ABPVN` (bật mặc định) và nâng cấp bộ phân tích hỗ trợ thêm cú pháp domain chuẩn AdBlock (`||domain.com^`).
- **Tự động build APK bằng GitHub Actions:**
  - Tự động chạy unit test và xuất file APK gắn sẵn phiên bản trong tab **Actions**.

### Tải về & Cài đặt
1. Vào tab **Actions** → chọn lần build mới nhất → tải artifact `personalDNSfilter-v*-debug-apk`.
2. Giải nén và cài đặt file `.apk` lên điện thoại.
3. Mở app và làm theo **4 bước trong bảng checklist** lần đầu để đảm bảo VPN không bị HyperOS tắt ngầm.

---

## English

### Key Improvements
- **Anti-Kill Optimization for HyperOS 3 Global & Android 15–17:**
  - Prioritizes `FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED` for `VpnService` on Xiaomi/HyperOS devices.
  - Adds `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission and `stopWithTask="false"`.
  - **Hybrid Watchdog:** Persists VPN running state and automatically restarts the service if killed by the system (`lmkd`/`powerkeeper`) via `onTaskRemoved`, periodic `JobScheduler`, and `AlarmManager` fallback.
- **First-Launch Xiaomi/HyperOS Setup Checklist:**
  - Displays a guided setup dialog on first launch (with full Light & Dark Mode contrast) offering direct shortcuts to: **Ignore Battery Optimizations**, **Xiaomi Autostart**, **MIUI/HyperOS Battery Saver (No restrictions)**, and **Always-on VPN**.
- **Built-in ABPVN Filter & AdBlock Syntax Support:**
  - Includes the `ABPVN` filter list enabled by default and extends the host parser to support AdBlock domain rules (`||domain.com^`).
- **Automated APK Builds via GitHub Actions:**
  - Automatically runs unit tests and publishes versioned APK artifacts in the **Actions** tab.

### Download & Installation
1. Open the **Actions** tab → select the latest workflow run → download `personalDNSfilter-v*-debug-apk`.
2. Extract and install the `.apk` on your device.
3. Launch the app and complete the **4-step setup checklist** to keep the VPN running reliably in the background.

---

> Original project / Dự án gốc: http://www.zenz-solutions.de/personaldnsfilter
