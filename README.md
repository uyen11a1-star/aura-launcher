# AURA Launcher (v0.1)

Android launcher phong cách "Liquid Glass" — Kotlin + Jetpack Compose. minSdk 26, targetSdk 34.

## Build APK (khuyên dùng: GitHub Actions, không cần cài gì)
1. Đẩy toàn bộ thư mục này lên một repo GitHub (nhánh `main`).
2. Vào tab **Actions → Build APK → Run workflow** (hoặc tự chạy khi push).
3. Tải artifact `aura-launcher-debug-apk` → giải nén → cài `app-debug.apk`.

Hoặc Android Studio (Hedgehog+): Open project → Run. Hoặc dòng lệnh: `gradle assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34).

## Đặt làm launcher mặc định
Cài APK → bấm nút Home → chọn **AURA** → **Luôn luôn**. Hoặc: Cài đặt → Ứng dụng mặc định → Ứng dụng màn hình chính.

## Cách dùng
- Vuốt lên: App Drawer (tìm không dấu, phân loại tự động). Vuốt xuống: kéo thanh thông báo.
- Nhấn giữ icon: ghim Dock / thêm-gỡ khỏi Home / dời vị trí / thông tin / gỡ cài đặt.
- Nhấn giữ đồng hồ hoặc nút "Cài đặt" trong drawer: Settings (lưu bằng DataStore).

## Kiến trúc
`data/` (PackageManager, IconCache, DataStore) · `system/` (mở app, thông báo) · `theme/` (palette + `Modifier.glass`) · `components/` · `presentation/{home,appdrawer,settings,widgets}`.
Wallpaper dùng `windowShowWallpaper` (không cần quyền, không giữ bitmap). Blur nền thật dùng `Window.setBackgroundBlurRadius` (Android 12+), tự fallback sang lớp phủ tối khi máy không bật blur.

## Giới hạn hiện tại
- Chưa build/chạy thử trên thiết bị thật (môi trường tạo code không có Android SDK) → có thể còn lỗi compile nhỏ cần sửa ở lần build đầu.
- Chưa có: kéo-thả sắp xếp icon (hiện dời bằng menu), widget thời tiết, thư mục, cử chỉ khóa màn hình, Control Center (Android không cho app thứ ba).
- Icon dùng đúng hình dạng icon gốc của app; chưa có icon pack / viền kính riêng cho icon.
