# PureTube — Trình xem YouTube không quảng cáo cho Android

**PureTube** là ứng dụng xem YouTube mã nguồn mở cho điện thoại Android (Kotlin + Jetpack Compose + Media3 ExoPlayer), trích xuất trực tiếp luồng phát qua **NewPipeExtractor** để xem mượt mà **100% không quảng cáo** và không cần đăng nhập tài khoản Google.

## Tính năng nổi bật

- **100% Không quảng cáo**: Trích xuất trực tiếp luồng video/âm thanh, loại bỏ hoàn toàn quảng cáo đầu/giữa/cuối video.
- **SponsorBlock tích hợp**: Tự động bỏ qua đoạn tài trợ, tự quảng bá, intro, outro, kêu gọi like/sub (có vạch màu trực tiếp trên thanh tua và nút *Hoàn tác*).
- **Phát nền & Chế độ chỉ âm thanh**: Tắt màn hình hoặc chuyển sang ứng dụng khác vẫn nghe tiếp với điều khiển trên màn hình khóa & thanh thông báo (`MediaSessionService`).
- **Picture-in-Picture (PiP)**: Thu nhỏ video thành cửa sổ nổi khi bấm nút Home hoặc nút PiP.
- **Chọn chất lượng & tốc độ linh hoạt**: Hỗ trợ 360p – 1080p60 (`MergingMediaSource` ghép video + âm thanh), tốc độ phát 0.5x – 2.0x, chạm đúp để tua ±10 giây, chế độ toàn màn hình xoay ngang.
- **Thư viện cá nhân ngay trên máy (Room DB)**:
  - Lưu lịch sử xem và tự động phát tiếp từ vị trí đang xem dở.
  - Theo dõi kênh (không cần đăng nhập Google).
  - Lưu video yêu thích & tạo danh sách phát (Playlist) tùy chỉnh.
- **Mở trực tiếp link YouTube**: Hỗ trợ mở hoặc *Chia sẻ* link `youtube.com` / `youtu.be` / `Shorts` thẳng vào PureTube.

## Cách tải và cài đặt APK lên điện thoại

1. Mở mục **[Releases](../../releases)** (hoặc tab **[Actions](../../actions)** → bản build mới nhất → tải `PureTube-APKs`).
2. Tải file **`PureTube-release.apk`** về điện thoại Android (Android 8.0 / API 26 trở lên).
3. Mở file `.apk` vừa tải → bật cho phép cài đặt từ nguồn này → nhấn **Cài đặt**.

## Kiến trúc dự án

```
app/src/main/java/com/puretube/android/
├── data/
│   ├── youtube/        # PureTubeDownloader + YouTubeRepository (NewPipeExtractor v0.27.2)
│   ├── sponsorblock/   # SponsorBlockClient (sponsor.ajay.app API + cache)
│   ├── local/          # Room Database (Lịch sử, Yêu thích, Kênh theo dõi, Playlist) & Settings
│   └── model/          # Domain models
├── player/
│   ├── PureTubePlayerEngine.kt  # Media3 ExoPlayer, MergingMediaSource, SponsorBlock auto-skip
│   └── PlaybackService.kt       # MediaSessionService cho phát nền & điều khiển thông báo
├── ui/
│   ├── screens/        # Home, Search, Subscriptions/Channel, Library, Settings
│   ├── player/         # FullPlayerScreen, MiniPlayerBar, Quality/Speed/Playlist sheets
│   ├── components/     # VideoCard, CompactVideoRow
│   └── theme/          # Dark Material 3 theme
└── MainActivity.kt     # PiP, Fullscreen landscape, Deep link & Share intent handler
```

## Tự build từ mã nguồn

Yêu cầu: **JDK 21** và **Android SDK 35** (hoặc Android Studio Ladybug+).

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

File APK đầu ra nằm tại `app/build/outputs/apk/release/app-release.apk`.

## Giấy phép

Phát hành theo giấy phép **GNU GPLv3** (tương thích với [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)).
