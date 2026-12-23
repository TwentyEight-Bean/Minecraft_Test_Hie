# Yonko Devil Fruits v6.1.0 FINAL VERIFIED (Magu Magu · Gura Gura · Hie Hie — Forge 1.20.1)

Phiên bản **Final Release v6.1.0** đã trải qua kiểm thử phản biện toàn bộ logic gameplay, máy trạng thái, an toàn đa chiều không gian, chống trùng sát thương kỹ năng/đánh thường và chuỗi liên kết combo trên **Minecraft Forge 1.20.1 (Forge 47.3.0, Java 17, Official Mojang Mappings)**.

## Những lỗi logic cốt lõi đã phát hiện & xử lý triệt để ở v6.1.0
1. **Chặn 100% lỗi kích nhầm Nội Tại Đánh Thường khi kỹ năng/DoT/đạn bay gây sát thương (`YonkoCombatCore.dealSkillPlayerDamage`):**
   - Dùng `ThreadLocal<Integer> SKILL_DAMAGE_DEPTH` bọc toàn bộ 16 điểm gây sát thương kỹ năng của cả 3 trái + kiểm tra cự ly cận chiến (`<= 7.5b`) và lọc `isEnemyTarget`, chấm dứt hoàn toàn hiện tượng vệt chém M1 bật nhầm trước mặt khi cột dung nham, đạn hoặc DoT lãnh địa đang nổ từ xa.
2. **Sửa lỗi chết oan do sát thương rơi sau Magma Surge `[F]` của Magu:**
   - Bổ sung `fallImmuneTicks` cho `IMaguData`/`MaguData` (cấp `6.0s` miễn sát thương rơi mỗi khi tắt/hết Magma Surge hoặc đáp đất Punk Hazard) + `LivingFallEvent` trong `MaguCombatEvents`.
3. **Khóa kín nhịp Global Cooldown `1.25s` ở cuối mọi kỹ năng vận/gồng:**
   - Bổ sung `applyPostCastGcd` cho Magu (`[X]`, `[C]` Hold trượt/trúng, `[G]` Meigo, `[V]` Ryusei, `[R]` Cast), Gura (`[V]` phóng sóng thần) và Hie (`[C]` dậm chân).
4. **Chặn 100% Friendly Fire lên thú cưng (Tamed Pets) ở Magu & Projectile/Puddle:**
   - Thay toàn bộ bộ lọc thô `e != player` trong `MaguSkillManager` (5 chỗ), `MaguProjectileEntity`, `MaguPuddleEntity` và `YonkoCombatCore.onPlayerMeleeHit` sang `isEnemyTarget(...)`.
5. **Khắc phục mất Credit Kill & Số Dame 3D trên 50% sát thương xuyên giáp của Hie:**
   - Chuyển phần xuyên giáp của `HieSkillManager.applyHieDamage` từ `freeze()` (không có attacker) sang `indirectMagic(caster, caster)` để tính đúng kill attribution và hiện đủ số dame 3D.
6. **Đồng bộ thanh Cast Bar & An toàn đổi chiều không gian / mở GUI giữa chừng:**
   - Khớp tuyệt đối thanh Cast Bar với server (`MaguSkillManager.C_MAX_CHARGE = 18`, `MEIGO_WINDUP_TICKS = 7`).
   - Tự nhả charge nếu người chơi mở túi đồ/chat khi đang giữ `[R]`, và tự dọn sạch trạng thái Lãnh Địa / Surge / Glide / NoGravity khi bước qua cổng Nether/End.
7. **Siết chặt chuỗi liên kết Combo 3 Trái:**
   - **Magu:** `Thermal Ignition (+20%)` mở rộng sang cả `[X]` Volcanic Pillars & `[V]` Ryusei Meteors, liên kết `[M1]/[Z]/Puddles → [X]/[C]/[G]/[V] → [R] Punk Hazard`.
   - **Gura:** `[C]` Spatial Clamp gắn dấu ấn `FractureMark` → `[X]` Seismic Faultline tiêu thụ dấu ấn nổ **`+30%` Shatter Crush** đồng thời kích nổ dây chuyền toàn bộ Vết Nứt Không Gian.
   - **Hie:** `[C]`/`[M1]` đóng lạnh (`ticksFrozen >= 100`) → các đòn xuyên giáp (`[X]`, `[G]`, `[V]`, `[R]`) kích thêm **`+25%` Cryo-Crush** ngay cả khi mục tiêu chưa ở trong Lồng Băng.
