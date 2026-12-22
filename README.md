# Yonko Devil Fruits v5.3.0 — Precision Polish & Epic Fight 20.14.17 Overhaul (Forge 1.20.1)

Bản nâng cấp chất lượng cao **v5.3.0** (Magu Magu · Gura Gura · Hie Hie trên **Minecraft Forge 1.20.1, Forge 47.3.0, Java 17, Official Mojang Mappings**).

## Tổng hợp các sửa lỗi & nâng cấp trọng tâm ở v5.3.0
1. **Sửa dứt điểm lỗi núi lửa rỗng ruột (Magu Skill 6 Punk Hazard) & compile fix `MaguProceduralMeshes:733`:**
   - Đảo toàn bộ winding order của `renderRuggedVolcanoTier`, `renderScrollingCylinderY` và `renderTexturedPyramidSpike` về **Outward CCW chuẩn OpenGL**, bổ sung `LightTexture.FULL_BRIGHT`, chuyển núi lửa sang `entityCutoutNoCull` và thêm **nắp hồ dung nham sôi (`renderSolidCalderaDisc`)** bịt kín miệng núi — 100% đặc ruột từ mọi góc nhìn.
2. **Tạo mới 100% Quả Cầu Băng Hie Skill 5 (`[V]` Geodesic Glacial Core):**
   - Xóa hoàn toàn quả cầu cũ; dựng mới từ đầu bằng khối **Geodesic Icosahedron 80 mặt tam giác pha lê đều** (`entitySolid` + texture 256×256 `ice_sphere_facet.png` tự phát sáng nổi khối sâu) + **12 lưỡi tinh thể hàn chặt vào 12 đỉnh khối xoay đồng nhất** — **0% nhấp nháy, 0% mờ nhạt, 0% chắp vá**, kèm 2 vòng gió băng tách biệt và 14 mảnh quỹ đạo.
3. **Hiệu ứng Anime Sakuga Impact Frame `0.5s` (`500ms`) + Bay Lên Thi Triển Hie Skill 6 (`[R]` ICE AGE) + Dậm Chân Hie Skill 3 (`[C]`):**
   - Khi Mũi Khoan Băng `[R]` hoặc Gura `[R]` chạm đất: kích hoạt chuỗi **6 nhịp chớp Sakuga Impact trong đúng `0.5` giây** (Âm bản thật → Xám mực tương phản → Âm bản → Xám bạc lực nổ → Âm bản chớp cuối → Tan mượt) kèm **28 tia tốc độ manga** quanh viền màn hình (hard-cap `500ms` theo đồng hồ thực).
   - Hie `[R]` bay mượt lên `+6.5` block → giang tay thi triển Lãnh Địa từ trên cao → hạ cánh êm xuống đất.
   - Hie `[C]` bổ sung hoạt ảnh **dậm chân phải mạnh xuống đất** (`capsuleAnimTicks`), âm thanh dậm nặng và vòng băng ngay dưới gót chân.
4. **Nâng cấp lớn cho Trái Gura (`[V]` Twin Tsunamis & `[R]` Shima Yurashi + giữ `getCdBisento` trong `IGuraData`):**
   - **`[V]` Twin Tsunamis:** Khi đấm không khí 2 bên, cả 2 bên **nổ lớn (`FX_QUAKE_EXPLOSION`), nứt rãnh địa hình 16 block + hố chấn động + 16 block bay + phóng 2 sóng cánh quạt Kaishin-Plus** rồi mới tràn 2 bức tường sóng thần vào va chạm!
   - **`[R]` Shima Yurashi:** Dựng **12 Phiến Đá Địa Tầng khổng lồ đặc khối (`TectonicSlabEntity`)** xé khỏi mặt đất quanh 22 block + 2 tấm kính khổng lồ hai bên + xuyên vỡ 3 tầng kính khi lao xuống + **0.5s Sakuga Impact Strobe** + hố thiên thạch `R=24, D=14` + **48 khối Block thật bay lên trời**.
5. **Sửa triệt để `EpicFightCompat.java` cho Epic Fight 20.14.17:**
   - Tách riêng từng `try/catch` cho `EpicFightCapabilities`, `PlayerPatch`, battle-mode (`isEpicFightMode()` / `isBattleMode()` / `getPlayerMode()`), `getAnimator()`, `AssetAccessor`/`AnimationAccessor`, `Animations` và `playAnimation`.
   - Khớp trực tiếp `AnimationManager$AnimationAccessorImpl` với `Animator.playAnimation(..., float)` trên `Animator`/`ClientAnimator` + log SLF4J chi tiết không nuốt lỗi.
