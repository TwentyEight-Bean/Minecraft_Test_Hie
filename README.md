# Yonko Devil Fruits v7.0.0 — Magu · Gura · Hie · Pika (Forge 1.20.1)

Bản mở rộng **v7.0.0** tích hợp trọn bộ **Pika Pika no Mi (Admiral Kizaru — Light Speed Assassin / Precision Laser Marksman)** vào hệ thống **Yonko Devil Fruits** trên **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings, 0 dependency cứng)**.

## Điểm nổi bật của Pika Pika no Mi (v7.0.0)
- **Hệ tài nguyên `Photon Energy` (`0–1000`, số nguyên lưu NBT):** Hồi `+2.5/s` ngoài giao tranh, `+1.5/s` trong giao tranh; thưởng `M1 +8` (tối đa `+16/2s`), kỹ năng `+4`/mục tiêu duy nhất (tối đa `+20/cast`), `Logia Light Reflex +15` (CD `6s`), tiêu diệt mục tiêu có `Light Mark +12`; giữ `50%` khi chết (chỉnh trong `yonkofruits-pika-common.toml`).
- **Bộ 10 kỹ năng & điều khiển linh hoạt:**
  - Menu Liquid Glass `[TAB]` tự mở rộng lên **8 ô (`1–8` + Lăn chuột + `R`)** khi cầm Pika (giữ nguyên 7 ô cho Magu/Gura/Hie), kèm phím tắt trực tiếp **`[B]` (Tenrai)** và **`[Mouse 4]` (Manual Target Lock)** có thể đổi phím.
  - **`M1`:** Đấm tia sáng gọn khi tay không / Combo 3 nhịp khi cầm `Ama no Murakumo` (tắt nội tại trái khi cầm vũ khí thường).
  - **`[H]` `Ama no Murakumo`:** Kiếm Ánh Sáng 3D dùng cơ chế **NBT Stash/Restore an toàn** từ v6.2.3 (không mất item đang cầm, cấm vứt, tự tan khi chết); Chuột phải bắn thương ánh sáng (`35` Energy, CD `10s`).
  - **`1` (`Z`) `Laser Finger`:** 5 cấp gồng (`0.00–3.20s`, tự hạ cấp nếu thiếu Energy, tự phóng ở `3.20s`), tia 4 lớp vàng hổ phách–trắng ngà chống cháy trắng.
  - **`2` (`X`) `Light Speed Kick`:** Lướt đá an toàn qua `SafeTeleportService` + gắn `Light Mark`.
  - **`3` (`C`) `Yata no Kagami` / `Photon Execution`:** Không có Mark → gương lục giác 3D dịch chuyển an toàn; có `1–3` Mark → chuỗi hành quyết tuần tự tới 3 mục tiêu + đá hất không + laser kết liễu.
  - **`4` (`G`) `Solar Flash`:** Bùng chớp quang học 8 block (không phải Haki), gây mù ngắn + gắn tối đa 3 `Light Mark`.
  - **`5` (`V`) `Yasakani no Magatama`:** Nhảy lơ lửng tại chỗ (0 `setNoGravity`, 0 lao vào địch) xả 16 làn đạn server / ~32 vệt tia client, ưu tiên mục tiêu có Mark, trần `1.2 × D_SINGLE`.
  - **`6` (`R`) `Light Clones` (Ultimate A — `720` Energy, CD `70s`, `35s` Ultimate Lockout):** 4 Phân Thân Ánh Sáng client-rendered tấn công 8s + Recast `[R]` hội tụ kết liễu.
  - **`7` (`F`) `Photon Glide`:** Chuỗi chớp ánh sáng có kiểm tra va chạm quét 0.25b (0 `setNoGravity`, miễn sát thương rơi khi tắt).
  - **`8` (`B`) `Tenrai – Thousand Light Spears` (Ultimate B — đúng `1000` Energy, CD `120s`):** Thăng thiên an toàn, mở 30 cổng lục giác xoắn ốc Golden-Angle, gồng đúng `5.0s` (`100 ticks`), 3 đợt mưa tia xuyên địa hình sâu `24b` (tắt phá block mặc định), trần sát thương theo `Cast Hit Ledger`.
- **Lệnh nhanh:** `/pika give`, `/pika energy 1000`, `/pika weapon`, `/pika cooldown reset`, `/pika vfx <low|medium|high>`, `/pika clear`, `/pika menu` (hoặc bấm `[K]` chọn nút **`PIKA`**).
