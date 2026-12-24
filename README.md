# Yonko Devil Fruits v7.3.3 — Pika Radiant Prism & Yata Overhaul (Forge 1.20.1)

Phiên bản **v7.3.3** đại tu toàn diện thẩm mỹ VFX 3D, độ mượt và chiều sâu combo của **Pika Pika no Mi (Admiral Kizaru)** trên nền **Yonko Devil Fruits** (`Magu · Gura · Hie · Pika`, Minecraft Forge 1.20.1, Java 17, 0 dependency cứng).

## Những nâng cấp cốt lõi ở v7.3.3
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

## Cập nhật v7.3.3 (Chốt nhịp combat & vá VFX)
- **Chiêu 4 (`[G]` Solar Flash):** Mở rộng bán kính hình tròn lên **`20` block**, tối đa **`3` mục tiêu** (quái, NPC, người chơi) gần nhất bị **choáng thật `2.5s` (`50t`)** (khóa cứng di chuyển, dừng AI & chặn tấn công), gắn **Icon Choáng 3D quay trên đầu (`pika_stun_icon.png`)**, sát thương `18.0` xuyên giáp và **giữ nguyên nội tại tích Ấn (Light Mark)** để nối thẳng combo Chiêu 3.
- **Chiêu 5 (`[V]` Yasakani no Magatama):** **Dịch chuyển tức thời lên trên không** (`+12–18b`) → **đứng lơ lửng tụ lực `1.0s` (`20t`, có thanh Cast HUD)** → xả `32` tia laser mảnh từ dải cánh quạt sau lưng → rơi chậm mượt mà.
- **Chiêu 2 (`[X]` Light-Speed Kick):** Thêm **Haki Bá Vương đỏ-đen (`FX_CONQUEROR_HAKI`)** + sấm sét khi đá trúng địch; chặn lỗi đánh từ xa nếu mục tiêu bị bít kín; giữ nguyên fix `final Vec3 scanDir = dir;`.
- **Chiêu 3 (`[C]` Yata no Kagami):** Tách 2 chế độ **Đè (`Hold >= 0.35s`)** = 5 Gương Mặt Trời hỗn loạn (tự bẻ tia trúng địch đang dính Ấn trong tầm `68b`, gương sống `64t` không tắt sớm) vs **Click nhanh (`Tap < 0.35s`)** = tele đánh tuần tự `1–3` mục tiêu dính Ấn (`A → B → C`) → đá lên trời → tele lên cao **đứng tụ laser `1.0s` (`20t`)** → bắn phát kết liễu xuyên mục tiêu → hất lùi & rơi chậm.
- **Chiêu 6 (`[R]` Light Clones):** Luôn bắn đủ cả **4 phân thân** (kể cả khi solo 1 boss).
- **VFX Laser & Tối ưu:** Thu gọn đường kính ống laser hình trụ (`~0.72x`), nhân trực tiếp `fade` vào RGB trên mọi lớp `RenderType.eyes`, thu nhỏ mượt lõi trụ trắng, làm thoáng ruột `pika_mirror_oct.png`, tối ưu FPS chuỗi `[F+Z]` `73` block.

## Tinh chỉnh v7.3.3
- **Chiêu 3 (`[C]` Yata no Kagami — Mode A 5 Gương):** Sau khi hoàn tất đợt bắn phản xạ xuống đất (`t = 38`), cả **5 Gương Mặt Trời trên không** lần lượt kích hoạt **đợt nổ lần 2 tuần tự** (`t = 43..55` lóe sao `+` → `t = 49..61` bung cầu vàng ăn mòn pixel + chữ thập `+`, giống hiệu ứng lóe nổ của `[F+Z]`), đồng bộ thời lượng mỗi gương (`52 + i×3` ticks) để người chơi ngắm trọn chuỗi nổ.
- **Chiêu 8 (`[B]` TENRAI Ultimate):** Kéo dài thời gian mưa laser sao băng từ `1.8s` lên **`4.0s`** (`B_RAIN_START = 101`, `B_RAIN_END = 180` — `40` đợt × `2` = **`80` tia laser** từ `36` ngôi sao `+` trên bầu trời), đồng bộ `fadeOut` của `36` ngôi sao theo `B_FINAL_TICK = 188` và tăng bộ đệm VFX `MAX_BURSTS = 220`.
