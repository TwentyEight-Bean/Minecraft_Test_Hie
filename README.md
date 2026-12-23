# Yonko Devil Fruits v6.2.3 FINAL (Magu Magu · Gura Gura · Hie Hie — Forge 1.20.1)

Phiên bản **Final Release v6.2.3** (Minecraft Forge 1.20.1 · Forge 47.3.0 · Java 17 · Official Mojang Mappings).

## Những tinh chỉnh dứt điểm ở v6.2.3
1. **Khôi phục trọn bộ Timer HUD 3.0 của v5.5 (2 thanh: Dynamic Capsule + Micro-Telemetry Chip):**
   - **Thanh 1 (`56 × 15 px` Dynamic Capsule):** Đếm tiến thời gian vận chiêu / gồng delay (`0.0s → max`), số giây nằm gọn bên trong viên thuốc kính mờ (khớp `C_MAX_CHARGE = 18`, `MEIGO_WINDUP_TICKS = 7`).
   - **Thanh 2 (`50 × 13 px` Micro-Telemetry Chip):** Đếm ngược thời lượng hoạt động kỹ năng/lãnh địa (`max → 0.0s`) kèm chấm kim cương nhấp nháy và 5 hạt năng lượng tắt dần.
2. **Tắt hiệu ứng & nội tại đánh thường Trái Ác Quỷ khi đang cầm vũ khí:**
   - **Magu:** Chỉ kích hoạt nội tại đánh thường khi **tay không** (`mainHand.isEmpty()`); cầm bất kỳ vũ khí/vật phẩm nào sẽ tắt hoàn toàn hiệu ứng đánh thường của trái.
   - **Gura:** Cầm vũ khí thường sẽ tắt sạch hiệu ứng đánh thường của trái; chỉ khi tay không mới tạo Vết Nứt mini (khi cầm `Murakumogiri` chỉ giữ nội tại `+20%` cộng hưởng riêng của Đại Đao).
   - **Hie:** Cầm vũ khí thường sẽ tắt sạch hiệu ứng đánh thường của trái; chỉ kích hoạt khi tay không hoặc khi triệu hồi chính `Ice Saber` bằng `[H]`.
3. **Bỏ sạch VFX đánh thường nhựa của Trái Magu — chỉ để các tia lửa nhỏ tinh tế:**
   - Gỡ bỏ hoàn toàn găng tay 3D (`renderHandTrackedMagmaGauntlet`), vệt chém (`FX_MELEE_ARC` / `renderFlipbookMagmaSlash`) và texture thừa `magma_slash_4x4.png`.
   - Khi đánh tay không (cả Mining Mode lẫn Epic Fight Battle Mode), chỉ xuất hiện **các tia lửa nhỏ gọn (`SMALL_FLAME` + `FLAME` + `LAVA`)** đủ để nhận biết nội tại đốt cháy & tích `Core Heat`.
4. **Bảo toàn 100% toàn bộ 10 bản sửa logic của v6.1.0** (tách sát thương kỹ năng/đánh thường bằng `SKILL_DAMAGE_DEPTH`, miễn sát thương rơi sau Magma Surge, bảo vệ thú cưng, 1.25s Post-Cast GCD, Hie Kill Credit, dọn trạng thái đổi chiều, chuỗi combo 3 trái và Epic Fight 20.14.17 Diagnostics).

5. **Sửa triệt để bug mất vĩnh viễn vật phẩm đang cầm khi bấm `[H]` triệu hồi vũ khí (v6.2.3):**
   - **Hie Hie (`Ice Saber`):** Lưu an toàn nguyên vẹn `ItemStack` (giữ đủ số lượng, độ bền, enchant, NBT) và ô hotbar gốc vào `HieData` (persisted qua NBT). Bấm `[H]` lần nữa sẽ thu hồi kiếm và trả đúng item về đúng ô ban đầu (fallback vào kho đồ / thả dưới chân nếu ô cũ bị chiếm & túi đầy 100%); đồng thời tự động khôi phục khi nhấn `Q` hủy kiếm, chết, uống Xô Sữa hoặc đổi trái.
   - **Gura Gura (`Murakumogiri`):** Nếu đã có sẵn `Murakumogiri` trong túi sẽ **đổi chỗ trực tiếp** 2 ô (không xóa vũ khí, giữ nguyên enchant, bấm `[H]` lần nữa đổi trả lại); nếu chưa có sẽ cất giữ an toàn item đang cầm vào `GuraData` NBT rồi triệu hồi và khôi phục lại y hệt khi tắt `[H]` hoặc chết/đổi trái.
