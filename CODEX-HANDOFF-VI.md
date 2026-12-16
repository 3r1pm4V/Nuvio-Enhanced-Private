# Nuvio CS3 v4 — bàn giao cho Codex

Repo đích: https://github.com/3r1pm4V/Nuvio-Enhanced-Private (public theo xác nhận chủ repo).

Gói này là source đầy đủ của Nuvio 1.0.0 CS3 Experimental + v2/v3/v4 đã trao đổi, không phải bản v4.1. Giữ LICENSE, third_party notices, mã nguồn và AAR có sẵn. Không chứa file backend riêng hay khóa ký APK. V4.1 (tương thích metadata tập và Reduced Motion) là công việc tiếp theo.

1. Xác nhận repo đích, trạng thái git và rằng repo thực sự trống; nếu không trống, không ghi đè.
2. Giải nén; copy **nội dung** thư mục Nuvio-Enhanced-CS3-v4 vào root repo, gồm .github và .gitignore.
3. Kiểm tra staged list, secrets, LICENSE và file AAR, không commit file local.properties hoặc credentials. Đừng ghi đè .git. Các file docs/upstream-workflows giữ để tham khảo, không kích hoạt workflow release/triage cũ.
4. Commit và push main nếu môi trường có quyền thực tế. Không dùng force push. Nếu quyền bị từ chối, báo lỗi và đề nghị chủ repo xác nhận cách publish/PR; không báo thành công giả.
5. Workflow CS3 Android fullDebug chạy trên push main hoặc có thể chạy thủ công ở Actions. Theo dõi log, sửa lỗi trên branch feature/cs3-v4.1. Không tự merge hay release APK.
6. Nếu cần login, người dùng tự thêm NUVIO_LOCAL_PROPERTIES_BASE64 trong Settings -> Secrets and variables -> Actions. Chỉ dùng cấu hình client đã được cấp phép, không đưa service-role/management token hay signing private key vào APK hoặc repo. APK debug không bảo đảm tương thích chữ ký với bản đang cài trên điện thoại.
7. Kiểm thử trực tiếp Android. Build chưa chạy thành công ở môi trường trước vì không tải được Gradle 9.8.2. Không khẳng định v4 đã được runtime test.

Phần CI này giữ Debug Full universal để kiểm tra compile trước; bản ARM64/Release và ký APK ổn định sẽ làm sau khi có build chạy.
