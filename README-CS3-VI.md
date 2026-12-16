# Nuvio Enhanced 1.0.0 — CS3 thử nghiệm (Android Full)

**Trạng thái: source candidate, chưa biên dịch thành APK.** Không phải bản phát hành chính thức. Không khuyến nghị chạy trên thiết bị chính hoặc tài khoản thật trước khi kiểm thử. Không có provider hay CS3 bên thứ ba được đóng gói.

## Nền và thay đổi
- Nền: ZIP NuvioMobile-Enhanced-1.0.0.zip (luqmanfadlli), commit 6c2ad793…; donor: NuvioMobile-Enhanced-enhanced.zip (yesnt10), commit 8944991….
- Khôi phục API tương thích Android CloudStream, parser, lưu cục bộ theo profile, đọc metadata và tải CS3.
- Giao diện riêng Settings > Plugins > CloudStream / CS3 (Experimental); không dùng trường Nuvio JavaScript hoặc Stremio manifest.
- Kết quả provider được chuyển sang StreamItem và tích hợp với StreamSearchSessions, giới hạn 4 tác vụ đồng thời và 30 giây cho mỗi tác vụ chờ; mã plugin chạy cùng tiến trình và có thể không chịu hủy.
- Phân giải redirect HTTPS trước khi thêm /repo.json; báo HTTP status thay vì mơ hồ. Danh mục JSON và gói DEX là hai bước riêng.
- Cài gói HTTPS trực tiếp, tối đa 16 MiB, kiểm tra cấu trúc ZIP/DEX và SHA-256 metadata, cài ở trạng thái tắt. Không tự bật plugin, không mang cơ chế giải challenge của donor. Plugin thiếu hash sẽ không cài được; package URL trả redirect cũng chưa hỗ trợ.
- Chỉ tích hợp Android Full; Play Store/iOS không tải DEX. Không viết lại provider Kotlin sang JS, không tích hợp catalog riêng của CloudStream.
- Giữ GPL-3.0 của hai repo và NOTICE của runtime; nguồn CloudStream chính xác được chỉ bởi commit trong third_party/cloudstream-runtime/NOTICE.md. AAR được lấy nguyên vẹn từ ZIP donor, SHA-256 khớp NOTICE. Trước khi phát hành APK, cần xác minh và cung cấp mã nguồn tương ứng với runtime và mọi dependency theo giấy phép. Không có xác minh giấy phép của từng provider bên ngoài.

## Build và kiểm thử
1. Dùng JDK 17, Android SDK/NDK theo gradle/libs.versions.toml và Rust/cargo-ndk như workflow gốc .github/workflows/pr-full-debug-build.yml. Với Windows, mở PowerShell ở thư mục dự án.
2. Chạy:
   - Windows: ` .\gradlew.bat :androidApp:assembleFullDebug -Pnuvio.android.distribution=full -Pnuvio.ios.distribution=appstore --stacktrace `
   - Linux/macOS: ` ./gradlew :androidApp:assembleFullDebug -Pnuvio.android.distribution=full -Pnuvio.ios.distribution=appstore --stacktrace `
3. APK dự kiến: androidApp/build/outputs/apk/full/debug/androidApp-full-debug.apk. Debug ký khác bản chính thức; Android có thể từ chối cài đè. Sao lưu cấu hình; ưu tiên máy ảo hoặc máy phụ.
4. Chạy workflow PR Full Debug Build (workflow_dispatch) trên fork riêng nếu có sẵn môi trường GitHub Actions; không có thay đổi được đẩy lên GitHub.
5. Test parser, redirect 301/302, HTTP 404, URL JSON có query, hash đúng/sai, thiếu hash, APK bị hỏng, provider được phép có/không có tập, đổi profile, plugin JS và Stremio. Test APK trên Android trước khi dùng.
6. Dùng repository thử nghiệm bạn kiểm soát hoặc được cấp phép; repo.json có pluginLists trỏ tới danh mục plugins.json. Chỉ cài CS3 đáng tin cậy, có giấy phép và nội dung phân phối hợp pháp. SHA-256 không xác minh tác giả; code DEX có quyền của ứng dụng và không phải sandbox.

## Kiểm tra của bản giao
- Hai ZIP đầu vào được giải nén, kiểm tra mã nguồn và so sánh điểm tích hợp.
- Kiểm tra hash của AAR so với donor NOTICE.
- Thử chạy Gradle wrapper: không tải được gradle-9.8.2-bin.zip (java.net.SocketException: Network is unreachable). Vì vậy chưa chạy Kotlin compiler, chưa chạy unit test, chưa sinh APK, chưa xác nhận ABI / Android 14+ / màn hình thực tế. Các test parser/inspector/adapter được chuyển và cập nhật nhưng chưa thực thi.
- URL rút gọn phải được phân giải trước khi parse repo; endpoint repo.json của Sodium/ZeroMV thuộc định dạng repository CloudStream khác với Stremio manifest và plugin JavaScript Nuvio. Khả năng tương thích từng provider, tính hợp pháp, hash, API version và khả năng phát không được bảo đảm.
- Các hạn chế của prototype: dựa metadata đã cache để tìm tiêu đề, chưa kiểm thử concurrency và profile-switch lúc tải, chưa kiểm thử bộ nhớ cache, chưa kiểm thử captcha/DRM (không hỗ trợ bypass), không đảm bảo mọi CS3 tương thích API 4.8.0.
