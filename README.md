# Yonko Devil Fruits v5.4.0 — Ice Saber 3.0, Full Skill Animations, Gura [X] Rework & Timer HUD 2.0 (Forge 1.20.1)

Bản nâng cấp tinh chỉnh sâu **v5.4.0** (Magu Magu · Gura Gura · Hie Hie trên **Minecraft Forge 1.20.1, Forge 47.3.0, Java 17, Official Mojang Mappings**).

## Những nâng cấp & sửa lỗi chính ở v5.4.0
1. **Ngoại hình mới `Ice Saber 3.0` (Kuzan Glacial Frostblade):**
   - Bỏ sạch texture có khung vuông tím kiểu LEGO và các khối rời cồng kềnh; dựng lại texture **64×64 không viền** mượt mà cùng **16 khối 3D liền mạch**: chuôi katana xanh đêm bọc chỉ bạc nằm gọn trong bàn tay, chắn tay lưỡi liềm băng thanh thoát và lưỡi kiếm thuôn cong sắc nét.
2. **Hie Skill 5 (`[V]` Glacial Meteor) — Bay cao hơn hẳn & Khựng 1.1s tụ lực trên không trước khi ném:**
   - Nâng độ cao tụ cầu từ `+9.5b` lên **`+12.0b → +16.5b`** (cao thoáng trên trời, không còn sát đầu người chơi).
   - Khi bấm lần 2: nhân vật nhảy vút lên (`vy = 1.28`), **khựng hẳn trên không trung `1.1s` (`ticks 12..33`, ZERO `setNoGravity`)** tụ lực cuối kèm vòng nén quanh cầu ở `+12.5b` rồi mới ném thẳng xuống mục tiêu ở `tick 34`.
3. **Đồng bộ dậm chân `0.5s` (`10 ticks`) cho Magu Skill 2 (`[X]`) & Hie Skill 3 (`[C]`) + Đầy đủ hoạt ảnh Magu (`2, 3, 4, 5, 6`) & Fix POV 1 Magu `[C]`:**
   - Cả **Magu `[X]`** và **Hie `[C]`** đều có pha gồng `0.5s`: giơ cao chân phải (`ticks 1..6`) → đạp mạnh xuống đất (`ticks 7..10`) rồi mới kích hoạt đường nứt / sóng băng.
   - Hoàn thiện toàn bộ hoạt ảnh cho Magu: `[C]` gồng tại chỗ + lao thọc Đầu Chó, `[G]` Meigo 3 pha (kéo vai → đâm thọc → chém hất), `[V]` đấm liên hoàn 2 tay lên trời, `[R]` bay `+8.5b` → lao đập 2 tay + Recast hút 2 tay (đồng bộ cả `HumanoidModelMixin` lẫn `EpicFightCompat`).
   - **Tối ưu góc nhìn thứ 1 (POV 1) cho Magu `[C]`:** Trong POV 1 tự động đẩy Đầu Chó ra xa hơn (`3.65b`), thu gọn `0.54x` và làm mờ trong (`0.38F`) để nhìn rõ kẻ địch; POV 3 giữ nguyên bản khổng lồ `3.25F`.
4. **Sửa hoạt ảnh 2 tay đập 2 bên Gura Skill 5 (`[V]`) & Rework 100% Gura Skill 2 (`[X]` Seismic Faultline):**
   - Sửa lỗi trục Euler `Z·Y·X` của `HumanoidModelMixin` (`xRot = 0.0F`, `zRot = ±1.62F`) để 2 tay thực sự bung thẳng sang ngang trái/phải + thêm pha `GURA_V_STRIKE` trong `EpicFightCompat`.
   - **Gura `[X]` mới hoàn toàn (`Seismic Faultline — Địa Chấn Xé Đôi`):** Dậm chân `0.5s` → kích nổ dây chuyền mọi Vết Nứt Không Gian trong 36 block + phóng **6 đợt sóng đứt gãy dài 24 block** xẻ rãnh đất, dựng **12 Phiến Đá Địa Tầng khổng lồ (6 cặp trái/phải)**, nổ Vòm Áp Suất 3D và hất tung Block thật bay lên trời.
5. **Timer HUD 2.0 (`YonkoCastBarOverlay`) — Gọn sạch 2026, bỏ sạch chữ dài, tách riêng 2 thanh:**
   - **Thanh Vận Chiêu / Delay (Đếm tiến `0.0s → max`, tự tắt khi vận xong):** Thanh Liquid Glass mảnh `104×5px` chạy trái → phải + chỉ hiện số giây gọn (`0.4s`).
   - **Thanh Thời Lượng Hoạt Động (Đếm ngược `12.0s → 0.0s`, hiệu ứng khác biệt):** Thanh `88×4px` chia 4 khoang rút dần phải → trái + chấm sáng nhấp nháy + chỉ hiện số đếm ngược (`11.4s`).
6. **Bảo toàn 100% toàn bộ hotfix biên dịch trước đó:** Giữ nguyên `sakugaEndMs` (commit `8eebb48`), `IGuraData.getCdBisento()/setCdBisento()`, `LightTexture.FULL_BRIGHT` ở `MaguProceduralMeshes` và `mc.player` ở `YonkoCastBarOverlay`.
