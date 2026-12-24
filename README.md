# Yonko Devil Fruits v7.3.0 — Pika Radiant Prism & Yata Overhaul (Forge 1.20.1)

Phiên bản **v7.3.0** đại tu toàn diện thẩm mỹ VFX 3D, độ mượt và chiều sâu combo của **Pika Pika no Mi (Admiral Kizaru)** trên nền **Yonko Devil Fruits** (`Magu · Gura · Hie · Pika`, Minecraft Forge 1.20.1, Java 17, 0 dependency cứng).

## Những nâng cấp cốt lõi ở v7.3.0
1. **Laser 3D Hình Trụ Tròn Mượt Không Nhựa (chuẩn ảnh mẫu 2):**
   - Bỏ hoàn toàn `entityTranslucent` bị tối bóng oliu gây cảm giác nhựa; chuyển toàn bộ tia laser sang **ống trụ tròn 16 mặt phát sáng không bóng**: lõi trụ trắng tinh khiết (`RenderType.beaconBeam`) + 2 lớp hào quang vàng chanh phát sáng bay bổng (`RenderType.eyes` additive) + sợi plasma xoắn mảnh + vòng Recoil tròn siêu mỏng + sao `+` lấp lánh.
   - Toàn bộ vòng sáng, Gương Mặt Trời 12 cánh (`pika_mirror_oct.png`), bóng tàn ảnh và quả cầu vỡ pixel đều bo tròn mượt mà; thêm **2 cầu phụ bám sườn** và **18 mảnh vỡ 3D phát sáng bay văng ra ngoài** khi nổ lớn.
2. **Sửa triệt để lỗi hiển thị hồi chiêu kẹt ở `0.1s` / `1` (ảnh 3) & lỗi biên dịch `startTenrai`:**
   - `PikaSkillManager.onPlayerTick` đồng bộ ngay mỗi khi `dirty` (không bỏ lỡ nhịp `1 → 0`), xóa hoàn toàn lỗi HUD kẹt `0.1s / 1`.
   - Khóa cứng `teleportFacing(sl, player, aerial, groundCenter)` trong `startTenrai`.
3. **Chiêu 1 (`[Z]`) HUD 5 Nấc kiểu HUD 2 + Đánh Dấu Dịch Chuyển Bất Kể Khoảng Cách:**
   - Khi gồng `[Z]`, thanh HUD hiển thị **5 hạt năng lượng sáng dần `1 → 2 → 3 → 4 → 5 (MAX)`** kiểu HUD 2.
   - Bắn trúng `[Z]` tự động gắn **Light Mark** lên kẻ địch; kích hoạt **`[X]`** hoặc **`[C]`** sẽ **dịch chuyển thẳng tới kẻ địch bị đánh dấu bất kể khoảng cách** (trong cùng chiều không gian) để thực hiện combo.
4. **Combo `[F]` + `[Z]` Mở Rộng Lên `73` Block + Lóe Sao `+` Cực Nhanh:**
   - Quét ngang **`73` block** (`15` điểm, đào rãnh sâu `2` block) → sóng lóe sao `+` lướt tốc độ cao (`1` tick/điểm = `0.75s`) từ đầu tới cuối → 15 cầu vàng bùng nổ nối tiếp kèm block bay & rơi chậm mượt mà.
5. **Chiêu 3 (`[C]` Yata no Kagami) Chuẩn 5 Frame Ảnh Mẫu + Hất Lùi & Rơi Chậm:**
   - *Chưa có Mark (Mode A):* 5 Gương Mặt Trời 12 cánh trải rộng và cao (`54` block), hiện đường nét đứt định hướng ở Frame 1 → laser phản xạ từng bước (`6` tick/bước) làm gương lóe sáng và điểm chạm lóe `+` → nổ cầu vàng ăn mòn pixel tuần tự → hất lùi nhẹ & rơi chậm (`slowFallTicks`).
   - *Có Mark (Mode B `A → B → C`):* Cách nhịp rõ ràng (`6` tick/bước), khóa chân ngắn mục tiêu tránh trượt, đá thẳng lên trời → tele cao lệch sau bắn laser trúng 100% → hất lùi & rơi chậm mượt mà.
6. **Chiêu 5 (`[V]` Yasakani), Chiêu 6 (`[R]` Light Clones) & Chiêu 8 (`[B]` TENRAI):**
   - **`[V]` Yasakani:** 32 tia laser mảnh trải rộng thành dải cánh quạt **sau lưng** (`±6.5b`, cao `+1.6..+5.8b`) bắn tập trung vào tâm ngắm.
   - **`[R]` Light Clones:** Nâng cấp mạnh thành kỹ năng hỗ trợ giao tranh thực chiến — 4 phân thân bóng sáng bo tròn chủ động bắn dồn dập `0.45s`/lần (xuyên giáp + tự gắn Light Mark), cộng **Speed II & `-25%` CD** cho bản thân trong `8s` + Recast hội tụ nổ hố lớn.
   - **`[B]` TENRAI (Ultimate 100% Solar Radiance):** Bỏ hẳn hình que/kiếm cũ; mở **36 ngôi sao `+` & vòng tròn mỏng** trải rộng khắp bầu trời sau lưng trong `5.0s` tụ lực → từng ngôi sao lóe sáng rực rỡ dội **mưa laser hỗn loạn kiểu mưa sao băng** xuống bán kính `25` block + Cú nổ Mặt Trời trung tâm `R=18` + `0.5s` Sakuga.
