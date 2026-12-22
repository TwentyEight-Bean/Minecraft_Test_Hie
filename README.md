# Hie Hie no Mi v3.2.0 — Glacial Drill, Flying Blocks & Ice Saber 2.0 (Forge 1.20.1)

Bản **v3.2.0** nâng cấp lớn cho **Trái Băng Giá (`Hie Hie no Mi`)** trên **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Những nâng cấp cốt lõi trong v3.2.0
1. **Ultimate `[R]` ICE AGE — Mũi Khoan Băng Khổng Lồ + Hố Hình Nón + 42 Block Bay Lên Trời:**
   - Khi kết thúc hoặc bấm Recast `[R]`: tụ từ từ **Mũi Khoan Băng khổng lồ (`15.5b × 4.2b`)** có 4 lưỡi xoắn ốc xoay tăng tốc ngay trên trung tâm (`2.2s`), kèm **VFX tụ lực dưới mặt đất** (3 vòng xoáy hội tụ, luồng hút lạnh và 14 mảnh pha lê bay lên).
   - Xong pha tụ lực, mũi khoan **lao nhanh thẳng xuống mặt đất trung tâm (`0.4s`)** tạo vụ nổ băng 6 lớp cực lớn, khoét **Hố Băng Hình Nón Lõm Sâu hình mũi khoan (`R = 18b`, sâu `14b`, có 4 rãnh xoắn ốc)** và **hất tung 42 khối Block thật (`BlockState` địa hình + Blue Ice + Packed Ice)** bay vút lên trời như trái Mochi!
2. **Hiệu ứng Hất Tung Block Thật Bay Lên Trời cho toàn bộ chiêu nặng:**
   - Nâng cấp `HieIceDebrisEntity` + `HieIceDebrisRenderer` render khối Block Minecraft thật (`BlockRenderDispatcher`) bay xoay lộn nhào lên bầu trời khi nổ `[R]` (`42` block), `[V]` (`22` block), `[X]` (`16` block), `[G]` (`14` block), `Ice Saber` Chuột Phải (`10` block) và `[F]` Drift (`8` block).
3. **Sửa dứt điểm lỗi Nội tại Đi Trên Băng (`TemporaryIceManager`):**
   - Bổ sung `placeOrRefreshTempIce(...)` tự động gia hạn băng dưới chân mỗi tick + kiểm tra bảo vệ kép trong `onLevelTick` (không bao giờ làm tan băng khi người sở hữu Hie Hie còn đứng trong 3.4 block) → đứng yên 1 chỗ trên biển vĩnh viễn không rơi xuống nước; bước đi là băng tự tan sạch.
4. **Cân bằng `[M1]`, Triệu Hồi & Kỹ Năng Chuột Phải của `Ice Saber 2.0` (`10s` CD):**
   - Gỡ bỏ cơ chế đánh thường 3 cái gọi 5 khối băng quá bá; nhịp 3 `[M1]` đổi thành đòn chém băng ngang gọn gàng, cân bằng.
   - **Triệu hồi `Ice Saber 2.0` ngay trong gameplay:** Bấm phím **`H`** (hoặc **`Shift + Chuột Phải`** khi tay không, hoặc `/hie weapon`) để hóa ra/thu hồi thanh kiếm ngay vào tay chính!
   - **Chuột Phải khi cầm `Ice Saber 2.0` (`10s` Cooldown):** Kích hoạt **Dãy 5 Khối Băng Pha Lê** lao về phía trước + hất tung 10 block thật, đồng bộ hiển thị hồi chiêu trên cả thanh hotbar lẫn HUD góc phải.
5. **Thiết kế mới ngoại hình `Ice Saber 2.0` (20 khối 3D + Texture 32×32 Arctic Prism):**
   - Đổi mới hoàn toàn sang phong cách 5 tông Arctic Prism: chuôi xanh đêm bọc chỉ bạc, đốc kim cương tím Bắc Cực, chắn tay cánh băng bất đối xứng uốn cong, sống lưỡi tím coban + rãnh xanh ngọc cực quang + lưỡi chém trắng băng vuốt cong sắc bén.
