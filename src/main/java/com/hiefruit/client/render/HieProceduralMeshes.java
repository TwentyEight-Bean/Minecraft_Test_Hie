package com.hiefruit.client.render;

import com.hiefruit.HieFruitMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Hie Hie no Mi v2.0 — Thu vien Custom 3D VFX dang cap Do Doc (Sanh ngang Magu & Gura):
 *  - Lang Mo Bang 5 Lop Day Dac (renderMultiLayerIcePrison): Be chan + khoi bat giac + 7 gai bang nghieng chong cheo + vuong mien + vet ran!
 *  - Cum Tru Bang 4 Manh (renderGlacierSpireCluster): Tru chinh + 3 manh phu nghieng goc + vong suong chan!
 *  - Vong Hao Quang Thuong Bang sau vai (renderFloatingPartisanHalo) cho loat ban 3.2-4.0s [Z]!
 *  - Tri Bang 3D Khong Lo (renderColossalPheasantBird): Canh 2 tang long pha le + 5 dai duoi!
 *  - Cau Bang Supernova 12 Gai moc dan (renderIceBallSupernova)!
 *  - Logia Xoay Bao Tuyet + 2 Luoi Truot Bang + Vay Bang 3D ([F] Glacial Flash-Skate)!
 *  - Lanh Dia Ky Bang Ha 36 Block (renderIceAgeDomainFloor + renderAbsoluteCollapseVortex + renderGlacierPillar)!
 */
public final class HieProceduralMeshes {
    public static final ResourceLocation WHITE_TEX =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/misc/white.png");
    public static final ResourceLocation TEX_ICE_CRYSTAL =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/ice_crystal.png");
    public static final ResourceLocation TEX_DEEP_CORE =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/ice_deep_core.png");
    public static final ResourceLocation TEX_BLIZZARD =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/ice_blizzard_vortex.png");
    public static final ResourceLocation TEX_ICE_RIME =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/ice_ground_rime.png");
    public static final ResourceLocation TEX_EROSION_4X4 =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/ice_erosion_4x4.png");
    public static final ResourceLocation TEX_SLASH_4X4 =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/ice_slash_4x4.png");
    public static final ResourceLocation TEX_HAKI_GLOW =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/haki_frost_glow.png");

    private static final float FLIPBOOK_PX = 256.0F;
    private static final int FLIPBOOK_GRID = 4;

    private HieProceduralMeshes() {}

    public static VertexConsumer solidCutout(MultiBufferSource src) {
        return src.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
    }

    public static VertexConsumer deepSolid(MultiBufferSource src) {
        return src.getBuffer(RenderType.entityCutoutNoCull(TEX_DEEP_CORE));
    }

