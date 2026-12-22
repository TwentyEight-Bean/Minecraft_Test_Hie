# Hie Hie no Mi v3.0.0 — Arctic Prism Total Rework (Forge 1.20.1)

Bản **Total Rework v3.0.0** thiết kế lại toàn bộ đồ họa 3D, texture băng và cơ chế combo của **Trái Băng Giá (`Hie Hie no Mi`)** theo đúng **phong cách đa sắc 5 tông Arctic Prism** của icon 2D `hie_hie_no_mi.png` (**Frost White · Aurora Mint-Cyan · Glacial Azure · Arctic Violet · Midnight Navy**), chấm dứt hoàn toàn lỗi nhấp nháy Z-fighting và đơn sắc.

## Tổng hợp nâng cấp cốt lõi ở v3.0.0
1. **Đồ họa 5-Tone Arctic Prism & Diệt tận gốc lỗi nhấp nháy (Zero Z-Fighting):**
   - Viết lại toàn bộ `ice_crystal.png` & `ice_deep_core.png` (bỏ nhiễu Voronoi đơn sắc), chuyển toàn bộ tinh thể 3D sang **lưới mặt đơn hướng ra ngoài (single-sided outward normals)** tô màu 5 tông phẳng theo từng mặt vát (1 pass duy nhất, không chồng 3 lớp `1.00/1.02/1.03` gây nháy hình).
2. **`[Z]` Ice Partisan — Ngọn Thương Pha Lê Mảnh Sắc Nhọn 2 Đầu:**
   - Thay khối trụ mập thô thành **thương kim cương thanh mảnh vuốt nhọn cả 2 đầu** xếp xòe rộng sau vai, xả liên thanh **16 thương (3.2s) / 28 thương (4.0s + 4 Đại Thương kết liễu)**.
3. **`[X]` Pheasant Beak — Chim Trĩ Băng 3D Đúng Nghĩa (Không còn giống máy bay):**
   - Tạo hình chim chuẩn giải phẫu: thân thuôn khí động học + **cổ cong chữ S + đầu có 3 lông mào + mỏ nhọn phát sáng + mắt sáng** + **đôi cánh 2 khớp xòe 6 lông sơ cấp tách rời** + **5 dải đuôi uốn lượn**.
4. **`[C]` Ice Time Capsule → Combo `[V]` Glacial Meteor (Thiên Thạch Băng 2 Nhịp):**
   - **`[C]`:** Dựng **14 đại tảng băng khổng lồ chồng chéo chụm nghiêng vào tâm** khóa cứng kẻ địch ngay chính giữa.
   - **`[V]` (Nhịp 1 — Tụ lực trên trời tối đa 4.5s):** Giơ 2 tay lên trời tụ **Quả Cầu Thiên Thạch Băng** lớn dần từ **`0.85b → 5.4b`** trên độ cao `+9.5b`, hút **18 khối băng 3D và 6 luồng không khí lạnh** từ mặt đất xoáy lên nhập vào cầu!
   - **`[V]` (Nhịp 2 — Bấm `V` lần 2 hoặc đầy 4.5s):** Nhân vật **nhảy vút lên không trung và ném thẳng** quả cầu băng khổng lồ về mục tiêu (ưu tiên khóa nhẹ vào kẻ địch đang bị `[C]` trói) → kích nổ Thiên Thạch Băng + phá vỡ mọi Lăng Mộ `[C]` gây **+45% True Shatter Combo**!
5. **`[F]` Glacial Slipstream (Xóa bỏ hoàn toàn phễu băng úp ngược):**
   - Giữ chân nhân vật hiện rõ trong tư thế trượt băng nghiêng người; vẽ **sóng trượt băng 3D & rãnh băng aurora sát mặt đất** dưới gót giày, bấm `Space` dựng Dốc Băng phóng cao, bấm `F`/`M1` Drift nổ băng.
6. **`[R]` ICE AGE — Rừng Pha Lê 56 Cụm Từ Bé Đến Lớn + Bão Tuyết 3D Thực Sự + Đại Nổ Cataclysm Độc Bản:**
   - Cần `100% Absolute Zero` (`/hie freeze 100` để test nhanh).
   - **56 cụm pha lê** mọc dày đặc theo **4 tầng đồng tâm từ bé ở tâm (`2.0–3.6b`) lớn dần ra thành lũy ngoài cùng (`12.5–18.5b`)**.
   - **Bão Tuyết 3D thực sự bên trong toàn bộ lãnh địa 36 block** (`96` tia tuyết bay chéo + `4` dải sương lốc xoay bên trong).
   - **Đại nổ kết thúc độc bản (`FX_ICE_AGE_CATACLYSM`):** Không tái sử dụng Haki cũ — thay bằng **3 vòng Prismatic Cryo Shock-Lens (Trắng → Xanh Ngọc → Tím Bắc Cực) + 36 đại lăng kính pha lê vỡ tung từ vòm trời**.

## Build `.jar` (`hie-hie-stylized-mod-3.0.0-1.20.1.jar`)
- Đẩy lên GitHub (tab **Actions** tự build `reobfJar` & kiểm tra `jar tf`) hoặc chạy `build_windows.bat` trên PC có JDK 17.
