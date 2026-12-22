# Yonko Devil Fruits v5.1.0 — Visual & Epic Fight Combat Overhaul (Magu · Gura · Hie — Forge 1.20.1)

Bản nâng cấp **v5.1.0** đồng bộ toàn bộ chất lượng VFX 6 lớp cho cả 3 Trái Ác Quỷ (**Magu Magu · Gura Gura · Hie Hie**), thêm kỹ năng riêng cho **Đại Đao Murakumogiri**, nâng cấp **Mũi Khoan Băng `[R]`** & **Thiên Thạch Băng `[V]`** của Hie, nâng độ cao bay **Punk Hazard `[R]`** & **Flipbook 4×4 M1** cho Magu, và tích hợp **hoạt ảnh khung xương thực sự cho Epic Fight 20.14.17** (100% soft dependency).

## Những nâng cấp mới ở v5.1.0
1. **Hie Hie — Chiêu 6 (`[R]` ICE AGE Mũi Khoan Băng):**
   - Tụ dần từ nhỏ ngay khi mở Lãnh Địa ở độ cao **`+48` block** (xa gấp **3 lần** bản cũ).
   - Trước khi bắn xuống có **nhịp lùi nhẹ lên trên (`+48b → +56.5b`)** rồi lao thẳng siêu thanh tạo **4 vòng sóng xung kích trên đường rơi**.
   - Khi tiếp đất: kích hoạt **hiệu ứng màu Âm Bản toàn màn hình (`GL_ONE_MINUS_DST_COLOR`) đúng `0.2` giây (4 ticks)**, hất tung cực mạnh toàn bộ kẻ địch còn sống **và hất tung luôn cả nhân vật (miễn sát thương + fall immunity)** nếu đang đứng trong phạm vi 36 block!
2. **Hie Hie — Chiêu 5 (`[V]` Quả Cầu Băng):**
   - Xóa sạch lỗi quả bóng disco ô vuông; thay bằng **Thiên Thạch Pha Lê Băng Đa Tầng** (lõi chuyển sắc mượt từ trắng băng → xanh cực quang → sapphire sâu + **18 đại tinh thể pha lê đan chéo 360°** + 2 vòng xoáy bão tuyết).
3. **Magu Magu — Chiêu 6 Bay Cao (`+8.5` block) + Flipbook M1 4×4 + Nổ Dung Nham 6 Lớp:**
   - **`[R]` Punk Hazard:** Nâng độ cao bay lên từ `+0.85b` thành **`+8.5` block**, dừng đỉnh tụ lực rồi lao bổ thẳng xuống đất.
   - **`[M1]` Magu:** Xóa hộp chữ nhật xấu cũ; thay bằng **nhát chém lưỡi liềm dung nham cong 148° dùng Flipbook 4×4 (`magma_slash_4x4.png`)**.
   - **Vụ nổ 6 lớp Dung Nham (`renderLayeredMagmaExplosion`):** Core Star → Inner Lava Swirl → 16 Magma Shards → Outward Basalt/Magma Spikes → Outer Fire Ring → Billowing Volcanic Ash Mist.
4. **Gura Gura — VFX Nổ Chấn Động 6 Lớp + Kỹ Năng Vũ Khí Râu Trắng (`Murakumogiri`):**
   - Bổ sung **`renderLayeredQuakeExplosion` 6 lớp** cho mọi cú nổ chấn động.
   - **Đại Đao `Murakumogiri`:** Nội tại xuyên 50% giáp & **`+20%` sát thương cộng hưởng** gần Vết Nứt; **Chuột Phải (`RMB`, hồi chiêu `10s`, `120` MP)** kích **`Bisento Quake Cleave`** chém lưỡi liềm 180° + đập vỡ kính 7×7 + rãnh nứt 14b + hất tung 12 block thật + kích nổ dây chuyền mọi Vết Nứt phía trước!
5. **Hoạt Ảnh Thực Sự Cho Epic Fight 20.14.17 (Soft Dependency — 0% crash khi không cài) + Fix `YonkoCastBarOverlay.java:176`:**
   - `EpicFightCompat` quét & cache toàn bộ `StaticAnimation` của Epic Fight lúc khởi động và tự động phát đúng hoạt ảnh khung xương Battle Mode cho **M1, Z, X, C, G, V, R, F và Vũ khí** của cả 3 trái.
   - Giữ nguyên fix `mc.player` ở `YonkoCastBarOverlay.java:176` và giữ repo sạch 100% không còn file standalone cũ.
