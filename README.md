# Yonko Devil Fruits v5.5.0 — Dynamic Capsule HUD 3.0, Dual-Mode Meteor, Ice Saber 3.1 & Full Magu Animations (Forge 1.20.1)

Bản hoàn thiện **v5.5.0** (Magu Magu · Gura Gura · Hie Hie trên **Minecraft Forge 1.20.1, Forge 47.3.0, Java 17, Official Mojang Mappings**).

## Tổng hợp các nâng cấp trọng tâm ở v5.5.0
1. **Timer HUD 3.0 — Ngôn ngữ thiết kế mới hoàn toàn (Floating Dynamic Capsule & Micro-Telemetry Chip):**
   - **Vận chiêu / Gồng Delay (`0.0s → max`):** Viên thuốc Liquid Glass siêu ngắn gọn (`56 × 15 px`) pop-in mượt ở giữa dưới màn hình, chứa thanh năng lượng + tia sáng đáy + số giây gọn nằm **ngay bên trong viên thuốc** (luôn sắc nét trên mọi nền trời/tuyết/cỏ).
   - **Thời lượng hoạt động / Lãnh địa (`max → 0.0s`):** Thẻ Micro-Chip riêng biệt (`50 × 13 px`) với chấm kim cương nhấp nháy, số đếm ngược và **5 hạt năng lượng (micro-pips)** tắt dần từ phải sang trái.
2. **Hie Skill 5 (`[V]` Glacial Meteor) — Chế độ Kép (Quick Throw vs Snappy Apex Power Throw) & Hết chồng hoạt ảnh:**
   - **Bấm kích hoạt sớm (`< 72%`, quả cầu chưa đủ bự):** Nhảy gọn (`0.25s`) rồi **quăng liền** ở `tick 6` với hoạt ảnh vung tay dứt khoát.
   - **Tụ đủ bự (`>= 72%` hoặc đầy `4.5s`):** Nhảy cao (`0.35s`) → **khựng nén nhanh & gắt `0.55s`** (`ticks 7..17`, hết chậm rề!) → **quăng cực mạnh ở `tick 18`** (`2.25 b/t`). Tách sạch trạng thái `EpicFightCompat` & render để không còn chồng 2 quả cầu hay chồng hoạt ảnh.
3. **Ice Saber 3.1 + Rule Vũ Khí Năng Lực Độc Quyền Trái Hie:**
   - Làm lại lưỡi kiếm thẳng sống, vuốt nhọn mượt 5 đoạn + mũi *kissaki* sắc (hết cụp mũi & hết bậc thang vuông), chắn tay tinh thể gọn đẹp.
   - **Rule năng lực Trái Hie:** Chỉ gọi bằng phím **`[H]`** (hoặc `Shift + Chuột Phải` tay không); **cấm quăng ra đất** (quăng là tan ngay thành tuyết); **tự tan biến khi chết hoặc mất trái Hie** (không rớt item). `Murakumogiri` của Râu Trắng vẫn giữ là vũ khí bình thường.
4. **Sửa triệt để hoạt ảnh Magu Skill 3 (`[C]` Inugami Guren) & Skill 5 (`[V]` Ryusei Kazan):**
   - **Magu `[C]`:** Bổ sung `houndTapAnimTicks` cho cú đấm thọc khi Tap và đủ 3 pha Hold (`LUNGE → DRAG → BITE`) trên cả Mining Mode lẫn Epic Fight Battle Mode.
   - **Magu `[V]`:** Đấm liên hoàn 2 tay nảy mạnh lên trời theo nhịp xoay vai trong Mining Mode và chuỗi **4 nhịp đấm (`MAGU_V_PUNCH_0..3`)** luân phiên liên tục trong Epic Fight Battle Mode.
