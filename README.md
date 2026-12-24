# Yonko Devil Fruits v7.2.3 — Pika Radiant Solar Complete Edition (Forge 1.20.1)

Bản hoàn thiện **v7.2.3** cho **Pika Pika no Mi (Admiral Kizaru)** trên nền **Yonko Devil Fruits** (`Magu · Gura · Hie · Pika`, Minecraft Forge 1.20.1, Java 17, 0 dependency cứng).

## Những nâng cấp đặc sắc ở v7.2.3
1. **VFX Vụ Nổ Cầu Vàng 4 Pha Chuẩn Anime-Minecraft (`renderStarDomeBlast` + `pika_dome_erosion_4x4.png`):**
   - **Pha A ("Chíu!"):** Lóe ngôi sao 4 cánh `+` kèm 2 vòng hào quang đồng tâm trước khi nổ.
   - **Pha B:** Bung cầu vàng trắng rực + kim sáng chọc trời + 14 tia kim tỏa ra + 2 vòng đất.
   - **Pha C:** Vỏ cầu ăn mòn từng mảng khối pixel cam-vàng (`entityCutoutNoCull` 16 khung hình) để lộ hố địa hình và dấu `+` khổng lồ bên trong.
   - **Pha D:** Hào quang chữ thập `+` khổng lồ trên miệng hố + khối Block địa hình thật bay lên trời.
2. **`[F]` Light-Step 5 Stack + Combo Bí Mật `[F]` trên không + đè `[Z]` = `Laser Hủy Diệt Xuyên Lục Địa (36 Block)`:**
   - Mỗi lần bấm `[F]` tiêu 1 stack (tối đa `5` stack, hồi `1` stack / `3.5s`), dịch chuyển thẳng `15.5` block theo hướng nhìn, để lại vệt laser vàng + tàn ảnh + lơ lửng trên không `2.75s` (0 `setNoGravity`).
   - Đang lơ lửng sau `[F]` mà đè `[Z]` sẽ quét tia laser khổng lồ **ngang 36 block**, đào rãnh sâu `2` block → 9 điểm dọc rãnh lần lượt **lóe sao `+` từ trái sang phải** rồi bùng nổ 9 cầu vàng liên hoàn + hất tung block!
3. **`[Z]` 5 Cấp Gồng Quá Tải (`0.0–3.0s`):** Âm thanh & hiệu ứng riêng từng nấc (Nấc 5 mở gương hội tụ ngay đầu ngón tay + rung mạnh → bắn Đại Bác Laser nổ hố `R=8.5, D=3.6` + 26 block bay + `0.35s` Sakuga!).
4. **`[C]` 2 Chế Độ:**
   - *Chưa có Mark:* **6 Gương 8 cánh đặt cao (+6..+15b) & rộng trên trời**, laser bật zig-zag qua cả 6 gương → lướt qua từng điểm → 6 điểm lần lượt lóe sao `+` rồi nổ cầu vàng liên hoàn!
   - *Có `1–3` Mark (`[G]` / `[X]` / `[Mouse 4]`):* Dịch chuyển laser liên tục `A → B → C` (có vệt laser theo hướng đi & hư ảnh) → đá kẻ địch cuối lên trời → dịch chuyển lên trên bắn laser kết liễu → lần lượt lóe sao `+` và nổ cầu vàng tại mọi điểm dừng + hất block!
5. **`[R]` 4 Phân Thân Ánh Sáng + Recast Hội Tụ** (chỉ tốn Mana + CD, nhường `100% Solar Radiance` cho Tenrai!).
6. **`[B]` / Slot 8 — `TENRAI: THOUSAND LIGHT SPEARS` (Ultimate 100% Solar Radiance):** Bay lên `+16.5b` mở **30 Cổng Hoàng Kim kiểu Gilgamesh xếp 3 cánh cung sau lưng**, đếm ngược chuẩn `5.0s`, xả **3 đợt × 10 tia laser xuyên địa hình 24b** → **Tia Trung Tâm Khổng Lồ + Hố `R=16, D=6.5` + 44 Block Bay + `0.5s` Sakuga Impact + Chữ Thập `+` Khổng Lồ!**

## Hiệu chỉnh độ cao hất tung & bay không trung (v7.2.3)
- **Pika Pika no Mi:**
  - `[X]` Light-Speed Kick hất tung `0.72 → 1.28` (`~3.3b → ~9.2b`).
  - `[C]` Mode A (6 Gương): nâng cao `6..14.8b → 8..19.5b`.
  - `[C]` Mode B (A→B→C): cú đá hất không `1.38 → 1.78` (`~10.5b → ~16.4b`), tele trên đầu mục tiêu `5..9.5b → 8.5..14.5b`.
  - `[G]` Solar Flash: hất nhẹ `0.35 → 0.78`; `[V]` Yasakani leap `1.05 → 1.52`.
  - `[B]` TENRAI thăng thiên `12..16.5b → 18..24b`, cú nổ cuối `1.75 → 2.15` (`~22.7b`), block bay `1.15–2.25`.
  - Nổ chuỗi `PendingDetonation`: `up = 1.22 + min(0.62, domeRadius * 0.052)`, block bay `0.88–1.88`.
- **Magu / Gura / Hie:**
  - Magu `[X]` `1.15 → 1.48`, `[C]` Hold `1.48 → 1.72`, `[R]` Punk Hazard bay `+8.5b → +13.5b` & nổ `1.35 → 1.78`.
  - Gura `[X]` `1.32 → 1.62`, `[C]` `1.65 → 1.85`, `[F]` Sovereign's Leap `1.42 → 1.72`, `[R]` Shima Yurashi `+18b → +22b`.
  - Hie `[V]` Meteor Leap `1.08/1.32 → 1.35/1.65`, `[R]` ICE AGE bay `+6.5b → +11.5b`, nổ hất địch `1.98 → 2.15` & caster `1.55 → 1.82`.
