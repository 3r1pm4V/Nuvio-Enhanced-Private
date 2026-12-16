# Nuvio Enhanced — ký APK cố định (v4.2.2)

Giữ application ID debug `com.nuviodebug.com`; không đổi sang ID bản release/upstream. CI yêu cầu cùng keystore, alias, mật khẩu và certificate SHA-256; versionCode là 1000 + GitHub workflow run number (cùng workflow), lớn hơn mốc 157. Bốn APK ABI đều được kiểm chữ ký và package/version trước upload. Không dùng khóa debug runner mặc định. APK vẫn là debug để giảm thay đổi runtime.

## Một lần thiết lập
1. Nếu còn chính xác keystore ký bản đang cài, ưu tiên dùng lại. APK không chứa private key nên không thể lấy khóa ký cũ từ APK. Nếu runner cũ đã mất keystore thì ký mới buộc cài lại lần cuối; sao lưu repo URL, tên plugin, tiến độ/những dữ liệu có thể xuất trước khi gỡ. Route CS3 mã hóa trong Android Keystore có thể không khôi phục được sau uninstall.
2. Trên máy có JDK/keytool và Python, tải source nhánh feature/cs3-stable-signing và chạy từ thư mục gốc:
   `python scripts/ci/create_enhanced_signing_bundle.py`
   Nếu có keystore cũ: `python scripts/ci/create_enhanced_signing_bundle.py --existing-keystore <path> --alias <alias> --store-type JKS` (đổi store type nếu cần; nhập mật khẩu theo prompt).
3. Script lưu file JSON riêng tư trong home/nuvio-enhanced-signing-private, không in nội dung bí mật. Lưu bản backup ở nơi an toàn/mã hóa; đừng commit hay gửi qua chat. Mở nội dung JSON, copy vào Settings > Secrets and variables > Actions > New repository secret tên `NUVIO_ENHANCED_SIGNING_BUNDLE`. Tùy chọn thêm Repository variable `NUVIO_ENHANCED_SIGNING_CERT_SHA256` bằng fingerprint công khai mà script in ra, để workflow từ chối khóa bị thay đổi.
4. Sau khi thêm secret, chạy lại Actions trên nhánh feature/cs3-stable-signing. Không tự động tạo khóa thay thế khi secret thiếu. Không sửa secret ở các lần build tiếp theo.
5. Tải APK ARM64 trong run thành công. Nếu bản trước được ký khóa khác, ghi lại repo/plugin và sao lưu trước khi gỡ lần cuối. Kiểm thử cài đè v4.2.2 -> lần build kế tiếp, repo/plugin và tiến độ vẫn còn; không cam kết bảo toàn dữ liệu qua uninstall.

## Bảo mật
Không commit JSON/keystore, không dùng khóa upstream không được cấp phép, không trộn khóa signing với cấu hình backend. CI giải mã trực tiếp vào thư mục tạm, kiểm tra certificate trước build, kiểm từng APK, dọn file khóa khi kết thúc. Chỉ chạy trên nhánh và workflow đã kiểm tra; không cấp secrets cho PR/fork không đáng tin. Nếu khóa thay đổi hoặc mất, cập nhật có thể bị Android từ chối.