    public static VertexConsumer trans(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.entityTranslucent(tex));
    }

    public static VertexConsumer glow(MultiBufferSource src, ResourceLocation tex) {
        return src.getBuffer(RenderType.eyes(tex));
    }

    public static void orientPoseAlong(PoseStack ps, Vec3 dir) {
        if (dir.lengthSqr() < 1e-6) return;
        Vec3 n = dir.normalize();
        Vector3f target = new Vector3f((float) n.x, (float) n.y, (float) n.z);
        if (target.z < -0.999F) {
            ps.mulPose(Axis.YP.rotationDegrees(180.0F));
        } else {
            ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), target));
        }
    }

    // -------------------------------------------------------------------------
    // 1. MULTI-LAYER SCULPTED GLACIAL TOMB (5 LOP BANG DAY CHONG CHEO — [C] & [R]!)
    // -------------------------------------------------------------------------
    public static void renderMultiLayerIcePrison(PoseStack ps, MultiBufferSource buffers,
                                                 float width, float height, int seed,
                                                 float progress, float timeTicks) {
        float pop = progress < 0.08F ? (progress / 0.08F) : 1.0F;
        float h = height * pop;
        float r = width * 0.56F;
        if (h <= 0.15F) return;

        Random rand = new Random(seed * 7919L + 31L);
        VertexConsumer deepCore = deepSolid(buffers);
        VertexConsumer crystalVc = trans(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer rimeVc = trans(buffers, TEX_ICE_RIME);
        VertexConsumer rimGlow = glow(buffers, WHITE_TEX);

        // LOP 1: BE CHAN BANG LOE RONG BAM CHAT MAT DAT (Ground Anchor Pedestal + Frost Rime!)
        ps.pushPose();
        renderOctaBlock(ps, deepCore, r * 1.48F, r * 1.05F, h * 0.24F, 0.85F, 0.94F, 1.0F, 1.0F);
        renderOctaBlock(ps, crystalVc, r * 1.62F, r * 1.15F, h * 0.28F, 0.76F, 0.96F, 1.0F, 0.68F);
        // Vong suong bang lan sat mat dat quanh chan mo
        ps.translate(0, 0.06F, 0);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        float fr = r * 2.15F;
        emitDoubleQuad(rimeVc, ps.last().pose(), ps.last().normal(),
                -fr, -fr, 0, fr, -fr, 0, fr, fr, 0, -fr, fr, 0, 0, 0, 1, 1, 0.82F, 0.97F, 1.0F, 0.88F);
        ps.popPose();

        // LOP 2: KHOI BAT GIAC BANG DAY OM TRON CO THE (Translucent 0.56 -> van thay ro mob dong bang ben trong!)
        ps.pushPose();
        renderOctaBlock(ps, crystalVc, r * 1.08F, r * 0.88F, h * 0.96F, 0.72F, 0.95F, 1.0F, 0.56F);
        // 8 song canh xanh navy dam vat sau doc theo 8 goc tru tao do day khoi cuc net!
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < 8; i++) {
            float a = (float) (2.0 * Math.PI * i / 8.0);
            float c = Mth.cos(a), s = Mth.sin(a);
            float rx = -s * 0.085F, rz = c * 0.085F;
            float rBot = r * 1.08F, rTop = r * 0.88F;
            float topJ = h * (0.90F + (i % 2) * 0.16F);
            emitDoubleQuad(deepCore, m, nMat,
                    c * rBot - rx, 0, s * rBot - rz, c * rBot + rx, 0, s * rBot + rz,
                    c * rTop + rx, topJ, s * rTop + rz, c * rTop - rx, topJ, s * rTop - rz,
                    0, 0, 1, 1, 0.80F, 0.92F, 1.0F, 1.0F);
        }
        ps.popPose();

        // LOP 3: 7 GAI BANG PHA LE NGHIENG CHONG CHEO XUNG QUANH THAN & VAI (Dày & Cầu Kỳ Chuẩn Aokiji!)
        for (int i = 0; i < 7; i++) {
            float ang = (float) (2.0 * Math.PI * i / 7.0) + (rand.nextFloat() - 0.5F) * 0.35F;
            float yBase = h * (0.08F + (i % 3) * 0.24F);
            float spH = h * (0.45F + rand.nextFloat() * 0.38F);
            float spR = r * (0.34F + rand.nextFloat() * 0.20F);
            float tilt = 28.0F + rand.nextFloat() * 26.0F;

            ps.pushPose();
            ps.translate(Mth.cos(ang) * r * 0.65F, yBase, Mth.sin(ang) * r * 0.65F);
            ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(-ang) + 90.0F));
            ps.mulPose(Axis.XP.rotationDegrees(tilt));
            renderHexPyramid(ps, deepCore, spH * 0.88F, spR * 0.64F, 0.78F, 0.90F, 1.0F, 1.0F);
            renderHexPyramid(ps, crystalVc, spH, spR, 0.78F, 0.96F, 1.0F, 0.76F);
            renderHexPyramid(ps, rimGlow, spH * 1.03F, spR * 1.02F, 0.92F, 0.99F, 1.0F, 0.22F);
            ps.popPose();
        }

        // LOP 4: VUONG MIEN PHA LE NHON TREN DINH (3 dinh nhon lech nhau chong phang dau!)
        for (int k = 0; k < 3; k++) {
            float a = (float) (2.0 * Math.PI * k / 3.0) + 0.4F;
            ps.pushPose();
            ps.translate(Mth.cos(a) * r * 0.32F, h * 0.78F, Mth.sin(a) * r * 0.32F);
            ps.mulPose(Axis.YP.rotationDegrees(k * 120.0F));
            ps.mulPose(Axis.XP.rotationDegrees(10.0F + k * 6.0F));
            renderHexPyramid(ps, deepCore, h * 0.36F, r * 0.34F, 0.82F, 0.94F, 1.0F, 1.0F);
            renderHexPyramid(ps, crystalVc, h * 0.44F, r * 0.44F, 0.88F, 0.98F, 1.0F, 0.72F);
            ps.popPose();
        }

        // LOP 5: VET RAN CANG TANG DAN KHI SAP HET GIO / SAN SANG COMBO VO BANG!
        if (progress > 0.30F) {
            float crA = Mth.clamp((progress - 0.30F) / 0.50F, 0.0F, 1.0F) * 0.75F;
            float pulse = 1.0F + 0.04F * Mth.sin(timeTicks * 1.4F);
            ps.pushPose();
            ps.scale(pulse, 1.0F, pulse);
            renderOctaBlock(ps, glow(buffers, TEX_DEEP_CORE), r * 1.12F, r * 0.92F, h * 0.95F, 0.85F, 0.98F, 1.0F, crA * 0.55F);
            ps.popPose();
        }
    }

    private static void renderOctaBlock(PoseStack ps, VertexConsumer vc, float rBot, float rTop, float h,
                                        float cr, float cg, float cb, float alpha) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int sides = 8;
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (2.0 * Math.PI * i / sides);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / sides);
            float sh = (i % 2 == 0) ? 1.0F : 0.76F;
            emitDoubleQuad(vc, m, nMat,
                    Mth.cos(a0) * rBot, 0, Mth.sin(a0) * rBot,
                    Mth.cos(a1) * rBot, 0, Mth.sin(a1) * rBot,
                    Mth.cos(a1) * rTop, h, Mth.sin(a1) * rTop,
                    Mth.cos(a0) * rTop, h, Mth.sin(a0) * rTop,
                    0, 0, 1, 1, cr * sh, cg * sh, cb * sh, alpha);
        }
    }

    // -------------------------------------------------------------------------
    // 2. SCULPTED 4-SHARD GLACIER SPIRE CLUSTER (Thay the 1 hinh non don dieu!)
    // -------------------------------------------------------------------------
    public static void renderGlacierSpireCluster(PoseStack ps, MultiBufferSource buffers,
                                                 float height, float baseRadius, float yawDeg, float pitchDeg,
                                                 int seed, float progress) {
        float grow = progress < 0.10F ? (progress / 0.10F) : (progress > 0.84F ? (1.0F - progress) / 0.16F : 1.0F);
        float h = height * grow;
        float r = baseRadius * (0.75F + 0.25F * grow);
        if (h <= 0.2F) return;

        Random rand = new Random(seed * 31337L + 13L);
        VertexConsumer deepCore = deepSolid(buffers);
        VertexConsumer crystalVc = trans(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer rimGlow = glow(buffers, TEX_ICE_CRYSTAL);

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(yawDeg));

        // 1) Tru pha le chinh (Loi sapphire dam + vo tinh the trong + canh phan sang)
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        renderHexPyramid(ps, deepCore, h * 0.90F, r * 0.65F, 0.82F, 0.92F, 1.0F, 1.0F);
        renderHexPyramid(ps, crystalVc, h, r, 0.75F, 0.96F, 1.00F, 0.78F);
        renderHexPyramid(ps, rimGlow, h * 1.02F, r * 1.03F, 0.90F, 0.99F, 1.00F, 0.26F);
        ps.popPose();

        // 2) 3 Manh pha le phu chong cheo quanh goc tru (tao khoi nui bang ghenh tu nhien!)
        for (int i = 0; i < 3; i++) {
            float a = (float) (2.0 * Math.PI * i / 3.0) + rand.nextFloat() * 0.7F;
            float sh = h * (0.42F + rand.nextFloat() * 0.30F);
            float sr = r * (0.50F + rand.nextFloat() * 0.22F);
            float sp = 22.0F + rand.nextFloat() * 24.0F;
            ps.pushPose();
            ps.translate(Mth.cos(a) * r * 0.55F, 0, Mth.sin(a) * r * 0.55F);
            ps.mulPose(Axis.YP.rotationDegrees(i * 120.0F + rand.nextFloat() * 35.0F));
            ps.mulPose(Axis.XP.rotationDegrees(sp));
            renderHexPyramid(ps, deepCore, sh * 0.88F, sr * 0.64F, 0.78F, 0.90F, 1.0F, 1.0F);
            renderHexPyramid(ps, crystalVc, sh, sr, 0.80F, 0.96F, 1.0F, 0.76F);
            ps.popPose();
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 3. FLOATING PARTISAN SPEAR HALO BEHIND KUZAN ([Z] 3.2s..4.0s Barrage!)
    // -------------------------------------------------------------------------
    public static void renderFloatingPartisanHalo(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 eyePos, Vec3 lookDir, int visibleSpears,
                                                  boolean overcharged, float timeTicks) {
        Vec3 fwd = lookDir.lengthSqr() < 1e-5 ? new Vec3(0, 0, 1) : lookDir.normalize();
        Vec3 rawR = fwd.cross(new Vec3(0, 1, 0));
        Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
        int count = Math.min(7, Math.max(1, visibleSpears));

        for (int i = 0; i < count; i++) {
            double frac = (count == 1) ? 0.0 : ((i / (double) (count - 1)) * 2.0 - 1.0); // -1..+1
            double angle = frac * 1.15;
            double sideOff = Math.sin(angle) * 2.15;
            double upOff = 0.35 + Math.cos(angle) * 1.15 + Math.sin(timeTicks * 0.35 + i) * 0.09;
            Vec3 sp = eyePos.add(right.scale(sideOff)).add(0, upOff, 0).subtract(fwd.scale(0.45));

            ps.pushPose();
            ps.translate(sp.x, sp.y, sp.z);
            orientPoseAlong(ps, fwd);
            renderIcePartisanSpear(ps, buffers, overcharged ? 1.15F : 0.92F, overcharged);
            ps.popPose();
        }
    }

    public static void renderIcePartisanSpear(PoseStack ps, MultiBufferSource buffers, float scale, boolean heavy) {
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.translate(0, -1.35F * scale, 0);
        VertexConsumer deepCore = deepSolid(buffers);
        VertexConsumer crystalVc = trans(buffers, TEX_ICE_CRYSTAL);

        renderHexPyramid(ps, deepCore, 2.55F * scale, (heavy ? 0.24F : 0.16F) * scale, 0.82F, 0.94F, 1.0F, 1.0F);
        renderHexPyramid(ps, crystalVc, 2.85F * scale, (heavy ? 0.34F : 0.24F) * scale, 0.80F, 0.96F, 1.0F, 0.84F);
        if (heavy) {
            renderHexPyramid(ps, glow(buffers, TEX_ICE_CRYSTAL), 2.95F * scale, 0.38F * scale, 0.92F, 0.99F, 1.0F, 0.36F);
        }
        ps.translate(0, 1.15F * scale, 0);
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees(s * 54.0F));
            renderHexPyramid(ps, crystalVc, (heavy ? 1.15F : 0.78F) * scale, (heavy ? 0.22F : 0.14F) * scale, 0.90F, 0.99F, 1.0F, 0.86F);
            ps.popPose();
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 4. COLOSSAL 3.8F ICE PHEASANT BIRD ([X] Pheasant Beak) & 6.2F ICE BALL SUPERNOVA ([V])
    // -------------------------------------------------------------------------
    public static void renderColossalPheasantBird(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks) {
        float flap = Mth.sin(timeTicks * 0.55F) * 16.0F;
        VertexConsumer deepCore = deepSolid(buffers);
        VertexConsumer iceBody = trans(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer rimGlow = glow(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer blizzard = glow(buffers, TEX_BLIZZARD);

        ps.pushPose();
        // 1) Than & Mo chim khong lo
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.translate(0, -1.2F * scale, 0);
        renderHexPyramid(ps, deepCore, 3.1F * scale, 0.50F * scale, 0.84F, 0.94F, 1.0F, 1.0F);
        renderHexPyramid(ps, iceBody, 3.55F * scale, 0.68F * scale, 0.80F, 0.97F, 1.00F, 0.80F);
        renderHexPyramid(ps, rimGlow, 3.65F * scale, 0.72F * scale, 0.94F, 0.99F, 1.00F, 0.30F);
        ps.popPose();

        // Mao dau chim pha le 3 gai vuot ra sau
        for (int c = -1; c <= 1; c++) {
            ps.pushPose();
            ps.translate(c * 0.14F * scale, 0.38F * scale, 1.15F * scale);
            ps.mulPose(Axis.XP.rotationDegrees(-62.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(c * 16.0F));
            renderHexPyramid(ps, iceBody, 0.95F * scale, 0.14F * scale, 0.92F, 0.99F, 1.0F, 0.88F);
            ps.popPose();
        }

        // 2) Doi canh 2 tang long pha le sai rong (~10 block sai canh!)
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.38F * scale, 0.12F * scale, 0.32F * scale);
            ps.mulPose(Axis.ZP.rotationDegrees(s * (76.0F + flap)));
            ps.mulPose(Axis.XP.rotationDegrees(-18.0F));
            renderHexPyramid(ps, deepCore, 2.5F * scale, 0.36F * scale, 0.82F, 0.92F, 1.0F, 1.0F);
            renderHexPyramid(ps, iceBody, 2.95F * scale, 0.50F * scale, 0.80F, 0.97F, 1.00F, 0.82F);
            // 3 long canh pha le xoè ra phia sau
            for (int f = 0; f < 3; f++) {
                ps.pushPose();
                ps.translate(0, (1.0F + f * 0.55F) * scale, -(0.22F + f * 0.15F) * scale);
                ps.mulPose(Axis.XP.rotationDegrees(-34.0F - f * 8.0F));
                renderHexPyramid(ps, iceBody, (1.85F - f * 0.25F) * scale, 0.24F * scale, 0.90F, 0.99F, 1.0F, 0.78F);
                ps.popPose();
            }
            ps.popPose();
        }

        // 3) 5 Dai long duoi Tri Bang vuot dai & lượn sóng
        for (int k = -2; k <= 2; k++) {
            ps.pushPose();
            ps.translate(k * 0.22F * scale, -0.05F * scale, -0.90F * scale);
            ps.mulPose(Axis.XP.rotationDegrees(-92.0F + Mth.sin(timeTicks * 0.45F + k) * 5.5F));
            ps.mulPose(Axis.ZP.rotationDegrees(k * 10.0F));
            float len = (3.4F - Math.abs(k) * 0.48F) * scale;
            renderHexPyramid(ps, (k == 0) ? blizzard : iceBody, len, 0.22F * scale, 0.84F, 0.98F, 1.00F, 0.82F);
            ps.popPose();
        }
        ps.popPose();
    }

    public static void renderIceBallSupernova(PoseStack ps, MultiBufferSource buffers, float radius, float progress, float timeTicks) {
        float grow = progress < 0.14F ? (progress / 0.14F) : 1.0F;
        float r = radius * grow;
        float jitter = progress > 0.50F ? Mth.sin(timeTicks * 4.5F) * 0.08F * (progress - 0.50F) : 0.0F;
        VertexConsumer deepCore = deepSolid(buffers);
        VertexConsumer iceVc = trans(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer glowVc = glow(buffers, TEX_DEEP_CORE);

        ps.pushPose();
        ps.translate(jitter, -jitter * 0.5F, 0);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 1.6F));

        // Khoi da dien kep (lop trong sapphire dam + lop ngoai pha le trong)
        renderHexPyramid(ps, deepCore, r * 0.82F, r * 0.72F, 0.82F, 0.92F, 1.0F, 1.0F);
        renderHexPyramid(ps, iceVc, r * 1.12F, r, 0.74F, 0.95F, 1.0F, 0.72F);
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(180.0F));
        renderHexPyramid(ps, deepCore, r * 0.82F, r * 0.72F, 0.82F, 0.92F, 1.0F, 1.0F);
        renderHexPyramid(ps, iceVc, r * 1.12F, r, 0.74F, 0.95F, 1.0F, 0.72F);
        ps.popPose();

        // 12 Gai bang nhon moc dan ra tu be mat qua cau theo thoi gian tich ap!
        float spineScale = 0.25F + progress * 0.95F;
        for (int i = 0; i < 12; i++) {
            float yaw = i * 30.0F;
            float pitch = (i % 3 - 1) * 42.0F + 90.0F;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            ps.translate(0, r * 0.65F, 0);
            renderHexPyramid(ps, iceVc, r * 0.68F * spineScale, r * 0.22F, 0.88F, 0.98F, 1.0F, 0.80F);
            ps.popPose();
        }

        if (progress > 0.42F) {
            float ga = ((progress - 0.42F) / 0.58F) * 0.65F;
            renderHexPyramid(ps, glowVc, r * 1.16F, r * 1.05F, 0.95F, 1.0F, 1.0F, ga);
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 5. [F] GLACIAL FLASH-SKATE LOGIA VORTEX & CRYSTAL FIN TRAIL!
    // -------------------------------------------------------------------------
    public static void renderGlacialSkateVortex(PoseStack ps, MultiBufferSource buffers, float timeTicks, float playerYaw) {
        float scroll = -(timeTicks * 0.16F) % 1.0F;
        ps.pushPose();
        // 1) Xoay bao tuyet Logia thay the phan chan duoi (tu 0.0 -> 0.95 block)
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 18.0F));
        renderScrollingCylinderY(ps, deepSolid(buffers), 0.02F, 0.88F, 0.16F, 0.38F, 10, 0.85F, 0.94F, 1.0F, 1.0F, scroll, 1.2F);
        renderScrollingCylinderY(ps, glow(buffers, TEX_BLIZZARD), 0.0F, 1.05F, 0.35F, 0.78F, 14, 0.76F, 0.96F, 1.0F, 0.78F, scroll * 1.5F, 1.5F);
        ps.popPose();

        // 2) Cap Luoi Truot Bang 3D sac ben duoi 2 ban chan (xoay theo huong luot!)
        ps.mulPose(Axis.YP.rotationDegrees(-playerYaw));
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.32F, 0.06F, 0.15F);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), 1.25F, 0.11F, 0.90F, 0.99F, 1.0F, 0.90F);
            ps.popPose();
        }
        ps.popPose();
    }

    public static void renderSkateFinTrail(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float scale, float progress, float yawDeg) {
        float grow = progress < 0.15F ? (progress / 0.15F) : (1.0F - progress) / 0.85F;
        if (grow <= 0.05F) return;
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.85F, 0, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(s * 24.0F));
            ps.mulPose(Axis.XP.rotationDegrees(-25.0F));
            renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), scale * grow, 0.28F, 0.82F, 0.97F, 1.0F, 0.78F * grow);
            ps.popPose();
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 6. [R] ICE AGE — 36-BLOCK ETERNAL GLACIAL DOMAIN FLOOR + COLLAPSE VORTEX + GLACIER PILLAR!
    // -------------------------------------------------------------------------
    public static void renderIceAgeDomainFloor(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 center, float radius, float timeTicks) {
        float scroll = (timeTicks * 0.025F) % 1.0F;
        ps.pushPose();
        ps.translate(center.x, center.y + 0.08, center.z);

        // 1) Vanh dai bao tuyet xoay quang 36 block (cao 10 block -> cam giac bi NHOT TRONG LANH DIA!)
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 1.2F));
        renderScrollingCylinderY(ps, trans(buffers, TEX_BLIZZARD), 0.0F, 10.5F, radius, radius * 1.04F, 36,
                0.76F, 0.95F, 1.0F, 0.42F, -scroll * 2.5F, 2.0F);
        renderScrollingCylinderY(ps, glow(buffers, TEX_BLIZZARD), 0.0F, 4.5F, radius * 0.98F, radius, 36,
                0.88F, 0.98F, 1.0F, 0.34F, scroll * 3.0F, 1.2F);
        ps.popPose();

        // 2) 2 Vong luoi liem bang xoay cham tren mat dat bao hieu ranh gioi 36b
        renderGroundFrostCrescent(ps, buffers, Vec3.ZERO, radius, 0.45F, timeTicks * 1.5F);
        renderGroundFrostCrescent(ps, buffers, new Vec3(0, 0.05, 0), radius, 0.45F, timeTicks * 1.5F + 180.0F);
        ps.popPose();
    }

    public static void renderAbsoluteCollapseVortex(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 center, float progress, float timeTicks) {
        float scroll = -(timeTicks * 0.22F) % 1.0F;
        float radius = Mth.lerp(progress, 24.0F, 3.5F);
        ps.pushPose();
        ps.translate(center.x, center.y, center.z);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 12.0F));
        renderScrollingCylinderY(ps, glow(buffers, TEX_BLIZZARD), 0.0F, 26.0F, radius * 0.45F, radius, 24,
                0.84F, 0.97F, 1.0F, 0.72F, scroll, 2.2F);
        // Dai tru bang khong lo hinh thanh tren troi ha xuong tam!
        ps.translate(0, Mth.lerp(progress, 20.0F, 0.5F), 0);
        ps.mulPose(Axis.XP.rotationDegrees(180.0F));
        renderHexPyramid(ps, deepSolid(buffers), 14.0F, 3.2F, 0.84F, 0.95F, 1.0F, 1.0F);
        renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), 15.5F, 4.0F, 0.80F, 0.97F, 1.0F, 0.78F);
        ps.popPose();
    }

    public static void renderGlacierPillar(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float radius, float progress, float timeTicks) {
        float rise = progress < 0.14F ? (progress / 0.14F) : 1.0F;
        float fade = progress > 0.68F ? Mth.clamp((1.0F - progress) / 0.32F, 0.0F, 1.0F) : 1.0F;
        float h = (radius * 4.2F) * rise;
        float scroll = -(timeTicks * 0.16F) % 1.0F;

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 9.0F));
        renderScrollingCylinderY(ps, deepSolid(buffers), 0.0F, h * 0.92F, radius * 0.42F, radius * 0.28F, 12,
                0.85F, 0.95F, 1.0F, fade, scroll, 2.0F);
        renderScrollingCylinderY(ps, glow(buffers, TEX_BLIZZARD), 0.0F, h, radius * 0.95F, radius * 1.18F, 18,
                0.84F, 0.97F, 1.0F, fade * 0.78F, scroll * 1.6F, 2.4F);
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 7. FLIPBOOKS (4x4 EROSION & 4x4 SLASH), CRESCENT, 2-PASS HAKI & SHATTER
    // -------------------------------------------------------------------------
    public static void renderFlipbookErosionCloud(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 center, float scale, float progress, long seed) {
        int frameIdx = Math.min(15, Math.max(0, (int) Math.floor(progress * 15.99F)));
        if (frameIdx >= 15) return;

        float[] uv = flipbookUV(frameIdx, FLIPBOOK_GRID, FLIPBOOK_GRID, FLIPBOOK_PX, FLIPBOOK_PX);
        VertexConsumer vc = trans(buffers, TEX_EROSION_4X4);
        Random rand = new Random(seed);

        for (int i = 0; i < 3; i++) {
            float yaw = i * 60.0F + rand.nextFloat() * 25.0F;
            float pitch = (rand.nextFloat() - 0.5F) * 28.0F;
            float rise = progress * (0.50F + i * 0.25F);
            float hs = scale * (0.48F + i * 0.09F) * (0.80F + progress * 0.36F);

            ps.pushPose();
            ps.translate(center.x + (rand.nextFloat() - 0.5F) * 0.4F, center.y + rise, center.z + (rand.nextFloat() - 0.5F) * 0.4F);
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            emitDoubleQuad(vc, ps.last().pose(), ps.last().normal(),
                    -hs, -hs, 0, hs, -hs, 0, hs, hs, 0, -hs, hs, 0,
                    uv[0], uv[2], uv[1], uv[3], 1.0F, 1.0F, 1.0F, 0.92F);
            ps.popPose();
        }
    }

    public static void renderFlipbookIceSlash(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 pos, float scale, float progress, float yawDeg) {
        int frameIdx = Math.min(15, Math.max(0, (int) Math.floor(progress * 15.99F)));
        if (frameIdx >= 15) return;

        float[] uv = flipbookUV(frameIdx, FLIPBOOK_GRID, FLIPBOOK_GRID, FLIPBOOK_PX, FLIPBOOK_PX);
        VertexConsumer slashVc = trans(buffers, TEX_SLASH_4X4);
        VertexConsumer edgeGlow = glow(buffers, TEX_SLASH_4X4);

        float rOuter = scale * (0.65F + progress * 0.26F);
        float rInner = rOuter * 0.46F;
        int segs = 12;
        float arcSpan = (float) Math.toRadians(145.0);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(16.0F * (yawDeg >= 0 ? 1.0F : -1.0F)));

        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs, f1 = (i + 1) / (float) segs;
            float a0 = -arcSpan * 0.5F + f0 * arcSpan, a1 = -arcSpan * 0.5F + f1 * arcSpan;
            float u0 = Mth.lerp(f0, uv[0], uv[1]), u1 = Mth.lerp(f1, uv[0], uv[1]);

            emitDoubleQuad(slashVc, m, nMat, Mth.sin(a0) * rInner, 0, Mth.cos(a0) * rInner,
                    Mth.sin(a1) * rInner, 0, Mth.cos(a1) * rInner,
                    Mth.sin(a1) * rOuter, 0.10F, Mth.cos(a1) * rOuter,
                    Mth.sin(a0) * rOuter, 0.10F, Mth.cos(a0) * rOuter,
                    u0, uv[2], u1, uv[3], 1.0F, 1.0F, 1.0F, 0.96F);
            emitDoubleQuad(edgeGlow, m, nMat, Mth.sin(a0) * rInner, 0.04F, Mth.cos(a0) * rInner,
                    Mth.sin(a1) * rInner, 0.04F, Mth.cos(a1) * rInner,
                    Mth.sin(a1) * rOuter, 0.14F, Mth.cos(a1) * rOuter,
                    Mth.sin(a0) * rOuter, 0.14F, Mth.cos(a0) * rOuter,
                    u0, uv[2], u1, uv[3], 0.72F, 0.95F, 1.0F, 0.45F);
        }
        ps.popPose();
    }

    public static void renderGroundFrostCrescent(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 pos, float maxRadius, float progress, float yawDeg) {
        float fade = progress > 0.68F ? Mth.clamp((1.0F - progress) / 0.32F, 0.0F, 1.0F) : 1.0F;
        float rOuter = maxRadius * (0.28F + 0.72F * Mth.sin(Math.min(1.0F, progress * 1.4F) * (float) (Math.PI * 0.5)));
        float rInner = rOuter * 0.58F;

        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.06, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));

        VertexConsumer rimeVc = trans(buffers, TEX_ICE_RIME);
        VertexConsumer rimGlow = glow(buffers, TEX_ICE_RIME);
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 24;
        float span = (float) Math.toRadians(255.0);
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs, f1 = (i + 1) / (float) segs;
            float a0 = -span * 0.5F + f0 * span, a1 = -span * 0.5F + f1 * span;
            float taper0 = Mth.sin(f0 * (float) Math.PI), taper1 = Mth.sin(f1 * (float) Math.PI);
            float ri0 = Mth.lerp(taper0, rOuter, rInner), ri1 = Mth.lerp(taper1, rOuter, rInner);

            emitDoubleQuad(rimeVc, m, nMat, Mth.sin(a0) * ri0, 0, Mth.cos(a0) * ri0,
                    Mth.sin(a1) * ri1, 0, Mth.cos(a1) * ri1,
                    Mth.sin(a1) * rOuter, 0.16F, Mth.cos(a1) * rOuter,
                    Mth.sin(a0) * rOuter, 0.16F, Mth.cos(a0) * rOuter,
                    f0 * 3, 0, f1 * 3, 1, 0.78F, 0.96F, 1.0F, fade * 0.88F);
            emitDoubleQuad(rimGlow, m, nMat, Mth.sin(a0) * (rOuter * 0.84F), 0.09F, Mth.cos(a0) * (rOuter * 0.84F),
                    Mth.sin(a1) * (rOuter * 0.84F), 0.09F, Mth.cos(a1) * (rOuter * 0.84F),
                    Mth.sin(a1) * rOuter, 0.20F, Mth.cos(a1) * rOuter,
                    Mth.sin(a0) * rOuter, 0.20F, Mth.cos(a0) * rOuter,
                    f0 * 3, 0, f1 * 3, 1, 0.92F, 0.99F, 1.0F, fade * 0.48F);
        }
        ps.popPose();
    }

    public static void render2PassHakiFrostBurst(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 center, float radius, float progress, long seed) {
        float fade = progress > 0.65F ? Mth.clamp((1.0F - progress) / 0.35F, 0.0F, 1.0F) : 1.0F;
        float reach = radius * (0.25F + 0.75F * Mth.sin(Math.min(1.0F, progress * 2.0F) * (float) (Math.PI * 0.5)));
        VertexConsumer glowVc = glow(buffers, TEX_HAKI_GLOW);
        VertexConsumer inkBlack = solidCutout(buffers);
        Random rand = new Random(seed);

        if (progress < 0.20F) {
            float flashA = 1.0F - (progress / 0.20F);
            ps.pushPose();
            ps.translate(center.x, center.y, center.z);
            renderHexPyramid(ps, glow(buffers, WHITE_TEX), radius * 0.28F, radius * 0.22F, 0.92F, 0.99F, 1.0F, flashA * 0.85F);
            ps.popPose();
        }

        for (int b = 0; b < 26; b++) {
            double yaw = (Math.PI * 2.0 * b) / 26.0 + (rand.nextDouble() - 0.5) * 0.35;
            double pitch = (rand.nextDouble() - 0.35) * 0.95;
            Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
            Vec3 prev = center;
            int segs = 6;
            for (int s = 1; s <= segs; s++) {
                float f = s / (float) segs;
                Vec3 next = center.add(dir.scale(reach * f))
                        .add((rand.nextDouble() - 0.5) * 1.25 * f, (rand.nextDouble() - 0.5) * 1.0 * f, (rand.nextDouble() - 0.5) * 1.25 * f);
                float wGlow = (0.48F - f * 0.30F) * (0.6F + 0.4F * fade);
                float wInk = wGlow * 0.45F;
                renderTaperedBolt(ps, glowVc, prev, next, wGlow, wGlow * 0.72F, 1.0F, 0.08F, 0.32F, fade * 0.86F);
                if (fade > 0.18F) {
                    renderTaperedBolt(ps, inkBlack, prev, next, wInk, wInk * 0.72F, 0.015F, 0.02F, 0.035F, 1.0F);
                }
                prev = next;
            }
        }
    }

    public static void renderCrystalShatterBurst(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 center, float size, float progress, long seed) {
        VertexConsumer iceVc = trans(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer deepVc = deepSolid(buffers);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);

        for (int i = 0; i < 28; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.3) * Math.PI * 0.85;
            float spd = size * (0.38F + rand.nextFloat() * 0.75F);
            double x = center.x + Math.cos(yaw) * Math.cos(pitch) * spd * progress;
            double y = center.y + Math.sin(pitch) * spd * progress - progress * progress * 2.2;
            double z = center.z + Math.sin(yaw) * Math.cos(pitch) * spd * progress;
            float sh = (0.32F + rand.nextFloat() * 0.48F) * Math.min(2.2F, size * 0.22F);

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 380.0F + i * 41F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 290.0F + i * 29F));
            renderHexPyramid(ps, (i % 3 == 0) ? deepVc : iceVc, sh * 2.0F, sh * 0.56F,
                    0.82F, 0.96F, 1.0F, (i % 3 == 0) ? 1.0F : fade * 0.84F);
            ps.popPose();
        }
    }

    // -------------------------------------------------------------------------
    // LOW-LEVEL PRIMITIVES
    // -------------------------------------------------------------------------
    private static void renderHexPyramid(PoseStack ps, VertexConsumer vc, float h, float r,
                                         float cr, float cg, float cb, float alpha) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int sides = 6;
        float midH = h * 0.62F, midR = r * 0.72F;
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (2.0 * Math.PI * i / sides), a1 = (float) (2.0 * Math.PI * (i + 1) / sides);
            float shade = (i % 2 == 0) ? 1.0F : 0.74F;
            float x0b = Mth.cos(a0) * r, z0b = Mth.sin(a0) * r, x1b = Mth.cos(a1) * r, z1b = Mth.sin(a1) * r;
            float x0m = Mth.cos(a0) * midR, z0m = Mth.sin(a0) * midR, x1m = Mth.cos(a1) * midR, z1m = Mth.sin(a1) * midR;
            emitDoubleQuad(vc, m, nMat, x0b, 0, z0b, x1b, 0, z1b, x1m, midH, z1m, x0m, midH, z0m,
                    0, 0, 1, 1, cr * shade, cg * shade, cb * shade, alpha);
            emitDoubleQuad(vc, m, nMat, x0m, midH, z0m, x1m, midH, z1m, 0, h, 0, 0, h, 0,
                    0, 0, 1, 1, Math.min(1, cr * shade * 1.15F), Math.min(1, cg * shade * 1.10F), cb, alpha);
        }
    }

    public static void renderScrollingCylinderY(PoseStack ps, VertexConsumer vc, float y0, float y1,
                                                float r0, float r1, int segs,
                                                float r, float g, float b, float a, float vScroll, float vRepeat) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs), a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float u0 = (i / (float) segs) * 4.0F, u1 = ((i + 1) / (float) segs) * 4.0F;
            emitDoubleQuad(vc, m, nMat, c0 * r0, y0, s0 * r0, c1 * r0, y0, s1 * r0,
                    c1 * r1, y1, s1 * r1, c0 * r1, y1, s0 * r1,
                    u0, vScroll, u1, vScroll + vRepeat, r, g, b, a);
        }
    }

    public static float[] flipbookUV(int frameIdx, int cols, int rows, float sheetW, float sheetH) {
        int col = frameIdx % cols, row = frameIdx / cols;
        float iu = 0.5F / sheetW, iv = 0.5F / sheetH;
        return new float[]{(col / (float) cols) + iu, ((col + 1) / (float) cols) - iu,
                (row / (float) rows) + iv, ((row + 1) / (float) rows) - iv};
    }

    private static void renderTaperedBolt(PoseStack ps, VertexConsumer vc, Vec3 a, Vec3 b,
                                          float w0, float w1, float r, float g, float bl, float al) {
        Vec3 diff = b.subtract(a);
        if (diff.lengthSqr() < 1e-5) return;
        Vec3 dir = diff.normalize();
        Vec3 up = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 p1 = dir.cross(up).normalize(), p2 = dir.cross(p1).normalize();
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (Vec3 p : new Vec3[]{p1, p2}) {
            emitDoubleQuad(vc, m, nMat,
                    (float) (a.x - p.x * w0), (float) (a.y - p.y * w0), (float) (a.z - p.z * w0),
                    (float) (a.x + p.x * w0), (float) (a.y + p.y * w0), (float) (a.z + p.z * w0),
                    (float) (b.x + p.x * w1), (float) (b.y + p.y * w1), (float) (b.z + p.z * w1),
                    (float) (b.x - p.x * w1), (float) (b.y - p.y * w1), (float) (b.z - p.z * w1),
                    0, 0, 1, 1, r, g, bl, al);
        }
    }

    private static void emitDoubleQuad(VertexConsumer vc, Matrix4f m, Matrix3f nMat,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       float x2, float y2, float z2, float x3, float y3, float z3,
                                       float u0, float v0, float u1, float v1,
                                       float r, float g, float b, float a) {
        int l = LightTexture.FULL_BRIGHT;
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();

        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
    }
}
