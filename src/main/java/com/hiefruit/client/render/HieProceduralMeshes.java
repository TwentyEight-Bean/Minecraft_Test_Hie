package com.hiefruit.client.render;

import com.magufruit.MaguFruitMod;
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
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/misc/white.png");
    public static final ResourceLocation TEX_ICE_CRYSTAL =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_crystal.png");
    public static final ResourceLocation TEX_DEEP_CORE =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_deep_core.png");
    public static final ResourceLocation TEX_BLIZZARD =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_blizzard_vortex.png");
    public static final ResourceLocation TEX_ICE_RIME =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_ground_rime.png");
    public static final ResourceLocation TEX_EROSION_4X4 =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_erosion_4x4.png");
    public static final ResourceLocation TEX_SLASH_4X4 =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_slash_4x4.png");
    public static final ResourceLocation TEX_HAKI_GLOW =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/haki_frost_glow.png");
    public static final ResourceLocation TEX_CORE_STAR =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_core_star.png");
    public static final ResourceLocation TEX_SWIRL_RING =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_swirl_ring.png");
    public static final ResourceLocation TEX_FROST_MIST =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_frost_mist.png");
    public static final ResourceLocation TEX_SNOWFLAKE =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_snowflake.png");
    public static final ResourceLocation TEX_SPHERE_FACET =
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/ice_sphere_facet.png");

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

    // 12 Dinh nguyen ban cua Khoi Da Dien 20 Mat (Icosahedron) & 80 Mat Tam Giac Geodesic phan chia cap 2 (100% huong ra ngoai!)
    private static final float[][] ICO_VERTS;
    private static final float[][][] GEODESIC_TRIS;
    private static final float[][] GEODESIC_NORMALS;
    private static final float[] GEODESIC_SHADES;

    static {
        float phi = (float) ((1.0 + Math.sqrt(5.0)) * 0.5);
        float[][] rawV = {
                {-1,  phi, 0}, { 1,  phi, 0}, {-1, -phi, 0}, { 1, -phi, 0},
                { 0, -1,  phi}, { 0,  1,  phi}, { 0, -1, -phi}, { 0,  1, -phi},
                { phi, 0, -1}, { phi, 0,  1}, {-phi, 0, -1}, {-phi, 0,  1}
        };
        ICO_VERTS = new float[12][3];
        for (int i = 0; i < 12; i++) {
            float len = Mth.sqrt(rawV[i][0] * rawV[i][0] + rawV[i][1] * rawV[i][1] + rawV[i][2] * rawV[i][2]);
            ICO_VERTS[i][0] = rawV[i][0] / len;
            ICO_VERTS[i][1] = rawV[i][1] / len;
            ICO_VERTS[i][2] = rawV[i][2] / len;
        }
        int[][] baseF = {
                {0,11,5},{0,5,1},{0,1,7},{0,7,10},{0,10,11},
                {1,5,9},{5,11,4},{11,10,2},{10,7,6},{7,1,8},
                {3,9,4},{3,4,2},{3,2,6},{3,6,8},{3,8,9},
                {4,9,5},{2,4,11},{6,2,10},{8,6,7},{9,8,1}
        };
        GEODESIC_TRIS = new float[80][3][3];
        GEODESIC_NORMALS = new float[80][3];
        GEODESIC_SHADES = new float[80];
        int tIdx = 0;
        for (int[] f : baseF) {
            float[] a = ICO_VERTS[f[0]], b = ICO_VERTS[f[1]], c = ICO_VERTS[f[2]];
            float[] ab = normMid(a, b);
            float[] bc = normMid(b, c);
            float[] ca = normMid(c, a);
            float[][][] subs = { {a, ab, ca}, {b, bc, ab}, {c, ca, bc}, {ab, bc, ca} };
            for (float[][] tri : subs) {
                float[] v0 = tri[0], v1 = tri[1], v2 = tri[2];
                // Dam bao tich co huong (v1-v0)x(v2-v0) cung chieu voi tam mat -> 100% outward CCW, 0% rong mat!
                float e1x = v1[0] - v0[0], e1y = v1[1] - v0[1], e1z = v1[2] - v0[2];
                float e2x = v2[0] - v0[0], e2y = v2[1] - v0[1], e2z = v2[2] - v0[2];
                float nx = e1y * e2z - e1z * e2y;
                float ny = e1z * e2x - e1x * e2z;
                float nz = e1x * e2y - e1y * e2x;
                float cx = (v0[0] + v1[0] + v2[0]) / 3.0F;
                float cy = (v0[1] + v1[1] + v2[1]) / 3.0F;
                float cz = (v0[2] + v1[2] + v2[2]) / 3.0F;
                if (nx * cx + ny * cy + nz * cz < 0.0F) {
                    float[] tmp = v1; v1 = v2; v2 = tmp;
                    nx = -nx; ny = -ny; nz = -nz;
                }
                float nLen = Math.max(1e-5F, Mth.sqrt(nx * nx + ny * ny + nz * nz));
                nx /= nLen; ny /= nLen; nz /= nLen;
                GEODESIC_TRIS[tIdx][0] = v0;
                GEODESIC_TRIS[tIdx][1] = v1;
                GEODESIC_TRIS[tIdx][2] = v2;
                GEODESIC_NORMALS[tIdx] = new float[]{nx, ny, nz};
                // Anh sang tinh the phan mat ro rang (key light tu tren-trai + vien xanh sang)
                float dot = nx * 0.42F + ny * 0.78F + nz * 0.46F;
                GEODESIC_SHADES[tIdx] = Mth.clamp(0.76F + dot * 0.24F, 0.56F, 1.0F);
                tIdx++;
            }
        }
    }

    private static float[] normMid(float[] a, float[] b) {
        float x = a[0] + b[0], y = a[1] + b[1], z = a[2] + b[2];
        float len = Mth.sqrt(x * x + y * y + z * z);
        return new float[]{x / len, y / len, z / len};
    }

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
    // 4. [V] GEODESIC GLACIAL CORE — TAO MOI 100% (80 MAT TAM GIAC PHA LE DAC KHOI + 12 LUOI BANG HAN CHET!)
    //    Khac phuc triet de loi mo nhat / nhay depth / chap va cua qua cau cu:
    //      - 1 khoi Geodesic Icosahedron 80 mat DAC KHOI (entitySolid + texture 256x256 ice_sphere_facet.png tu phat sang),
    //        xoay on dinh tuyet doi, noi khoi pha le sac lem tu moi goc nhin!
    //      - 12 Luoi Tinh The Bang han chat vao dung 12 dinh Icosahedron -> xoay dong nhat thanh 1 khoi thong nhat!
    //      - 2 Vong xoan nang luong tach biet hoan toan (ban kinh 1.52r & 1.84r) + 16 manh bang quy dao + nen suong tuyet!
    // =========================================================================
    public static void renderGatheringGlacialMeteor(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 casterPos, float chargeRatio, float timeTicks) {
        float r = Mth.clamp(chargeRatio, 0.0F, 1.0F);
        Vec3 orbCenter = casterPos.add(0, 12.0 + r * 4.5, 0); // Cao han tren troi (+12..+16.5b), khong sat dau nguoi choi!
        float orbRadius = 0.85F + r * 4.55F; // 0.85b -> 5.40b!
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer windVc = trans(buffers, TEX_BLIZZARD);
        VertexConsumer ringVc = trans(buffers, TEX_SWIRL_RING);
        VertexConsumer mistVc = trans(buffers, TEX_FROST_MIST);
        VertexConsumer flakeVc = trans(buffers, TEX_SNOWFLAKE);

        // 1) KHOI CAU GEODESIC BANG MOI HOAN TOAN!
        ps.pushPose();
        ps.translate(orbCenter.x, orbCenter.y, orbCenter.z);
        renderGeodesicGlacialCore(ps, buffers, orbRadius, r, timeTicks);
        ps.popPose();

        // 2) Nen suong tuyet & vong tu luc duoi chan nhan vat
        ps.pushPose();
        ps.translate(casterPos.x, casterPos.y + 0.08, casterPos.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        float gR = 3.2F + r * 5.2F;
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 4.0F));
        emitDoubleQuad(ringVc, ps.last().pose(), ps.last().normal(), -gR, -gR, 0, gR, -gR, 0, gR, gR, 0, -gR, gR, 0,
                0, 0, 1, 1, 0.66F, 0.94F, 1.0F, 0.65F);
        emitDoubleQuad(mistVc, ps.last().pose(), ps.last().normal(), -gR * 1.25F, -gR * 1.25F, 0.02F, gR * 1.25F, -gR * 1.25F, 0.02F,
                gR * 1.25F, gR * 1.25F, 0.02F, -gR * 1.25F, gR * 1.25F, 0.02F, 0, 0, 1, 1, 0.80F, 0.96F, 1.0F, 0.44F);
        ps.popPose();

        // 3) 18 Manh bang & bong tuyet bi hut xoan oc tu mat dat len nhap vao khoi cau
        for (int i = 0; i < 18; i++) {
            float cyc = ((timeTicks * 0.044F + i * 0.137F) % 1.0F);
            float inv = 1.0F - cyc;
            double ang = (Math.PI * 2.0 * i / 18.0) * 2.0 + cyc * 4.4 + timeTicks * 0.05;
            double rad = inv * (6.8 + (i % 3) * 2.2) + orbRadius * 0.55;
            double y = Mth.lerp(cyc * cyc, casterPos.y + 0.4 + (i % 4) * 0.8, orbCenter.y);
            double x = casterPos.x + Math.cos(ang) * rad;
            double z = casterPos.z + Math.sin(ang) * rad;
            float sz = (0.34F + (i % 3) * 0.18F) * Mth.sin(cyc * (float) Math.PI);
            if (sz <= 0.04F) continue;

            ps.pushPose();
            ps.translate(x, y, z);
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 14.0F + i * 37.0F));
            if (i % 3 == 0) {
                emitDoubleQuad(flakeVc, ps.last().pose(), ps.last().normal(), -sz, -sz, 0, sz, -sz, 0, sz, sz, 0, -sz, sz, 0,
                        0, 0, 1, 1, 0.90F, 0.98F, 1.0F, 0.85F);
            } else {
                ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 11.0F + i * 23.0F));
                renderDoubleTaperedCrystal(ps, (i % 4 == 1) ? deep : crystal, -sz, 0, sz * 1.4F, sz * 0.48F, 1.0F);
            }
            ps.popPose();
        }

        // 4) 6 Luong gio nang luong xoan oc hut tu dat len
        for (int s = 0; s < 6; s++) {
            float baseAng = (float) (2.0 * Math.PI * s / 6.0) + timeTicks * 0.10F;
            Vec3 prev = null;
            for (int k = 0; k <= 7; k++) {
                float f = k / 7.0F;
                float rr = Mth.lerp(f, 5.2F, orbRadius * 0.72F);
                float a = baseAng + f * 2.5F;
                Vec3 pt = new Vec3(casterPos.x + Mth.cos(a) * rr,
                        Mth.lerp(f, casterPos.y + 0.3, orbCenter.y - orbRadius * 0.15),
                        casterPos.z + Mth.sin(a) * rr);
                if (prev != null) {
                    float w = 0.20F * Mth.sin(f * (float) Math.PI);
                    renderTaperedBolt(ps, windVc, prev, pt, w, w * 0.85F, 0.62F, 0.94F, 1.0F, 0.52F);
                }
                prev = pt;
            }
        }
    }

    public static void renderGlacialMeteorSphere(PoseStack ps, MultiBufferSource buffers, float radius, float timeTicks) {
        renderGeodesicGlacialCore(ps, buffers, radius, 1.0F, timeTicks);
    }

    /**
     * KHOI CAU BANG GEODESIC 80 MAT THONG NHAT (100% Solid Outward-Wound — ZERO Flicker, ZERO Faintness!):
     */
    public static void renderGeodesicGlacialCore(PoseStack ps, MultiBufferSource buffers,
                                                 float radius, float stageProgress, float timeTicks) {
        VertexConsumer geodeSolid = buffers.getBuffer(RenderType.entitySolid(TEX_SPHERE_FACET));
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer coreStar = glow(buffers, TEX_CORE_STAR);
        VertexConsumer swirlRing = trans(buffers, TEX_SWIRL_RING);
        VertexConsumer flakeVc = trans(buffers, TEX_SNOWFLAKE);

        float sp = Mth.clamp(stageProgress, 0.0F, 1.0F);
        float rotY = timeTicks * 1.85F;
        float rotX = timeTicks * 0.65F;

        // --- GIAI DOAN 1 (0..18%): HAT NANG LUONG SAO BANG KHOI TAO ---
        if (sp < 0.24F) {
            float starA = 1.0F - Mth.clamp((sp - 0.10F) / 0.14F, 0.0F, 1.0F);
            float coreR = radius * (1.25F - sp * 1.4F);
            for (int k = 0; k < 3; k++) {
                ps.pushPose();
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 3.0F + k * 60.0F));
                if (k == 2) ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                emitDoubleQuad(coreStar, ps.last().pose(), ps.last().normal(),
                        -coreR, -coreR, 0, coreR, -coreR, 0, coreR, coreR, 0, -coreR, coreR, 0,
                        0, 0, 1, 1, 0.90F, 0.98F, 1.0F, starA * 0.92F);
                ps.popPose();
            }
        }

        // --- GIAI DOAN 2..5 (10..100%): 1 KHOI GEODESIC 80 MAT + 12 LUOI BANG HAN CHET XOAY DONG NHAT! ---
        if (sp >= 0.08F) {
            float bodyGrow = Mth.clamp((sp - 0.08F) / 0.22F, 0.0F, 1.0F);
            float r = radius * (0.28F + 0.72F * bodyGrow);

            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(rotY));
            ps.mulPose(Axis.XP.rotationDegrees(rotX));

            // 1) 80 Mat Tam Giac Geodesic DAC KHOI (texture 256x256 ice_sphere_facet.png -> noi khoi pha le cuc sac!)
            Matrix4f m = ps.last().pose();
            Matrix3f nMat = ps.last().normal();
            int l = LightTexture.FULL_BRIGHT;
            for (int i = 0; i < 80; i++) {
                float[] v0 = GEODESIC_TRIS[i][0];
                float[] v1 = GEODESIC_TRIS[i][1];
                float[] v2 = GEODESIC_TRIS[i][2];
                float[] nm = GEODESIC_NORMALS[i];
                float sh = GEODESIC_SHADES[i];
                // Offset UV theo chi so mat de moi mat tam giac co hoa van pha le rieng biet!
                float uOff = ((i % 4) * 0.25F);
                float vOff = (((i / 4) % 4) * 0.25F);
                // Degenerate-4th-vertex quad = 1 tam giac phang hoan hao 100% outward CCW!
                geodeSolid.vertex(m, v0[0] * r, v0[1] * r, v0[2] * r).color(sh, Math.min(1F, sh * 1.04F), 1.0F, 1.0F)
                        .uv(uOff, vOff).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nm[0], nm[1], nm[2]).endVertex();
                geodeSolid.vertex(m, v1[0] * r, v1[1] * r, v1[2] * r).color(sh, Math.min(1F, sh * 1.04F), 1.0F, 1.0F)
                        .uv(uOff + 0.34F, vOff).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nm[0], nm[1], nm[2]).endVertex();
                geodeSolid.vertex(m, v2[0] * r, v2[1] * r, v2[2] * r).color(sh, Math.min(1F, sh * 1.04F), 1.0F, 1.0F)
                        .uv(uOff + 0.17F, vOff + 0.34F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nm[0], nm[1], nm[2]).endVertex();
                geodeSolid.vertex(m, v2[0] * r, v2[1] * r, v2[2] * r).color(sh, Math.min(1F, sh * 1.04F), 1.0F, 1.0F)
                        .uv(uOff + 0.17F, vOff + 0.34F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, nm[0], nm[1], nm[2]).endVertex();
            }

            // 2) 12 LUOI TINH THE BANG HAN CHAT VAO 12 DINH ICOSAHEDRON (Moc ra tu 38% -> 100%, xoay CUNG 1 KHOI!)
            if (sp >= 0.36F) {
                float bladeGrow = Mth.clamp((sp - 0.36F) / 0.42F, 0.0F, 1.0F);
                for (int i = 0; i < 12; i++) {
                    float[] dir = ICO_VERTS[i];
                    float len = r * (0.58F + (i % 3) * 0.14F) * bladeGrow;
                    float br  = r * (0.26F + (i % 2) * 0.05F) * bladeGrow;
                    if (len <= 0.1F) continue;
                    ps.pushPose();
                    // Cam sau goc vao 0.72*r de dinh lien khoi khong bao gio ho khe!
                    ps.translate(dir[0] * r * 0.72F, dir[1] * r * 0.72F, dir[2] * r * 0.72F);
                    orientPoseAlong(ps, new Vec3(dir[0], dir[1], dir[2]));
                    ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                    renderArcticPrismSpire(ps, (i % 3 == 0) ? deep : crystal, len, br);
                    ps.popPose();
                }
            }
            ps.popPose();
        }

        // --- 2 VONG GIO NANG LUONG TACH BIET HOAN TOAN (R = 1.52r & 1.84r — KHONG BAO GIO CAT VAO KHOI CAU!) ---
        for (int k = 0; k < 2; k++) {
            float rr = radius * (1.52F + k * 0.32F);
            float ra = (0.50F + 0.28F * sp) * (k == 0 ? 1.0F : 0.78F);
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees(k == 0 ? 24.0F : -32.0F));
            ps.mulPose(Axis.XP.rotationDegrees(90.0F + (k == 0 ? -18.0F : 22.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k == 0 ? 5.2F : -4.0F)));
            emitDoubleQuad(swirlRing, ps.last().pose(), ps.last().normal(),
                    -rr, -rr, 0, rr, -rr, 0, rr, rr, 0, -rr, rr, 0,
                    0, 0, 1, 1, k == 0 ? 0.85F : 0.56F, 0.96F, 1.0F, ra);
            ps.popPose();
        }

        // --- 14 MANH TINH THE & BONG TUYET BAY QUY DAO NGOAI (R = 1.48r..1.90r) ---
        if (sp >= 0.45F) {
            float shGrow = Mth.clamp((sp - 0.45F) / 0.35F, 0.0F, 1.0F);
            for (int i = 0; i < 14; i++) {
                float orbAng = (float) (2.0 * Math.PI * i / 14.0) + timeTicks * (0.075F + (i % 3) * 0.018F);
                float orbR = radius * (1.48F + (i % 3) * 0.20F);
                float tiltY = Mth.sin(orbAng * 2.0F + i) * radius * 0.65F;
                float sh = radius * (0.11F + (i % 3) * 0.035F) * shGrow;
                ps.pushPose();
                ps.translate(Mth.cos(orbAng) * orbR, tiltY, Mth.sin(orbAng) * orbR);
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 8.0F + i * 41F));
                if (i % 4 == 0) {
                    emitDoubleQuad(flakeVc, ps.last().pose(), ps.last().normal(), -sh, -sh, 0, sh, -sh, 0, sh, sh, 0, -sh, sh, 0,
                            0, 0, 1, 1, 0.90F, 0.98F, 1.0F, 0.82F);
                } else {
                    ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 6.0F + i * 29F));
                    renderDoubleTaperedCrystal(ps, (i % 3 == 0) ? deep : crystal, -sh, 0, sh * 1.5F, sh * 0.42F, 1.0F);
                }
                ps.popPose();
            }
        }
    }

    // =========================================================================
    // 5. [F] GLACIAL SLIPSTREAM — CLEAN, MINIMALIST GROUND FROST TRAIL (Don gian, gon dep!)
    //    Khong luoi truot 3D ruom ra, khong vay nhap nho; chi 1 dai suong bang mong gon bam sat de giay!
    // =========================================================================
    public static void renderGlacialSurfWake(PoseStack ps, MultiBufferSource buffers, float timeTicks, float playerYaw) {
        VertexConsumer mistVc = trans(buffers, TEX_FROST_MIST);
        VertexConsumer ringVc = trans(buffers, TEX_SWIRL_RING);

        ps.pushPose();
        ps.translate(0, 0.04F, 0);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 5.0F));
        emitDoubleQuad(mistVc, ps.last().pose(), ps.last().normal(),
                -0.95F, -0.95F, 0, 0.95F, -0.95F, 0, 0.95F, 0.95F, 0, -0.95F, 0.95F, 0,
                0, 0, 1, 1, 0.76F, 0.95F, 1.0F, 0.46F);
        emitDoubleQuad(ringVc, ps.last().pose(), ps.last().normal(),
                -0.76F, -0.76F, 0.015F, 0.76F, -0.76F, 0.015F, 0.76F, 0.76F, 0.015F, -0.76F, 0.76F, 0.015F,
                0, 0, 1, 1, 0.62F, 0.94F, 1.0F, 0.58F);
        ps.popPose();
    }

    /**
     * [C] TRAVELING FROST WAVE FRONT (Dau mui song bang chay doc mat dat ve phia muc tieu!):
     */
    public static void renderTravelingFrostWaveFront(PoseStack ps, MultiBufferSource buffers, float scale, float timeTicks) {
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer mist = trans(buffers, TEX_FROST_MIST);
        VertexConsumer swirl = trans(buffers, TEX_SWIRL_RING);

        ps.pushPose();
        // 3 mui bang nho nghieng ra phia truoc (+Z) tao dau mui song bang lao di!
        for (int k = -1; k <= 1; k++) {
            ps.pushPose();
            ps.translate(k * 0.68F, -0.10F, -Math.abs(k) * 0.45F);
            ps.mulPose(Axis.YP.rotationDegrees(k * 24.0F));
            ps.mulPose(Axis.XP.rotationDegrees(46.0F));
            renderArcticPrismSpire(ps, crystal, (k == 0 ? 2.1F : 1.55F) * (scale * 0.48F), 0.36F);
            ps.popPose();
        }
        // Suong lanh + vong xoan bam sat mat dat ngay dau song
        ps.translate(0, 0.08F, -0.25F);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 12.0F));
        float r = scale * 0.95F;
        emitDoubleQuad(mist, ps.last().pose(), ps.last().normal(), -r, -r, 0, r, -r, 0, r, r, 0, -r, r, 0, 0, 0, 1, 1, 0.80F, 0.96F, 1.0F, 0.68F);
        emitDoubleQuad(swirl, ps.last().pose(), ps.last().normal(), -r * 0.8F, -r * 0.8F, 0.02F, r * 0.8F, -r * 0.8F, 0.02F, r * 0.8F, r * 0.8F, 0.02F, -r * 0.8F, r * 0.8F, 0.02F, 0, 0, 1, 1, 0.72F, 0.96F, 1.0F, 0.55F);
        ps.popPose();
    }

    // =========================================================================
    // 6. TRUE 6-LAYER TEMPORAL ICE EXPLOSION SYSTEM (Chuan 100% bang phan tach Layer [56] & [57]!)
    //    Layer 1 (0..18%)  : Core Flash (ice_core_star)
    //    Layer 2 (4..52%)  : Inner Swirling Frost Ring (ice_swirl_ring)
    //    Layer 3 (6..64%)  : Small Fast Ice Shards (18 needle diamonds)
    //    Layer 4 (5..55%)  : Large Outward Radial Ice Blocks (8 faceted Arctic Prism blocks pointing OUTWARD!)
    //    Layer 5 (16..84%) : Outer Counter-Rotating Frost Wave Ring (ice_swirl_ring)
    //    Layer 6 (22..100%): Soft Billowing Frost Mist & 6-Point Snowflakes (lingers longest!)
    // =========================================================================
    public static void renderLayeredIceExplosion(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 center, float radius, float progress, long seed, float timeTicks) {
        Random rand = new Random(seed);
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer starGlow = glow(buffers, TEX_CORE_STAR);
        VertexConsumer ringGlow = trans(buffers, TEX_SWIRL_RING);
        VertexConsumer mistVc = trans(buffers, TEX_FROST_MIST);
        VertexConsumer flakeGlow = trans(buffers, TEX_SNOWFLAKE);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);

        // --- LAYER 1: CORE FLASH (0.00 -> 0.18 — Chop sang cuc sac, tat nhanh de khong che tinh the!) ---
        if (progress < 0.18F) {
            float p1 = progress / 0.18F;
            float fSize = radius * (0.28F + 0.55F * Mth.sin(p1 * (float) Math.PI));
            float a1 = (1.0F - p1 * p1) * 0.95F;
            for (int k = 0; k < 3; k++) {
                ps.pushPose();
                ps.translate(0, 0.55F, 0);
                if (k == 0) ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                else ps.mulPose(Axis.YP.rotationDegrees(k * 60.0F));
                emitDoubleQuad(starGlow, ps.last().pose(), ps.last().normal(),
                        -fSize, -fSize, 0, fSize, -fSize, 0, fSize, fSize, 0, -fSize, fSize, 0,
                        0, 0, 1, 1, 0.88F, 0.98F, 1.0F, a1);
                ps.popPose();
            }
        }

        // --- LAYER 2: INNER SWIRLING FROST RING (0.04 -> 0.52 — Vong nang luong trong xoay nhanh!) ---
        if (progress >= 0.03F && progress < 0.54F) {
            float p2 = (progress - 0.03F) / 0.51F;
            float rIn = radius * (0.18F + 0.68F * Mth.sin(p2 * (float) (Math.PI * 0.5)));
            float a2 = Mth.sin(Math.min(1.0F, p2 * 1.15F) * (float) Math.PI) * 0.88F;
            ps.pushPose();
            ps.translate(0, 0.14F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(p2 * 110.0F));
            emitDoubleQuad(ringGlow, ps.last().pose(), ps.last().normal(),
                    -rIn, -rIn, 0, rIn, -rIn, 0, rIn, rIn, 0, -rIn, rIn, 0,
                    0, 0, 1, 1, 0.72F, 0.96F, 1.0F, a2);
            ps.popPose();
        }

        // --- LAYER 4: LARGE OUTWARD RADIAL ICE BLOCKS (0.05 -> 0.58 — 8 khoi bang lon chĩa MUI NHON RA NGOAI!) ---
        if (progress >= 0.04F && progress < 0.60F) {
            float p4 = (progress - 0.04F) / 0.56F;
            float erupt = p4 < 0.22F ? (p4 / 0.22F) : (p4 > 0.72F ? (1.0F - p4) / 0.28F : 1.0F);
            int blockCount = radius >= 18.0F ? 14 : 8;
            for (int i = 0; i < blockCount; i++) {
                float a = (float) (2.0 * Math.PI * i / blockCount) + (rand.nextFloat() - 0.5F) * 0.28F;
                float dx = Mth.cos(a), dz = Mth.sin(a);
                float dist = radius * (0.20F + p4 * 0.28F);
                float h = Math.min(8.5F, radius * (0.34F + rand.nextFloat() * 0.18F)) * erupt;
                float br = Math.min(1.65F, radius * 0.085F) * (0.65F + 0.35F * erupt);
                float outYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
                float outPitch = 36.0F + rand.nextFloat() * 20.0F; // DUONG -> chia nhon RA NGOAI!

                ps.pushPose();
                ps.translate(dx * dist, -0.15F, dz * dist);
                ps.mulPose(Axis.YP.rotationDegrees(outYaw));
                ps.mulPose(Axis.XP.rotationDegrees(outPitch));
                renderArcticPrismSpire(ps, (i % 3 == 0) ? deep : crystal, h, br);
                ps.popPose();
            }
        }

        // --- LAYER 3: SMALL FAST ICE SHARDS (0.06 -> 0.66 — 18 manh bang kim nho ban tan ra ngoai!) ---
        if (progress >= 0.05F && progress < 0.68F) {
            float p3 = (progress - 0.05F) / 0.63F;
            float dragDist = 1.0F - (1.0F - p3) * (1.0F - p3); // ease-out drag!
            float sFade = p3 > 0.65F ? (1.0F - p3) / 0.35F : 1.0F;
            int shardCnt = radius >= 18.0F ? 28 : 18;
            for (int i = 0; i < shardCnt; i++) {
                double yaw = rand.nextDouble() * Math.PI * 2.0;
                double elev = 0.08 + rand.nextDouble() * 0.72;
                float spd = radius * (0.45F + rand.nextFloat() * 0.68F);
                double x = Math.cos(yaw) * Math.cos(elev) * spd * dragDist;
                double y = 0.4 + Math.sin(elev) * spd * dragDist - p3 * p3 * 2.2;
                double z = Math.sin(yaw) * Math.cos(elev) * spd * dragDist;
                float slen = (0.38F + rand.nextFloat() * 0.42F) * Math.min(2.0F, radius * 0.14F) * sFade;
                if (slen <= 0.05F) continue;

                ps.pushPose();
                ps.translate(x, Math.max(0.1, y), z);
                ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(yaw) + p3 * 240.0F));
                ps.mulPose(Axis.XP.rotationDegrees(45.0F + p3 * 180.0F + i * 27F));
                renderDoubleTaperedCrystal(ps, (i % 3 == 0) ? deep : crystal, -slen * 0.6F, 0, slen, slen * 0.24F, 1.0F);
                ps.popPose();
            }
        }

        // --- LAYER 5: OUTER SWIRLING FROST WAVE RING (0.16 -> 0.84 — Vong song ngoai xoay nguoc chieu!) ---
        if (progress >= 0.14F && progress < 0.86F) {
            float p5 = (progress - 0.14F) / 0.72F;
            float rOut = radius * (0.36F + 0.78F * Mth.sin(p5 * (float) (Math.PI * 0.5)));
            float a5 = (p5 < 0.20F ? p5 / 0.20F : (1.0F - p5) / 0.80F) * 0.82F;
            ps.pushPose();
            ps.translate(0, 0.28F + p5 * 0.35F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(-p5 * 95.0F));
            emitDoubleQuad(ringGlow, ps.last().pose(), ps.last().normal(),
                    -rOut, -rOut, 0, rOut, -rOut, 0, rOut, rOut, 0, -rOut, rOut, 0,
                    0, 0, 1, 1, 0.52F, 0.90F, 1.0F, a5);
            ps.popPose();
        }

        // --- LAYER 6: SOFT FROST MIST & 6-POINT SNOWFLAKES (0.20 -> 1.00 — Khoi lanh & tuyet luu lai lau nhat!) ---
        if (progress >= 0.18F) {
            float p6 = (progress - 0.18F) / 0.82F;
            float mAlpha = (p6 < 0.18F ? p6 / 0.18F : (1.0F - p6) / 0.82F) * 0.62F;
            int mistCnt = radius >= 18.0F ? 14 : 8;
            for (int i = 0; i < mistCnt; i++) {
                float a = (float) (2.0 * Math.PI * i / mistCnt) + (rand.nextFloat() - 0.5F) * 0.4F;
                float dist = radius * (0.28F + p6 * 0.62F) * (0.75F + rand.nextFloat() * 0.35F);
                float puffR = Math.min(6.2F, radius * (0.24F + p6 * 0.16F));
                ps.pushPose();
                ps.translate(Mth.cos(a) * dist, 0.35F + p6 * 1.45F + (i % 3) * 0.35F, Mth.sin(a) * dist);
                ps.mulPose(Axis.YP.rotationDegrees(i * 45.0F + p6 * 20.0F));
                ps.mulPose(Axis.XP.rotationDegrees(62.0F)); // Hoi nghieng bam dat mem mai!
                emitDoubleQuad(mistVc, ps.last().pose(), ps.last().normal(),
                        -puffR, -puffR, 0, puffR, -puffR, 0, puffR, puffR, 0, -puffR, puffR, 0,
                        0, 0, 1, 1, 0.84F, 0.97F, 1.0F, mAlpha);
                ps.popPose();
            }

            // 14 Bong tuyet 6 canh sac net bay luon len & tan bien cuoi cung!
            int flakeCnt = radius >= 18.0F ? 22 : 14;
            float fAlpha = (p6 < 0.15F ? p6 / 0.15F : (1.0F - p6) / 0.85F) * 0.88F;
            for (int i = 0; i < flakeCnt; i++) {
                float a = (float) (2.0 * Math.PI * i / flakeCnt) + i * 0.37F;
                float dist = radius * (0.22F + p6 * 0.72F) * (0.65F + (i % 4) * 0.15F);
                float fy = 0.65F + p6 * (2.6F + (i % 3) * 1.2F);
                float fs = (0.34F + (i % 3) * 0.14F) * Math.min(1.6F, radius * 0.12F);
                ps.pushPose();
                ps.translate(Mth.cos(a) * dist, fy, Mth.sin(a) * dist);
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 2.5F + i * 50F));
                ps.mulPose(Axis.ZP.rotationDegrees(p6 * 120.0F));
                emitDoubleQuad(flakeGlow, ps.last().pose(), ps.last().normal(),
                        -fs, -fs, 0, fs, -fs, 0, fs, fs, 0, -fs, fs, 0,
                        0, 0, 1, 1, 0.88F, 0.98F, 1.0F, fAlpha);
                ps.popPose();
            }
        }
        ps.popPose();
    }

    /**
     * [R] PHA 1 TU LUC (Tham khao anh [57] Panel 2: Cot sang troi giang xuong tam + 2 vong hoi tu!).
     */
    public static void renderIceAgeCastSkyBeam(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 center, float progress, float timeTicks) {
        VertexConsumer beamGlow = trans(buffers, TEX_BLIZZARD);
        VertexConsumer ringGlow = trans(buffers, TEX_SWIRL_RING);
        float beamR = 1.65F * (1.0F - progress * 0.35F);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);
        // Cot sang tu bau troi giang thang xuong tam Caster
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 12.0F));
        renderScrollingCylinderY(ps, beamGlow, 0.0F, 32.0F, beamR * 0.55F, beamR * 1.15F, 16,
                0.78F, 0.96F, 1.0F, 0.72F, (timeTicks * 0.16F) % 1.0F, 2.0F);
        ps.popPose();

        // 2 Vong nang luong thu hep & xoay nhanh quanh tam
        for (int k = 0; k < 2; k++) {
            float r = Mth.lerp(progress, 18.0F - k * 5.0F, 4.5F + k * 2.0F);
            ps.pushPose();
            ps.translate(0, 0.16F + k * 0.35F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k == 0 ? 7.0F : -5.5F)));
            emitDoubleQuad(ringGlow, ps.last().pose(), ps.last().normal(),
                    -r, -r, 0, r, -r, 0, r, r, 0, -r, r, 0,
                    0, 0, 1, 1, 0.65F, 0.95F, 1.0F, 0.80F);
            ps.popPose();
        }
        ps.popPose();
    }

    /**
     * [R] PHA 2 LANH DIA KY BANG HA 36 BLOCK (Chuan anh tham khao [54] & [55]):
     *  - Vong trung tam sac net quanh Caster (R=4.8b) + Vong ranh gioi ngoai (R=34.5b)
     *  - Luoi ran bang toa tia tu tam + Suong lanh mem bam dat + 42 bong tuyet 6 canh + 64 tia gio bao tuyet!
     */
    public static void renderVolumetricDomainBlizzard(PoseStack ps, MultiBufferSource buffers,
                                                      Vec3 center, float radius, float timeTicks) {
        VertexConsumer windGlow = trans(buffers, TEX_BLIZZARD);
        VertexConsumer ringGlow = trans(buffers, TEX_SWIRL_RING);
        VertexConsumer rimeVc = trans(buffers, TEX_ICE_RIME);
        VertexConsumer mistVc = trans(buffers, TEX_FROST_MIST);
        VertexConsumer flakeGlow = trans(buffers, TEX_SNOWFLAKE);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);

        // 1) VONG TRUNG TAM SANG SAC NET (R = 5.0b) + VONG RANH GIOI NGOAI (R = 34.5b) nhu anh [55]!
        ps.pushPose();
        ps.translate(0, 0.10F, 0);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        float innerR = 5.4F;
        emitDoubleQuad(ringGlow, ps.last().pose(), ps.last().normal(),
                -innerR, -innerR, 0, innerR, -innerR, 0, innerR, innerR, 0, -innerR, innerR, 0,
                0, 0, 1, 1, 0.86F, 0.98F, 1.0F, 0.85F);
        // Luoi ran bang toa tia tu tam
        float crackR = 13.5F;
        emitDoubleQuad(rimeVc, ps.last().pose(), ps.last().normal(),
                -crackR, -crackR, 0.02F, crackR, -crackR, 0.02F, crackR, crackR, 0.02F, -crackR, crackR, 0.02F,
                0, 0, 1, 1, 0.78F, 0.96F, 1.0F, 0.62F);
        // Vong ranh gioi lon ben ngoai
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 0.6F));
        float outerR = radius * 0.96F;
        emitDoubleQuad(ringGlow, ps.last().pose(), ps.last().normal(),
                -outerR, -outerR, 0.04F, outerR, -outerR, 0.04F, outerR, outerR, 0.04F, -outerR, outerR, 0.04F,
                0, 0, 1, 1, 0.56F, 0.92F, 1.0F, 0.72F);
        ps.popPose();

        // 2) 16 DAM SUONG LANH MEM BAM SAT MAT DAT PHU KHAP LANH DIA (reference [54] & [55]!)
        for (int i = 0; i < 16; i++) {
            float ang = (float) (2.0 * Math.PI * i / 16.0) + timeTicks * 0.012F;
            float r = (i % 2 == 0 ? 11.5F : 23.5F);
            float mr = 6.5F + (i % 3) * 2.0F;
            ps.pushPose();
            ps.translate(Mth.cos(ang) * r, 0.35F + (i % 2) * 0.45F, Mth.sin(ang) * r);
            ps.mulPose(Axis.XP.rotationDegrees(82.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 1.2F + i * 35F));
            emitDoubleQuad(mistVc, ps.last().pose(), ps.last().normal(),
                    -mr, -mr, 0, mr, -mr, 0, mr, mr, 0, -mr, mr, 0,
                    0, 0, 1, 1, 0.80F, 0.96F, 1.0F, 0.34F);
            ps.popPose();
        }

        // 3) 40 BONG TUYET 6 CANH & 64 TIA GIO BAO TUYET BAY CHEO BEN TRONG LANH DIA!
        for (int i = 0; i < 64; i++) {
            float seedAng = i * 2.39996F;
            float ringFrac = Mth.sqrt((i + 0.5F) / 64.0F);
            float r = ringFrac * (radius - 2.0F);
            float orbit = seedAng + timeTicks * (0.045F + (1.0F - ringFrac) * 0.035F);
            float y = 0.8F + ((i * 1.73F + timeTicks * 0.09F) % 12.0F);
            float x = Mth.cos(orbit) * r, z = Mth.sin(orbit) * r;
            float tx = -Mth.sin(orbit), tz = Mth.cos(orbit);
            float len = 2.6F + (i % 4) * 1.0F;
            renderTaperedBolt(ps, windGlow, new Vec3(x, y, z), new Vec3(x - tx * len, y + 0.55F, z - tz * len),
                    0.12F, 0.02F, 0.82F, 0.96F, 1.0F, 0.52F);

            if (i < 40) {
                float fs = 0.38F + (i % 3) * 0.16F;
                ps.pushPose();
                ps.translate(x, y + 0.5F, z);
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 3.0F + i * 40F));
                emitDoubleQuad(flakeGlow, ps.last().pose(), ps.last().normal(),
                        -fs, -fs, 0, fs, -fs, 0, fs, fs, 0, -fs, fs, 0,
                        0, 0, 1, 1, 0.90F, 0.99F, 1.0F, 0.78F);
                ps.popPose();
            }
        }
        ps.popPose();
    }

    /**
     * [R] PHA LANH DIA: Mui Khoan Bang bat dau tu tu hinh thanh tu be -> vua o do cao +48b (xa gap 3 lan!)
     */
    public static void renderDomainFormingDrill(PoseStack ps, MultiBufferSource buffers,
                                                Vec3 center, float domainProg, float timeTicks) {
        float drillScale = 0.16F + 0.44F * Mth.clamp(domainProg, 0.0F, 1.0F); // Tu tu lon dan tu 0.16x -> 0.60x!
        float drillY = 48.0F + Mth.sin(timeTicks * 0.25F) * 0.6F;
        float spinAngle = timeTicks * (4.5F + domainProg * 8.0F);
        renderGlacialDrillBody(ps, buffers, center, drillY, drillScale, spinAngle, true);
    }

    /**
     * [R] GLACIAL DRILL FINISHER (v5.1 — Do cao 48b [xa x3], lui len 56.5b lay da -> ban thang + song xung kich!):
     *  - colTicks 1..36  : Lon nhanh tu 0.60x -> 1.05x tai +48b, xoay cuc manh + VFX tu luc duoi dat!
     *  - colTicks 37..44 : Chuyen dong LUI LEN TREN NHE (+48.0b -> +56.5b) tao nhip nen uy luc!
     *  - colTicks 45..56 : BAN THANG TOC DO SIEU THANH (+56.5b -> -3.0b) + 4 vong song xung kich tren duong roi!
     *  - colTicks 57..70 : Cam sau vao tam ho hinh non & tan vo!
     */
    public static void renderSpinningGlacialDrill(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 center, float colTicks, float timeTicks) {
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer ringVc = trans(buffers, TEX_SWIRL_RING);
        VertexConsumer windVc = trans(buffers, TEX_BLIZZARD);
        VertexConsumer mistVc = trans(buffers, TEX_FROST_MIST);

        float chargeEnd = 36.0F;
        float recoilEnd = 44.0F;
        float impactTick = 56.0F;
        float endTick = 70.0F;

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);

        // --- A) VFX TU LUC PHU TRO DUOI MAT DAT (ticks 1..56) ---
        if (colTicks <= impactTick) {
            float cp = Mth.clamp(colTicks / chargeEnd, 0.0F, 1.0F);

            for (int k = 0; k < 3; k++) {
                float r = Mth.lerp(cp, 20.0F - k * 5.0F, 6.0F + k * 2.6F);
                float a = (0.45F + 0.42F * cp) * (1.0F - k * 0.14F);
                ps.pushPose();
                ps.translate(0, 0.14F + k * 0.40F, 0);
                ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k % 2 == 0 ? 1 : -1) * (6.0F + cp * 15.0F)));
                emitDoubleQuad(ringVc, ps.last().pose(), ps.last().normal(),
                        -r, -r, 0, r, -r, 0, r, r, 0, -r, r, 0,
                        0, 0, 1, 1, k == 0 ? 0.84F : 0.48F, 0.96F, 1.0F, a);
                ps.popPose();
            }

            // Luong khi hut xoay nguoc tu mat dat vuon len cao 48 block toi mui khoan!
            float beamR = 2.0F + cp * 1.8F;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 14.0F));
            renderScrollingCylinderY(ps, windVc, 0.1F, 48.0F, beamR * 1.4F, beamR * 0.55F, 16,
                    0.66F, 0.95F, 1.0F, 0.34F * cp, -(timeTicks * 0.24F) % 1.0F, 4.0F);
            ps.popPose();

            for (int i = 0; i < 16; i++) {
                float cyc = ((timeTicks * 0.052F + i * 0.17F) % 1.0F);
                float ang = (float) (2.0 * Math.PI * i / 16.0) + cyc * 5.2F;
                float r = (1.0F - cyc) * 12.0F + 1.8F;
                float y = 0.5F + cyc * 46.0F;
                float sz = 0.52F * Mth.sin(cyc * (float) Math.PI);
                if (sz <= 0.05F) continue;
                ps.pushPose();
                ps.translate(Mth.cos(ang) * r, y, Mth.sin(ang) * r);
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 18.0F + i * 30F));
                renderDoubleTaperedCrystal(ps, (i % 2 == 0) ? crystal : deep, -sz, 0, sz * 1.4F, sz * 0.4F, 1.0F);
                ps.popPose();
            }

            ps.pushPose();
            ps.translate(0, 0.28F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            float mr = 8.5F + cp * 4.5F;
            emitDoubleQuad(mistVc, ps.last().pose(), ps.last().normal(),
                    -mr, -mr, 0, mr, -mr, 0, mr, mr, 0, -mr, mr, 0,
                    0, 0, 1, 1, 0.80F, 0.96F, 1.0F, 0.45F * cp);
            ps.popPose();
        }

        // --- B) KHOI MUI KHOAN BANG: TU LUC (+48b) -> LUI LEN NHE (+56.5b) -> BAN THANG XUONG (-3b)! ---
        float drillScale;
        float drillY;
        float spinAngle;
        if (colTicks <= chargeEnd) {
            float cp = Mth.clamp(colTicks / chargeEnd, 0.0F, 1.0F);
            drillScale = 0.60F + 0.45F * Mth.sin(cp * (float) (Math.PI * 0.5));
            drillY = 48.0F + Mth.sin(timeTicks * 0.35F) * 0.5F;
            spinAngle = cp * cp * 1850.0F;
        } else if (colTicks <= recoilEnd) {
            // Chuyen dong LUI LEN TREN NHE (Anticipation Recoil: +48.0 -> +56.5b!)
            float rp = Mth.clamp((colTicks - chargeEnd) / (recoilEnd - chargeEnd), 0.0F, 1.0F);
            float easeOut = 1.0F - (1.0F - rp) * (1.0F - rp);
            drillScale = 1.05F + easeOut * 0.08F;
            drillY = 48.0F + easeOut * 8.5F;
            spinAngle = 1850.0F + (colTicks - chargeEnd) * 58.0F;
        } else if (colTicks <= impactTick) {
            // BAN THANG XUONG DUOI TOC DO SIEU THANH (+56.5b -> -3.0b) + 4 VONG SONG XUNG KICH TREN DUONG ROI!
            float dp = Mth.clamp((colTicks - recoilEnd) / (impactTick - recoilEnd), 0.0F, 1.0F);
            drillScale = 1.12F;
            drillY = Mth.lerp(dp * dp, 56.5F, -3.0F);
            spinAngle = 2314.0F + (colTicks - recoilEnd) * 85.0F;

            // 4 Vong song xung kich nhe tren duong bay xuong!
            for (int m = 0; m < 4; m++) {
                float my = drillY + 4.5F + m * 6.5F;
                if (my > 58.0F) continue;
                float mr = 4.2F + m * 2.4F + dp * 3.0F;
                float ma = Math.max(0.15F, 0.78F - m * 0.14F);
                ps.pushPose();
                ps.translate(0, my, 0);
                ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                ps.mulPose(Axis.ZP.rotationDegrees(spinAngle * 0.35F + m * 40F));
                emitDoubleQuad(ringVc, ps.last().pose(), ps.last().normal(),
                        -mr, -mr, 0, mr, -mr, 0, mr, mr, 0, -mr, mr, 0,
                        0, 0, 1, 1, 0.84F, 0.97F, 1.0F, ma);
                ps.popPose();
            }
        } else {
            float fp = Mth.clamp((colTicks - impactTick) / (endTick - impactTick), 0.0F, 1.0F);
            drillScale = Math.max(0.05F, 1.08F * (1.0F - fp));
            drillY = -3.0F;
            spinAngle = 3334.0F;
        }
        ps.popPose();

        if (drillScale > 0.05F) {
            renderGlacialDrillBody(ps, buffers, center, drillY, drillScale, spinAngle, false);
        }
    }

    private static void renderGlacialDrillBody(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 center, float drillY, float drillScale,
                                               float spinAngle, boolean subtleRings) {
        VertexConsumer crystal = prismSolid(buffers);
        VertexConsumer deep = deepSolid(buffers);
        VertexConsumer ringVc = trans(buffers, TEX_SWIRL_RING);

        float drillH = 24.0F * drillScale;
        float drillR = 6.2F * drillScale;

        ps.pushPose();
        ps.translate(center.x, center.y + drillY, center.z);
        ps.mulPose(Axis.YP.rotationDegrees(spinAngle));

        // 1) Than Mui Khoan loi Sapphire-Violet dam sac net (tuong phan cuc manh tren nen troi sang!)
        ps.pushPose();
        ps.translate(0, drillH, 0);
        ps.mulPose(Axis.XP.rotationDegrees(180.0F));
        renderArcticPrismSpire(ps, deep, drillH, drillR);
        ps.popPose();

        // 2) 4 Luoi Xoan Oc Mui Khoan Arctic Prism chay doc than!
        for (int f = 0; f < 4; f++) {
            float baseA = (float) (Math.PI * 0.5 * f);
            for (int seg = 0; seg < 6; seg++) {
                float t0 = seg / 6.0F;
                float y = t0 * drillH * 0.92F;
                float rad = drillR * (0.24F + t0 * 0.95F);
                float ang = baseA + t0 * 4.4F;
                float bladeH = drillH * 0.28F;
                float bladeR = drillR * (0.16F + t0 * 0.16F);

                ps.pushPose();
                ps.translate(Mth.cos(ang) * rad, y, Mth.sin(ang) * rad);
                ps.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(-ang) + 25.0F));
                ps.mulPose(Axis.XP.rotationDegrees(52.0F));
                renderArcticPrismSpire(ps, (seg % 2 == 0) ? crystal : deep, bladeH, bladeR);
                ps.popPose();
            }
        }

        // 3) 2 Vong gio nen xoay quanh phan tren mui khoan
        for (int r = 0; r < 2; r++) {
            float ry = drillH * (0.45F + r * 0.34F);
            float rr = drillR * (1.28F + r * 0.38F);
            ps.pushPose();
            ps.translate(0, ry, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            emitDoubleQuad(ringVc, ps.last().pose(), ps.last().normal(),
                    -rr, -rr, 0, rr, -rr, 0, rr, rr, 0, -rr, rr, 0,
                    0, 0, 1, 1, 0.72F, 0.96F, 1.0F, subtleRings ? 0.38F : 0.65F);
            ps.popPose();
        }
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

    /**
     * HAKI BA VUONG 2-PASS GON SAC (Compact Razor Lightning — khong qua bu che man hinh!):
     */
    public static void render2PassHakiFrostBurst(PoseStack ps, MultiBufferSource buffers,
                                                 Vec3 center, float radius, float progress, long seed) {
        float fade = progress > 0.62F ? Mth.clamp((1.0F - progress) / 0.38F, 0.0F, 1.0F) : 1.0F;
        float reach = radius * (0.25F + 0.75F * Mth.sin(Math.min(1.0F, progress * 2.1F) * (float) (Math.PI * 0.5)));
        VertexConsumer glowVc = glow(buffers, TEX_HAKI_GLOW);
        VertexConsumer inkBlack = solidCutout(buffers);
        Random rand = new Random(seed);

        int boltCount = radius <= 2.0F ? 7 : 16;
        float baseThick = radius <= 2.0F ? 0.10F : 0.24F;
        for (int b = 0; b < boltCount; b++) {
            double yaw = (Math.PI * 2.0 * b) / boltCount + (rand.nextDouble() - 0.5) * 0.30;
            double pitch = (rand.nextDouble() - 0.35) * 0.85;
            Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
            Vec3 prev = center;
            int segs = 5;
            for (int s = 1; s <= segs; s++) {
                float f = s / (float) segs;
                float jag = (radius <= 2.0F ? 0.28F : 0.72F) * f;
                Vec3 next = center.add(dir.scale(reach * f))
                        .add((rand.nextDouble() - 0.5) * jag, (rand.nextDouble() - 0.5) * jag * 0.8, (rand.nextDouble() - 0.5) * jag);
                float wGlow = (baseThick - f * baseThick * 0.62F) * (0.65F + 0.35F * fade);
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
                // Chuyen sac bang pha le muot theo cao do & anh sang (0% o ban co disco!)
                float vFrac = (st + 0.5F) / (float) stacks; // 0 = dinh trang bang, 1 = day xanh sapphire
                float rimShade = 0.88F + 0.12F * Mth.cos(th0);
                float r = Mth.clamp(Mth.lerp(vFrac, 0.88F, 0.16F) * rimShade, 0.10F, 1.0F);
                float g = Mth.clamp(Mth.lerp(vFrac, 0.98F, 0.48F) * rimShade, 0.28F, 1.0F);
                float b = Mth.clamp(Mth.lerp(vFrac, 1.00F, 0.88F) * rimShade, 0.55F, 1.0F);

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
