# Yonko Devil Fruits v5.2.0 — Visual Polish & Epic Fight 20.14.17 Diagnostics (Magu · Gura · Hie — Forge 1.20.1)

Bản nâng cấp **v5.2.0** khắc phục dứt điểm lỗi trắng màn hình ở hiệu ứng Âm Bản, làm lại sóng chấn động Gura 3D, nâng cấp núi lửa/nham thạch Punk Hazard `[R]` cho Magu, dựng lại Quả Cầu Băng 5 giai đoạn / 6 lớp chuẩn tham khảo cho Hie, và bổ sung đầy đủ SLF4J diagnostics + tương thích `AssetAccessor<StaticAnimation>` / `StaticAnimation` cho **Epic Fight 20.14.17**.

## Những nâng cấp & sửa lỗi chính ở v5.2.0
1. **Sửa dứt điểm lỗi trắng xóa màn hình của hiệu ứng Âm Bản (`0.2s`):**
   - Sửa lỗi `negativeFrameTicks` chưa được giảm trong `MaguClientVfxState.tick()` + thêm chốt an toàn wall-clock `200ms` (`negativeFrameEndMs`) nên tuyệt đối không bao giờ bị kẹt.
   - Đổi sang vẽ trực tiếp bằng `Tesselator` + `BufferBuilder` + `RenderSystem.blendFuncSeparate(ONE_MINUS_DST_COLOR, ZERO, ZERO, ONE)` (không dùng `gg.fill` vì `RenderType.gui()` tự ghi đè blendFunc thành khối trắng đặc).
2. **Làm lại hiệu ứng Sóng Xung Kích Trái Gura (`renderLayeredQuakeExplosion`):**
   - Bỏ hẳn các tấm sticker xoay phẳng giả tạo; thay bằng **Vòm Áp Suất Chấn Động Bán Cầu 3D (`renderSeismicPressureDome`)** + **2 vòng chân không đồng tâm 3D** + **20 mảnh lăng kính pha lê 3D có bề dày thật** + bụi áp suất dịu.
3. **Nâng cấp đồ họa Ultimate `[R]` Punk Hazard của Trái Magu:**
   - **8 Ngọn Núi Lửa 3D (`baseR=4.2, height=11.5`)** 3 tầng đá Bazan-Obsidian đặc khối + 8 dòng sông dung nham chảy dọc sườn + đài phun nham thạch và 3 tầng mây tro núi lửa cuộn trên miệng núi.
   - Cột dung nham (`renderVolcanicPillar`) có lõi đặc nóng chảy + 4 dải vỏ bazan xoắn ốc + tán tro đen; Pha hút (`renderDomainPullVortex`) thêm 3 vòng xoáy dung nham + 20 khối bazan/magma hút xoáy + 14 tia Haki 2-Pass.
4. **Làm lại Quả Cầu Băng `[V]` của Trái Hie (5 Giai Đoạn · 6 Lớp chuẩn tham khảo):**
   - Sinh mới texture **`ice_sphere_facet.png` (256×256)** mặt cắt pha lê sắc cạnh trong suốt có viền sáng trắng.
   - 6 lớp thật: Lõi năng lượng sao băng chiếu xuyên từ bên trong → Mạng ánh sáng nội xoay → Lớp vỏ băng pha lê đa giác trong suốt (`entityTranslucent`) → 14 khối gai băng nhọn & 16 mảnh pha lê bay quỹ đạo → 3 vòng xoáy năng lượng đa trục → Sương tuyết & bông tuyết nền dưới chân.
5. **Nâng cấp `EpicFightCompat.java` cho Epic Fight 20.14.17:**
   - Thay toàn bộ `catch (Throwable ignored)` bằng `LOGGER.warn("[YonkoFruits][EpicFight] ...", t)`.
   - In rõ bảng tóm tắt lúc `init()` (`loaded`, `playerPatchFound`, `ANIM_CACHE.size()`, kiểu phần tử mẫu, và chữ ký chính xác của cả `playAnimation(AssetAccessor, float)` lẫn `playAnimation(StaticAnimation, float)`).
   - Tự động gọi `AssetAccessor.get()` nếu runtime chỉ có overload `StaticAnimation`, hỗ trợ quét trễ nếu `Animations` load sau `FMLClientSetupEvent`, và log 1 dòng cảnh báo có rate-limit `5s` khi thiếu animation hoặc gọi lỗi.
