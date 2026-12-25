MODULAR FOUNDRY v0.5.1 — Mindustry v160.7
=========================================

CẤU TRÚC
- Processor Etching là khối gốc thật kích thước 6x6.
- Có đúng 12 Internal Link ẩn, mỗi khối kích thước 2x2, bao quanh lõi 6x6.
- Lõi 6x6 (36 ô) + 12 Internal Link (48 ô) = 84 ô trung tâm.
- Bốn Optical Engraver là module 4x4, đặt ở bốn góc, mỗi module lấp một notch 2x2 và vươn ra ngoài.
- Tổng toàn bộ máy: 84 + 4 x 16 = 148 ô.
- Không có Input Port hoặc Output Port riêng.

QUY TẮC ĐẶT KHỐI
- Có thể đặt Processor Etching vào đúng tâm của bốn Optical Engraver đã được xây sẵn ở đúng bốn vị trí.
- Cũng có thể đặt Processor Etching trước, sau đó đặt module vào đúng bốn vị trí đã định.
- Optical Engraver chỉ được đặt khi vị trí neo của nó cách đúng vị trí neo Processor Etching theo sơ đồ; không còn nhận nhầm các ô khác nằm bên trong footprint 6x6.
- Không cho phép đặt module tự do ở xa máy.

ĐẦU VÀO / ĐẦU RA
- Bốn cạnh lõi 6x6 bị Internal Link bao quanh, nên băng tải không thể chạm trực tiếp vào thân Processor Etching.
- Vì vậy, chính 12 Internal Link (các bộ phận ảo thuộc lõi, không phải port riêng) làm nhiệm vụ giao tiếp vật phẩm ở chu vi máy.
- Băng tải/router đưa Scrap vào bất kỳ Internal Link nào ở chu vi; link chuyển Scrap thẳng vào kho của Processor Etching.
- Surge Alloy từ Processor Etching được chuyển ra bộ đệm nhỏ của Internal Link và xuất bằng cơ chế dump thông thường sang băng tải/router cạnh máy.
- Link chỉ nhận Scrap và chỉ xuất Surge Alloy; không trả Scrap ra ngoài.

QUY TẮC PHÁ HỦY
- Phá Processor Etching: chỉ 12 Internal Link thuộc lõi đó bị phá theo.
- Phá bất kỳ Internal Link nào: Processor Etching và 11 Internal Link còn lại thuộc cùng lõi bị phá theo.
- Hai tình huống trên tuyệt đối không phá Optical Engraver hoặc khối hàng xóm.
- Phá một Optical Engraver: chỉ module đó biến mất; không phá lõi hoặc module khác.
- Module mất sẽ làm mất Processor Part đang gia công và giải phóng phần đầu ra đã đặt trước; không hoàn trả nguyên liệu.
- Nếu lõi bị phá, bốn module còn lại vẫn đứng nguyên nhưng trở thành module không liên kết.

DÂY CHUYỀN (GIỮ NGUYÊN)
- Processor Etching: 1 Scrap -> 1 Processor Part mỗi giây.
- Mỗi Optical Engraver: 1 Processor Part -> 1 Processor Multi Part trong 4 giây.
- Bốn module hoạt động cùng lúc: tối đa 1 Processor Multi Part/giây.
- Công đoạn cuối: 4 Processor Multi Part -> 1 Surge Alloy trong 4 giây.
- Processor Part và Processor Multi Part là tài nguyên ảo có content identity, lưu bằng bộ đếm nội bộ; không vận chuyển bằng băng tải.
- Surge Alloy là vật phẩm thông thường; bộ đệm xuất được đặt trên các Internal Link ở chu vi.

KIỂM TRA TRONG GAME
1. Chép ModularFoundry_v0_5_1.jar vào thư mục mods của Mindustry v160.7.
2. Bật mod rồi vào Sandbox.
3. Đặt thử lõi vào vùng trống có đủ footprint 14x14.
4. Đặt bốn Optical Engraver vào đúng bốn vị trí module quanh lõi.
5. Nếu đã có module ở đúng bốn vị trí, thử đặt lõi vào giữa chúng.
6. Cấp Scrap bằng băng tải/router vào một Internal Link ở chu vi máy.
7. Nối băng tải vào Internal Link ở cạnh khác để lấy Surge Alloy.
8. Thử đặt module lệch một ô và đặt module xa máy: cả hai phải bị từ chối.
9. Thử phá một module: chỉ module đó phải biến mất.
10. Thử phá một Internal Link: toàn bộ lõi phải biến mất, bốn module vẫn còn nguyên.

MÃ NGUỒN
- src/: mã Java đầy đủ.
- tests/SpecCheck.java: kiểm tra hình học và các mốc thời gian sản xuất.
- libs/desktop.jar: bản Mindustry v160.7 chỉ dùng khi biên dịch; không được đóng gói vào mod runtime.
- Không sử dụng mod, thư viện hoặc dependency runtime bên ngoài.
