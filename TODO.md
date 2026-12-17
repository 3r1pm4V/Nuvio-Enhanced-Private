# Nuvio Enhanced — TODO & nhật ký bàn giao
**Cập nhật:** 17/12/2026 (giờ Việt Nam). Đây là nguồn theo dõi chính cho cả Mobile và Desktop.

## Đọc trước khi tiếp tục (kể cả sau compact)
- Đọc file này từ GitHub: https://github.com/3r1pm4V/Nuvio-Enhanced-Private/blob/project-tracking/TODO.md
- Kiểm tra trạng thái thực tế của branch, commit, Actions và artifact; thông tin trạng thái có thể thay đổi kể từ lần cập nhật.
- Cập nhật file này sau mỗi lần push, build thành công/thất bại, phản hồi kiểm thử hoặc thay đổi ưu tiên. Ghi ngày, SHA, run ID và đường dẫn tải.
- Phân biệt **đã có mã nguồn**, **CI đã build/test**, **đã xác nhận trên thiết bị**. Không đánh dấu hoàn tất runtime dựa trên build thành công.
- Không force push, không sửa/xóa phiên bản ổn định, không tự merge vào main/Dev. Lấy HEAD thực tế trước khi chỉnh sửa, chống ghi đè thay đổi mới.
- Không commit local.properties, token, mật khẩu, khóa ký APK, Supabase service-role/management key. Chỉ dùng backend/client key được chủ sở hữu cấp quyền. Giữ GPL-3.0 và notices, chỉ tích hợp provider có quyền sử dụng/phân phối.
- File TODO nằm trên nhánh riêng `project-tracking` để cập nhật checklist không kích hoạt build APK. Hai nhánh code bên dưới là nơi phát triển thực tế.

