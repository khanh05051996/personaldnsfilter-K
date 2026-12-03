# personalDNSfilter-K

Bản tùy biến từ [personalDNSfilter](http://www.zenz-solutions.de/personaldnsfilter), được tối ưu chuyên biệt để **chạy ổn định, tiết kiệm pin và không bị kill ngầm** trên điện thoại Xiaomi chạy **HyperOS 3 Global** (Android 15–17).

A customized fork of [personalDNSfilter](http://www.zenz-solutions.de/personaldnsfilter), optimized for **background survival, battery efficiency, and smooth performance** on Xiaomi devices running **HyperOS 3 Global** (Android 15–17).

---

## Target Devices (Thiết bị mục tiêu)
- **Xiaomi 15T** — HyperOS 3 Global (**Android 16**)
- **Xiaomi 15T Pro** — HyperOS 3 Global (**Android 17**)
- **Chế độ sử dụng:** VPN cục bộ mặc định (không root), cài đặt APK trực tiếp (sideload), hỗ trợ đầy đủ Dark Theme.

---

## Key Notes — Các điểm tối ưu chính

### 1. Chống tắt ngầm trên HyperOS 3 Global (`DNSFilterService`, `KeepAliveHelper`, `WatchdogReceiver`)
- **Foreground Service Type:** Ưu tiên `FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED` trên thiết bị Xiaomi/HyperOS (fallback về `SPECIAL_USE`), kết hợp `FOREGROUND_SERVICE_IMMEDIATE` trên Android 12+.
- **Kênh thông báo im lặng (`DNS Filter Silent`):** Sử dụng `IMPORTANCE_LOW`, tắt âm thanh, rung và badge (`setOnlyAlertOnce(true)`) để không gây phiền hay làm gián đoạn âm thanh hệ thống.
- **Quyền & Manifest:** Bổ sung `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SCHEDULE_EXACT_ALARM`, và `android:stopWithTask="false"` cho `DNSFilterService`.
- **Hybrid Watchdog:**
  - Lưu trạng thái `should_be_running` trong `SharedPreferences` (chỉ tắt khi người dùng chủ động dừng hoặc hệ thống `onRevoke()`).
  - Tự động lên lịch khôi phục nhanh sau 2 giây khi bị `onTaskRemoved()` hoặc `onDestroy()` bất thường.
  - Kiểm tra định kỳ mỗi 30 phút bằng `JobScheduler` (flex 10 phút) + `AlarmManager` (`ELAPSED_REALTIME` non-wakeup để không đánh thức CPU khi máy đang ngủ sâu).
- **Checklist thiết lập lần đầu (`XiaomiSetupDialog`):**
  - Tự động hiển thị ở lần mở đầu tiên (hỗ trợ tương phản tốt trên cả Light & Dark Mode) với các nút mở thẳng:
    1. Tắt tối ưu pin Android (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)
    2. Bật Tự khởi chạy (Xiaomi Autostart)
    3. Tiết kiệm pin Xiaomi → Không hạn chế (`HiddenAppsConfigActivity`)
    4. Bật Always-on VPN (`ACTION_VPN_SETTINGS`)

### 2. Tối ưu hiệu năng & Pin
- **DNS Thread Pool & Buffer Reuse (`DNSFilterService.VPNRunner`):**
  - Dùng `ThreadPoolExecutor(0, maxPool, 30s, SynchronousQueue)` thay cho tạo `new Thread()` liên tục, vừa chạy song song không bị nghẽn vừa tự giải phóng thread khi rảnh.
  - Tái sử dụng mảng `byte[]` cho các gói không hợp lệ/không phải UDP.
- **Theo dõi mạng hiện đại (`NetworkCallback` + Debounce):**
  - Trên Android N+ (API 24+), dùng `ConnectivityManager.registerDefaultNetworkCallback()` thay cho broadcast `CONNECTIVITY_CHANGE` cũ.
  - Debounce 5 giây trên 1 `HandlerThread` nền duy nhất (`ConnectionChangeReceiver`) khi chuyển đổi Wi-Fi ↔ 5G.
- **Tạm dừng render Live Log khi chạy nền (`DNSProxyActivity`):**
  - Theo dõi `onStart()` / `onStop()`: khi app ở nền hoặc tắt màn hình, log được gom vào bộ đệm `pendingLog` (tối đa 10.000 ký tự) thay vì parse HTML và cập nhật `EditText` liên tục.
- **Bảo vệ WakeLock (`AndroidEnvironment`):**
  - Giới hạn timeout an toàn 10 phút (`acquire(10 * 60 * 1000L)`) và kiểm tra `isHeld()` trước khi `release()`.
- **Cấu hình mặc định tối ưu (`dnsfilter.conf` & `DNSFilterManager.VERSION`):**
  - Tắt ghi file log liên tục xuống bộ nhớ (`enableTrafficLog = false`).
  - Tăng `filterHostsCacheSize` và `allowedHostsCacheSize` từ `1000` lên `4000`.
  - Đồng bộ `DNSFilterManager.VERSION` với `versionCode` để tự động merge cấu hình mới khi nâng cấp.

### 3. Bộ lọc ABPVN mặc định & AdBlock Parser
- Tích hợp sẵn danh sách lọc **`ABPVN`** (`https://abpvn.com/filter/abpvn-FOMCon.txt`) và bật mặc định.
- Nâng cấp `DNSFilterManager.parseHostLine()` hỗ trợ parse trực tiếp các rule domain chuẩn AdBlock (`||domain.com^`), đồng thời bỏ qua rule cosmetic (`##`, `#@#`), whitelist (`@@`) và rule có path/option (`/`, `$`).
- Có unit test kiểm tra tại `AdBlockHostParserTest.java`.

### 4. Build & Phát hành tự động (GitHub Actions)
- Workflow `.github/workflows/build-apk.yml` chạy trên **JDK 17 (Temurin)**, tự động chạy `testDebugUnitTest` + `assembleRelease` với **R8 Minify & Shrink Resources** (`minifyEnabled true`, `shrinkResources true`).
- Tự động xuất bản file `.apk` gắn sẵn phiên bản lên mục **GitHub Releases** (`personalDNSfilter-v*-release.apk`).
- Đã cấu hình ký **Release Keystore cố định** qua GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) để các bản cập nhật từ `v0.1.4` trở đi có thể cài đè trực tiếp mà không bị lỗi chữ ký.

---

## Tải về & Cài đặt (Download & Install)
1. Vào mục [**Releases**](https://github.com/khanh05051996/personaldnsfilter-K/releases) và tải trực tiếp file `personalDNSfilter-v*-release.apk`.
2. Cài đặt file `.apk` lên điện thoại Xiaomi.
3. Mở app và hoàn tất **4 bước trong bảng checklist** ở lần chạy đầu tiên.

---

## Lịch sử phiên bản (Changelog)
- **v0.1.6:** Gia cố toàn diện: sửa lỗi ANR/crash Direct Boot (`isUserUnlocked()`), gom & đẩy kiểm tra đổi mạng ra khỏi `ConnectivityThread` (coalesce 250ms), tăng tốc failover DNS (timeout 5s, benchmark 2 lần), khóa broadcast thông báo nội bộ (`RECEIVER_NOT_EXPORTED`), dọn sạch `INSTANCE`/`networkCallback` khi tắt service, cập nhật kích thước buffer động và bổ sung rule ProGuard cho custom View.
- **v0.1.5:** Sửa lỗi mất mạng khi dùng 5G hoặc chuyển Wi-Fi ↔ 5G trên Android 16/17: dùng `registerNetworkCallback` lọc đúng mạng nền (`NET_CAPABILITY_NOT_VPN`), hiện đại hóa `getActiveNetwork()` / `hasNetwork()` theo `NetworkCapabilities`, tự làm mới DNS khi đổi mạng và bật fallback Cloudflare/Google DoH (IPv4 + IPv6).
- **v0.1.4:** Chuyển sang `ConnectivityManager.NetworkCallback` trên Android N+, bật R8 minify/shrinkResources và xuất bản Release APK trên GitHub Releases.
- **v0.1.3:** Sửa nghẽn `SynchronousQueue` cho DNS thread pool, đồng bộ `DNSFilterManager.VERSION` để tự áp dụng config mới khi nâng cấp, tạm dừng render Live Log UI khi app ở nền.
- **v0.1.2:** Chuyển kênh thông báo sang `DNS Filter Silent` (`IMPORTANCE_LOW`), bật `FOREGROUND_SERVICE_IMMEDIATE`, debounce sự kiện đổi mạng.
- **v0.1.1:** Tối ưu Watchdog (30 phút, non-wakeup alarm), WakeLock timeout, tái sử dụng buffer, tắt `enableTrafficLog` mặc định, tăng DNS cache lên 4000.
- **v0.1.0:** Bổ sung cơ chế chống kill HyperOS 3, `XiaomiSetupDialog` (hỗ trợ Dark Theme), tích hợp filter ABPVN + AdBlock parser, tự động build qua GitHub Actions.

---

> Dự án gốc / Original project: http://www.zenz-solutions.de/personaldnsfilter
