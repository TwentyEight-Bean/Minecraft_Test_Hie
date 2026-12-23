# Yonko Devil Fruits v6.2.0 FINAL (Magu Magu · Gura Gura · Hie Hie — Forge 1.20.1)

Phiên bản **Final Release v6.2.0** (Minecraft Forge 1.20.1 · Forge 47.3.0 · Java 17 · Official Mojang Mappings).

## Những tinh chỉnh dứt điểm ở v6.2.0
1. **Khôi phục Timer HUD ngang mỏng Liquid Glass gọn đẹp ban đầu (`YonkoCastBarOverlay`):**
   - Bỏ hoàn toàn viên thuốc dày `56 × 15 px` ở v5.5–v6.1; quay lại đúng thiết kế **1 thanh ngang mảnh `104 × 5 px`** có dải màu gradient + tia sáng đầu thanh + vạch mốc Hold + số giây gọn bên phải (`0.4s`), đồng bộ tuyệt đối với các mốc thời gian chuẩn server ở v6.1.
2. **Tắt hiệu ứng & nội tại đánh thường Trái Ác Quỷ khi đang cầm vũ khí:**
   - **Magu:** Chỉ kích hoạt nội tại đánh thường khi **tay không** (`mainHand.isEmpty()`); cầm bất kỳ vũ khí/vật phẩm nào sẽ tắt hoàn toàn hiệu ứng đánh thường của trái.
   - **Gura:** Cầm vũ khí thường sẽ tắt sạch hiệu ứng đánh thường của trái; chỉ khi tay không mới tạo Vết Nứt mini (khi cầm `Murakumogiri` chỉ giữ nội tại `+20%` cộng hưởng riêng của Đại Đao).
   - **Hie:** Cầm vũ khí thường sẽ tắt sạch hiệu ứng đánh thường của trái; chỉ kích hoạt khi tay không hoặc khi triệu hồi chính `Ice Saber` bằng `[H]`.
3. **Bỏ sạch VFX đánh thường nhựa của Trái Magu — chỉ để các tia lửa nhỏ tinh tế:**
   - Gỡ bỏ hoàn toàn găng tay 3D (`renderHandTrackedMagmaGauntlet`), vệt chém (`FX_MELEE_ARC` / `renderFlipbookMagmaSlash`) và texture thừa `magma_slash_4x4.png`.
   - Khi đánh tay không (cả Mining Mode lẫn Epic Fight Battle Mode), chỉ xuất hiện **các tia lửa nhỏ gọn (`SMALL_FLAME` + `FLAME` + `LAVA`)** đủ để nhận biết nội tại đốt cháy & tích `Core Heat`.
4. **Bảo toàn 100% toàn bộ 10 bản sửa logic của v6.1.0** (tách sát thương kỹ năng/đánh thường bằng `SKILL_DAMAGE_DEPTH`, miễn sát thương rơi sau Magma Surge, bảo vệ thú cưng, 1.25s Post-Cast GCD, Hie Kill Credit, dọn trạng thái đổi chiều, chuỗi combo 3 trái và Epic Fight 20.14.17 Diagnostics).