## 1. Snapshot hiện tại / nơi tiếp tục
| Nền tảng | Repository | Nhánh | Commit đã xác minh | CI |
| --- | --- | --- | --- | --- |
| Android | [Nuvio-Enhanced-Private](https://github.com/3r1pm4V/Nuvio-Enhanced-Private) | `feature/cs3-size-optimization` | `748bb1b5f6c99ffb7762cbc2ee27efbf6c6458eb` (4.3.3 realtime watch sync) | [49946551958](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49946551958): success; [ARM64 APK ZIP](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49946551958/artifacts/17067902144). Chưa test realtime thiết bị. |
| Desktop | [Nuvio-Desktop-Enhanced](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced) | `feature/desktop-cs3-foundation` | `51043e98cef53e24194dc252dc57df009aeba19f` (0.7 watcher CI fix; code b9310a04) | [v0.7 MSI build 49948258818](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49948258818): success (rebuild backend configured); [watcher 49948414274](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49948414274); [v0.6 MSI](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49946543394/artifacts/17067554854) CI success. |

### Tải APK hiện tại — CS3 v4.2.4 (ký cố định, CI success)
- ARM64: [17011719346](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49822301331/artifacts/17011719346), ZIP 84677898 bytes.
- ARMv7: [17011249628](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49822301331/artifacts/17011249628).
- x86: [17012857996](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49822301331/artifacts/17012857996).
- x86_64: [17012858013](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49822301331/artifacts/17012858013).
- Cả 4 ABI đã pass verify chứng chỉ pin, package ID/versionCode và kiểm tra standalone ABI; chưa test cài đè thực tế. Giữ nguyên secret/khoá ký cho build sau.

### Bản APK trước — CS3 v4.2.1
- ARM64 (điện thoại Android hiện đại): [artifact 17006894208](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49810256637/artifacts/17006894208), ZIP 84,677,803 bytes (~80.76 MiB), còn hạn tới 23/12/2026 20:51 giờ Việt Nam.
- ARMv7: [17004619752](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49810256637/artifacts/17004619752).
- x86: [17004844543](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49810256637/artifacts/17004844543).
- x86_64: [17006108686](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49810256637/artifacts/17006108686).
- Giải nén ZIP để lấy APK. Debug APK có thể không cùng chữ ký với bản upstream; không yêu cầu gỡ ứng dụng nếu chưa sao lưu dữ liệu. Nếu link hết hạn, build lại đúng commit/branch hoặc tái chạy workflow; không bịa artifact ID.

## 2. Mobile Android: lịch sử & trạng thái
Bản gốc Mobile Enhanced 1.0.0 (build 157); upstream/fork tham chiếu:
- https://github.com/yesnt10/NuvioMobile-Enhanced
- https://github.com/luqmanfadlli/NuvioMobile-Enhanced
- Người dùng Android, repo CS3 ví dụ URL `https://lnk.ink/zeromv` trỏ repo.json; không nhầm repo.json CS3 với manifest Nuvio JS/Stremio. Repo/plugin bên thứ ba chưa được xác minh toàn bộ giấy phép.

### Đã có mã nguồn (không đồng nghĩa đã xác nhận chạy)
- [x] Android full build tích hợp CloudStream runtime DEX, đọc repository CS3, metadata plugin và quản lý cài đặt.
- [x] Hiển thị tên/logo, cập nhật plugin (check tự động; tải tự động tùy chọn).
- [x] Tìm kiếm trực tiếp CS3, ánh xạ metadata/links sang luồng Nuvio.
- [x] Lưu route CS3 và tiến độ giữa các phiên; cần kiểm thử sau khi đóng app và đổi tài khoản/profile.
- [x] Sửa nhận dạng phim bộ/lẻ và chuẩn hóa số tập; giữ data opaque của từng tập, không lấy vị trí hiển thị thay playback ID. Phim Đỉnh Cao từng chỉ ra tập 1 trong Nuvio nhưng CloudStream gốc có 20 tập; sau sửa đã có list tập, từng báo nội dung không theo đúng số tập.
- [x] V4.1.1 (`6810153564036c809e756aab1b2b12b343caf49b`) là mốc trước tối ưu v4.2.
- [x] V4.2 (`6a1dbce36b86aa1f9ba05d3a22028ae81831990c`): Reduced Motion, tối ưu poster/prefetch/animation, tách ABI debug; CI run 49804408322 success. APK universal cũ ~165 MB, artifact ARM64 sau tách ABI ~81 MiB; không so ZIP với APK hoặc debug với release một cách tuyệt đối.
- [x] Backend: trước từng Sign in failed do SupabaseConfig URL/ANON_KEY trống; workflow nhận secret `NUVIO_LOCAL_PROPERTIES_BASE64` được người dùng cấp và đã build thành công. Không lưu giá trị secret trong TODO. Chưa xác nhận lại login trực tiếp trên v4.2.1.
- [x] V4.2.1: libmpv phân biệt raw EOF sau seek/lỗi với hết tập thật, giữ vị trí xác nhận, hủy auto-next và cập nhật tiến độ đang chờ khi lỗi; ExoPlayer không coi STATE_ENDED là hết tập khi có playerError; thêm test helper EOF. CI assemble APK success; không suy ra test unit đã chạy vì workflow chỉ assemble.
- [x] Đã push v4.2.1, kiểm tra đủ 4 artifact ABI. Không có xác nhận chạy trên thiết bị mới nhất.

### P0 — APK ký cố định / cài đè (mới, 16/12/2026)
- [x] Xác minh Android debug có application ID `com.nuviodebug.com`, CI trước dùng keystore mặc định của runner; khác certificate giữa các build có thể khiến Android buộc gỡ app.
- [x] Nhánh riêng `feature/cs3-stable-signing` từ v4.2.1; v4.2.2, commit `ecdb1440dd7b4e2c57b0fcea1fbb2dbdb4937d73`. Không sửa nhánh v4.2 cũ.
- [x] CI nhận signing bundle từ secret `NUVIO_ENHANCED_SIGNING_BUNDLE`; giữ application ID, tăng versionCode theo 1000 + GitHub run number, pin SHA-256 certificate công khai, kiểm chứng 4 APK bằng apksigner + aapt, không fallback khóa debug ngẫu nhiên. Script đọc/kiểm bundle đã test với khóa tạm và khóa thật.
- [x] Chủ repo chọn My tạo khóa riêng; đã tạo và cung cấp file bí mật cho chủ repo. Không đưa nội dung khóa/mật khẩu, private file hoặc link của nó vào GitHub/TODO.
- [x] Người dùng báo đã thêm **một secret** vào Settings > Secrets and variables > Actions. My đã re-run failed jobs của [49814529921](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49814529921) trên đúng commit ecdb1440; GitHub xác nhận yêu cầu thành công, job 153482666587 **failed** sau khi Gradle BUILD SUCCESSFUL (11m41s); bước apksigner verify arm64 không qua. Preflight bundle/fingerprint/backend success. Lỗi cụ thể chưa biết vì script cũ không in exit/digest/diagnostic. Không in giá trị bí mật.
- [ ] Kiểm chứng CI build, APK package ID/versionCode và public fingerprint; lấy link artifact ARM64 thật.
- [ ] Bản v4.2.1 đã cài dùng khóa debug cũ; nếu không có chính xác private key cũ thì phải sao lưu dữ liệu/repo URL/plugin rồi gỡ **một lần cuối** để cài bản ký mới. Không hứa giữ dữ liệu qua uninstall. Không gỡ trước khi bản mới build thành công.
- [ ] Kiểm thử ít nhất hai build ký cùng khóa: cài đè giữ nguyên repo/plugin/progress, xác minh Android update chấp nhận; tiếp tục dùng đúng secret và workflow, sao lưu khóa riêng bảo mật.
- [ ] Cân nhắc tính năng export/import danh sách repo và plugin (không đưa token / route mã hóa) làm phương án dự phòng khi đổi máy hoặc mất dữ liệu.

### P0 — kiểm thử bản Android 4.2.1 (ngay sau khi người dùng tải)
- [ ] Kiểm tra email/password sign-in, logout/đăng nhập lại; không thu thập mật khẩu.
- [ ] Phim Đỉnh Cao và PhimKK: nhiều phim bộ, ví dụ Người Hùng Đảo Bình Châu (20 tập ở CloudStream). So tên, số tập, nội dung thực tế tập 1, 2, giữa, cuối. Nếu lệch, đối chiếu opaque data theo từng item và response stable order, không đoán theo tên hoặc giả định đảo ngược.
- [ ] Playback: thử tua 10s tới/lùi và kéo timeline đến 25/50/75%, cả MPV và ExoPlayer; ghi rõ plugin, source, engine, input seek, timestamp trước/sau, lỗi, duration. Thử lúc pause và lúc đang phát, gần cuối tập.
- [ ] Nếu tua lỗi: không hiện auto-next/đánh dấu xem xong, bảo toàn tiến độ xác nhận; thử mở lại đúng vị trí. Kiểm tra EOF thật vẫn tự chuyển tập nếu bật setting.
- [ ] Nếu playback failed vẫn xảy ra: xem log lỗi MPV END_FILE reason/HTTP status/decoder, đặc biệt hỗ trợ seek của nguồn (HLS, HTTP range, file URL hết hạn). Đây là giả thuyết, chưa xác minh. Chỉ sửa đúng nguyên nhân, không bỏ qua lỗi nguồn.
- [ ] Kiểm thử tiến độ sau đóng/mở ứng dụng, tắt mạng, chuyển nguồn, đổi profile; không mất lịch sử.
- [ ] Kiểm thử cập nhật plugin (bật/tắt tự động, version/hash thay đổi, lỗi mạng, rollback an toàn), logo và tên.
- [ ] Profile performance: startup, frame-time/jank, memory, cache ảnh, tìm kiếm song song/cancel, danh sách dài/scroll; đo trước/sau trên cùng device. Reduced Motion đã có nhưng chưa đo được mức cải thiện.
- [x] v4.2.3: commit a71944d9d3027af657efb650092626c8b5f18f91, explicit named enhancedDebug signing config, preflight SDK signer version, kiểm package/version, log lỗi verify và digest công khai; chỉ khi verify chưa khớp thì zipalign/sign bản tạm bằng khóa cố định đã pin, verify rồi mới thay APK. Không tạo key mới/đổi secret. 4 Python unit test mock đều pass local và CI. [Build mới 49819231282](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49819231282) đã failed sau Gradle BUILD SUCCESSFUL 11m15s. Log apksigner verify exit=0 nhưng digest=[] ở cả APK gốc và ký lại; lỗi parser định dạng tool mới, chưa xác nhận cert thực tế. Không upload.
- [x] v4.2.4: commit 265622a9578362711136d4b5a81fba3e0e23f5e9; thay parser text apksigner bằng Java API ApkVerifier SDK, SHA-256 DER chứng chỉ thực tế, kiểm tra signer trên các scheme (không chấp nhận cert khác), pin và package/version giữ nguyên. Thêm probe APK aapt2 nhỏ ký thật + verify trước Gradle, 4 mock unit tests local pass. [CI 49822301331](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49822301331) đang chạy; chưa có APK.
- [ ] Kiểm thử ký APK/upgrade, cân nhắc release shrink/R8, ABI split và phát hành ổn định sau khi xác nhận chức năng.

### Các file chính để điều tra
- `composeApp/src/androidFull/kotlin/com/nuvio/app/features/cloudstream/CloudStreamPlatformRuntime.android.kt` — Android PathClassLoader, provider/load/loadLinks.
- `.../androidFull/.../cloudstream/CloudStreamRepository.kt` — repo, update, install.
- `composeApp/src/commonMain/kotlin/com/nuvio/app/features/cloudstream/` — parser, compatibility, direct search, episode normalizer, persistent routes, adapter.
- `composeApp/src/androidMain/kotlin/com/nuvio/app/features/player/PlayerEngine.android.kt`, `MpvPlaybackPosition.kt`, `androidHostTest/.../MpvPlaybackPositionTest.kt`.
- `composeApp/src/commonMain/kotlin/com/nuvio/app/features/player/PlayerScreenRuntimeEffects.kt`, `PlayerScreenRuntimeUi.kt`, `PlayerScreenRuntimePlaybackActions.kt` — auto-next/progress/error guard.
- `.github/workflows/cs3-full-debug.yml` — Android build, artifacts, secret injection. Lấy bản remote trước khi sửa vì file trong workspace cũ có thể khác.

### Android v4.3.0 — compact APK experiment
- [x] Tạo nhánh riêng `feature/cs3-size-optimization` từ stable v4.2.4 265622a9, commit ee0fd0aeb6da4fd32151b73fe17d7abf772368fc; không thay đổi stable branch. [CI 49826310301](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49826310301) failed ở minifyFullDebugWithR8: 25 lớp java.beans/jdk.dynalink không có trong Android. Không phải lỗi ký.
- [x] Bật opt-in R8 code shrinking trên fullDebug qua --compact, không obfuscation/optimization, giữ CS3 API + dynamic provider dependencies, rule player/JNI/serializer hiện có. Chỉ bỏ UI tooling/test-manifest debug; không bỏ player/codec, không resource shrink ở bước đầu, không đổi chữ ký/package ID.
- [x] CI tải artifact baseline v4.2.4 ARM64 (nếu còn hạn) và xuất report raw APK compressed/uncompressed theo native/dex/assets/resources/other + top native libs, tính mức giảm thực tế. Unit test analyzer fixture local PASS. Không tải provider ngoài và không đổi secret.
- [x] v4.3.1 commit 6df0b2beb2c205fe274e889d065cf60edb83f207: chỉ thêm 25 -dontwarn cho lớp JVM-only được báo thiếu, không bỏ keep ABI hoặc tắt R8/verify toàn cục. Không cung cấp API Java desktop; vẫn cần test Rhino/Jackson/CS3 thực tế. Upload missing_rules.txt nếu lỗi tiếp. [CI 49832679016](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49832679016) success, cả 4 ABI đã verify ký cố định.
- [x] CI v4.3.1 success, ARM64 artifact [17018606302](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49832679016/artifacts/17018606302) ZIP 64,504,294 bytes; raw APK 71,720,250 bytes vs baseline 92,016,996 bytes (giảm 22,06%). [Report](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49832679016/artifacts/17017272921). DEX 51,062,546→30,747,104 bytes compressed; native 26,277,688 và assets 10,974,165 không đổi. Chưa xác minh tương thích thiết bị.
- [x] Người dùng xác nhận v4.3.1 Compact cài đè thành công và vẫn giữ tiến trình đang xem. Đây là xác nhận giữ dữ liệu trên Android, không phải đồng bộ cloud.
- [ ] Kiểm tra login, repo, plugin CS3 và JS, search, danh sách tập đúng ID, player/seek, subtitles và repo sau restart. APK experiment chưa phải bản ổn định.
- [ ] Đánh giá mục tiêu giảm từ ZIP ARM64 ~80,76 MiB (v4.2.4) về gần 50 MiB nếu khả thi, không hy sinh chức năng khi chưa được chủ repo đồng ý.

## 3. Desktop Windows x64: trạng thái & kế hoạch

### P0 — Windows 0.6/0.7: đăng nhập và backend (17/12/2026)
- [x] Rebuild run 49948258818 job 153978644870 SUCCESS; log xác nhận authorized public client configuration present, không còn warning thiếu backend/lỗi Base64. Test CS3/JVM, package và verify MSI đều pass. Artifact mới [17071523324](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49948258818/artifacts/17071523324), ZIP 213341533 bytes, không dùng artifact cũ thiếu backend 17068202881. Chưa xác nhận login/sync trên máy người dùng.

- [x] Chủ repo báo đã sửa Base64 secret; GitHub chấp nhận rerun job cũ 153965995140, run 49948258818 attempt mới job 153978644870 queued. Chờ xác minh bước backend, đóng gói MSI và thử đăng nhập thực tế.

- [x] Rebuild run 49948258818 job 153965995140 thất bại ở bước Prepare authorized Supabase client configuration: `NUVIO_LOCAL_PROPERTIES_BASE64 is not valid UTF-8 Base64.` Test CS3/JVM trước đó pass, package MSI bị skip. Secret đã được nhận nhưng định dạng sai; chưa xác minh nội dung thực tế. Hướng dẫn chủ repo Base64 encode file properties qua PowerShell Set-Clipboard rồi cập nhật secret, chờ xác nhận trước khi rerun. Không lưu giá trị secret.

- [x] Chủ repo báo đã thêm secret Desktop, file properties cung cấp có HTTPS URL và public publishable key hợp lệ theo định dạng workflow, fallback trống là tùy chọn; chưa xác minh giá trị secret trên GitHub hay xác thực thực tế. Đã yêu cầu chạy lại job 153953343190 của run 49948258818; attempt mới job 153965995140 đang chạy. Chờ bước cấu hình backend và MSI, sau đó test login/sync. Không lưu giá trị key hoặc URL trong TODO.

- [x] Người dùng báo v0.6 Windows hiển thị Sign-in failed khi đăng nhập email. Không lưu thông tin đăng nhập.
- [x] Xác minh CI v0.6 run 49946543394/job 153947613085 và v0.7 run 49948258818/job 153953343190: cả hai build thành công nhưng có cảnh báo `No authorized backend secrets configured for Desktop. Cloud login and sync require configuration.` Đây là lỗi cấu hình đã xác minh, chưa kết luận mật khẩu hay lỗi runtime khác.
- [ ] Chủ repo cấu hình backend client được cấp quyền, cùng project Supabase với Android, qua secret `NUVIO_LOCAL_PROPERTIES_BASE64` trong repository Desktop (hoặc URL + anon/publishable key theo workflow). Không sao chép secret vào code/chat; GitHub không tự chia sẻ repo secrets.
- [ ] Build lại Windows từ branch hiện tại sau khi secret được cấu hình; kiểm tra log xác nhận backend hiện diện, lấy artifact, thử login và đồng bộ tiến trình CS3 hai chiều trên thiết bị. Không reset dữ liệu Android.

Upstream https://github.com/NuvioMedia/NuvioDesktop/tree/Dev (GPL-3.0), base `9419c682c8287af87ab245f067fd972ee87067ad`.
Kiến trúc Kotlin Multiplatform + Compose Desktop, QuickJS cho Nuvio JS, libmpv native bridge. Không phải Electron; Android .cs3 chứa classes.dex nên không thể chạy trực tiếp trên JVM desktop, không cam kết tương thích mọi plugin.

### 0.1 Foundation
- [x] Chủ repo đã fork, quyền push được xác nhận.
- [x] Tạo branch riêng, push 13 tệp, so SHA từng blob.
- [x] Core đọc repo.json/plugins.json, metadata/hash, kiểm tra cấu trúc CS3, chuẩn hóa tập phim.
- [x] HTTPS catalog hỗ trợ redirect link rút gọn, giải relative URL theo final URL, giới hạn payload 4 MiB/list và 32 plugin lists; chỉ metadata, không tải/execute DEX.
- [x] CI `.github/workflows/enhanced-desktop-windows.yml`: Windows 2022, Git LFS libmpv, JDK 25, WebView2 SDK, desktopTest filter, packageReleaseMsi.
- [x] Run 49812325707 đã hoàn tất checkout, LFS, Java, Gradle, WebView2 SDK.
- [x] Run 49812325707 thất bại ở :composeApp:generateRuntimeConfigs do local.properties không tồn tại (Gradle validation); test CS3 chưa thực thi, MSI bị skip.
- [x] Sửa workflow: tạo local.properties rỗng trước test nếu chưa tồn tại; push commit aaef2a6564823c4d68303a661a142be0a155e908, run mới 49813170881 đã success. Không thêm credentials.
- [x] Run 49813170881 success; bước test CS3 catalog, đóng gói và verify MSI đều success. Artifact [MSI Windows x64 17007971385](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49813170881/artifacts/17007971385) (ZIP 213093661 bytes, hết hạn 30/12/2026); [test results 17007766459](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49813170881/artifacts/17007766459). Chưa test cài trực tiếp; chưa tách package identity.
- [x] V0.2 đã tách package name/Windows MSI upgrade UUID, thư mục app data/cache Windows, WebView2/cache native, shortcut/restart. Chưa kiểm thử cài song song hay deep links; v0.1 chưa tách identity, không tự migrate dữ liệu cũ.
- [ ] Backend Desktop mới chưa cấu hình; workflow nhận `NUVIO_SUPABASE_URL` / `NUVIO_SUPABASE_ANON_KEY` do chủ repo cung cấp nếu có quyền. Không chuyển secret Android tự động. Login chưa kiểm chứng.

### 0.2 — quản lý catalog CS3 (ưu tiên sau CI nền)
- [x] Viết mã Settings > Plugins > CloudStream (CS3): nhập URL, trạng thái tải/HTTP error, tên/logo/author/version/status/hash, filter, xem thêm, xóa, refresh. Lưu riêng account/profile; lưu snapshot JSON atomically. Check metadata khi mở trang nếu đã 24h; không có auto-download/background updater.
- [x] CS3 catalog riêng, không sửa runtime QuickJS. Cần kiểm thử giao diện/runtime để xác nhận không ảnh hưởng.
- [x] UI ghi rõ metadata-only, DEX không chạy Desktop, không nút cài/execute.
- [x] Thêm test persist/reload, dedup redirect aliases, version changes, refresh fail giữ snapshot, auto-refresh preference, không đè cache hỏng. Test catalog + package MSI + verify success; artifact [v0.2 MSI](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49816421534/artifacts/17009649469) (213203226 bytes).
- [ ] Kiểm thử thực tế giao diện với repo công khai được phép; cancel/profile switch, lỗi HTTP, offline, theme, long list và cài song song Windows. Sau khi CI thành công lấy artifact MSI v0.2 thật; không gọi v0.2 là runtime CS3.

### 0.3 — JVM runtime lab (đã push)
- [x] Adapter interface Kotlin JVM, registry tĩnh provider biên dịch cùng ứng dụng; không chạy .cs3/DEX/JAR tải từ repo.
- [x] Lab Settings > Plugins > CloudStream (CS3) > JVM runtime lab: search fixture, load metadata, hiển thị 3 tập, resolve descriptor theo ID gốc; fixture offline domain .invalid, không phát video.
- [x] Runtime IO dispatcher, giới hạn 2 thao tác, timeout hợp tác 10s, truyền cancellation, validate provider/episode, chỉ descriptor HTTPS không userinfo. Không phải sandbox/SSRF filter.
- [x] Viết unit test mapping tập đảo thứ tự, provider không đăng ký, episode sai, timeout/cancellation, URL không hợp lệ. Chờ CI thực thi.
- [x] Version 0.3.0 / code 46, MSI identity giữ từ v0.2; workflow chạy tuần tự để không huỷ build v0.2.
- [x] CI 49817879771 success: test catalog + JVM runtime, package MSI, verify MSI và upload. [MSI v0.3 Windows x64](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49817879771/artifacts/17011465352) ZIP 213249435 bytes; [test results](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49817879771/artifacts/17010935727).
- [ ] Kiểm thử lab và upgrade Windows thực tế, login backend; fixture chỉ là offline descriptor, không phát phim. Chưa chạy plugin .cs3/DEX từ repo.
- [ ] Chọn provider hợp pháp có source, xác minh giấy phép và port sang adapter JVM (chưa tương thích SDK CloudStream gốc); kiểm thử bên ngoài fixture.
- [ ] Đánh giá ranh giới Android Context, resource, WebView/JS/extractor, network/coroutines. Không tái dùng Android PathClassLoader/AAR trên JVM desktop một cách trực tiếp.
- [ ] So phương án source-based adapter JVM và JavaScript port được cấp phép. Quyết định dựa trên PoC, benchmark, độ tương thích và quyền phân phối.
- [ ] Sandbox/permission model, kiểm tra hash/version, explicit trust, tránh chạy tùy tiện mã từ repository; không tự động execute code chưa tin cậy.
- [ ] Chỉ công bố provider được kiểm thử; phần không hỗ trợ phải báo lý do.

### 0.4 — gộp tìm kiếm, playback và tiến độ xem (trước đây 0.4 + 0.5)
- [x] Push commit 61fc4f5b61b0f937fbed96d1c7921c1fea0b44a4, version 0.4.0/code 47; CI [49821695725](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49821695725) success; [MSI v0.4](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49821695725/artifacts/17012546385).
- [x] Search đồng thời provider Kotlin JVM biên dịch sẵn; giới hạn/timeout/cancel riêng, merge kết quả và không bỏ kết quả khi một provider lỗi. Fixture 3 tập vẫn bảo toàn payload.
- [x] Provider open media Big Buck Bunny (Blender Foundation CC BY 3.0, nguồn W3C test MP4 HTTPS, attribution và license trong UI/README). Chỉ URL cố định đã đăng ký; không chạy CS3 Android/DEX tải về.
- [x] Lab search Big Buck Bunny > Play / Resume hoặc Play from beginning. Tạo PlayerLaunch qua player Nuvio, dùng WatchProgressRepository/profile hiện hành và ID ổn định cs3open:blender:big-buck-bunny:2008; route Continue Watching mở đúng nguồn, không qua metadata/stream resolver khác. Thêm test search/resolve, ID sai, nguồn giả, resume/restart/completed. Chờ CI.
- [ ] Kiểm thử Windows 17/12/2026 theo người dùng: cài đè v0.3, mở Settings > Plugins > CloudStream > JVM runtime lab & open media, search Big Buck Bunny, phát/tua/pause/thoát, mở lại app và resume qua lab/Home. Test fixture Desktop, profile switch, login, mạng lỗi. Chưa xác minh URL HTTPS playable thực tế.
- [ ] Provider ngoài lab hợp pháp có mã nguồn/quyền (source adapter, không DEX), search toàn ứng dụng, headers/subtitles, seek/EOF guard chỉ sau tái hiện lỗi.
- [ ] Đồng bộ Android–Windows: adapter Android phải dùng cùng ID, xác minh backend/profile chính thức và tiến độ giữa hai thiết bị. Tận dụng sync hiện có, chưa xác minh remote schema chấp nhận ID mới hoặc restore metadata; không thêm backend mới. Kiểm thử conflict/offline/delete.
- [ ] Tối ưu reduced motion, cache, JDK/native memory; ký MSI nếu cần. Việc này có thể là v0.5 sau khi 0.4 ổn định.

### 0.5 Windows + 4.3.2 Android — kiểm chứng đồng bộ (17/12/2026)
- [x] Android route CS3 `cs3local:` được tạo từ salt và dữ liệu provider, cố ý loại khỏi RPC push/pull/delete; không đồng bộ ID local hoặc route/payload/token sang cloud. Windows chưa có runtime DEX. Không thay đổi các guard này.
- [x] Hai app dùng cùng fixture Big Buck Bunny (CC BY 3.0, nguồn MP4 W3C cố định), ID `cs3open:blender:big-buck-bunny:2008`; dùng PlayerLaunch/WatchProgressRepository, không đổi DB schema, backend, khóa ký hoặc package ID. Android thêm route mở/resume từ Settings và Home, cả hai bổ sung tiêu đề builtin thay vì metadata lookup bên ngoài.
- [x] Settings > Plugins > CloudStream (CS3) > Cross-device progress test: hiển thị vị trí đang lưu, kiểm tra RPC pull hiện có ở chế độ read-only với timeout 15s; chỉ khi Nuvio Sync, account non-guest, profile phù hợp, backend có cấu hình. Không đổi nguồn tiến độ của người dùng. Không gửi URL plugin, không ghi credentials.
- [x] Windows CI v0.5 nhận secrets `NUVIO_LOCAL_PROPERTIES_BASE64` (giống Android) hoặc `NUVIO_SUPABASE_URL` + `NUVIO_SUPABASE_ANON_KEY`, fallback optional. Chỉ lấy các thuộc tính Supabase client được cấp quyền; từ chối key service-role, URL không an toàn; nếu không có cấu hình chỉ build local và cảnh báo. Secrets riêng mỗi repo, không tự copy; cần chủ repo cấu hình same backend được phép.
- [x] Push Android `dabaf73ddfbf041820beea1a8d998c959d412004` (8 files), [CI 49930926421](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49930926421) đang chạy; Desktop `5b2a17b4c393217fa64f91fe89276d51bd68f374` (7 files), [CI 49930938651](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49930938651) đang chạy. Verify remote diagnostic UI matched. Thêm common test identity/resume/completed/mismatched source/metadata; chưa chạy compile/test mới tại thời điểm cập nhật; Android CI chủ yếu assemble, không suy ra unit tests đã chạy.
- [ ] Thêm backend chính thức được cấp phép vào Desktop repo, xác nhận login cùng email/profile và nguồn Nuvio Sync. Test Android xem Big Buck Bunny 60–90s, pause/back, Check cloud progress, mở Windows và chờ sync/current position, resume; xem tiếp trên Windows rồi kiểm tra chiều ngược. Test offline/conflict/profile isolation; không đánh dấu đã sync trước khi test thật. Không cần reset/clear dữ liệu.
- [ ] Với CS3 provider thực tế: cần port provider có quyền sang Windows và thiết kế ID canonical mang ý nghĩa chung (không dùng session-salted route), ánh xạ local per-device; kiểm tra backend schema/resume/trùng tập trước khi đổi định dạng đồng bộ. Chưa triển khai đồng bộ mọi plugin CS3.

## 4. Cách làm việc sau compact
1. Mở file TODO từ nhánh project-tracking; đọc 2 nhánh code/commit mới nhất qua GitHub.
2. Ưu tiên P0 Android theo phản hồi người dùng và xong CI Windows; không nhảy thẳng vào runtime DEX Desktop.
3. Kiểm tra log Actions và artifact thật. Nếu có failure, ghi thông tin bước lỗi và sửa trên đúng branch.
4. Khi hoàn thành một tác vụ, cập nhật checklist, commit và run ID, ngày build, artifact link, tình trạng kiểm thử. Nếu user báo lỗi, thêm bug + cách tái hiện vào P0.
5. Workspace cũ (nếu vẫn tồn tại): `v41-work` là local snapshot Android có thay đổi chưa đồng bộ toàn bộ; `desktop-enhanced-base` là 13-file patch, không phải full source. Remote branch là nguồn chính; không push thư mục local cũ nguyên khối.
6. Tiếp tục trao đổi bằng tiếng Việt, xưng My. Báo rõ những gì đã/đang/chưa xác minh và link artifact tương ứng.

## 5. Nhật ký
- 16/12/2026: Desktop v0.2 push 95aa3db3aead418ba1e2f7d156f7e47ed43e63ea; CI 49816421534 đang chạy. Đã thêm Settings catalog và tách MSI identity, chưa kiểm thử build mới/thiết bị.
- 16/12/2026: triển khai v4.2.2 stable signing, chủ repo đã báo thêm signing secret, My đã re-run 49814529921; chờ xác minh chữ ký + APK và kiểm thử cài đè. Bản v4.2.1 vẫn là APK build thành công gần nhất.
- 16/12/2026: Android 4.2.1 push commit d23a968e; Actions 49810256637 success; ARM64 artifact 17006894208; chờ test seek/auto-next/login trên thiết bị.
- 16/12/2026: Desktop fork + quyền push; commit 424a54d3; Actions 49812325707 failed trước test catalog vì local.properties thiếu.
- 16/12/2026: Desktop CI fix aaef2a65, run 49813170881 success; MSI artifact 17007971385; chưa kiểm thử cài đặt.
- 16/12/2026: Tạo TODO trung tâm để giữ bối cảnh qua compact; cập nhật theo thực tế từ GitHub, không chứa bí mật.

- 16/12/2026: Desktop v0.3 commit 376ecc33f2d2204c1ca60dc52570925869e3ad8a, push thành công; xác minh 7 file trên commit. CI 49817879771 success. v0.2 test, package, verify success, MSI artifact 17009649469.

- 16/12/2026: v4.2.2 build Gradle success nhưng APK signature verification failed, không upload artifact; v4.2.3 fix đã push và CI bắt đầu. Chưa xác minh nguyên nhân cụ thể và APK thực tế. Không đổi signing key/secret/backend.

## Bàn giao trước compact (16/12/2026)
- Desktop v0.3 CI PASS toàn bộ, MSI artifact 17011465352; gửi link cho người dùng, test Windows v0.3 (Settings > Plugins > CloudStream > JVM runtime lab: search Desktop, chọn demo, resolve 3 tập), kiểm tra upgrade giữ catalog, backend login nếu đã cấp quyền. Sau kiểm chứng tiến v0.4: adapter JVM từ provider được phép, tích hợp search/playback, không tuyên bố chạy Android DEX trên JVM.
- Android v4.2.3 CI 49819231282: preflight backend, 4 mock test, signing pin và Rust đều PASS, build/sign đang chạy; chưa có artifact. Ưu tiên kiểm tra run đó trước, nếu fail đọc log job 153496746372, sửa lỗi cụ thể và push fast-forward trên feature/cs3-stable-signing. Không đổi khóa, pin certificate, application ID, backend hoặc secret. Nếu thành công gửi artifact ARM64 và xác minh upgrade dữ liệu; bản ký cũ khác chứng chỉ có thể cần sao lưu và chuyển một lần.
- Người dùng thường dùng điện thoại, ưu tiên sửa trực tiếp GitHub và cung cấp link artifact thật. Không tự force push hoặc merge. File này là nguồn bàn giao, kiểm tra trạng thái remote mới nhất trước khi tiếp tục. Không chứa bí mật.

- 16/12/2026: Người dùng yêu cầu gộp Desktop v0.4 + v0.5 thành v0.4, test Windows ngày 17/12. Đã push 9 file và xác minh đúng nội dung; CI 49821695725 đang chạy. Android v4.2.3 49819231282 vẫn build/sign, không có artifact mới khi kiểm tra.

- 16/12/2026: v4.2.3 run 49819231282 failed, Gradle build success 11m15s; apksigner exit=0 nhưng parser không lấy digest trên SDK mới. v4.2.4 đổi sang SDK apksig Java API, probe ký thật trước build đã PASS trên runner cùng pin; CI 49822301331 đang chạy Rust/build. Không đổi khóa/pin/secret/backend/application ID; chờ xác minh APK final.

- 16/12/2026: Android v4.2.4 CI 49822301331 SUCCESS toàn bộ, ký và xác minh APK cuối cả bốn ABI thành công, artifact ARM64 17011719346 (84677898 bytes). Chờ user kiểm thử cài đặt, đăng nhập, nâng cấp giữ dữ liệu với bản ký cùng cert; không đổi key.

- 16/12/2026: Android v4.3.0 compact branch ee0fd0aeb6da4fd32151b73fe17d7abf772368fc, push 6 file đã match nội dung, CI 49826310301 in progress. Bản ổn định v4.2.4 vẫn tải được.

- 16/12/2026: v4.3.0 failed R8 (missing java.beans/jdk.dynalink), v4.3.1 fix 6df0b2beb2c205fe274e889d065cf60edb83f207, run 49832679016 đang chạy. Chưa có APK compact.

- 16/12/2026: v4.3.1 CI 49832679016 SUCCESS, APK ARM64 71,720,250 bytes, giảm 22,06% so v4.2.4; ZIP 64,504,294 bytes (61,52 MiB). Artifacts: ARM64 17018606302, ARMv7 17016713393, x86 17018591384, x86_64 17018810832; size-report 17017272921. Chờ user kiểm thử cài đè và CS3 trước khi nâng stable.

- 17/12/2026: User xác nhận Android v4.3.1 cài đè vẫn giữ tiến trình. Windows v0.4 CI success. Android 4.3.2 và Desktop 0.5 đã push, CI đang chạy, chờ test chung fixture và xác minh backend được cấp phép; giữ ổn định 4.2.4/4.3.1, không force push.

- 17/12/2026: Windows v0.5 CI 49930938651 attempt 1 SUCCESS, tests/package/verify/upload đều pass; MSI x64 artifact 17061112093 (ZIP 213289214 bytes), test results 17061458342. Log cảnh báo chưa có authorized backend secrets trên Desktop, login/cloud sync chưa xác nhận. Android v4.3.2 run 49930926421 attempt 1 FAILED ở tải Gradle 9.8.2 do timeout 10000ms, chưa phải lỗi biên dịch; đã yêu cầu re-run failed jobs thành công trên đúng commit, không sửa code/key. Chờ APK mới.

## 17/12/2026 — Android 4.3.3 + Windows 0.6 Realtime Sync
- [x] Đối chiếu hai ZIP: Desktop 0.1.10-alpha có listener Postgres INSERT public.sync_invalidations; Mobile Enhanced có requestRealtimeSurfacePull nhưng không tìm thấy listener/table subscription trong Kotlin ZIP. Không thay thế source, giữ GPL-3.0.
- [x] Thêm chung RealtimeWatchSync.kt: foreground/account/profile lifecycle; lọc user_id/profile_id/own origin; chỉ watch_progress/watched_items; event invalidation chỉ kích hoạt RPC delta/watch history qua WatchProgressSourceCoordinator, không dùng payload làm progress. Chỉ nguồn Nuvio Sync. Coalesce 750ms + conflated channel + cooldown 3s, timeout 15s, reconnect catch-up, backoff 1–60s, bounded cleanup. Giữ periodic 15 phút và foreground pulls; không đổi schema/backend/signing/application ID, không gửi CS3 opaque payload.
- [x] UI Cross-device progress test hiển thị trạng thái realtime. Thêm unit test lọc event và malformed, CI Windows thêm test filter; Android assemble không chứng minh unit tests đã chạy.
- [x] Push Android 748bb1b5f6c99ffb7762cbc2ee27efbf6c6458eb (5 files), CI 49946551958 pending; Desktop 460ce6fd78e21b77bbb3f3215ed7b4c18d15337d (6 files), CI 49946543394 in progress. Remote listener exact match. Android 4.3.2 retry còn in progress trước push, workflow cancel-in-progress có thể hủy bản cũ. Không force push/merge.
- [ ] CI build/test/artifact, cài đè thực tế; Desktop v0.5 trước đó thiếu backend secrets. Cùng backend được cấp phép, account/profile và Nuvio Sync. Xác minh backend phát INSERT sync_invalidations với RLS/publication thích hợp; không thay đổi backend bên thứ ba. Test Big Buck Bunny Android↔Windows, reconnect, offline fallback, profile/logout, nhiều event và bảo toàn tiến trình cũ. Subscribed không chứng minh server phát event.
- [ ] CS3 opaque local/provider thực tế vẫn cần canonical identity và provider Windows có quyền; không đồng bộ token/route local. Chưa xác minh realtime runtime.

## P0 — Đồng bộ phim CS3 thực tế (ưu tiên người dùng, 17/12/2026)
- Người dùng xác định đây là ưu tiên cao nhất, trước tối ưu UI/dung lượng và các tích hợp khác.
- Đã kiểm tra Android: `CloudStreamSessionRoutes` tạo `cs3local:` từ salt lưu theo profile + provider/data; route và episode opaque giữ local, `WatchProgressRepository` cố ý loại chúng khỏi remote push/pull/delete. Realtime 4.3.3/0.6 không tự gỡ giới hạn đó. Không xóa salt hoặc bỏ filter một cách đơn giản vì sẽ phát sinh ID không giải được, rò route/payload và nhầm tập.
- P0a: thiết kế phiên bản canonical ID, ưu tiên ID metadata được xác thực (IMDb/TMDB) khi có; nếu không có, định danh provider + title identity ổn định, season/episode explicit duy nhất; trường hợp mơ hồ không tự ghép. Giữ local route độc lập; migrate tiến trình cũ an toàn, không upload URL/token/opaque payload. Kiểm thử data quay vòng, trùng tập, đổi thiết bị/profile, offline/delete/conflict, backend chấp nhận ID.
- P0b: Windows cần resolver tương thích. Phương án A: Android companion chạy plugin đã cài/được người dùng tin cậy, Windows ghép cặp xác thực qua LAN, chỉ yêu cầu title/episode/resolve khi người dùng chọn; không đưa credential/plugin payload lên cloud; giới hạn mạng/ủy quyền và chỉ nội dung hợp pháp. Phương án B: runtime Android riêng/emulator, tốn tài nguyên/phụ thuộc thiết bị. Phương án C: port source provider hợp pháp sang Kotlin JVM/JS, standalone nhưng không bảo đảm mọi .cs3. Cần người dùng chọn trước khi triển khai kiến trúc lớn.
- Không cam kết mọi plugin Android DEX chạy trực tiếp JVM Windows, không coi khả năng sync progress đồng nghĩa phát được video. Chưa thay đổi code trong lượt ưu tiên này; CI 4.3.3 49946551958 / Win 0.6 49946543394 vẫn in progress tại thời điểm kiểm tra.

## 17/12/2026 — Windows 0.7 provider source port + upstream watcher
- [x] Android 4.3.3 CI 49946551958 SUCCESS: ARM64 artifact 17067902144 (ZIP 64,520,762 bytes); 4 ABI uploaded, report 17067524807. Desktop 0.6 CI 49946543394 SUCCESS: MSI 17067554854 (ZIP 213,321,358 bytes), tests 17068605719. Chưa xác minh realtime backend/device.
- [x] Chủ repo đồng ý ưu tiên Kotlin JVM source port và theo dõi upstream. GitHub connector hiện không có create repository; giai đoạn này dùng thư mục providers trong repo Desktop, chưa tạo repo độc lập. SDK recl​oudstream/cloudstream GPL-3.0 (GitHub metadata) master commit 744105c80e0cb7069ccffce52300fafaa33ddd3e; SDK reference không phải provider. Không xác minh quyền provider ZeroMV khác.
- [x] v0.7 commit b9310a04b17914bf9d9e099aeb310a76f5493b56, 12 files: PortedMainApi source-level API, DesktopCs3PortAdapter maps callbacks/episode opaque/headers/subtitles, duplicate payload rejected; self-authored open media source moved through adapter, original ID/descriptor preserved; test fixture sorting and metadata + regression. Không chạy Android DEX hoặc claim SDK binary compatibility. MSI build 49948258818 in progress.
- [x] providers/sources.json chỉ theo dõi SDK đã duyệt; scripts/ci/check_provider_upstream.py read-only git ls-remote allowlisted HTTPS, pinned SHA, no checkout/execute/upstream auto publish, report review_required. 4 Python unit tests local PASS. Watcher push event 49948259030 failed checkout vì libass-android gitlink thiếu URL trong .gitmodules. Fix 51043e98cef53e24194dc252dc57df009aeba19f: download đúng 3 text files từ GitHub Contents API tại GITHUB_SHA, read-only token scoped to fetch step, không checkout/submodules. Run 49948414274 in progress. Hourly cron chỉ chạy khi workflow có trên default branch (chưa merge).
- [ ] Xác minh watcher report, MSI CI và source adapter test. Chọn 1 provider có source và license/phạm vi nội dung được phép, review dependencies, port, test exact episodes. Chưa tự động build external upstream khi thay đổi (cần review và port rồi push; watcher chỉ báo). Không chạy code chưa review với signing/backend secrets. Không dynamic JAR/DEX install. Sau đó thiết kế packaging riêng, ký manifest, rollback, canonical identity và đồng bộ CS3 thực tế. P0 đồng bộ các plugin vẫn chưa hoàn tất.

- 17/12/2026: watcher fixed run 49948414274 SUCCESS, 4 Python tests PASS in CI, cloudstream-sdk-reference: unchanged (approved pin), report artifact 17068346733. MSI v0.7 still testing when checked. Scheduled hourly activation remains pending default-branch deployment; no external provider source approved yet.

## 17/12/2026 — phản hồi thực tế Windows 0.7 sau rebuild backend
- [x] Người dùng xác nhận đăng nhập Windows 0.7 được và danh sách Continue Watching từ Android hiển thị; ảnh cho thấy một card `cs3local:…` không tên/ảnh, còn 38 phút. Đây là bằng chứng pull tiến trình Android → Windows, không đủ xác nhận realtime, chiều ngược lại hay playback CS3.
- [x] Đối chiếu HEAD nguồn Android/Desktop: `features/watching/sync/ProgressSyncAdapter.kt` ProgressSyncRecord chỉ contentId/contentType/videoId/season/episode/position/duration/lastWatched/progressKey; không có title/artwork. `features/watchprogress/WatchProgressRepository.kt` Desktop toWatchProgressEntry lấy title cached hoặc contentId, artwork cached; fetchRemoteMetadataGroup gọi MetaDetailsRepository.fetch. ID cs3local không phải ID resolver chung. Android HEAD vẫn chặn push/pull/delta local CS3; nguồn cụ thể của row cs3local đã xuất hiện trên cloud chưa xác minh (có thể dữ liệu cũ hoặc đường sync khác). Không bỏ guard, không đoán ID/phim, không xóa history.
- [ ] P0 Windows 0.8 / Android 4.3.4: thiết kế canonical identity + metadata snapshot tương thích, ưu tiên ID TMDB/IMDb đã xác minh; giữ mapping route local, không upload opaque provider payload/stream URL/token. Kiểm tra hợp đồng backend chính thức trước, nếu không hỗ trợ metadata snapshot thì chỉ dùng backend được chủ quản cho phép hoặc thiết bị ghép cặp; không sửa schema ngoài quyền. Hỗ trợ card có tên/ảnh và thông báo nguồn chưa khả dụng, không làm mất tiến trình cũ; migrate chỉ khi xác minh match. Sau đó port provider có giấy phép và test resume đúng tập/position, sync hai chiều/offline/realtime. Chưa push code trong lượt feedback này.

## 17/12/2026 — Android 4.3.4 + Windows 0.8 (private CS3 history sidecar)
- [x] Chủ repo chọn dự án Supabase mới chỉ dành cho CS3, không thay đổi backend Nuvio chính thức. Push Android 6356868cf0c61d92df9b7c5e8cf1cb7d7ea2b69c (10 files), [CI 49960678731](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49960678731); Windows 44fb3128f93442530d22bd956751e6e99aa987bd (12 files), [CI 49960690344](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49960690344). Cả hai in progress, chưa có artifacts hoặc kiểm thử runtime.
- [x] Shared model Cs3PrivateHistoryModels + tests: hash định danh route cũ theo title/episode (không có raw route/provider payload/stream URL), scope theo tài khoản Nuvio + profile, validate metadata, giữ route thật Android; Windows Home merge display-only snapshot, guard click/long press, không tác động local/remote progress chính thức. Đây là alias theo origin, chưa phải canonical identity giữa provider hoặc thiết bị độc lập.
- [x] Sidecar riêng opt-in: Supabase project HTTPS public publishable key, đăng nhập riêng, Auth autoLoad/autoSave storage tắt; giữ session memory, re-login sau restart/profile switch, poll 60s. Android upload tối đa 200 recent records, batch 30, Windows pull/read-only. Không thay đổi backend chính thức, signing hoặc package ID. Không tự xóa history. Artwork chỉ HTTPS path không query/fragment, hạn chế chuỗi nghi token, không cam kết mọi ảnh tải được. Chưa có realtime event sidecar, canonical provider mapping hay playback trên Windows.
- [x] Migration [supabase/cs3-history-v1.sql](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/blob/feature/desktop-cs3-foundation/supabase/cs3-history-v1.sql): table bounded fields/RLS owner auth.uid(), RPC invoker pull/write, newer-only update, no anon grants; chưa chạy SQL trên database thật. [Setup](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/blob/feature/desktop-cs3-foundation/README-CS3-PRIVATE-HISTORY.md). Chờ chủ repo tạo project riêng, run SQL qua SQL editor và tạo Auth email account. Không dùng service-role/secret keys hay gửi mật khẩu vào chat. Không cần đổi GitHub secrets.
- [ ] Kiểm tra CI compile + desktop shared tests, lấy APK/MSI mới; xác nhận SQL chạy và RLS isolation 2 users, thử Android→Windows title/poster/episode/progress, account/profile switch, reconnect/offline, trùng title, nguồn chưa khả dụng. Kiểm thử CI Android assemble không đồng nghĩa unit tests chạy. Sau đó cải thiện session/resume, realtime, deletion semantics, canonical identity và provider port.

- 17/12/2026: Chủ repo báo đã hoàn thành các bước tạo Supabase riêng, chạy SQL, tạo Auth user và lấy publishable key. Chưa kiểm chứng SQL/RLS hoặc đăng nhập qua app; không ghi URL/key/password. CI Android 49960678731 (job 153994888328) và Desktop 49960690344 (job 153994927725) đều in progress lúc kiểm tra; chờ artifacts để kết nối riêng trên hai app.

- 17/12/2026: Android 4.3.4 CI 49960678731/job 153994888328 SUCCESS; ARM64 [17075166340](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49960678731/artifacts/17075166340) ZIP 64550217 bytes; 4 ABI artifacts verified present, not expired. Windows 0.8 CI 49960690344/job 153994927725 SUCCESS, [MSI 17074526092](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49960690344/artifacts/17074526092) ZIP 213408043 bytes, test artifact 17075200146. Chưa xác minh SQL/runtime; user cần cài đè Android, cài MSI, kết nối sidecar cùng account/profile và test metadata/position Android → Windows. Không suy diễn Android unit tests từ assemble.

## 17/12/2026 — contrast hotfix Android 4.3.5 / Windows 0.8.1
- User screenshots: CS3 progress test + Private history panel text nearly black on dark theme on both devices; Windows home legacy cs3local card shows source unavailable as expected before portable metadata is verified. No proof sidecar connection yet.
- [x] Verified both panels lacked Surface/explicit text color; theme has onSurface #F5F7F8 and onSurfaceVariant #969CA3. Wrap in separate NuvioSurfaceCard, set LocalContentColor and explicit title/body/status colors, improve field text/label/border/cursor contrast, space and shorten copy; preserve native button content colors. No changes to sync logic, schema, signing or account setup.
- [x] Android 4.3.5 commit 702d5238265c0d7b2aeb9805d0f73a7462ebdae4 [CI 49963864930](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49963864930) queued; Desktop 0.8.1 commit 630fc59c4ad00c15d6b62b947a52a6ddf8943519 [CI 49963871944](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49963871944) in progress. Verify compile and rendered UI; no actual screenshot test yet. Continue private sync testing, no change to provider compatibility.


## 17/12/2026 — persist private sync configuration Android 4.3.6 / Windows 0.8.2
- User reports URL/key/email/password fields reset on Android and Windows. Screenshot also shows previous generic connection failure. Verified panel kept inputs only with Compose remember and the sidecar intentionally disabled session persistence.
- [x] Store validated HTTPS project URL, publishable key and email locally by official account/profile hash; Save configuration and Forget saved configuration buttons; Connect saves settings before remote request even if it fails. Android private SharedPreferences, Windows atomic application-data JSON, iOS defaults actual. Never persist password, access/refresh token or service-role key. Separate backend remains unchanged.
- [x] Distinguish sign-in failure/timeout from post-auth RPC/SQL failure/timeout, preserve contrast fix; add common configuration validation/round-trip tests.
- [x] Android 4.3.6 commit 468bf5b2fe94c384fdbdbeca188fa0189472d579 [CI 49964756376](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49964756376) and Windows 0.8.2 commit f477345421da4efb7440ef830cfa21800c4abb13 [CI 49964774984](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49964774984) pending when checked; build/tests not yet verified.
- [ ] Install upgrades without uninstall; save valid private settings, leave/reopen settings, restart both apps, check fields restored, wrong password retains fields, forget clears only config, switch profile/account isolation, verify actual login and metadata sync. Password must be entered after restart; plan separate secure token storage and automatic reconnect (Android Keystore / Windows secure vault) next, not implemented. Do not claim playback port or live sync verified.


## 17/12/2026 — protected private sessions / auto restore — Android 4.3.7, Windows 0.8.3
- [x] Store only the private project refresh token in an encrypted payload bound to exact official account/profile scope and validated project config. Android AES-256/GCM Android Keystore + noBackupFilesDir/AtomicFile; Windows user-scoped DPAPI via JNA platform + atomic encrypted app-data file. No password/access token persistence, no plaintext fallback (iOS/macOS/Linux remain session-only). Never use official auth session storage or modify official backend.
- [x] Auto restore after AppGate Main/profile unlock, retry restoration every 30s on transient failure, manually refresh session before expiry and persist rotated tokens before requests, retry history sync on network/SQL error. Sidecar Disconnect clears saved token, Forget also clears configuration; profile switch pauses old session. Non-Windows desktop/iOS require manual login. Windows stays read-only for CS3 history.
- [x] Add unit tests for scope/project/email binding, invalid payload and empty refresh token; no on-device verification yet. Previous Windows 0.8.1 build succeeded; 0.8.2/Android 4.3.6 running at check. Android 4.3.5 cancelled.
- [x] Windows 0.8.3 commit 8ef832b8d4a7416e4705b8748bccaa0798150af6 [CI 49965799569](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49965799569); Android 4.3.7 commit 0c8539cfa03b530f79951b2e0bd62924235f59a0 [CI 49965815110](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49965815110). Both pending at check.
- [ ] Verify build/tests/artifacts; install update, sign in once, restart offline/online, verify restored private session and history, revoke refresh session, disconnect/forget and restart, switch profiles/account; test incorrect key and failed vault writes. Verify no tokens in plaintext or logs and no official auth regression. Sync still periodic (not websocket realtime), no provider port changes.

## 17/12/2026 — user verifies private history & provider port priorities / Windows 0.8.4
- [x] Previous Android 4.3.7 run 49965815110 and Desktop 0.8.3 run 49965799569 succeeded with artifacts. User's Supabase SQL table/functions/schema access and pull/push/read grants verified from screenshots. API Gateway initially showed HTTP 404 on RPC, auth 200; user later reported progress synced and showed Windows card with title/artwork/episode/remaining time. Exact backend setting changed not verified; still one orphan cs3local card; no provider playback/realtime/two-way proof.
- [x] User prioritizes KKPhim, NguonC, PhimDinhCao and SieuTamPhim. Public research indicates JSON API for first two, but no verified content authorization or original provider source/license for the four; Sodium raw manifest inaccessible to retrieval. Keep queue in providers/PORT-QUEUE.md; do not register unverified adapters or extract unauthorized media. Need source + license and authorized sample.
- [x] Desktop 0.8.4 commit 2424ac07725272b18e92cf2c34b2d14ae5a743ab: reviewed alias registry, strict title/type and explicit unique season/episode matching on synced history; candidate-only (no playback URL resolved), rejects missing/ambiguous providers and inferred episode numbers. Tests use offline synthetic provider; open-media alias only. Settings lab shows candidate checks, not playback. Android unchanged. [CI 49970729519](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49970729519) in_progress; [CI 49970729554](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49970729554) completed; compile/tests not verified.
- [ ] Obtain authorized source and license/scope for prioritized provider, port Kotlin JVM with sample fixtures, exact identity (canonical IDs where verified), verify playback and resume at correct episode, add user confirmation and provider-specific regression tests. No source URL/payload upload to sidecar. Preserve existing history and no guess for orphan card.

- 17/12/2026: User supplied screenshot of upstream repo owner's consent to port to Windows. Record source-code port permission as user-reported; preserve notices/license. User prefers minimal provider set with low maintenance. Proposed start KKPhim + NguonC; keep PhimDinhCao/SieuTamPhim as optional next. Upstream Kotlin source still not fetched (Sodium/Lunos URL inaccessible via retrieval); request owner-provided source branch/archive and authorized test media, pin revisions and share common adapter/fixtures. Do not conflate repo consent with content distribution rights. No new build triggered in this turn.

## 17/12/2026 — Windows 0.8.5 (KKPhim + NguonC port) & Android compactDebug optimization (Antigravity handoff)
- [x] Verified `https://lnk.ink/zeromv` -> `https://gitlab.iplusus.com/sodium/lunos/raw/branch/movie/repo.json`; repo `sodium/lunos` contains compiled `.cs3` binaries only (no Kotlin `.kt` source). `Haovnlon/cloudstream-sieutamphim` also contains `.cs3` only and `sieutamphim.fun` timed out; `1phim22.com` redirects to `phimlongtieng.link` with no reachable HTML/JSON API. Both `PhimDinhCao` and `SieuTamPhim` remain blocked in `providers/PORT-QUEUE.md`.
- [x] Desktop 0.8.5 commit `852048221` pushed to `Nuvio-Desktop-Enhanced` (`feature/desktop-cs3-foundation`): implemented `KkPhimPortSource` (`kkphim`, `phimapi.com` JSON API, direct `link_m3u8` across servers) and `NguonCPortSource` (`nguonc`, `phim.nguonc.com` JSON API, direct `m3u8` when present; Cloudflare-gated `embed.streamc.xyz` fails closed) in `DesktopCs3VietnamProviders.kt`. Registered both in `DesktopCs3Runtime.kt`, added `Cs3PortedPlaybackRequest` / `LocalCs3PortedPlayback` in `Cs3OpenMedia.kt` and `MainAppContent.kt` with play buttons in `DesktopCs3RuntimeLab.kt`, and added offline unit tests in `DesktopCs3VietnamProvidersTest.kt`. Local `:composeApp:desktopTest` failed configuring `:androidApp` (missing Android SDK on local machine); CI triggered, compile/tests/MSI pending CI verification.
- [x] Android `feature/cs3-size-optimization` commit `71aaeba` pushed to `Nuvio-Enhanced-Private`: enabled `isShrinkResources = true` and `ndk { debugSymbolLevel = "NONE" }` for `compactDebugApk`, and excluded non-license bloat (`META-INF/INDEX.LIST`, `META-INF/DEPENDENCIES`, `META-INF/io.netty.versions.properties`, `DebugProbesKt.bin`) in `androidApp/build.gradle.kts` while keeping `NOTICE`/`LICENSE`, `.kotlin_module`, `useLegacyPackaging = true`, and all CS3 DEX `-keep` rules in `composeApp/proguard-compact-debug.pro`. CI triggered; APK build, size report, and on-device CS3 verification pending.
- [ ] Next after credit recovery: check GitHub Actions results & artifacts for Desktop `852048221` (`feature/desktop-cs3-foundation`) and Android `71aaeba` (`feature/cs3-size-optimization`), update run IDs/artifact links here, and verify runtime playback on Windows + CS3 DEX compatibility on Android.

## 17/12/2026 — Antigravity build handoff
- Antigravity Desktop commit 8520482215ec4e7e2278c9e48a21cb52c7722873 added KKPhim/NguonC code; CI 49973980669 failed compileTestKotlinDesktop because test constructors at lines 148/203 used nonexistent item_key instead of episode_key (required by Cs3HistoryRow). Main Kotlin compiled. Corrected only test named arguments and v0.8.5 package/workflow version, preserving provider source and prior sync code. Commit d6a92170473317602349c6ee0f583c26f71b9b21; CI 49975645553: in_progress. No provider runtime/content authorization verified; no live playback tested.
- Antigravity Android commit 71aaebaa7259838f5198bc76c29e6f03873cc4e9 enabled resource shrinking/strip symbols; build 49974220269 in_progress; not modified. Verify installed CS3 loading/reflection/playback, size and cài đè after artifact.

## 17/12/2026 — Android 4.3.8: tối ưu Mi Pad 4 (3 GB RAM)
- Phản hồi: lag cả startup, cuộn/chuyển màn Home và playback/seek. Android version chưa biết; minSdk hiện tại 24.
- [x] Commit `bccb8a65132e96bbd6bd398af3671d3bcfac385c` trên `feature/cs3-size-optimization`: tự nhận ActivityManager.isLowRamDevice hoặc totalMem dương <= 3.5e9 bytes; không đổi mặc định desktop/iOS. Giảm Coil cache RAM còn 12% app memory, tắt crossfade mặc định Coil; giữ disk cache. Reduced motion tự áp dụng, tắt hero autoplay/trailer theo cơ chế có sẵn, chuyển hero skeleton tức thời, tắt GIF collection; catalog concurrent 6→3, next-up 4→2, không bỏ catalog/tập.
- [x] Player mặc định tắt seek preview và glass nếu chưa có lựa chọn lưu; vẫn cho người dùng bật lại. ExoPlayer streaming mặc định: back buffer 10s→0s, không thay forward buffer, custom/native/local-file config hoặc MPV decoder. Không xóa repo/plugin, watch history, auth, private sync, không đổi signing config. Không đảm bảo seek lỗi nguồn sẽ hết.
- [x] CI v4.3.8 [49976736663](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49976736663) in_progress; chưa có APK mới xác minh. 4.3.7 trước đó CI [49974220269](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49974220269) success, ARM64 artifact [17080797183](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49974220269/artifacts/17080797183), ZIP 64,260,528 bytes.
- [ ] Kiểm tra build/signature và tải ARM64 mới sau CI. Cài đè, thử 3 lần cold start, cuộn Home 60s, xem 720p/1080p 15 phút và 10 lần seek cả Exo/MPV; thống kê cold-start, frame jank, PSS/RSS, dropped frames, rebuffer. Kiểm tra ảnh, plugin/episode, đồng bộ, login, tiến trình. So sánh cùng Wi-Fi/nguồn với 4.3.7; không suy ra runtime từ CI. Giảm RAM có thể khiến catalog tải lâu hơn hoặc phải tải/giải mã ảnh lại; back buffer 0 có thể khiến tua lùi cần tải lại. Nếu cần bước 2: đo Macrobenchmark/Perfetto, startup preloader, các job chạy khi player active và cân nhắc tùy chọn Low-memory mode có thể tắt.
- [x] CI 4.3.8 run 49976736663 success; signing/ABI verification passed. ARM64 [artifact 17082115984](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49976736663/artifacts/17082115984) ZIP 64,261,201 bytes (~61.28 MiB), +673 bytes vs 4.3.7; APK unpacked 67.71 MiB. Expires 24/12/2026. Runtime Mi Pad 4 and cài đè chưa kiểm thử.

## 17/12/2026 — Android 4.3.9: Mi Pad 4 aggressive low-memory UI
- User ưu tiên độ mượt trên Mi Pad 4 RAM 3 GB, không cần hiệu ứng. Commit `74b85360761f3268ec078a734505aecd01c18faf` on feature/cs3-size-optimization; CI [49979913289](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49979913289) in_progress.
- [x] Kế thừa nhận diện 4.3.8. Tắt Liquid Glass/blur/refraction/backdrop video (fallback panel), bỏ AppBackgroundHost tùy chỉnh, classic nav (không ghi đè preference), context menu poster mở/đóng tức thời, bỏ capture backdrop/drop disintegration cho menu, giữ thao tác long press. Home và library skeleton tĩnh. Home hero 1 item, không stretch, scroll-to-top tức thời; tắt poster prefetch, giảm catalog concurrent 3→2 và next up 2→1, throttle publish 600ms, hero fallback tối đa 2 collection sources. Bỏ decoder GIF động trên thiết bị thấp; giữ SVG, cache đĩa, ảnh thông thường. GIF first frame dự kiến decode tĩnh nhưng cần test. Player không khởi động seek preview hoặc preload nguồn tập sau kể cả preference cũ bật; auto-next thực tế vẫn giữ. Không thay decoder/buffer forward/TMDB metadata/sync/auth/CS3 runtime/apk key, không đụng desktop.
- [ ] Build, APK signature, size, test cài đè, Mi Pad 4 startup/scroll/tua/playback. Các tradeoff: UI cổ điển, một banner, không ảnh nền tùy chỉnh/GIF động, preview khi tua không có, catalog/next-up có thể chậm hơn, không preload tập sau. Không chứng minh FPS/RAM khi chưa test thực tế. Nếu vẫn khựng, đo Perfetto/adb frame-time/PSS và startup trước khi thay preload/codec/buffer; không xóa tính năng bắt buộc.

## 17/12/2026 — Desktop 0.8.6: Search + Continue Watching CS3
- User xác nhận muốn xem tiếp từ Android trên Windows; 0.8.5 NguonC hiện danh sách tập nhưng Resolve trả generic "Provider returned invalid data or could not complete the request." Chưa biết title/tập và response trực tiếp. 0.8.5 nguồn chỉ dùng HTTPS m3u8 hiện có, embed-only fail closed; khả năng thiếu direct source nhưng không khẳng định lỗi cụ thể khi chưa có response. Không thêm bypass/extractor.
- [x] Code commit `171b2e4b64c1c111feca174f5c547b731967d581` trên Desktop feature/desktop-cs3-foundation. Search có mục CS3 KKPhim/NguonC, bật/tắt lưu Windows Preferences, search debounce, chọn title/episode/source. Dùng existing runtime/registry, không plugin URL.
- [x] Continue Watching từ private history: exact scoped title_key + episode_key, same provider match, exact Unicode title/type, unique explicit season/episode; user xác nhận title trước resolve. Start from beginning hoặc resume initialPositionMs, scope/row re-validated khi launch. Không ghi stream URLs vào private history, không dùng ID theo vị trí. Match thiếu/ambiguous/unsupported vẫn fail closed. Desktop -> Android CS3 history upload chưa triển khai; 0.8.6 chỉ read/match/resume; không cam kết resume thành công trên live provider.
- [x] Resolver báo cụ thể khi không có direct HTTPS stream (embed-only không hỗ trợ); thêm assertion fixture offline cho NguonC no-direct case. CI [49981193135](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49981193135) in_progress. Android code repo không thay đổi. 
- [ ] Xác minh build/tests, tải MSI 0.8.6, kiểm thử với media có quyền truy cập: search bằng cả provider, tập rõ số mùa/tập, click đồng bộ từ Android, confirm, vị trí resume; NguonC chỉ embed phải báo không hỗ trợ; account/profile scope đổi không launch nhầm. Xác minh provider source authorization. User cần báo tên phim/tập NguonC để xác định tình trạng riêng. Tiếp theo: canonical mapping + cập nhật progress Desktop lên private sync theo đúng row key, không tạo duplicate hoặc giả lập Android ID.
- [ ] 17/12/2026 reproduction NguonC: Biệt Đội Tàng Hình (The Invisibles, 2023), tập 22. User reports 0.8.5 resolve error; external API unavailable via web tool, no real payload inspected. Confirm episode metadata and whether direct HTTPS media exists via safe flags-only diagnostic; don't share media URLs. CI 0.8.6 in progress.
- [x] Android 4.3.9 CI 49979913289 success. ARM64 [artifact 17083191434](https://github.com/3r1pm4V/Nuvio-Enhanced-Private/actions/runs/49979913289/artifacts/17083191434), ZIP 64,262,557 bytes (~61.28 MiB), +1,356 bytes vs 4.3.8; expires 24/12/2026. On-device runtime/upgrade not yet verified.
- User 0.8.5 comparison (Biệt Đội Tàng Hình, screenshots of episode 23): KKPhim resolve displays `Play: Lồng Tiếng · Tập 23` (source descriptor returned); NguonC resolve gives generic failure. Need distinguish whether KKPhim Play button was clicked and player route opened vs stayed in Settings, and compare authorized Big Buck Bunny playback to isolate player handoff; no live source validation.


## 17/12/2026 — v0.8.7 desktop player handoff
- [x] User confirms v0.8.5 KKPhim diagnostic Play remains in Settings; Big Buck Bunny opens player and plays. Isolates problem to ported playback path rather than universal Windows player failure; exact cause remains unverified. NguonC resolve failure separate.
- [x] v0.8.6 CI success, [Windows artifact](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49981193135/artifacts/17083402180), ZIP 214806556 bytes. No on-device test yet.
- [x] v0.8.7 commit `a127dde6c8549aa153b67028981a2848bce198c5` queues ported launch at root, profile-scoped, guards duplicate navigation, displays missing payload / navigation failure toast and entered-player toast for cs3port; added mapping test using synthetic source. No extraction or auth changes. [CI 49982968972](https://github.com/3r1pm4V/Nuvio-Desktop-Enhanced/actions/runs/49982968972) in progress.
- [ ] Verify CI, test authorized ported media and compare Settings > diagnostic vs Search, note whether status says playback requested / CS3 player opened / navigation failed, then investigate player runtime if route opens without playback. Test NguonC independently. No fix verified on device yet.
