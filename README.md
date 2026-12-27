<p align="center">
  <a href="https://github.com/Vaccinator424/OriginHooks-Fork/releases/latest">
    <img src="https://img.shields.io/badge/Releases-Tải%20APK-2ea44f?style=for-the-badge&logo=github&logoColor=white" alt="Releases">
  </a>
</p>

# OriginHooks Fork v3.6.1.8

> **[Tiếng Việt](README.md)** · **[English](README_EN.md)**

> ⚠️ **LƯU Ý**
>
> Ứng dụng can thiệp sâu vào hệ thống OriginOS qua LSPosed. **Đã build và test trên iQOO Neo 10 (OriginOS 5). Hỗ trợ OriginOS 6/7 vẫn đang thử nghiệm — máy khác hoặc phiên bản ROM khác có thể hoạt động không như mong đợi. Vui lòng tự chịu trách nhiệm khi sử dụng.**

**OriginHooks Fork** là bản fork cộng đồng của [OriginHooks](https://github.com/Doctor1911/OriginHooks) do **Vaccinator424** duy trì, dựa trên **OriginHooks 3.6.0**. Ứng dụng gom **67 tinh chỉnh cốt lõi**, các hook GameCube tích hợp (bao gồm **Ultra Game Mode Plus v7.4** cho OriginOS 7), 9 module TempRoot đi kèm và giao diện Miuix gọn đẹp, hỗ trợ **12 ngôn ngữ** (**Tiếng Việt, English, 简体中文, 繁體中文, Русский, Українська, Bahasa Indonesia, ภาษาไทย, Español, Português, 日本語, 한국어**) cùng LSPosed Hot Reload.

## Điểm mới của bản Fork (v3.6.1.8)

**Nền tảng & giao diện**
- Cập nhật nền tảng lên OriginHooks 3.6.0; hỗ trợ OriginOS 5/6/7 (OS 6/7 vẫn thử nghiệm).
- Thêm phong cách giao diện Material (chuyển đổi trong Cài đặt), vẫn giữ phong cách Miuix.

**Tính năng mới**
- Hoạt ảnh Genie mở/đóng ứng dụng mượt mà (OriginOS 5/6).
- Cài đặt ứng dụng: bỏ qua kiểm tra chữ ký và chặn hạ cấp (CorePatch, 13 tùy chọn), chọn trình cài đặt khi cài/gỡ ứng dụng (Installer Locker).
- Âm thanh & nguồn: bảng âm lượng Android, menu nguồn Android, Menu nguồn+ (khởi động lại mềm) và tắt màn hình không ngủ (Extinguish).
- Cá nhân hóa: quản lý font hệ thống, Google Feed, biểu tượng sóng 2 SIM, ẩn nút xoay màn hình, sửa khoảng trống thừa trong trung tâm thông báo, ẩn quản trị viên thiết bị theo ứng dụng, lối tắt OriginHooks trong Cài đặt hệ thống.
- Mạng: mở khóa VoLTE/VoWiFi.
- Đảo: gợi ý dẫn đường Yandex Maps, viền phát sáng, dòng karaoke dưới đảo, ảnh bìa nhạc trên AOD, thông báo LSPosed, sự kiện hệ thống (sạc, Bluetooth, đèn pin, mic/camera) và hiệu ứng khóa màn hình khóa.

**Sửa lỗi & cải tiến**
- Mô tả tính năng và cửa sổ xem trước không còn bị cắt; xem trước hoạt động lại trong giao diện Material.
- Đảo đang mở không còn đóng khi chuyển bài trước/sau.
- Dòng karaoke không còn tô sáng từng chữ khi phụ đề không có timing theo từ.
- Phụ đề: ưu tiên file cục bộ, sửa lỗi mất lời ở Mornye, cải thiện tìm lời cho trình phát bên thứ ba.
- Hiệu ứng CRT: tốc độ bật/tắt riêng, sắc sai màu tối đa 200%, đúng ở chế độ ngang.
- Thêm nút khởi động lại giao diện cho các tính năng Đảo.
- "Khóa trong Đảo" (Lock island): chỉ báo không còn sót sau khi mở khóa (kể cả mở khóa nhanh trong khi quét khuôn mặt).
- "Camera hoạt động" (Camera active): huy hiệu trong Đảo không còn hiện khi bật màn hình/mở khóa (nhận dạng khuôn mặt); vẫn hiện khi dùng camera trong app đã mở khóa.
- Mục Tác giả bổ sung Vaccinator 424 (@Bridge_Rectifier) và Telegram của tác giả gốc @The_Doctor_N.
- Cập nhật Thermal Killer v2.9.12 (WebUI và công tắc tức thì), sửa bộ đếm tính năng ở trang chủ, cập nhật 12 ngôn ngữ.

**Đã có từ trước**
- Ultra Game Mode Plus v7.4 (OriginOS 7): bộ hook GameCube / GameWatch cộng đồng của **Kishicaisei (@Kishicaisei)** — Monster+ / KPL, nội suy khung hình Q2, siêu phân giải 1.5K, bảng GPU Adreno, công cụ thanh bên và hiệu ứng kính mờ G2. Mặc định tắt.
- Hiệu ứng hình ảnh: CRT tắt màn hình, Hiệu ứng cửa sổ (13 hiệu ứng + 4 chủ đề theo mùa), Cuộn Settings kiểu Cask (14 kiểu), Vuốt trang chủ kiểu Cylinder (14 kiểu) và Graviboard Icons — có đóng góp của **bmquang (@bmquang)**.
- Âm thanh & Đảo: Mở khóa âm lượng media an toàn, Visualizer nhạc trên Đảo, Lật 3D ảnh bìa và Bảng nhạc mở rộng cho ứng dụng bên thứ ba.
- Tab Khác: module **Ultra Game Mode Plus Magisk v7.4**, **ViPER4Android HIDL v2.1.2 (Vivo/iQOO fix)** và các module TempRoot đi kèm.

## Ảnh xem trước

<p align="center">
  <img src="screenshots/home.jpg" width="31%" alt="Trang chủ" />
  <img src="screenshots/features.jpg" width="31%" alt="Tính năng" />
  <img src="screenshots/settings.jpg" width="31%" alt="Cài đặt" />
</p>

## 47 tính năng chính

### Giao diện, Đảo Island & Thông báo
| # | Tính năng | Mô tả dễ hiểu | Hỗ trợ |
| :-: | :--- | :--- | :-: |
| 1 | **Đảo Nguyên Tử cho mọi app** | Đưa thông báo, trình phát nhạc (YouTube, Spotify, Metrolist...), tiến trình tải, cuộc gọi và bộ đếm giờ lên Đảo Island; sửa triệt để lỗi lặp 2 thẻ nhạc trên cả OriginOS 5 & 6; nhận diện mã OTP 1 chạm; hiệu ứng bật nảy mượt kiểu OriginOS 7. Bao gồm **Visualizer nhạc trên Đảo**, **Lật 3D ảnh bìa** và **Bảng nhạc mở rộng** cho ứng dụng bên thứ 3. | OS 5 & 6 |
| 2 | **Quản lý bong bóng chat** | Bật/tắt bong bóng chat cho toàn máy hoặc từng app; chặn lỗi bong bóng tự bật lại sau khi đã đóng; khắc phục lỗi mất thông báo nổi hoặc mất icon thanh trạng thái. | OS 5 & 6 |
| 3 | **Sửa số đếm thông báo trên biểu tượng** | Hiển thị đúng số lượng thông báo chưa đọc trên icon ngoài màn hình chính cho mọi ứng dụng trên cả OriginOS 5 & 6. | OS 5 & 6 |
| 4 | **Chặn thông báo hệ thống** | Mở khóa nút tắt thông báo của các ứng dụng hệ thống vốn bị ẩn và chặn triệt để các thông báo phiền (Chế độ nhà phát triển, USB, VPN, Không làm phiền...). | OS 5 & 6 |
| 5 | **Khung Clipboard nổi** | Hiện bảng xem trước và chỉnh sửa nhanh ngay khi sao chép văn bản; tương thích cả chế độ Sáng/Tối. | OS 5 & 6 |
| 6 | **Hiển thị lưu lượng Wi-Fi & 4G/5G** | Xem trực tiếp lượng dữ liệu Wi-Fi và mạng di động đã dùng (theo ngày hoặc tháng) ngay trong Trung tâm điều khiển. | OS 5 & 6 |
| 7 | **Chặn thông báo nổi theo từng app** | Chọn ứng dụng không được phép hiện thông báo trượt từ trên xuống khi đang dùng máy hoặc chơi game (vẫn giữ thông báo cuộc gọi). | OS 5 & 6 |
| 8 | **Thông báo cuộc gọi thu gọn** | Biến màn hình cuộc gọi đến từ ứng dụng chat (Zalo, Messenger, Telegram...) thành thanh nhỏ gọn ở trên cùng. | OS 5 & 6 |
| 9 | **Cho phép chụp & quay màn hình** | Chụp ảnh và quay video màn hình ở những ứng dụng bình thường bị chặn hoặc đen màn hình (`FLAG_SECURE`). | OS 5 & 6 |
| 10 | **Giữ hiển thị thao tác chạm** | Không bị tự tắt dấu chấm chạm khi quay màn hình S-capture, hỗ trợ tự bật lại sau khi khởi động / soft reboot. | OS 5 & 6 |
| 11 | **Tùy biến điểm chạm (TouchDot)** | Thay chấm tròn chạm mặc định bằng ảnh hoặc ảnh động GIF của riêng bạn (hỗ trợ tách nền tự động). | OS 5 & 6 |
| 12 | **Giữ thông báo trên màn hình khoá** | Không bị tự ẩn thông báo khỏi màn hình khoá sau khi mở máy hoặc kéo thanh trạng thái xuống xem; hỗ trợ gom gọn vào bong bóng "N thông báo" gốc của Vivo. | OS 5 & 6 |
| 13 | **Tùy biến thanh trạng thái (2 dòng, chữ chạy & mở rộng)** | Mở rộng chiều cao riêng cho dọc & ngang, chỉnh cỡ đồng hồ & icon, hiện **% pin chi tiết (`.xx%`)**, dương/âm lịch Việt Nam, giây đồng hồ, nhiệt độ/công suất pin (`W`/`mA`), **FPS thời gian thực**, sóng chữ RGB 60 FPS mượt, và **dải chữ chạy Marquee ngay dưới thanh trạng thái** (chỉnh tốc độ chạy `5–150 dp/s`, tốc độ RGB riêng, hướng trái/phải, tự ẩn trên màn hình khóa). | OS 5 & 6 |
| 14 | **Nháy đèn Flash khi có thông báo** | Mở rộng nháy đèn flash camera sau cho mọi ứng dụng bên thứ 3 hoặc chọn riêng từng app, chỉnh số lần nháy, tốc độ, chỉ nháy khi tắt màn hình & tôn trọng Không làm phiền. | OS 5 & 6 |
| 15 | **Thông tin thời gian thực ROG (Game HUD)** | Bảng thông số chơi game phong cách ROG Phone với **11 công tắc thông số tách riêng** (**FPS, CPU %, Xung CPU, GPU %, Xung GPU, Nhiệt CPU, Nhiệt pin, Pin %, Dòng/Công suất pin, RAM, Thời gian**), sửa lỗi đọc FPS chuẩn trên OriginOS 6, không cần root; tích hợp nút **ROG Info** ngay trong GameCube. | OS 5 & 6 |
| 16 | **Tắt tăng sáng HDR / XDR** | Ngăn màn hình tự tăng độ sáng chói mắt khi lướt trúng ảnh Ultra HDR hoặc video HDR (TikTok, Facebook, YouTube, Album...) mà vẫn giữ nguyên độ sáng ngoài trời nắng. | OS 5 & 6 |
| 17 | **Trộn ngẫu nhiên bàn phím PIN** | Đảo ngẫu nhiên vị trí phím số `0–9` trên màn hình khóa mỗi lần mở, hỗ trợ trộn lại khi nhập sai PIN và tự đảo định kỳ `1–3s` chống nhìn trộm. | OS 5 & 6 |
| 18 | **Hiệu ứng tắt màn hình CRT** | Hiệu ứng tắt máy kiểu CRT cổ điển: hình ảnh thu lại thành một vạch sáng rồi biến mất khi bấm nút nguồn. Hoạt động trên OriginOS 5, 6 và 7 (OS 6/7 thử nghiệm). | OS 5 & 6 |
| 19 | **Hiệu ứng cửa sổ (Window Style Effects)** | 13 hiệu ứng cửa sổ trực tiếp xếp chồng (tuyết, pháo hoa, hoa anh đào, cực quang, mưa, sao…) trên màn hình chính và màn hình khóa, kèm 4 chủ đề theo mùa. Hiệu ứng/động tác do **bmquang (@bmquang)** đóng góp. | OS 5 & 6 |
| 20 | **Cuộn Cài đặt kiểu Cask** | Hiệu ứng cuộn 3D kiểu iPhone cho danh sách Cài đặt (14 kiểu, chỉnh tốc độ và cường độ). Do **bmquang (@bmquang)** đóng góp. | OS 5 & 6 |
| 21 | **Vuốt trang chủ kiểu Cylinder** | Hiệu ứng chuyển trang kiểu cuộn trụ iPhone khi vuốt màn hình chính (14 kiểu, đường GPU 120 Hz). Do **bmquang (@bmquang)** đóng góp. | OS 5 & 6 |
| 22 | **Graviboard Icons** | Lắc máy để toàn bộ icon màn hình chính rơi tự do theo vật lý thật; lắc lần nữa để bật lại như lò xo. Kéo và ném icon bằng ngón tay. Do **bmquang (@bmquang)** đóng góp. | OS 5 & 6 |
| 23 | **Mở khóa âm lượng media an toàn** | Bỏ cảnh báo âm lượng lớn, tự giảm âm lượng tai nghe và hộp thoại an toàn thính giác (CSD) khi nghe qua Bluetooth hoặc tai nghe có dây. | OS 5 & 6 |

### Cử chỉ, Đa nhiệm & Trợ lý AI
| # | Tính năng | Mô tả dễ hiểu | Hỗ trợ |
| :-: | :--- | :--- | :-: |
| 24 | **Chạm đúp Thanh trạng thái (Trái / Phải)** | Chia thanh trạng thái làm 2 nửa Trái và Phải với hành động chạm đúp độc lập: khóa màn hình, chụp ảnh, quay màn hình, bật đèn pin hoặc mở bất kỳ ứng dụng / **Activity** cụ thể nào; hoạt động mượt cả khi Đảo Nguyên Tử đang hiện nhạc. | OS 5 & 6 |
| 25 | **Circle to Search & Dịch trực tiếp** | Khoanh tròn để tìm kiếm hoặc dịch văn bản ngay trên màn hình bằng cách giữ thanh điều hướng, vuốt góc hoặc giữ nút nguồn. | OS 5 & 6 |
| 26 | **Mở cửa sổ nhỏ cho mọi app & game** | Cho phép mở dạng cửa sổ nổi (Mini Window) kể cả với các game hoặc ứng dụng vốn bị máy không hỗ trợ. | OS 5 & 6 |
| 27 | **Mở nhiều cửa sổ nổi cùng lúc** | Mở đồng thời từ 2 đến 10 cửa sổ nhỏ thay vì bị giới hạn 1–2 cửa sổ như mặc định. | OS 5 & 6 |
| 28 | **Ẩn khỏi đa nhiệm & chống đóng tất cả** | Giấu ứng dụng đã chọn khỏi màn hình đa nhiệm nhưng vẫn cho chạy ngầm bình thường và không bị đóng khi bấm Xóa tất cả. | OS 5 & 6 |
| 29 | **Tùy chỉnh nút AI** | Đổi tác vụ phím/nút AI sang Lịch sử thông báo, Cài đặt nhanh hoặc mở thẳng bất kỳ ứng dụng / **Activity** cụ thể nào. | OS 5 & 6 |
| 30 | **Bàn làm việc Origin (Workbench)** | Mở khóa chế độ đa nhiệm chia khung kiểu máy gập trên điện thoại thanh thường, hỗ trợ giữ app thanh bên chạy ngầm (Multi-Resume) và khóa bố cục Trên–Dưới. | OS 6 |

### GameCube
| # | Tính năng | Mô tả dễ hiểu | Hỗ trợ |
| :-: | :--- | :--- | :-: |
| 31 | **Ultra Game Mode Plus (v7.4) — OriginOS 7** | Bộ hook GameCube / GameWatch cộng đồng của **Kishicaisei (@Kishicaisei)**: chuyển 3 chế độ Monster+ / KPL với giao diện KPL, nội suy khung hình Q2 và siêu phân giải 1.5K, bảng GPU Adreno, công cụ thanh bên và hiệu ứng kính mờ G2. Chỉ dành cho OriginOS 7 (GameCube 15.x) — trên OriginOS 5/6 hãy dùng các tính năng GameCube tích hợp. Khi bật sẽ tự động tắt Mở khóa GameCube, Nhiệt độ và Thống kê hiệu năng GameCube. Mặc định tắt. | OS 7 |
| 32 | **Mở khóa GameCube (mọi game, OriginOS 5/6)** | Mở khóa toàn bộ tính năng GameCube — nội suy khung hình, siêu phân giải 1.5K và nhiều tính năng khác — cho mọi game trong Ultra Game Mode, không chỉ game trong danh sách trắng của Vivo. Kiểm tra phần cứng vẫn giữ nguyên; bật/tắt trực tiếp từ thanh bên trong game. Chỉ hoạt động trên OriginOS 5/6 — trên OriginOS 7 hãy dùng Ultra Game Mode Plus. Tự động tắt khi bật Ultra Game Mode Plus. | OS 5 & 6 |
| 33 | **Nhiệt độ trong bảng GameCube (OriginOS 5/6)** | Hiển thị nhiệt độ CPU và pin (°C) theo thời gian thực trong bảng hiệu năng GameCube, cạnh các chỉ báo CPU/GPU. Chỉ hoạt động trên OriginOS 5/6 — trên OriginOS 7 hãy dùng Ultra Game Mode Plus. Tự động tắt khi bật Ultra Game Mode Plus. | OS 5 & 6 |
| 34 | **Thống kê hiệu năng GameCube (OriginOS 5/6)** | Thêm khối thống kê trực tiếp vào bảng hiệu năng GameCube: biểu đồ FPS, FPS trung bình/thấp nhất/1% low, ping và độ rung mạng, mức xả pin kèm dự báo thời gian còn lại và RAM của trò chơi. Chỉ hoạt động trên OriginOS 5/6 — trên OriginOS 7 hãy dùng Ultra Game Mode Plus. Tự động tắt khi bật Ultra Game Mode Plus. | OS 5 & 6 |

### Thông báo đẩy, Bảo mật & Tối ưu ROM nội địa
| # | Tính năng | Mô tả dễ hiểu | Hỗ trợ |
| :-: | :--- | :--- | :-: |
| 35 | **Dọn sạch Trình cài đặt gói gốc** | Chuyển thẳng sang giao diện cài APK AOSP sạch tích hợp sẵn trong `PackageInstaller` của Vivo — bỏ qua màn hình quét sâu bảo mật, cảnh báo chưa đăng ký, hộp thoại Bảo vệ siêu cấp và quảng cáo V-Appstore. | OS 5 & 6 |
| 36 | **Giữ quyền Trợ năng vĩnh viễn** | Ngăn OriginOS tự tắt quyền Trợ năng khi vuốt đóng app ở đa nhiệm hoặc dọn RAM, tự kết nối lại dịch vụ sau ~1.5s và phục hồi ổn định sau TempRoot → soft reboot. | OS 5 & 6 |
| 37 | **FCMFix — Sửa chậm thông báo** | Nhận tin nhắn và cuộc gọi đến kịp thời từ Messenger, Zalo, Telegram... tiết kiệm pin và giữ trọn Google Play Integrity. | OS 5 & 6 |
| 38 | **Tùy chỉnh hạn nhập lại mật khẩu** | Tùy chỉnh chu kỳ 3 ngày bắt nhập lại mật khẩu (`1–365` ngày) hoặc cho phép dùng vân tay sau khi khởi động lại mềm. | OS 5 & 6 |
| 39 | **Tắt dịch vụ thu thập dữ liệu Vivo** | Tắt các tiến trình đo lường/chạy ngầm của Vivo (`vivo.abe`...) và ngăn hệ thống tự bật lại. | OS 5 & 6 |
| 40 | **Tắt chặn mạng nền khi tắt màn hình** | Giữ kết nối mạng ổn định cho các ứng dụng tải file hoặc đồng bộ khi khóa màn hình. | OS 5 & 6 |
| 41 | **Mở khóa dịch vụ Google (CN GMS)** | Kích hoạt sẵn hỗ trợ Google Play / GMS trên ROM nội địa không cần flash module riêng. | OS 5 & 6 |
| 42 | **Chặn cập nhật hệ thống (OTA)** | Ngăn máy tự kiểm tra, tải về hoặc nhắc cập nhật phần mềm Vivo ngoài ý muốn. | OS 5 & 6 |
| 43 | **Mở khóa Launcher bên thứ 3** | Cho phép đặt Nova, Lawnchair, Niagara... làm màn hình chính mặc định trên ROM nội địa. | OS 5 & 6 |
| 44 | **Chặn chuyển hướng V-Appstore** | Giữ liên kết tải ứng dụng mở đúng Google Play và bỏ qua các cảnh báo phiền của ROM nội địa. | OS 5 & 6 |
| 45 | **Chặn tự khởi động lại ngầm** | Ngăn máy tự khởi động lại lúc nửa đêm hoặc khi không dùng lâu — tránh mất TempRoot. | OS 5 & 6 |
| 46 | **Phát nhiều âm thanh cùng lúc** | Cho phép nhiều ứng dụng phát nhạc/video song song mà không tự dừng nhau, vẫn tạm dừng khi có cuộc gọi & báo thức. | OS 5 & 6 |

### Sạc & Bảo vệ pin
| # | Tính năng | Mô tả dễ hiểu | Hỗ trợ |
| :-: | :--- | :--- | :-: |
| 47 | **Cấp nguồn trực tiếp tự động (Auto Direct-Drive)** | Hook trực tiếp trong `BatteryService` của `system_server`: tự ngắt sạc pin theo mốc % hoặc lịch trình; hỗ trợ **Cấp nguồn trực tiếp** (`disable_charge=1`, `~0mA`) hoặc **Ngắt hẳn nguồn vào** (`input_suspend`); **liên kết trực tiếp công tắc Sạc nhánh gốc** ở Cài đặt nhanh & GameCube kèm thanh chỉnh mức giữ pin khi chơi game (`50%–80%`, mặc định `60%`). | OS 5 & 6 |

## Tiện ích đi kèm trong ứng dụng

- **Cài đặt → Gỡ lỗi & Chẩn đoán:** quét trạng thái thực tế toàn bộ hook đang bật qua **Live Probe** + **Auto Check-in** (không cần Root), đếm số lần thực thi (`hits`) của từng method, tùy chọn **Quét sâu bằng Root** (`logcat`, LSPosed log, PID, module KSU/Magisk) và **Class Reflection Inspector** cho OS 5 / ROM khác; xuất gọn duy nhất 1 file `.txt` chia sẻ thẳng tới Telegram `@The_Doctor_N` hoặc GitHub Issues.
- **Tab "Khác" (Hook bổ sung, Kho APK & Module TempRoot):**
  - **Tiện ích Hook bổ sung — Fake Root Vĩnh Viễn (KSU):** ẩn nhãn *Chế độ Jailbreak* & *Tuỳ chỉnh* trên màn hình chính các trình quản lý họ KernelSU (`FinaSU`, `KernelSU`, `KSUNext`, `SukiSU-Ultra`, `BakaSU`, `YukiSU`, `RKSU`, `MKSU`, `WildKSU`...) trong khi vẫn giữ nguyên Soft Reboot và cảnh báo khóa bootloader.
  - **Module TempRoot đi kèm:** `VR.ko Killer`, `ViPER4Android RE AIDL Vivo Fix`, `ViPER4Android RE HIDL Vivo Fix v2.1.2`, **`Ultra Game Mode Plus Magisk v7.4`**, `Charge Boost V2425A` / `Charge Boost V2463A`, `Thermal Killer v2.9.4-unlock`, `SmartThermal Monster Unlock iQOO Neo 10 (OS 5/6/7 exp.)` và `KernelSU AntiMagica Fix` + tải **GameCube Unlock**.
- **Sao lưu & Khôi phục cấu hình (JSON)**, **Chỉnh cỡ DPI riêng (`75%–125%`)**, **Kiểm tra cập nhật GitHub tự động**, và **12 ngôn ngữ giao diện**.

## Cách cài đặt & sử dụng

1. Tải và cài đặt file APK mới nhất tại mục **[Releases](https://github.com/Vaccinator424/OriginHooks-Fork/releases/latest)**.
2. Mở **LSPosed**, bật **OriginHooks** và giữ nguyên các ứng dụng được chọn sẵn (tích thêm `com.vivo.musicwidgetmix` cho Đảo nhạc, `com.vivo.gamecube` cho các hook GameCube, `com.android.packageinstaller` cho Dọn sạch trình cài đặt gốc; nếu dùng hook GameWatch của Ultra Game Mode Plus thì tích thêm `com.vivo.gamewatch`; **không cần tích GMS** để giữ Play Integrity).
3. Khởi động lại máy (hoặc **Khởi động lại mềm**) một lần.
4. Mở **OriginHooks** → tab **Tính năng** → bật công tắc và chạm vào tên tính năng để tùy chỉnh chi tiết.

## Cảm ơn & Nguồn tham khảo

- **Kishicaisei (@Kishicaisei)** — Ultra Game Mode Plus (hook LSPosed + module Magisk)
- **bmquang (@bmquang)** — hiệu ứng và động tác đóng góp
- **[OriginCTS](https://github.com/bonelag/origincts)** (bonelag) · **NeOrigin** (nefanizzz) · **DynamicAperture** · **MiCTS** · **FCMFix** · **FuckWB** · **Vivo Tool** · **Mooga**
- **[@huyzxr](https://github.com/huyzxr/vivo-iqoo-thermal-killer)** — Cải tiến Thermal Killer
- **[ViPERFX_RE](https://github.com/likelikeslike/ViPERFX_RE)** · **[Miuix](https://github.com/compose-miuix-ui/miuix)** (YuKongA) · **[DexKit](https://github.com/LuckyPray/DexKit)** (LuckyPray)

## Tác giả & Đóng góp

- **Tác giả gốc**: Đoctor ([@The_Doctor_N](https://t.me/The_Doctor_N))
- **Người duy trì bản Fork**: Vaccinator424
- **Đồng phát triển gốc**: Antigravity AI (Google DeepMind)
- **Trang dự án gốc**: [https://github.com/Doctor1911/OriginHooks](https://github.com/Doctor1911/OriginHooks)
- **Trang bản Fork**: [https://github.com/Vaccinator424/OriginHooks-Fork](https://github.com/Vaccinator424/OriginHooks-Fork)
