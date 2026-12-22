# Hie Hie no Mi (Stylized VFX Pilot — Admiral Kuzan) — Forge 1.20.1

Bản Mod **Trái Băng Giá (`Hie Hie no Mi`)** là bản mẫu đầu tiên được thiết kế và lập trình trọn vẹn theo chuẩn **Skill `minecraft-stylized-vfx`** (kèm thư mục skill di động `skills/minecraft-stylized-vfx/` dùng cho mọi Trái Ác Quỷ sau này trên **Minecraft Java Edition 1.20.1, Forge 47.3.0, Java 17, Official Mojang Mappings**).

## Áp dụng chuẩn `minecraft-stylized-vfx` vào Hie Hie no Mi
- **Bảng màu 3 sắc độ chống nhựa:** Lõi bóng `Glacier Navy` đặc (`#0A2E4D`, `entityCutoutNoCull`) + Thân băng `Glacial Cyan` trong suốt (`#5CE1FF`, `entityTranslucent`) + Cạnh sáng `Frost White` cục bộ (`#F4FDFF`, `eyes`).
- **2 Flipbook 4×4 thực sự có `half-texel inset (0.5/256)` & ô cuối trống 0%:**
  - `ice_erosion_4x4.png`: Sương lạnh và vụ nổ băng tự đục lỗ & tách đảo trôi đi.
  - `ice_slash_4x4.png`: Nhát chém `Ice Saber` đọc cực rõ ngay từ góc nhìn sau lưng người chơi.
- **3-Tick Anime Impact Frame:** 1 tick tối tương phản (`#051324`) → 2 tick chớp sáng băng trắng sắc nét khi vỡ lồng băng `[C]`, nổ Haki `[G]` và kích hoạt `[R] ICE AGE`.
- **Trọn bộ 7 chiêu + 3 Nội tại + Cast Bar (1/4 dưới màn hình) + Bảng Điều Khiển `[K]`:**
  - `[M1]` **Ice Saber / Frost Palm** (Combo 3 nhịp: Flipbook chém 4×4 → 3 Trụ băng lục giác nghiêng góc).
  - `[Z]` **Ice Partisan** (Tap 3 thương / Hold `0.4–1.2s` 7 thương băng phóng liên thanh).
  - `[X]` **Pheasant Beak** (Trĩ Băng 3D khổng lồ bay 28 block, đóng băng mặt đất & nổ 5 trụ băng).
  - `[C]` **Ice Time Capsule** (Sóng băng bám đất → Nhốt kẻ địch trong Lồng Băng lục giác trong suốt `3.5s` → Đánh vỡ kích **+40% True Shatter Combo**!).
  - `[G]` **Ice Glove (Conqueror's Frost)** (Haki Bá Vương 2-Pass: sét đen đặc `#030508` + hào quang đỏ-băng + Impact Frame 3 tick).
  - `[V]` **Ice Ball** (Cầu băng đa diện giam `1.5s` rạn tiếng kính tăng cao độ → nổ 8 trụ băng tứ phía).
  - `[R]` **ICE AGE (Ultimate)** (Kỷ Băng Hà `26` block: biến địa hình thành vùng băng giá + 18 trụ băng khổng lồ nghiêng góc + Blizzard Sky + đóng băng toàn bộ kẻ địch).
  - `[F]` **Glacial Glide** (Toggle không dùng `setNoGravity` — lướt mượt trên đất và đóng băng mặt biển thành cầu băng tạm tự tan sau vài giây).

## Lệnh test nhanh & Xuất `.jar`
- Build `.jar` (`hie-hie-stylized-mod-1.0.0-1.20.1.jar`): đẩy lên GitHub (tab **Actions** tự build `reobfJar` & kiểm tra `jar tf`) hoặc chạy `build_windows.bat` trên máy có JDK 17.
- Lệnh trong game: `/hie give` (nhận Trái + `Ice Saber` & kích hoạt ngay), `/hie cooldown reset`, `/hie weapon`, `/hie gui` / `/hie menu` (hoặc bấm phím **`K`**), `/hie clear` (hoặc uống **Xô Sữa**).
