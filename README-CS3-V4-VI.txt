NUVIO MOBILE ENHANCED 1.0.0 - CS3 V4 PERSISTENT PLAYBACK (EXPERIMENTAL)

CÀI ĐẶT
- Bản vá cộng dồn V2 + V3 + V4, nền NuvioMobile-Enhanced-1.0.0-CS3-experimental.
- Sao lưu dự án; giải nén ZIP; chép đè thư mục composeApp vào gốc dự án.
- Không phải dự án đầy đủ hoặc APK. Không đổi settings.gradle.kts,
  androidApp/build.gradle.kts, local.properties, SDK, ABI, JitPack hay backend.
- Build PowerShell từ thư mục gốc:
  .\gradlew.bat :androidApp:assembleFullDebug "-Pnuvio.android.distribution=full" "-Pnuvio.ios.distribution=appstore" --no-configuration-cache --stacktrace *> build-log.txt
  $LASTEXITCODE
  explorer .\androidApp\build\outputs\apk\full\debug
- Nếu build thất bại gửi đoạn "* What went wrong:" và lỗi Kotlin đầu tiên.
- Cài đè APK nếu cùng applicationId/chữ ký. Không gỡ app nếu đang cần giữ dữ liệu.

V4
- Tận dụng Continue Watching và WatchProgress của Nuvio. ID ổn định theo profile
  và định danh provider + data tìm kiếm (khi data đó không thay đổi).
- Search-only ID giữ trong RAM; mở chi tiết sẽ lưu ánh xạ title/tập trong bộ nhớ
  nội bộ profile, AES-256/GCM với Android Keystore. Không lưu raw provider data
  trong ID. Không gửi raw data này vào backend. Mở chi tiết dù chưa phát cũng
  ghi ánh xạ. Tiến độ dùng storage sẵn có của Nuvio, không mã hóa thêm.
- Lưu tối đa 128 nhóm phim, 4096 ánh xạ, 4 MiB JSON trước mã hóa; loại nhóm
  cũ khi đầy (mục tiến độ rất cũ có thể cần tìm lại). Không lưu toàn bộ search.
- Tập có season/episode duy nhất dùng ID ổn định theo phim và số tập; tải lại
  chi tiết để lấy data tập mới. Tập thiếu/trùng số chỉ khớp bằng data chính xác;
  không tự chọn tập đầu tiên nếu mơ hồ.
- Mở Continue Watching -> kiểm tra plugin runnable -> load phim/tập -> loadLinks
  mới -> phát tại timestamp đã lưu. Không tự dùng link CS3 trong cache trên đĩa.
  Không ghi cache URL/header mới cho route CS3 trực tiếp trong cache link chung.
- Tiến độ direct CS3 local-only, giữ khi pull snapshot server và bỏ delta CS3;
  hiển thị cùng tiến độ gốc. Không push tiến độ direct CS3 hoặc scrobble mới
  từ trình phát theo ID CS3. Không thay chính sách sync chung của phim TMDB.
  Không gửi direct CS3 watched marks qua đường push/delete thông thường.
- Next Up dùng metadata và tiến độ Nuvio hiện có, ưu tiên tập có số rõ ràng.
  Chưa xác nhận đầy đủ với mọi tùy chọn lịch sử hoặc tracker ngoài.
- V2: display, check update 6h khi hoạt động, auto-download mặc định tắt;
  plugin cập nhật cần bật lại; không có rollback tự động.
- V3: Search Metadata/CloudStream, chọn provider, chỉ plugin runnable, timeout
  25s, 4 tác vụ song song, 30 kết quả/provider. Không gói plugin hoặc repo.

KIỂM THỬ TRÊN ANDROID (provider hợp pháp mà bạn có quyền sử dụng)
1. Tìm phim, mở chi tiết, xem ít nhất vài phút, pause/back; xác nhận mục
   Continue Watching xuất hiện với tiến độ. Tắt app hoàn toàn và mở lại,
   chọn mục đó; phải lấy nguồn mới và tiếp tục ở timestamp đã ghi.
2. Search lại cùng phim từ cùng provider; kiểm tra tiến độ hiển thị.
3. Với series, xem tập 2 dở, restart, xác nhận đúng tập và đúng timestamp.
   Xem tới >=90% hoặc cuối tập, kiểm tra Next Up, mở tiếp tập đúng.
4. Đổi profile, không được nhìn thấy/tải mapping của profile cũ; đổi lại
   profile cũ phải tiếp tục được. Thử sync/refresh lịch sử Nuvio.
5. Tắt plugin; mục đã lưu không được tự phát link cached. Bật lại
   provider; xác nhận có thể phát nếu data phim còn hợp lệ.
6. Thử plugin đổi data tập nhưng giữ số mùa/tập; trùng số, tập bị gỡ;
   không được tự phát nhầm tập. Thử lỗi HTTP/timeouts và Search lại.
7. Kiểm thử Metadata, login, playback thường, update plugin, và xóa tiến độ.
8. Kiểm thử app private viewing; mapping phim mở chi tiết vẫn được lưu,
   nhưng tiến độ phát phải tuân thủ cơ chế private viewing gốc.

GIỚI HẠN / TÌNH TRẠNG
- Rà soát tĩnh; có test Kotlin cho ID, khôi phục giả lập storage, profile,
  tập trùng số và progress key. Chưa compile, chưa chạy tests/Android:
  Gradle wrapper 9.8.2 tải thất bại (Network is unreachable), không có SDK.
- Không tự chuyển lịch sử V3 đã mất mapping RAM; phải tìm lại và xem
  một lần trong V4. Xóa mục V3 cũ nếu không dùng được.
- Chỉ cùng thiết bị/app/profile; gỡ app, xóa dữ liệu, đăng xuất/xóa
  dữ liệu account hoặc mất Keystore có thể làm mapping không dùng được.
- Nếu backend/provider đổi định danh phim/data gốc, plugin bị gỡ/disable
  hoặc repo đổi ID, cần tìm lại. Không tự ghép tên phim mơ hồ, không vượt
  điều kiện tương thích/hash hoặc giới hạn cấp phép.
- Không bảo đảm mã DEX bên thứ ba an toàn; timeout không cưỡng chế dừng mã
  không hợp tác. Không cam kết tự động phát ngay nếu setting chọn stream thủ công.
- Không phải cross-device sync, chưa tích hợp TMDB/IMDb/Trakt chính xác,
  chưa thực hiện migration từ V3, chưa xây UI quản lý kho mapping riêng.
  Các tính năng khác như library, watched tracker và tải xuống vẫn có cơ chế
  riêng của Nuvio; chưa kiểm toán tất cả đường đồng bộ của chúng.
