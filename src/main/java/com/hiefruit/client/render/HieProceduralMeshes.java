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
 * Hie Hie no Mi v3.0 — ARCTIC PRISM TOTAL REWORK (Dong bo 100% phong cach da sac 5 tong cua Icon 2D Hie!):
 *  - CHONG NHAP NHAY (ZERO Z-FIGHTING): Moi khoi pha le 3D kin su dung mat don huong ra ngoai (single-sided outward winding)
 *    va 1 pass render duy nhat voi 5 tong mau Arctic Prism phan tach theo tung mat vat (khong con chong 3 lop 1.00/1.02/1.03 gay nhay hinh!):
 *      + Mat tren-trai (Sunlit)   : Frost White (#EFFBFF)
 *      + Mat tren-phai (Aurora)   : Aurora Mint-Cyan (#56EEE6)
 *      + Mat giua-phai (Glacier)  : Glacial Azure (#44AEF0)
 *      + Mat bong-phai (Refract)  : Arctic Prismatic Violet (#6A68D6)
 *      + Mat day/khe sau (Anchor) : Midnight Glacier Navy (#16336B)
 *      + Mat ben-trai (Rim)       : Cool Deep Teal (#249BB8)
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

    // 6-Face Arctic Prism Palette matching our redesigned 2D hie_hie_no_mi.png icon!
    private static final float[][] PRISM_FACE_RGB = {
            {0.94F, 0.99F, 1.00F}, // 0: Frost White (Sunlit specular bevel)
            {0.34F, 0.93F, 0.90F}, // 1: Aurora Mint-Cyan
            {0.27F, 0.68F, 0.94F}, // 2: Glacial Azure
            {0.44F, 0.42F, 0.86F}, // 3: Arctic Prismatic Violet!
            {0.11F, 0.22F, 0.46F}, // 4: Midnight Glacier Navy (Deep shadow anchor!)
            {0.16F, 0.64F, 0.78F}  // 5: Cool Deep Teal
    };

    private static final float FLIPBOOK_PX = 256.0F;
    private static final int FLIPBOOK_GRID = 4;

    private HieProceduralMeshes() {}

    /** Single-sided solid opaque crystal buffer — ZERO Z-fighting! */
    public static VertexConsumer prismSolid(MultiBufferSource src) {
        return src.getBuffer(RenderType.entitySolid(TEX_ICE_CRYSTAL));
    }

    public static VertexConsumer deepSolid(MultiBufferSource src) {
        return src.getBuffer(RenderType.entitySolid(TEX_DEEP_CORE));
    }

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

    // =========================================================================
    // 1. [Z] ICE PARTISAN — SLEEK NEEDLE-SHARP DOUBLE-TAPERED ARCTIC PRISM LANCES!
    //    (Het map/tho/dinh nhau! Thuon nhon 2 dau nhu giao pha le thật!)
    // =========================================================================
    public static void renderFloatingPartisanHalo(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 eyePos, Vec3 lookDir, int visibleSpears,
                                                  boolean overcharged, float timeTicks) {
        Vec3 fwd = lookDir.lengthSqr() < 1e-5 ? new Vec3(0, 0, 1) : lookDir.normalize();
        Vec3 rawR = fwd.cross(new Vec3(0, 1, 0));
        Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
        int count = Math.min(7, Math.max(1, visibleSpears));

        for (int i = 0; i < count; i++) {
            double frac = (count == 1) ? 0.0 : ((i / (double) (count - 1)) * 2.0 - 1.0);
            double angle = frac * 1.25;
            // Xoe rong thanh hinh quat sang trong phia sau 2 vai (khong chong len dau!)
            double sideOff = Math.sin(angle) * 2.45;
            double upOff = 0.55 + Math.cos(angle) * 1.35 + Math.sin(timeTicks * 0.30 + i * 1.1) * 0.08;
            Vec3 sp = eyePos.add(right.scale(sideOff)).add(0, upOff, 0).subtract(fwd.scale(0.85));

            ps.pushPose();
            ps.translate(sp.x, sp.y, sp.z);
            orientPoseAlong(ps, fwd);
            renderSleekIceLance(ps, buffers, overcharged ? 1.05F : 0.85F, overcharged, timeTicks + i * 7F);
            ps.popPose();
        }
    }

    /**
     * Ngon Thuong Bang thanh manh, sac lem, vuot nhon CA 2 DAU (Diamond Needle Lance — ZERO Z-fighting!):
     *  - Than giao manh (r = 0.09..0.14), mui dai sac, duoi vuot nhon, 2 canh chan pha le thanh thoat!
     */
    public static void renderSleekIceLance(PoseStack ps, MultiBufferSource buffers,
                                           float scale, boolean heavy, float timeTicks) {
        VertexConsumer solid = prismSolid(buffers);
        float len = (heavy ? 3.2F : 2.25F) * scale;
        float rad = (heavy ? 0.16F : 0.095F) * scale;

        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F)); // +Y -> +Z (huong bay)
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 3.0F));
        // Khoi kim cuong 2 dau nhon (duoi -0.45*len -> eo +0.15*len -> mui nhon +0.85*len)
        renderDoubleTaperedCrystal(ps, solid, -len * 0.42F, len * 0.14F, len * 0.82F, rad, 1.0F);

        // 2 canh chan pha le thanh manh o eo giao
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * rad * 0.7F, len * 0.06F, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(s * 138.0F)); // Vuot nguoc ve phia sau thanh thoat!
            renderDoubleTaperedCrystal(ps, solid, -0.08F * scale, 0.12F * scale, (heavy ? 0.78F : 0.52F) * scale, rad * 0.62F, 1.0F);
            ps.popPose();
        }
        ps.popPose();
    }

    // =========================================================================
    // 2. [X] PHEASANT BEAK — MAJESTIC SCULPTED 3D ICE PHEASANT (CHIM TRI BANG THAT — KHONG PHAI MAY BAY!)
    //    Co hinh dang chim ro rang: Co cong chu S + Dau co mao + Mo nhon + Mat sang + Canh 2 khop 6 long tach roi + 5 duoi luon!
    // =========================================================================
    public static void renderMajesticIcePheasant(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks) {
        float wingFlap = Mth.sin(timeTicks * 0.52F) * 20.0F;
        float outerLag = Mth.sin(timeTicks * 0.52F - 0.85F) * 18.0F;
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer beakGlow = glow(buffers, WHITE_TEX);

        ps.pushPose();

        // --- A) THAN NGUC CHIM KHI DONG HOC (Slender teardrop avian body) ---
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(86.0F));
        renderDoubleTaperedCrystal(ps, crystal, -0.95F * scale, 0.10F * scale, 1.05F * scale, 0.42F * scale, 1.0F);
        ps.popPose();

        // --- B) CO CONG CHU S + DAU CHIM TRI + MAO + MO NHON + MAT SANG! ---
        ps.pushPose();
        // Doan co 1 vuon len & ra truoc (+Y, +Z)
        ps.translate(0, 0.22F * scale, 0.82F * scale);
        ps.mulPose(Axis.XP.rotationDegrees(52.0F));
        renderDoubleTaperedCrystal(ps, crystal, -0.25F * scale, 0.15F * scale, 0.85F * scale, 0.21F * scale, 1.0F);

        // Dau chim & Mo nhon thang ve phia truoc
        ps.translate(0, 0.72F * scale, 0.05F * scale);
        ps.mulPose(Axis.XP.rotationDegrees(38.0F)); // Lam dau & mo chi thang huong bay +Z!
        renderDoubleTaperedCrystal(ps, crystal, -0.25F * scale, 0.05F * scale, 0.55F * scale, 0.22F * scale, 1.0F);

        // MO CHIM TRI SAC BEN (Bright Frost-Gold/White hooked beak!)
        ps.pushPose();
        ps.translate(0, 0.44F * scale, -0.02F * scale);
        renderSolidHexCone(ps, beakGlow, 0.62F * scale, 0.11F * scale, 0.94F, 0.99F, 1.00F, 0.95F);
        ps.popPose();

        // 2 Mat chim sang ruc 2 ben dau
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.17F * scale, 0.18F * scale, 0.06F * scale);
            renderSolidHexCone(ps, beakGlow, 0.09F * scale, 0.06F * scale, 0.50F, 1.00F, 0.98F, 1.0F);
            ps.popPose();
        }

        // 3 Long mao chim Tri vuot nguoc thanh thoat tren dinh dau!
        for (int c = -1; c <= 1; c++) {
            ps.pushPose();
            ps.translate(c * 0.07F * scale, -0.05F * scale, 0.14F * scale);
            ps.mulPose(Axis.XP.rotationDegrees(-128.0F - Math.abs(c) * 10.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(c * 14.0F));
            renderDoubleTaperedCrystal(ps, deep, -0.08F * scale, 0.15F * scale, (0.95F - Math.abs(c) * 0.18F) * scale, 0.065F * scale, 1.0F);
            ps.popPose();
        }
        ps.popPose();

        // --- C) DOI CANH 2 KHOP CO 6 LONG CANH PHA LE TACH ROI (KHONG PHAI TAM GIAC MAY BAY!) ---
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            // Khop vai (Shoulder): nang cao va vuon ra 2 ben theo nhip dap canh
            ps.translate(s * 0.30F * scale, 0.16F * scale, 0.32F * scale);
            ps.mulPose(Axis.ZP.rotationDegrees(s * (68.0F + wingFlap)));
            ps.mulPose(Axis.XP.rotationDegrees(-16.0F));

            // Xuong canh trong (Inner wing arm)
            renderDoubleTaperedCrystal(ps, deep, -0.15F * scale, 0.45F * scale, 1.45F * scale, 0.18F * scale, 1.0F);

            // 3 Long thu cap (Secondary feathers) xoe nguoc ve sau tu khop trong
            for (int sf = 0; sf < 3; sf++) {
                ps.pushPose();
                ps.translate(0, (0.35F + sf * 0.36F) * scale, -0.10F * scale);
                ps.mulPose(Axis.XP.rotationDegrees(-62.0F - sf * 5.0F));
                renderDoubleTaperedCrystal(ps, crystal, -0.10F * scale, 0.25F * scale, (1.15F + sf * 0.15F) * scale, 0.095F * scale, 1.0F);
                ps.popPose();
            }

            // Khop khuyu canh ngoai (Outer wrist): gap nhe theo do tre dap canh + 6 LONG SO CAP TACH ROI!
            ps.translate(0, 1.32F * scale, -0.08F * scale);
            ps.mulPose(Axis.ZP.rotationDegrees(s * (18.0F + outerLag)));
            for (int pf = 0; pf < 6; pf++) {
                float fanAngle = -14.0F - pf * 13.5F; // Xoe quat 6 long tach biet co khe ho am!
                float fLen = (2.15F - pf * 0.20F) * scale;
                ps.pushPose();
                ps.translate(0, pf * 0.06F * scale, -pf * 0.06F * scale);
                ps.mulPose(Axis.XP.rotationDegrees(fanAngle));
                ps.mulPose(Axis.ZP.rotationDegrees(s * (pf * 3.0F)));
                renderDoubleTaperedCrystal(ps, (pf % 2 == 0) ? crystal : deep,
                        -0.12F * scale, fLen * 0.25F, fLen, 0.085F * scale, 1.0F);
                ps.popPose();
            }
            ps.popPose();
        }

        // --- D) 5 DAI LONG DUOI CHIM TRI UON LUON DAI & MEM MAI ---
        for (int k = -2; k <= 2; k++) {
            float wave = Mth.sin(timeTicks * 0.42F + k * 0.85F) * 8.0F;
            float segLen = (1.65F - Math.abs(k) * 0.22F) * scale;
            ps.pushPose();
            ps.translate(k * 0.14F * scale, -0.02F * scale, -0.82F * scale);
            ps.mulPose(Axis.XP.rotationDegrees(-92.0F + wave));
            ps.mulPose(Axis.ZP.rotationDegrees(k * 9.0F));
            renderDoubleTaperedCrystal(ps, (k == 0) ? crystal : deep, -0.10F * scale, segLen * 0.35F, segLen, 0.085F * scale, 1.0F);
            // Doan duoi 2 uon tiep nguoc nhip tao song luon mem!
            ps.translate(0, segLen * 0.90F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(-wave * 1.4F));
            renderDoubleTaperedCrystal(ps, crystal, -0.08F * scale, segLen * 0.25F, segLen * 0.95F, 0.065F * scale, 1.0F);
            ps.popPose();
        }
        ps.popPose();
    }

    // =========================================================================
    // 3. [C] ICE TIME CAPSULE — MASSIVE CONVERGING GLACIER MONOLITH TOMB!
    //    (Lay cam hung truc tiep tu anh 7: 14 dai tang bang khong lo chong cheo chum vao tam khoa cung muc tieu!)
    // =========================================================================
    public static void renderConvergingGlacierTomb(PoseStack ps, MultiBufferSource buffers,
                                                   float width, float height, int seed,
                                                   float progress, float timeTicks) {
        float pop = progress < 0.09F ? (progress / 0.09F) : 1.0F;
        float rBase = Math.max(1.8F, width * 0.95F);
        float hBase = Math.max(3.2F, height * 1.25F) * pop;
        if (hBase <= 0.2F) return;

        Random rand = new Random(seed * 9137L + 19L);
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);

        // 1) Vong ngoai: 8 DAI TANG BANG KHONG LO mọc tu ban kinh ~2.3b va CHUM NGHIENG VAO TAM (24..36 do)!
        for (int i = 0; i < 8; i++) {
            float a = (float) (2.0 * Math.PI * i / 8.0) + (rand.nextFloat() - 0.5F) * 0.28F;
            float dist = rBase * (0.95F + rand.nextFloat() * 0.45F);
            float sh = hBase * (0.95F + rand.nextFloat() * 0.48F);
            float sr = rBase * (0.38F + rand.nextFloat() * 0.16F);
            float inwardTilt = -(22.0F + rand.nextFloat() * 16.0F); // Chum thang vao trung tam!

            ps.pushPose();
            ps.translate(Mth.cos(a) * dist, -0.25F, Mth.sin(a) * dist);
            ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(Mth.cos(a), Mth.sin(a)))));
            ps.mulPose(Axis.XP.rotationDegrees(inwardTilt));
            renderArcticPrismSpire(ps, (i % 3 == 0) ? deep : crystal, sh, sr);
            ps.popPose();
        }

        // 2) Vong trong: 6 KHOI BANG NHON CHONG CHEO om sat quanh nguoi muc tieu (khong che bang cylinder mong!)
        for (int i = 0; i < 6; i++) {
            float a = (float) (2.0 * Math.PI * i / 6.0) + 0.35F + (rand.nextFloat() - 0.5F) * 0.25F;
            float dist = rBase * (0.48F + rand.nextFloat() * 0.28F);
            float sh = hBase * (1.15F + rand.nextFloat() * 0.38F);
            float sr = rBase * (0.34F + rand.nextFloat() * 0.12F);
            float tilt = -(8.0F + rand.nextFloat() * 14.0F);

            ps.pushPose();
            ps.translate(Mth.cos(a) * dist, -0.20F, Mth.sin(a) * dist);
            ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(Mth.cos(a), Mth.sin(a)))));
            ps.mulPose(Axis.XP.rotationDegrees(tilt));
            renderArcticPrismSpire(ps, (i % 2 == 0) ? crystal : deep, sh, sr);
            ps.popPose();
        }

        // 3) Vong bang rime bam mat dat ben duoi mo bang
        ps.pushPose();
        ps.translate(0, 0.05F, 0);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        float fr = rBase * 2.15F;
        emitDoubleQuad(trans(buffers, TEX_ICE_RIME), ps.last().pose(), ps.last().normal(),
                -fr, -fr, 0, fr, -fr, 0, fr, fr, 0, -fr, fr, 0, 0, 0, 1, 1, 0.80F, 0.96F, 1.0F, 0.85F);
        ps.popPose();
    }

    // =========================================================================
    // 4. [V] GLACIAL METEOR — GROWING OVERHEAD SPIRIT ICE SPHERE + SUCKING ICE BLOCKS & AIR STREAMS!
    // =========================================================================
    public static void renderGatheringGlacialMeteor(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 casterPos, float chargeRatio, float timeTicks) {
        Vec3 orbCenter = casterPos.add(0, 9.5, 0);
        float orbRadius = 0.85F + chargeRatio * 4.55F; // Tu be 0.85b -> Khong lo 5.4b!
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer windGlow = glow(buffers, TEX_BLIZZARD);

        // 1) QUA CAU BANG KHONG LO DA DIEN ARCTIC PRISM XOAY CHAM TREN TROI!
        ps.pushPose();
        ps.translate(orbCenter.x, orbCenter.y, orbCenter.z);
        renderGlacialMeteorSphere(ps, buffers, orbRadius, timeTicks);
        ps.popPose();

        // 2) 18 KHOI BANG & MANH PHA LE 3D BI HUT TU MAT DAT & KHONG KHI BAY XOAY LEN VAO QUA CAU!
        for (int i = 0; i < 18; i++) {
            float cyc = ((timeTicks * 0.042F + i * 0.137F) % 1.0F); // 0 = duoi dat, 1 = nhap vao cau bang!
            float inv = 1.0F - cyc;
            double ang = (Math.PI * 2.0 * i / 18.0) * 2.0 + cyc * 4.2 + timeTicks * 0.05;
            double rad = inv * (7.5 + (i % 3) * 2.5) + orbRadius * 0.4;
            double y = Mth.lerp(cyc * cyc, casterPos.y + 0.5 + (i % 4) * 0.9, orbCenter.y);
            double x = casterPos.x + Math.cos(ang) * rad;
            double z = casterPos.z + Math.sin(ang) * rad;
            float chunkScale = (0.38F + (i % 3) * 0.22F) * (0.45F + 0.55F * Mth.sin(cyc * (float) Math.PI));

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 16.0F + i * 37.0F));
            ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 12.0F + i * 23.0F));
            renderDoubleTaperedCrystal(ps, (i % 3 == 0) ? deep : crystal,
                    -chunkScale, 0.0F, chunkScale, chunkScale * 0.65F, 1.0F);
            ps.popPose();
        }

        // 3) 6 LUONG KHONG KHI LANH XOAY XOAN OC BAY TU MAT DAT LEN VAO QUA CAU!
        for (int s = 0; s < 6; s++) {
            float baseAng = (float) (2.0 * Math.PI * s / 6.0) + timeTicks * 0.11F;
            Vec3 prev = null;
            int segs = 7;
            for (int k = 0; k <= segs; k++) {
                float f = k / (float) segs;
                float r = Mth.lerp(f, 5.5F, orbRadius * 0.65F);
                float a = baseAng + f * 2.4F;
                Vec3 pt = new Vec3(casterPos.x + Mth.cos(a) * r,
                        Mth.lerp(f, casterPos.y + 0.35, orbCenter.y - orbRadius * 0.2),
                        casterPos.z + Mth.sin(a) * r);
                if (prev != null) {
                    float w = 0.24F * Mth.sin(f * (float) Math.PI);
                    renderTaperedBolt(ps, windGlow, prev, pt, w, w * 0.85F, 0.65F, 0.94F, 1.0F, 0.62F);
                }
                prev = pt;
            }
        }
    }

    /**
     * Khoi Cau Thien Thach Bang Da Dien 5-Tone Arctic Prism (dung chung cho luc tu tren troi & luc nem bay!).
     */
    public static void renderGlacialMeteorSphere(PoseStack ps, MultiBufferSource buffers, float radius, float timeTicks) {
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer frostAura = glow(buffers, TEX_BLIZZARD);

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 2.2F));
        ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 1.1F));

        // 1) Khoi cau da dien 12x8 mat phang goc canh (Octa-faceted icosphere — 5 tong mau Arctic Prism!)
        renderArcticFacetedSphere(ps, crystal, radius);

        // 2) 10 Gai tinh the moc goc canh tu be mat thien thach bang
        for (int i = 0; i < 10; i++) {
            float yaw = i * 36.0F;
            float pitch = ((i % 3) - 1) * 48.0F + 90.0F;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            ps.translate(0, radius * 0.62F, 0);
            renderArcticPrismSpire(ps, (i % 2 == 0) ? crystal : deep, radius * 0.72F, radius * 0.24F);
            ps.popPose();
        }

        // 3) 2 Vong khi lanh quay quanh xich dao thien thach (cach xa 1.32x -> khong Z-fighting!)
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotationDegrees(26.0F));
        renderScrollingCylinderY(ps, frostAura, -radius * 0.35F, radius * 0.35F,
                radius * 1.30F, radius * 1.38F, 20, 0.55F, 0.92F, 1.0F, 0.42F, -(timeTicks * 0.08F) % 1.0F, 1.0F);
        ps.popPose();
        ps.popPose();
    }

    // =========================================================================
    // 5. [F] GLACIAL SLIPSTREAM — SLEEK GROUND-LEVEL ICE SURF WAVE (ZERO FUNNEL CONE!)
    //    Giu chan nhan vat HIEN RO, chi tao song luot bang 3D sat mat dat + 2 ranh truot aurora + tia gio!
    // =========================================================================
    public static void renderGlacialSurfWake(PoseStack ps, MultiBufferSource buffers, float timeTicks, float playerYaw) {
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer windGlow = glow(buffers, TEX_BLIZZARD);

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-playerYaw));

        // 1) 2 Dai song truot bang mong sac sat mat dat ngay duoi & sau 2 got giay (y = 0.02..0.42!)
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.34F, 0.08F, -0.35F);
            ps.mulPose(Axis.XP.rotationDegrees(-96.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(s * 14.0F));
            renderDoubleTaperedCrystal(ps, crystal, -0.35F, 0.15F, 1.45F, 0.11F, 1.0F);
            ps.popPose();
        }

        // 2) Cung song tuyet luot chu V mo nguoc sat mat dat (y = 0.05..0.52)
        float scroll = -(timeTicks * 0.18F) % 1.0F;
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        for (int s = -1; s <= 1; s += 2) {
            emitDoubleQuad(windGlow, m, nMat,
                    s * 0.25F, 0.05F, 0.45F,
                    s * 1.35F, 0.05F, -1.65F,
                    s * 1.15F, 0.55F, -1.65F,
                    s * 0.22F, 0.22F, 0.45F,
                    0, scroll, 1.5F, scroll + 1.0F, 0.56F, 0.94F, 1.0F, 0.65F);
        }
        ps.popPose();
    }

    public static void renderSkateFinTrail(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float scale, float progress, float yawDeg) {
        float grow = progress < 0.15F ? (progress / 0.15F) : (1.0F - progress) / 0.85F;
        if (grow <= 0.06F) return;
        VertexConsumer crystal = prismSolid(buffers);
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            ps.translate(s * 0.72F, -0.05F, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(s * 32.0F));
            ps.mulPose(Axis.XP.rotationDegrees(-28.0F));
            renderArcticPrismSpire(ps, crystal, scale * 0.85F * grow, 0.20F * grow);
            ps.popPose();
        }
        ps.popPose();
    }

    // =========================================================================
    // 6. [R] ICE AGE — REAL VOLUMETRIC 3D BLIZZARD INSIDE THE ENTIRE 36B DOMAIN + UNIQUE CATACLYSM!
    // =========================================================================
    public static void renderVolumetricDomainBlizzard(PoseStack ps, MultiBufferSource buffers,
                                                      Vec3 center, float radius, float timeTicks) {
        VertexConsumer windGlow = glow(buffers, TEX_BLIZZARD);
        VertexConsumer rimeVc = trans(buffers, TEX_ICE_RIME);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);

        // 1) 96 TIA BAO TUYET & TINH THE BAY CHEO QUET KHAP BEN TRONG LANH DIA 36 BLOCK (KHONG CHI O VONG NGOAI!)
        for (int i = 0; i < 96; i++) {
            float seedAng = (i * 2.39996F); // Golden angle distribution -> phu deu khap ben trong lanh dia!
            float ringFrac = Mth.sqrt((i + 0.5F) / 96.0F);
            float r = ringFrac * (radius - 2.0F);
            float orbit = seedAng + timeTicks * (0.045F + (1.0F - ringFrac) * 0.04F);
            float y = 0.8F + ((i * 1.73F + timeTicks * 0.08F) % 13.5F);
            float x = Mth.cos(orbit) * r;
            float z = Mth.sin(orbit) * r;

            // Vector gio xoay cheo theo tiep tuyen + hoi chui xuong nhu bao tuyet that!
            float tx = -Mth.sin(orbit);
            float tz = Mth.cos(orbit);
            float streakLen = 2.8F + (i % 4) * 1.15F;
            Vec3 a = new Vec3(x, y, z);
            Vec3 b = new Vec3(x - tx * streakLen, y + 0.65F, z - tz * streakLen);
            float colBlend = (i % 3 == 0) ? 0.55F : 0.92F;
            renderTaperedBolt(ps, windGlow, a, b, 0.14F, 0.03F, colBlend, 0.95F, 1.0F, 0.58F);
        }

        // 2) 4 Dai suong bao tuyet bay thap luon vong ben trong dau truong (radius 10b, 18b, 26b, 34b)
        float scroll = (timeTicks * 0.045F) % 1.0F;
        for (int k = 0; k < 4; k++) {
            float rr = 9.0F + k * 8.2F;
            float h = 2.8F + k * 1.4F;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (2.6F - k * 0.45F) + k * 45F));
            renderScrollingCylinderY(ps, windGlow, 0.15F, h, rr, rr + 1.2F, 24,
                    0.72F, 0.94F, 1.0F, 0.24F, scroll * (k % 2 == 0 ? 1 : -1), 1.4F);
            ps.popPose();
        }

        // 3) Vong bang rime ranh gioi sat mat dat (khong dung tuong ong nhua!)
        renderGroundFrostCrescent(ps, buffers, Vec3.ZERO, radius, 0.45F, timeTicks * 1.2F);
        renderGroundFrostCrescent(ps, buffers, new Vec3(0, 0.06, 0), radius, 0.45F, timeTicks * 1.2F + 180.0F);
        ps.popPose();
    }

    /**
     * DAI NO KY BANG HA DOC BAN ([R] Recast / Final — KHONG DUNG LAI VFX HAKI CU!):
     *  - Pha 1 (0..25%) : Cryo Implosion Lens hut anh sang vao trong (Midnight Navy + Arctic Violet)
     *  - Pha 2 (25..100%): 3 Vong Prismatic Shock-Lens dong tam (Frost White / Aurora Teal / Arctic Violet)
     *                      + 36 Dai Lang Kinh Pha Le no bung xoay tron tu tam ra 36 block!
     */
    public static void renderIceAgeCataclysm(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 center, float radius, float progress, long seed) {
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer lensGlow = glow(buffers, TEX_ICE_RIME);
        Random rand = new Random(seed);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);

        // 1) 3 Vong Prismatic Cryo Shock-Lens mo rong chong chop (White -> Aurora Teal -> Arctic Violet!)
        float[][] lensColors = {{0.94F, 0.99F, 1.00F}, {0.34F, 0.94F, 0.90F}, {0.48F, 0.44F, 0.92F}};
        for (int l = 0; l < 3; l++) {
            float lp = Mth.clamp(progress * 1.35F - l * 0.10F, 0.0F, 1.0F);
            if (lp <= 0.01F || lp >= 1.0F) continue;
            float r = radius * (0.14F + lp * (0.92F + l * 0.08F));
            float fade = (1.0F - lp) * 0.92F;
            ps.pushPose();
            ps.translate(0, 0.4F + l * 0.55F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(lp * 90.0F * (l % 2 == 0 ? 1 : -1)));
            emitDoubleQuad(lensGlow, ps.last().pose(), ps.last().normal(),
                    -r, -r, 0, r, -r, 0, r, r, 0, -r, r, 0,
                    0, 0, 1, 1, lensColors[l][0], lensColors[l][1], lensColors[l][2], fade);
            ps.popPose();
        }

        // 2) 36 Dai Lang Kinh Pha Le Arctic Prism vo bung tu vom bang Cathedral ra khap 360 do!
        float shardFade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);
        for (int i = 0; i < 36; i++) {
            double yaw = (Math.PI * 2.0 * i / 36.0) + (rand.nextDouble() - 0.5) * 0.25;
            double elev = 0.15 + rand.nextDouble() * 0.95;
            float spd = radius * (0.35F + rand.nextFloat() * 0.72F);
            double x = Math.cos(yaw) * Math.cos(elev) * spd * progress;
            double y = Math.sin(elev) * spd * progress - progress * progress * 5.5;
            double z = Math.sin(yaw) * Math.cos(elev) * spd * progress;
            float sz = (0.85F + rand.nextFloat() * 1.15F) * (0.45F + 0.55F * shardFade);

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 420.0F + i * 37F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 300.0F + i * 29F));
            renderDoubleTaperedCrystal(ps, (i % 3 == 0) ? deep : crystal, -sz * 1.1F, 0, sz * 1.5F, sz * 0.42F, 1.0F);
            ps.popPose();
        }
        ps.popPose();
    }

    public static void renderAbsoluteCollapseVortex(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 center, float progress, float timeTicks) {
        float scroll = -(timeTicks * 0.22F) % 1.0F;
        float radius = Mth.lerp(progress, 24.0F, 3.5F);
        ps.pushPose();
        ps.translate(center.x, center.y, center.z);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 10.0F));
        renderScrollingCylinderY(ps, glow(buffers, TEX_BLIZZARD), 0.0F, 26.0F, radius * 0.45F, radius, 24,
                0.52F, 0.92F, 1.0F, 0.65F, scroll, 2.0F);
        // Dai Tru Pha Le Arctic Prism ha xuong tu bau troi!
        ps.translate(0, Mth.lerp(progress, 22.0F, 1.0F), 0);
        ps.mulPose(Axis.XP.rotationDegrees(180.0F));
        renderArcticPrismSpire(ps, prismSolid(buffers), 16.5F, 3.8F);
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
        renderScrollingCylinderY(ps, glow(buffers, TEX_BLIZZARD), 0.0F, h, radius * 0.85F, radius * 1.15F, 18,
                0.56F, 0.94F, 1.0F, fade * 0.72F, scroll * 1.6F, 2.2F);
        ps.popPose();
    }

    // =========================================================================
    // 7. GLACIER SPIRE CLUSTER (SINGLE-PASS 5-TONE ARCTIC PRISM — ZERO Z-FIGHTING!)
    // =========================================================================
    public static void renderGlacierSpireCluster(PoseStack ps, MultiBufferSource buffers,
                                                 float height, float baseRadius, float yawDeg, float pitchDeg,
                                                 int seed, float progress) {
        float grow = progress < 0.10F ? (progress / 0.10F) : (progress > 0.86F ? (1.0F - progress) / 0.14F : 1.0F);
        float h = height * grow;
        float r = baseRadius * (0.75F + 0.25F * grow);
        if (h <= 0.2F) return;

        Random rand = new Random(seed * 31337L + 13L);
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(yawDeg));

        // 1) Tru chinh 5-tone Arctic Prism (1 pass duy nhat -> sach sac net, KHONG nhap nhay!)
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        renderArcticPrismSpire(ps, crystal, h, r);
        ps.popPose();

        // 2) 3 Manh pha le phu moc chong cheo quanh goc tru (xen ke crystal & deep sapphire-violet!)
        for (int i = 0; i < 3; i++) {
            float a = (float) (2.0 * Math.PI * i / 3.0) + rand.nextFloat() * 0.7F;
            float sh = h * (0.42F + rand.nextFloat() * 0.30F);
            float sr = r * (0.52F + rand.nextFloat() * 0.20F);
            float sp = 24.0F + rand.nextFloat() * 24.0F;
            ps.pushPose();
            ps.translate(Mth.cos(a) * r * 0.58F, 0, Mth.sin(a) * r * 0.58F);
            ps.mulPose(Axis.YP.rotationDegrees(i * 120.0F + rand.nextFloat() * 35.0F));
            ps.mulPose(Axis.XP.rotationDegrees(sp));
            renderArcticPrismSpire(ps, (i == 1) ? deep : crystal, sh, sr);
            ps.popPose();
        }
        ps.popPose();
    }

    // =========================================================================
    // 8. FLIPBOOKS (4x4 EROSION & 4x4 SLASH), CRESCENT, 2-PASS HAKI & SHATTER
    // =========================================================================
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
        }
        ps.popPose();
    }

    public static void renderGroundFrostCrescent(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 pos, float maxRadius, float progress, float yawDeg) {
        float fade = progress > 0.68F ? Mth.clamp((1.0F - progress) / 0.32F, 0.0F, 1.0F) : 1.0F;
        float rOuter = maxRadius * (0.28F + 0.72F * Mth.sin(Math.min(1.0F, progress * 1.4F) * (float) (Math.PI * 0.5)));
        float rInner = rOuter * 0.60F;

        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.06, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        VertexConsumer rimeVc = trans(buffers, TEX_ICE_RIME);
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
                    Mth.sin(a1) * rOuter, 0.14F, Mth.cos(a1) * rOuter,
                    Mth.sin(a0) * rOuter, 0.14F, Mth.cos(a0) * rOuter,
                    f0 * 3, 0, f1 * 3, 1, 0.76F, 0.96F, 1.0F, fade * 0.88F);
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
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        Random rand = new Random(seed);
        float fade = Mth.clamp(1.0F - progress, 0.0F, 1.0F);

        for (int i = 0; i < 28; i++) {
            double yaw = rand.nextDouble() * Math.PI * 2.0;
            double pitch = (rand.nextDouble() - 0.3) * Math.PI * 0.85;
            float spd = size * (0.38F + rand.nextFloat() * 0.75F);
            double x = center.x + Math.cos(yaw) * Math.cos(pitch) * spd * progress;
            double y = center.y + Math.sin(pitch) * spd * progress - progress * progress * 2.2;
            double z = center.z + Math.sin(yaw) * Math.cos(pitch) * spd * progress;
            float sh = (0.35F + rand.nextFloat() * 0.48F) * Math.min(2.2F, size * 0.22F) * (0.4F + 0.6F * fade);

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(progress * 380.0F + i * 41F));
            ps.mulPose(Axis.XP.rotationDegrees(progress * 290.0F + i * 29F));
            renderDoubleTaperedCrystal(ps, (i % 3 == 0) ? deep : crystal, -sh, 0, sh * 1.4F, sh * 0.42F, 1.0F);
            ps.popPose();
        }
    }

    // =========================================================================
    // SINGLE-SIDED OUTWARD ARCTIC PRISM GEOMETRY KERNEL (ZERO Z-FIGHTING!)
    // =========================================================================
    /**
     * 6-sided Arctic Prism Spire: 5-tone multi-color per face, single-sided outward normals!
     */
    public static void renderArcticPrismSpire(PoseStack ps, VertexConsumer vc, float h, float r) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int sides = 6;
        float midH = h * 0.62F, midR = r * 0.72F;

        for (int i = 0; i < sides; i++) {
            float a0 = (float) (2.0 * Math.PI * i / sides);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / sides);
            float[] rgb = PRISM_FACE_RGB[i % 6];
            float x0b = Mth.cos(a0) * r, z0b = Mth.sin(a0) * r;
            float x1b = Mth.cos(a1) * r, z1b = Mth.sin(a1) * r;
            float x0m = Mth.cos(a0) * midR, z0m = Mth.sin(a0) * midR;
            float x1m = Mth.cos(a1) * midR, z1m = Mth.sin(a1) * midR;
            float nx = Mth.cos((a0 + a1) * 0.5F), nz = Mth.sin((a0 + a1) * 0.5F);

            // Lower shaft (outward CCW winding: x1b -> x0b -> x0m -> x1m)
            emitSingleQuad(vc, m, nMat, x1b, 0, z1b, x0b, 0, z0b, x0m, midH, z0m, x1m, midH, z1m,
                    0, 0, 1, 1, rgb[0], rgb[1], rgb[2], 1.0F, nx, 0.25F, nz);
            // Upper tip (brighter specular toward apex!)
            float tr = Math.min(1.0F, rgb[0] * 1.18F + 0.08F);
            float tg = Math.min(1.0F, rgb[1] * 1.10F + 0.06F);
            float tb = Math.min(1.0F, rgb[2] * 1.05F + 0.04F);
            emitSingleQuad(vc, m, nMat, x1m, midH, z1m, x0m, midH, z0m, 0, h, 0, 0, h, 0,
                    0, 0, 1, 1, tr, tg, tb, 1.0F, nx, 0.55F, nz);
        }
    }

    /**
     * Double-tapered 6-sided Arctic Crystal Needle/Feather/Shard (tapers to sharp point at BOTH yBot and yTop!).
     */
    private static void renderDoubleTaperedCrystal(PoseStack ps, VertexConsumer vc,
                                                   float yBot, float yMid, float yTop, float rMid, float alpha) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int sides = 6;
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (2.0 * Math.PI * i / sides);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / sides);
            float[] rgb = PRISM_FACE_RGB[i % 6];
            float x0 = Mth.cos(a0) * rMid, z0 = Mth.sin(a0) * rMid;
            float x1 = Mth.cos(a1) * rMid, z1 = Mth.sin(a1) * rMid;
            float nx = Mth.cos((a0 + a1) * 0.5F), nz = Mth.sin((a0 + a1) * 0.5F);

            // Bottom taper (yBot -> yMid, darker navy/violet shadow)
            emitSingleQuad(vc, m, nMat, 0, yBot, 0, 0, yBot, 0, x0, yMid, z0, x1, yMid, z1,
                    0, 0, 1, 1, rgb[0] * 0.78F, rgb[1] * 0.82F, rgb[2] * 0.90F, alpha, nx, -0.4F, nz);
            // Top taper (yMid -> yTop, crisp bright prism hue)
            emitSingleQuad(vc, m, nMat, x1, yMid, z1, x0, yMid, z0, 0, yTop, 0, 0, yTop, 0,
                    0, 0, 1, 1, Math.min(1.0F, rgb[0] * 1.12F), Math.min(1.0F, rgb[1] * 1.06F), rgb[2], alpha, nx, 0.4F, nz);
        }
    }

    /**
     * Multi-faceted 5-Tone Arctic Prism Sphere (single-sided closed mesh — ZERO flickering!).
     */
    private static void renderArcticFacetedSphere(PoseStack ps, VertexConsumer vc, float radius) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int stacks = 6, slices = 10;
        for (int st = 0; st < stacks; st++) {
            float phi0 = (float) (Math.PI * st / stacks);
            float phi1 = (float) (Math.PI * (st + 1) / stacks);
            float y0 = Mth.cos(phi0) * radius, r0 = Mth.sin(phi0) * radius;
            float y1 = Mth.cos(phi1) * radius, r1 = Mth.sin(phi1) * radius;

            for (int sl = 0; sl < slices; sl++) {
                float th0 = (float) (2.0 * Math.PI * sl / slices);
                float th1 = (float) (2.0 * Math.PI * (sl + 1) / slices);
                float[] rgb = PRISM_FACE_RGB[(sl + st) % 6];
                // Upper hemisphere brighter frost/aurora; lower hemisphere deeper cobalt/violet/navy!
                float elevBoost = (st < 2) ? 1.16F : (st >= 4 ? 0.68F : 0.95F);
                float r = Mth.clamp(rgb[0] * elevBoost, 0.08F, 1.0F);
                float g = Mth.clamp(rgb[1] * elevBoost, 0.16F, 1.0F);
                float b = Mth.clamp(rgb[2] * (elevBoost * 0.92F + 0.12F), 0.35F, 1.0F);

                float x00 = Mth.cos(th0) * r0, z00 = Mth.sin(th0) * r0;
                float x10 = Mth.cos(th1) * r0, z10 = Mth.sin(th1) * r0;
                float x11 = Mth.cos(th1) * r1, z11 = Mth.sin(th1) * r1;
                float x01 = Mth.cos(th0) * r1, z01 = Mth.sin(th0) * r1;

                emitSingleQuad(vc, m, nMat, x00, y0, z00, x10, y0, z10, x11, y1, z11, x01, y1, z01,
                        0, 0, 1, 1, r, g, b, 1.0F, Mth.cos(th0), Mth.cos(phi0), Mth.sin(th0));
            }
        }
    }

    private static void renderSolidHexCone(PoseStack ps, VertexConsumer vc, float h, float r,
                                           float cr, float cg, float cb, float alpha) {
        Matrix4f m = ps.last().pose();
        Matrix3f nMat = ps.last().normal();
        int sides = 6;
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (2.0 * Math.PI * i / sides), a1 = (float) (2.0 * Math.PI * (i + 1) / sides);
            emitSingleQuad(vc, m, nMat, Mth.cos(a1) * r, 0, Mth.sin(a1) * r, Mth.cos(a0) * r, 0, Mth.sin(a0) * r,
                    0, h, 0, 0, h, 0, 0, 0, 1, 1, cr, cg, cb, alpha, Mth.cos(a0), 0.5F, Mth.sin(a0));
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

    private static void emitSingleQuad(VertexConsumer vc, Matrix4f m, Matrix3f nMat,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       float x2, float y2, float z2, float x3, float y3, float z3,
                                       float u0, float v0, float u1, float v1,
                                       float r, float g, float b, float a,
                                       float nx, float ny, float nz) {
        int l = LightTexture.FULL_BRIGHT;
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nx, ny, nz).endVertex();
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
