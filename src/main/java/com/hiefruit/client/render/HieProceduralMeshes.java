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
 * Thu vien Custom 3D VFX chuan skill minecraft-stylized-vfx cho Hie Hie no Mi:
 *  - 3 nhom sac do ro rang: Core trang (#F4FDFF), Than bang xanh ngoc trong suot (#5CE1FF), Neo bong navy dam (#0A2E4D).
 *  - Lay mau Flipbook 4x4 buoc roi (stepped index) co half-texel inset (0.5 / 256) chong lem vien & frame 15 trong 0%.
 *  - Tach 2-Pass: entityCutoutNoCull cho loi den/navy dac + entityTranslucent cho bang/kinh + eyes cuc bo cho tia sang.
 *  - Khong song hinh ngoi sao, khong dia xoay phang, khong cau trang che tam nhin.
 */
public final class HieProceduralMeshes {
    public static final ResourceLocation WHITE_TEX =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/misc/white.png");
    public static final ResourceLocation TEX_ICE_CRYSTAL =
            new ResourceLocation(HieFruitMod.MOD_ID, "textures/vfx/ice_crystal.png");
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
    // 1. FLIPBOOK 4x4 NON-LOOPING EROSION CLOUD (Chuan Stylized Erosion!)
    //    Frame 0..14 xe lo & tach dao suong bang, Frame 15 = 0% phu (sach bong!)
    // -------------------------------------------------------------------------
    public static void renderFlipbookErosionCloud(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 center, float scale, float progress, long seed) {
        int frameIdx = Math.min(15, Math.max(0, (int) Math.floor(progress * 15.99F)));
        if (frameIdx >= 15) return; // Zero-coverage end gate!

        float[] uv = flipbookUV(frameIdx, FLIPBOOK_GRID, FLIPBOOK_GRID, FLIPBOOK_PX, FLIPBOOK_PX);
        VertexConsumer vc = trans(buffers, TEX_EROSION_4X4);
        Random rand = new Random(seed);

        // 3 mang cheo 3D lech goc & troi len nhe (khong xoay nhu dia phang, nhin 360 do van day!)
        for (int i = 0; i < 3; i++) {
            float yaw = i * 60.0F + rand.nextFloat() * 25.0F;
            float pitch = (rand.nextFloat() - 0.5F) * 28.0F;
            float rise = progress * (0.45F + i * 0.22F);
            float hs = scale * (0.46F + i * 0.08F) * (0.78F + progress * 0.35F);

            ps.pushPose();
            ps.translate(center.x + (rand.nextFloat() - 0.5F) * 0.35F, center.y + rise, center.z + (rand.nextFloat() - 0.5F) * 0.35F);
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            emitDoubleQuad(vc, ps.last().pose(), ps.last().normal(),
                    -hs, -hs, 0, hs, -hs, 0, hs, hs, 0, -hs, hs, 0,
                    uv[0], uv[2], uv[1], uv[3], 1.0F, 1.0F, 1.0F, 0.92F);
            ps.popPose();
        }
    }

    // -------------------------------------------------------------------------
    // 2. FLIPBOOK 4x4 CURVED ICE SABER SLASH (Doc ro tu phia sau nguoi choi!)
    // -------------------------------------------------------------------------
    public static void renderFlipbookIceSlash(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 pos, float scale, float progress, float yawDeg) {
        int frameIdx = Math.min(15, Math.max(0, (int) Math.floor(progress * 15.99F)));
        if (frameIdx >= 15) return;

        float[] uv = flipbookUV(frameIdx, FLIPBOOK_GRID, FLIPBOOK_GRID, FLIPBOOK_PX, FLIPBOOK_PX);
        VertexConsumer slashVc = trans(buffers, TEX_SLASH_4X4);
        VertexConsumer edgeGlow = glow(buffers, TEX_SLASH_4X4);

        float rOuter = scale * (0.62F + progress * 0.24F);
        float rInner = rOuter * 0.48F;
        int segs = 10;
        float arcSpan = (float) Math.toRadians(140.0);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(16.0F * (yawDeg >= 0 ? 1.0F : -1.0F)));

        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs, f1 = (i + 1) / (float) segs;
            float a0 = -arcSpan * 0.5F + f0 * arcSpan;
            float a1 = -arcSpan * 0.5F + f1 * arcSpan;
            float u0 = Mth.lerp(f0, uv[0], uv[1]);
            float u1 = Mth.lerp(f1, uv[0], uv[1]);

            float x0i = Mth.sin(a0) * rInner, z0i = Mth.cos(a0) * rInner;
            float x1i = Mth.sin(a1) * rInner, z1i = Mth.cos(a1) * rInner;
            float x0o = Mth.sin(a0) * rOuter, z0o = Mth.cos(a0) * rOuter;
            float x1o = Mth.sin(a1) * rOuter, z1o = Mth.cos(a1) * rOuter;

            emitDoubleQuad(slashVc, m, nMat, x0i, 0, z0i, x1i, 0, z1i, x1o, 0.08F, z1o, x0o, 0.08F, z0o,
                    u0, uv[2], u1, uv[3], 1.0F, 1.0F, 1.0F, 0.96F);
            emitDoubleQuad(edgeGlow, m, nMat, x0i, 0.03F, z0i, x1i, 0.03F, z1i, x1o, 0.11F, z1o, x0o, 0.11F, z0o,
                    u0, uv[2], u1, uv[3], 0.72F, 0.95F, 1.0F, 0.42F);
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 3. SCULPTED 6-SIDED FACETED GLACIER SPIRE (3-Value Separation: Navy Core + Cyan Body + Frost Rim!)
    // -------------------------------------------------------------------------
    public static void renderHexGlacierSpire(PoseStack ps, MultiBufferSource buffers,
                                             float height, float baseRadius, float yawDeg, float pitchDeg, float progress) {
        float grow = progress < 0.12F ? (progress / 0.12F) : (progress > 0.82F ? (1.0F - progress) / 0.18F : 1.0F);
        float h = height * grow;
        float r = baseRadius * (0.75F + 0.25F * grow);
        if (h <= 0.15F) return;

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(yawDeg));
        ps.mulPose(Axis.XP.rotationDegrees(pitchDeg));

        // Pass 1: Loi bong navy dam dac ben trong (Deep Glacier Anchor #0A2E4D -> khong bao gio bi nhat/nhua!)
        renderHexPyramid(ps, solidCutout(buffers), h * 0.92F, r * 0.62F, 0.05F, 0.20F, 0.34F, 1.0F);
        // Pass 2: Vo tinh the bang vat canh trong suot (Translucent Cyan #5CE1FF, alpha 0.74)
        renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), h, r, 0.72F, 0.95F, 1.00F, 0.74F);
        // Pass 3: Canh phan sang trang mong o dinh (Local Specular Rim)
        renderHexPyramid(ps, glow(buffers, TEX_ICE_CRYSTAL), h * 1.02F, r * 1.03F, 0.90F, 0.99F, 1.00F, 0.28F);

        ps.popPose();
    }

    private static void renderHexPyramid(PoseStack ps, VertexConsumer vc, float h, float r,
                                         float cr, float cg, float cb, float alpha) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        int sides = 6;
        float midH = h * 0.62F;
        float midR = r * 0.72F;

        for (int i = 0; i < sides; i++) {
            float a0 = (float) (2.0 * Math.PI * i / sides);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / sides);
            // Phan biet do sang giua cac mat lang kinh de noi khoi 3D sac net!
            float shade = (i % 2 == 0) ? 1.0F : 0.74F;
            float x0b = Mth.cos(a0) * r, z0b = Mth.sin(a0) * r;
            float x1b = Mth.cos(a1) * r, z1b = Mth.sin(a1) * r;
            float x0m = Mth.cos(a0) * midR, z0m = Mth.sin(a0) * midR;
            float x1m = Mth.cos(a1) * midR, z1m = Mth.sin(a1) * midR;

            // Than duoi (0 -> midH)
            emitDoubleQuad(vc, m, nMat, x0b, 0, z0b, x1b, 0, z1b, x1m, midH, z1m, x0m, midH, z0m,
                    0, 0, 1, 1, cr * shade, cg * shade, cb * shade, alpha);
            // Mui nhon tren (midH -> h)
            emitDoubleQuad(vc, m, nMat, x0m, midH, z0m, x1m, midH, z1m, 0, h, 0, 0, h, 0,
                    0, 0, 1, 1, Math.min(1, cr * shade * 1.15F), Math.min(1, cg * shade * 1.10F), cb, alpha);
        }
    }

    // -------------------------------------------------------------------------
    // 4. ICE PARTISAN SPEAR ([Z]), COLOSSAL PHEASANT BEAK BIRD ([X]), ICE BALL GLOBE ([V])
    // -------------------------------------------------------------------------
    public static void renderIcePartisanSpear(PoseStack ps, MultiBufferSource buffers, float scale) {
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F)); // Mui +Y thanh +Z (huong bay!)
        ps.translate(0, -1.3F * scale, 0);
        // Loi thuong navy dam + vo pha le bang sac ben
        renderHexPyramid(ps, solidCutout(buffers), 2.5F * scale, 0.16F * scale, 0.06F, 0.24F, 0.42F, 1.0F);
        renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), 2.75F * scale, 0.24F * scale, 0.78F, 0.96F, 1.0F, 0.84F);
        // 2 Canh chan giao hinh tinh the lech goc
        ps.translate(0, 1.1F * scale, 0);
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees(s * 55.0F));
            renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), 0.75F * scale, 0.14F * scale, 0.90F, 0.98F, 1.0F, 0.85F);
            ps.popPose();
        }
        ps.popPose();
    }

    /**
     * TRI BANG 3D KHONG LO ([X] Ice Block: Pheasant Beak):
     *  - Than pha le thuon nhon + mo chim sac + 2 canh pha le sai rong dap nhe + 3 dai duoi chim keo dai!
     */
    public static void renderIcePheasantBird(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks) {
        float flap = Mth.sin(timeTicks * 0.55F) * 14.0F;
        VertexConsumer navyCore = solidCutout(buffers);
        VertexConsumer iceBody = trans(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer rimGlow = glow(buffers, TEX_ICE_CRYSTAL);

        ps.pushPose();
        // 1) Than & Mo chim nhon huong +Z
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.translate(0, -1.2F * scale, 0);
        renderHexPyramid(ps, navyCore, 3.0F * scale, 0.48F * scale, 0.05F, 0.20F, 0.36F, 1.0F);
        renderHexPyramid(ps, iceBody, 3.35F * scale, 0.64F * scale, 0.78F, 0.96F, 1.00F, 0.78F);
        renderHexPyramid(ps, rimGlow, 3.45F * scale, 0.68F * scale, 0.94F, 0.99F, 1.00F, 0.26F);
        ps.popPose();

        // 2) Doi canh Tri Bang sai rong (2 doan moi canh: canh trong + long canh ngoai goc canh!)
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.35F * scale, 0.10F * scale, 0.25F * scale);
            ps.mulPose(Axis.ZP.rotationDegrees(s * (78.0F + flap)));
            ps.mulPose(Axis.XP.rotationDegrees(-22.0F));
            renderHexPyramid(ps, navyCore, 2.3F * scale, 0.32F * scale, 0.06F, 0.24F, 0.44F, 1.0F);
            renderHexPyramid(ps, iceBody, 2.75F * scale, 0.44F * scale, 0.80F, 0.96F, 1.00F, 0.80F);
            // Long canh ngoai vuot nguoc ve sau
            ps.translate(0, 1.4F * scale, -0.25F * scale);
            ps.mulPose(Axis.XP.rotationDegrees(-28.0F));
            renderHexPyramid(ps, iceBody, 1.9F * scale, 0.28F * scale, 0.92F, 0.99F, 1.00F, 0.76F);
            ps.popPose();
        }

        // 3) 3 Dai long duoi Tri Bang vuot dai ve -Z
        for (int k = -1; k <= 1; k++) {
            ps.pushPose();
            ps.translate(k * 0.28F * scale, -0.05F * scale, -0.85F * scale);
            ps.mulPose(Axis.XP.rotationDegrees(-92.0F + Mth.sin(timeTicks * 0.4F + k) * 4.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(k * 12.0F));
            float len = (k == 0 ? 3.2F : 2.4F) * scale;
            renderHexPyramid(ps, iceBody, len, 0.22F * scale, 0.82F, 0.97F, 1.00F, 0.78F);
            ps.popPose();
        }
        ps.popPose();
    }

    public static void renderIceBallGlobe(PoseStack ps, MultiBufferSource buffers, float radius, float progress, float timeTicks) {
        float grow = progress < 0.14F ? (progress / 0.14F) : 1.0F;
        float r = radius * grow;
        float jitter = progress > 0.55F ? Mth.sin(timeTicks * 4.0F) * 0.06F * (progress - 0.55F) : 0.0F;

        ps.pushPose();
        ps.translate(jitter, -jitter * 0.5F, 0);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 1.4F));
        // 2 chop luc giac up vao nhau tao khoi da dien bang sac canh (khong tron muot nhu bong tuyet!)
        renderHexPyramid(ps, solidCutout(buffers), r * 0.78F, r * 0.68F, 0.05F, 0.20F, 0.36F, 1.0F);
        renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), r * 1.08F, r, 0.72F, 0.94F, 1.0F, 0.70F);
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(180.0F));
        renderHexPyramid(ps, solidCutout(buffers), r * 0.78F, r * 0.68F, 0.05F, 0.20F, 0.36F, 1.0F);
        renderHexPyramid(ps, trans(buffers, TEX_ICE_CRYSTAL), r * 1.08F, r, 0.72F, 0.94F, 1.0F, 0.70F);
        ps.popPose();

        // Canh phat sang tang dan truoc khi no!
        if (progress > 0.45F) {
            float glowA = ((progress - 0.45F) / 0.55F) * 0.55F;
            renderHexPyramid(ps, glow(buffers, TEX_ICE_CRYSTAL), r * 1.12F, r * 1.04F, 0.95F, 1.0F, 1.0F, glowA);
        }
        ps.popPose();
    }

    // -------------------------------------------------------------------------
    // 5. HEXAGONAL TRANSLUCENT ICE PRISON ([C] & [R] — Nhin ro mob bi dong bang ben trong!)
    // -------------------------------------------------------------------------
    public static void renderHexIcePrison(PoseStack ps, MultiBufferSource buffers, float width, float height, float progress) {
        float pop = progress < 0.08F ? (progress / 0.08F) : 1.0F;
        float h = height * pop;
        float r = width * 0.58F;
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        VertexConsumer glassVc = trans(buffers, TEX_ICE_CRYSTAL);
        VertexConsumer ribNavy = solidCutout(buffers);
        VertexConsumer rimGlow = glow(buffers, WHITE_TEX);
        int sides = 6;

        for (int i = 0; i < sides; i++) {
            float a0 = (float) (2.0 * Math.PI * i / sides);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / sides);
            float topJitter0 = 0.85F + (i % 2) * 0.22F;
            float topJitter1 = 0.85F + ((i + 1) % 2) * 0.22F;
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r;
            float x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            float shade = (i % 2 == 0) ? 0.96F : 0.78F;

            // Mat kinh trong suot (alpha 0.48 -> van thay ro ke dich bi dong bang ben trong!)
            emitDoubleQuad(glassVc, m, nMat, x0, 0, z0, x1, 0, z1, x1 * 0.86F, h * topJitter1, z1 * 0.86F, x0 * 0.86F, h * topJitter0, z0 * 0.86F,
                    0, 0, 1, 1, 0.72F * shade, 0.95F * shade, 1.0F, 0.50F);

            // Song canh navy dam doc theo 6 goc tru (tao khung hinh khoi cuc net!)
            float rx = -Mth.sin(a0) * 0.06F, rz = Mth.cos(a0) * 0.06F;
            emitDoubleQuad(ribNavy, m, nMat, x0 - rx, 0, z0 - rz, x0 + rx, 0, z0 + rz,
                    x0 * 0.86F + rx, h * topJitter0, z0 * 0.86F + rz, x0 * 0.86F - rx, h * topJitter0, z0 * 0.86F - rz,
                    0, 0, 1, 1, 0.06F, 0.24F, 0.44F, 1.0F);
            // Vien trang mong doc mep tren
            emitDoubleQuad(rimGlow, m, nMat, x0 * 0.86F, h * topJitter0 - 0.08F, z0 * 0.86F,
                    x1 * 0.86F, h * topJitter1 - 0.08F, z1 * 0.86F,
                    x1 * 0.86F, h * topJitter1 + 0.04F, z1 * 0.86F,
                    x0 * 0.86F, h * topJitter0 + 0.04F, z0 * 0.86F,
                    0, 0, 1, 1, 0.92F, 0.99F, 1.0F, 0.65F);
        }
    }

    // -------------------------------------------------------------------------
    // 6. GROUND FROST CRESCENT, 2-PASS HAKI FROST BURST & 3D CRYSTAL SHATTER
    // -------------------------------------------------------------------------
    /**
     * Luoi liem bang bam mat dat BAT DOI XUNG (Chuan minecraft-stylized-vfx: KHONG dia xoay phang, KHONG ngoi sao!).
     */
    public static void renderGroundFrostCrescent(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 pos, float maxRadius, float progress, float yawDeg) {
        float fade = progress > 0.68F ? Mth.clamp((1.0F - progress) / 0.32F, 0.0F, 1.0F) : 1.0F;
        float rOuter = maxRadius * (0.28F + 0.72F * Mth.sin(Math.min(1.0F, progress * 1.4F) * (float) (Math.PI * 0.5)));
        float rInner = rOuter * 0.56F;

        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.06, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));

        VertexConsumer rimeVc = trans(buffers, TEX_ICE_RIME);
        VertexConsumer rimGlow = glow(buffers, TEX_ICE_RIME);
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int segs = 22;
        float span = (float) Math.toRadians(250.0); // Cung luoi liem mo 250° bat doi xung!
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs, f1 = (i + 1) / (float) segs;
            float a0 = -span * 0.5F + f0 * span, a1 = -span * 0.5F + f1 * span;
            float taper0 = Mth.sin(f0 * (float) Math.PI);
            float taper1 = Mth.sin(f1 * (float) Math.PI);
            float ri0 = Mth.lerp(taper0, rOuter, rInner), ri1 = Mth.lerp(taper1, rOuter, rInner);

            emitDoubleQuad(rimeVc, m, nMat, Mth.sin(a0) * ri0, 0, Mth.cos(a0) * ri0,
                    Mth.sin(a1) * ri1, 0, Mth.cos(a1) * ri1,
                    Mth.sin(a1) * rOuter, 0.14F, Mth.cos(a1) * rOuter,
                    Mth.sin(a0) * rOuter, 0.14F, Mth.cos(a0) * rOuter,
                    f0 * 3, 0, f1 * 3, 1, 0.78F, 0.96F, 1.0F, fade * 0.88F);
            emitDoubleQuad(rimGlow, m, nMat, Mth.sin(a0) * (rOuter * 0.84F), 0.08F, Mth.cos(a0) * (rOuter * 0.84F),
                    Mth.sin(a1) * (rOuter * 0.84F), 0.08F, Mth.cos(a1) * (rOuter * 0.84F),
                    Mth.sin(a1) * rOuter, 0.18F, Mth.cos(a1) * rOuter,
                    Mth.sin(a0) * rOuter, 0.18F, Mth.cos(a0) * rOuter,
                    f0 * 3, 0, f1 * 3, 1, 0.92F, 0.99F, 1.0F, fade * 0.48F);
        }
        ps.popPose();
    }

    /**
     * 2-PASS CONQUEROR'S FROST HAKI BURST ([G] Ice Glove):
     *  - Pass 1: Hao quang do-bang Additive (TEX_HAKI_GLOW)
     *  - Pass 2: Loi set DEN TUYEN Opaque (#030508 entityCutoutNoCull) luon noi bat sac lem duoi bloom!
     */
    public static void render2PassHakiFrostBurst(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 center, float radius, float progress, long seed) {
        float fade = progress > 0.65F ? Mth.clamp((1.0F - progress) / 0.35F, 0.0F, 1.0F) : 1.0F;
        float reach = radius * (0.25F + 0.75F * Mth.sin(Math.min(1.0F, progress * 2.0F) * (float) (Math.PI * 0.5)));
        VertexConsumer glowVc = glow(buffers, TEX_HAKI_GLOW);
        VertexConsumer inkBlack = solidCutout(buffers);
        Random rand = new Random(seed);

        // 1) Loi chop sang cuc ngan (chi ton tai o 22% dau de khong lam chói che set den!)
        if (progress < 0.22F) {
            float flashA = 1.0F - (progress / 0.22F);
            ps.pushPose();
            ps.translate(center.x, center.y, center.z);
            renderHexPyramid(ps, glow(buffers, WHITE_TEX), radius * 0.28F, radius * 0.22F, 0.92F, 0.99F, 1.0F, flashA * 0.85F);
            ps.popPose();
        }

        // 2) 22 Tia set Haki 2-Pass (do-bang + loi den dac)
        for (int b = 0; b < 22; b++) {
            double yaw = (Math.PI * 2.0 * b) / 22.0 + (rand.nextDouble() - 0.5) * 0.35;
            double pitch = (rand.nextDouble() - 0.35) * 0.95;
            Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
            Vec3 prev = center;
            int segs = 6;
            for (int s = 1; s <= segs; s++) {
                float f = s / (float) segs;
                Vec3 next = center.add(dir.scale(reach * f))
                        .add((rand.nextDouble() - 0.5) * 1.15 * f, (rand.nextDouble() - 0.5) * 0.95 * f, (rand.nextDouble() - 0.5) * 1.15 * f);
                float wGlow = (0.42F - f * 0.28F) * (0.6F + 0.4F * fade);
                float wInk = wGlow * 0.44F;
                renderTaperedBolt(ps, glowVc, prev, next, wGlow, wGlow * 0.72F, 1.0F, 0.08F, 0.32F, fade * 0.85F);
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
        VertexConsumer navyVc = solidCutout(buffers);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);

        for (int i = 0; i < 24; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.3) * Math.PI * 0.85;
            float spd = size * (0.38F + rand.nextFloat() * 0.72F);
            double x = center.x + Math.cos(yaw) * Math.cos(pitch) * spd * progress;
            double y = center.y + Math.sin(pitch) * spd * progress - progress * progress * 2.2;
            double z = center.z + Math.sin(yaw) * Math.cos(pitch) * spd * progress;
            float sh = (0.28F + rand.nextFloat() * 0.45F) * Math.min(2.0F, size * 0.22F);

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 380.0F + i * 41F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 290.0F + i * 29F));
            renderHexPyramid(ps, (i % 3 == 0) ? navyVc : iceVc, sh * 1.9F, sh * 0.55F,
                    (i % 3 == 0) ? 0.06F : 0.78F, (i % 3 == 0) ? 0.24F : 0.96F, (i % 3 == 0) ? 0.42F : 1.0F,
                    (i % 3 == 0) ? 1.0F : fade * 0.82F);
            ps.popPose();
        }
    }

    // -------------------------------------------------------------------------
    // LOW-LEVEL HELPERS (Flipbook UV Contract + Bolts + Double Quads)
    // -------------------------------------------------------------------------
    public static float[] flipbookUV(int frameIdx, int cols, int rows, float sheetW, float sheetH) {
        int col = frameIdx % cols;
        int row = frameIdx / cols;
        float insetU = 0.5F / sheetW;
        float insetV = 0.5F / sheetH;
        float u0 = (col / (float) cols) + insetU;
        float u1 = ((col + 1) / (float) cols) - insetU;
        float v0 = (row / (float) rows) + insetV;
        float v1 = ((row + 1) / (float) rows) - insetV;
        return new float[]{u0, u1, v0, v1};
    }

    private static void renderTaperedBolt(PoseStack ps, VertexConsumer vc, Vec3 a, Vec3 b,
                                          float w0, float w1, float r, float g, float bl, float al) {
        Vec3 diff = b.subtract(a);
        if (diff.lengthSqr() < 1e-5) return;
        Vec3 dir = diff.normalize();
        Vec3 up = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 p1 = dir.cross(up).normalize();
        Vec3 p2 = dir.cross(p1).normalize();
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
