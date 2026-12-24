package com.pikafruit.client.render;

import com.magufruit.MaguFruitMod;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pikafruit.skill.PikaSkillManager;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * ENGINE VFX LASER PHAT SANG KHONG NHUA — PIKA PIKA NO MI v7.3 (RADIANT PRISM & YATA OVERHAUL):
 *  - Tia Laser Hinh Tru Tron Muot (16 mat):
 *      (1) Loi tru trang tinh khiet unlit (RenderType.beaconBeam — 0 bong den, 0 khe toi!)
 *      (2) Lop vo plasma vang chanh nhe nhang bay bong (RenderType.eyes additive — chuan image_38f296.png!)
 *      (3) Lop hao quang mem ngoai cung + soi plasma manh + vong recoil tron sieu mong + sao '+' lap lanh!
 *  - Vu No Cau Vang 4 Pha (renderStarDomeBlast):
 *      (A) Loe sao '+' + 2 vong tron dong tam -> (B) Cau trang-vang ruc + 2 cau phu ben suon
 *      -> (C) Vo cau an mon pixel 1:1 (ep phap tuyen (0,1,0) chong toi day!) + 18 manh vo 3D bay ra ngoai
 *      -> (D) Dau Chu Thap '+' sieu manh & sac!
 *  - Tenrai Ultimate: 36 Ngoi Sao '+' & Vong Tron Mong tren bau troi sau lung (BO HAN hinh cay kiem xau!).
 *  - Yata no Kagami: 5 Guong Mat Troi 12 canh tron muot + Duong net dut dinh huong Frame 1!
 */
public final class PikaProceduralMeshes {
    public static final ResourceLocation TEX_LASER_CORE   = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_laser_core.png");
    public static final ResourceLocation TEX_LASER_SHEATH = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_laser_sheath.png");
    public static final ResourceLocation TEX_SPARKLE_STAR = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_sparkle_star.png");
    public static final ResourceLocation TEX_SOLAR_RING   = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_solar_ring.png");
    public static final ResourceLocation TEX_MIRROR_OCT   = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_mirror_oct.png");
    public static final ResourceLocation TEX_SOLAR_DOME   = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_solar_dome.png");
    public static final ResourceLocation TEX_DOME_EROSION = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_dome_erosion_4x4.png");
    public static final ResourceLocation TEX_MARK_RETICLE = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_mark_reticle.png");

    private PikaProceduralMeshes() {}

    public static VertexConsumer coreUnlit(MultiBufferSource buf, ResourceLocation tex) {
        return buf.getBuffer(RenderType.beaconBeam(tex, false));
    }

    public static VertexConsumer glow(MultiBufferSource buf, ResourceLocation tex) {
        return buf.getBuffer(RenderType.eyes(tex));
    }

    public static VertexConsumer trans(MultiBufferSource buf, ResourceLocation tex) {
        return buf.getBuffer(RenderType.entityTranslucent(tex));
    }

    // =========================================================================
    // 1. WEIGHTLESS SMOOTH 16-SEGMENT ROUND CYLINDRICAL LASER (CHUAN image_38f296.png!)
    // =========================================================================
    public static void renderVolumetricGoldenLaser(PoseStack ps, MultiBufferSource buffers,
                                                   Vec3 start, Vec3 end, float radius,
                                                   float progress, float timeTicks, int tier) {
        Vec3 delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.08F) return;

        float fade = progress > 0.58F ? Mth.clamp((1.0F - progress) / 0.42F, 0.0F, 1.0F) : 1.0F;
        float snap = progress < 0.10F ? Mth.lerp(progress / 0.10F, 0.40F, 1.12F) : 1.0F;
        float r = Math.max(0.035F, radius * snap * (0.30F + 0.70F * fade));

        VertexConsumer whiteCoreVc = coreUnlit(buffers, TEX_LASER_CORE);
        VertexConsumer auraVc      = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer ringVc      = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc      = glow(buffers, TEX_SPARKLE_STAR);

        float scroll = -(timeTicks * 0.42F) % 1.0F;
        float vTiles = Math.max(1.0F, len * 0.24F);

        ps.pushPose();
        ps.translate(start.x, start.y, start.z);
        MaguProceduralMeshes.orientPoseAlong(ps, delta.scale(1.0 / len));

        // LAYER 1: Pure Blinding Incandescent WHITE Core Cylinder (16 smooth round segments, 100% unlit!)
        if (fade > 0.12F) {
            renderRoundTubeZ(ps, whiteCoreVc, 0.0F, len, r * 0.44F, r * 0.40F, 16,
                    1.0F, 0.99F, 0.94F, 1.0F, scroll * 1.5F, vTiles);
        }

        // LAYER 2: Luminous Weightless Lemon-Gold Plasma Cylinder (16 smooth round segments, additive unlit!)
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 11.0F));
        renderRoundTubeZ(ps, auraVc, 0.0F, len, r * 0.86F, r * 0.78F, 16,
                1.0F, 0.95F, 0.36F, fade * 0.78F, scroll, vTiles);
        ps.popPose();

        // LAYER 3: Airy Soft Feather Bloom Halo (16 smooth round segments, ethereal weightless aura!)
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotationDegrees(-timeTicks * 7.0F));
        renderRoundTubeZ(ps, auraVc, 0.0F, len, r * 1.38F, r * 1.24F, 16,
                1.0F, 0.88F, 0.22F, fade * 0.32F, scroll * 0.7F, vTiles * 0.8F);
        ps.popPose();

        // EXTRA VFX (Delicate & Glowing — NOT heavy plastic!):
        // a) 2 Razor-thin glowing spiral plasma filaments for tier >= 1
        if (tier >= 1 && len > 2.2F) {
            int segs = Math.min(28, Math.max(10, (int) (len * 0.75F)));
            for (int h = 0; h < 2; h++) {
                Vec3 prev = null;
                float hPhase = h * (float) Math.PI + timeTicks * 0.62F;
                for (int s = 0; s <= segs; s++) {
                    float f = s / (float) segs;
                    float z = f * len;
                    float ang = f * len * 0.85F + hPhase;
                    float hr = r * (1.28F + 0.22F * Mth.sin(f * (float) Math.PI));
                    Vec3 pt = new Vec3(Mth.cos(ang) * hr, Mth.sin(ang) * hr, z);
                    if (prev != null) {
                        MaguProceduralMeshes.renderTaperedLightningSegment(ps, auraVc, prev, pt,
                                r * 0.11F, r * 0.11F, 1.0F, 0.98F, 0.68F, fade * 0.80F);
                    }
                    prev = pt;
                }
            }
        }

        // b) Razor-thin smooth circular glowing Recoil Rings (RenderType.eyes -> zero muddy olive!)
        int ringCount = tier >= 2 ? 4 : (tier == 1 ? 3 : 2);
        for (int k = 0; k < ringCount; k++) {
            float rz = Math.min(len * 0.82F, 0.45F + k * (tier >= 2 ? 2.5F : 1.6F) + progress * 1.8F);
            float rr = r * (2.4F + k * 0.45F) * (0.78F + 0.38F * progress);
            ps.pushPose();
            ps.translate(0, 0, rz);
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k % 2 == 0 ? 12F : -12F) + k * 35F));
            emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.96F, 0.58F, fade * (0.76F - k * 0.12F));
            ps.popPose();
        }

        // c) Razor '+' Muzzle Starburst + Twinkling Sparkles floating lightly along the beam!
        render3DCrossFlare(ps, starVc, 0, 0, 0.12F, r * 3.4F, r * 3.4F, fade * 0.92F);
        int spCount = Math.min(8, Math.max(2, (int) (len / 5.5F)));
        for (int sp = 0; sp < spCount; sp++) {
            float sf = (sp + 0.5F) / spCount;
            float sz = sf * len;
            float tw = 0.50F + 0.50F * Mth.sin(timeTicks * 2.2F + sp * 2.5F);
            float sa = sp * 2.3F + timeTicks * 0.22F;
            float sr = r * (1.20F + (sp % 3) * 0.45F);
            render3DCrossFlare(ps, starVc, Mth.cos(sa) * sr, Mth.sin(sa) * sr, sz, r * 1.25F * tw, r * 1.25F * tw, fade * tw * 0.85F);
        }

        ps.popPose();
    }

    // =========================================================================
    // 2. SIGNATURE 4-PHASE ANIME SOLAR DOME BLAST (FIX ALL 4 VISUAL FLAWS + FLANK DOMES + 3D SHARDS!)
    // =========================================================================
    public static void renderStarDomeBlast(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 center, float maxRadius, float progress, float timeTicks,
                                           boolean withPreFlash) {
        renderStarDomeBlastInternal(ps, buffers, center, maxRadius, progress, timeTicks, withPreFlash, true);
    }

    private static void renderStarDomeBlastInternal(PoseStack ps, MultiBufferSource buffers,
                                                    Vec3 center, float maxRadius, float progress, float timeTicks,
                                                    boolean withPreFlash, boolean drawVerticalNeedle) {
        VertexConsumer starVc   = glow(buffers, TEX_SPARKLE_STAR);
        VertexConsumer coreVc   = coreUnlit(buffers, TEX_LASER_CORE);
        VertexConsumer auraVc   = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer ringVc   = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer erodeVc  = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_DOME_EROSION));
        VertexConsumer domeGlow = glow(buffers, TEX_SOLAR_DOME);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);

        // --- PHASE A (0.00 .. 0.22): PRE-FLASH RAZOR '+' + 2 SMOOTH CIRCULAR GLOWING RINGS ---
        if (withPreFlash && progress < 0.24F) {
            float p = Mth.clamp(progress / 0.22F, 0.0F, 1.0F);
            float sSin = Mth.sin(p * (float) Math.PI);
            float starSc = maxRadius * (0.48F + 1.10F * sSin);
            render3DCrossFlare(ps, starVc, 0, 0, 0, starSc, starSc * 1.20F, 0.98F);
            for (int k = 0; k < 2; k++) {
                float rr = maxRadius * (0.36F + 0.48F * p) * (k == 0 ? 1.0F : 0.68F);
                for (int pl = 0; pl < 2; pl++) {
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (k == 0 ? 10F : -14F) + pl * 90.0F));
                    emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.95F, 0.52F, 0.88F * sSin);
                    ps.popPose();
                }
            }
            if (progress < 0.20F) {
                ps.popPose();
                return;
            }
        }

        // --- PHASE B & C: SMOOTH ROUND BLAZING SPHERE -> UNLIT PIXEL VOXEL EROSION + FLANK SUB-DOMES + 3D SHARDS! ---
        float detP = withPreFlash ? Mth.clamp((progress - 0.20F) / 0.80F, 0.0F, 1.0F) : progress;
        float ease = 1.0F - (1.0F - detP) * (1.0F - detP) * (1.0F - detP);
        float curR = Math.max(0.35F, maxRadius * (0.32F + 0.68F * ease));
        float fade = detP > 0.72F ? Mth.clamp((1.0F - detP) / 0.28F, 0.0F, 1.0F) : 1.0F;

        if (detP < 0.86F) {
            int frameIdx = Math.min(14, Math.max(0, (int) Math.floor((detP / 0.86F) * 14.99F)));
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 2.2F));
            // 1) Seamless solid unlit white-cream inner core (ZERO U=0/1 seam!)
            if (detP < 0.34F) {
                float coreR = curR * (0.88F - detP * 0.6F);
                renderSmoothUnlitSphere(ps, coreVc, coreR, 14, 20, 1.0F, 0.99F, 0.90F, 1.0F);
            }
            // 2) Smooth 16x22 Pixelated Voxel Erosion Sphere with UPWARD NORMALS (0,1,0) -> ZERO dark shadow underside!
            renderFlipbookErodedSphere(ps, erodeVc, curR, 16, 22, frameIdx);
            // 3) Soft Additive Golden Outer Bloom Halo (compensates bloom cleanly even without shaders!)
            float bloomA = Mth.clamp((1.0F - detP / 0.75F) * 0.52F, 0.0F, 0.52F);
            if (bloomA > 0.03F) {
                renderSmoothUnlitSphere(ps, domeGlow, curR * 1.12F, 14, 20, 1.0F, 0.92F, 0.28F, bloomA);
            }
            ps.popPose();

            // 4) 2 Flanking Mini Solar Sub-Domes on big explosions (matches image_485bb6.jpg!)
            if (maxRadius >= 8.0F && detP < 0.74F) {
                int subFrame = Math.min(14, frameIdx + 1);
                for (int s = 0; s < 2; s++) {
                    float side = (s == 0) ? -1.0F : 1.0F;
                    float sr = curR * (0.34F + s * 0.05F);
                    ps.pushPose();
                    ps.translate(side * curR * 0.98F, -curR * 0.18F, side * curR * 0.22F);
                    renderFlipbookErodedSphere(ps, erodeVc, sr, 10, 14, subFrame);
                    if (bloomA > 0.05F) {
                        renderSmoothUnlitSphere(ps, domeGlow, sr * 1.12F, 8, 12, 1.0F, 0.92F, 0.28F, bloomA * 0.85F);
                    }
                    ps.popPose();
                }
            }
        }

        // --- 18 DETACHED 3D GLOWING ORANGE/YELLOW SHARDS FLYING OUTWARD (image_485b8f & image_485b6f!) ---
        if (detP > 0.24F) {
            float sp = Mth.clamp((detP - 0.24F) / 0.76F, 0.0F, 1.0F);
            float sFade = 1.0F - sp;
            int shardCount = maxRadius >= 7.0F ? 18 : 10;
            for (int i = 0; i < shardCount; i++) {
                float a = (float) (2.0 * Math.PI * i / shardCount) + (i % 3) * 0.35F;
                float elev = 0.14F + (i % 5) * 0.24F;
                float cosE = Mth.cos(elev);
                float dist = curR * (0.85F + 0.72F * sp) + (i % 3) * 0.45F;
                float sx = Mth.cos(a) * cosE * dist;
                float sy = Mth.sin(elev) * dist + sp * 1.4F;
                float sz = Mth.sin(a) * cosE * dist;
                float szScale = (0.28F + maxRadius * 0.045F) * (0.6F + 0.4F * sFade);
                ps.pushPose();
                ps.translate(sx, sy, sz);
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 14.0F + i * 47.0F));
                ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 11.0F + i * 31.0F));
                emitQuadBoth(auraVc, ps.last().pose(), ps.last().normal(),
                        -szScale, -szScale * 0.55F, 0, szScale, -szScale * 0.40F, 0,
                        szScale * 0.75F, szScale * 0.65F, 0, -szScale * 0.65F, szScale * 0.50F, 0,
                        0, 0, 1, 1, 1.0F, 0.68F + (i % 2) * 0.22F, 0.08F + (i % 2) * 0.15F, sFade * 0.92F, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }
        }

        // --- PHASE D: RAZOR SKY-PIERCING NEEDLE + GIANT CRISP '+' CROSS (image_485b6f.jpg!) ---
        float crossAlpha = detP > 0.74F ? Mth.clamp((1.0F - detP) / 0.26F, 0.0F, 1.0F) : 0.96F;
        if (drawVerticalNeedle) {
            float needleH = maxRadius * (2.6F + 1.5F * ease);
            // Smooth unlit white core vertical needle + golden aura (ZERO dark seams!)
            ps.pushPose();
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            renderRoundTubeZ(ps, coreVc, -maxRadius * 0.25F, needleH, curR * 0.075F * crossAlpha, 0.015F, 12,
                    1.0F, 0.99F, 0.90F, 1.0F, -(timeTicks * 0.30F) % 1.0F, 2.0F);
            renderRoundTubeZ(ps, auraVc, -maxRadius * 0.25F, needleH, curR * 0.16F * crossAlpha, 0.03F, 12,
                    1.0F, 0.92F, 0.30F, crossAlpha * 0.85F, -(timeTicks * 0.30F) % 1.0F, 2.0F);
            ps.popPose();
        }
        if (detP > 0.34F) {
            float cf = Mth.clamp((detP - 0.34F) / 0.22F, 0.0F, 1.0F) * crossAlpha;
            render3DCrossFlare(ps, starVc, 0, curR * 0.14F, 0, maxRadius * 1.95F, maxRadius * 2.35F, cf);
        }

        // --- 2 RAZOR-THIN SMOOTH CIRCULAR GROUND RINGS ---
        for (int k = 0; k < 2; k++) {
            float rr = curR * (1.28F + k * 0.24F);
            ps.pushPose();
            ps.translate(0, 0.10F + k * 0.06F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k == 0 ? 5F : -7F)));
            emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.94F, 0.45F, fade * (k == 0 ? 0.85F : 0.55F));
            ps.popPose();
        }

        // --- 14 RAZOR LIGHT-NEEDLE STREAKS SHOOTING OUTWARD ---
        int needles = maxRadius >= 7.0F ? 14 : 8;
        for (int i = 0; i < needles; i++) {
            float a = (float) (2.0 * Math.PI * i / needles) + (i % 3) * 0.22F;
            float elev = 0.12F + (i % 4) * 0.28F;
            float cosE = Mth.cos(elev);
            Vec3 dir = new Vec3(Mth.cos(a) * cosE, Mth.sin(elev), Mth.sin(a) * cosE);
            Vec3 p0 = dir.scale(curR * (0.72F + 0.35F * detP));
            Vec3 p1 = dir.scale(curR * (1.46F + 0.68F * detP));
            MaguProceduralMeshes.renderTaperedLightningSegment(ps, auraVc, p0, p1,
                    0.075F * fade, 0.015F, 1.0F, 0.98F, 0.72F, fade * 0.92F);
        }

        ps.popPose();
    }

    // =========================================================================
    // 3. [Z] 5-STAGE OVERCHARGE FINGERTIP VISUALS (ALL UNLIT GLOW!)
    // =========================================================================
    public static void renderFingerStageCharge(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 pos, int chargeTicks, float timeTicks) {
        int stage = PikaSkillManager.getLaserStageForTicks(chargeTicks);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);
        float pulse = 1.0F + 0.10F * Mth.sin(timeTicks * (0.8F + stage * 0.45F));

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);

        float starR = (0.30F + stage * 0.28F) * pulse;
        render3DCrossFlare(ps, starVc, 0, 0, 0, starR, starR, 0.96F);

        if (stage >= 2) {
            int rings = Math.min(3, stage - 1);
            for (int k = 0; k < rings; k++) {
                float cyc = ((timeTicks * (0.07F + stage * 0.02F) + k / (float) rings) % 1.0F);
                float rr = Mth.lerp(cyc, 0.95F + stage * 0.36F, 0.15F);
                float ra = Mth.sin(cyc * (float) Math.PI) * 0.85F;
                ps.pushPose();
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (k % 2 == 0 ? 12F : -14F)));
                ps.mulPose(Axis.XP.rotationDegrees(35F + k * 45F));
                emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.95F, 0.48F, ra);
                ps.popPose();
            }
        }

        if (stage >= 3) {
            int cnt = stage * 2;
            for (int i = 0; i < cnt; i++) {
                float cyc = ((timeTicks * (0.08F + stage * 0.015F) + i / (float) cnt) % 1.0F);
                float orbR = (1.0F - cyc) * (0.9F + stage * 0.35F);
                float ang = i * 1.15F + cyc * 7.5F + timeTicks * 0.35F;
                render3DCrossFlare(ps, starVc, Mth.cos(ang) * orbR, Mth.sin(ang * 1.4F) * orbR * 0.55F, Mth.sin(ang) * orbR,
                        0.28F * Mth.sin(cyc * (float) Math.PI), 0.28F * Mth.sin(cyc * (float) Math.PI), 0.92F);
            }
        }

        if (stage >= 5) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 16.0F));
            ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 8.0F));
            emitCenteredQuadBoth(mirVc, ps, 1.45F * pulse, 1.0F, 0.96F, 0.55F, 0.90F);
            ps.popPose();
        }
        ps.popPose();
    }

    // =========================================================================
    // 4. [B] TENRAI — SKY OF 36 GLOWING '+' STARS & SMOOTH RINGS (ZERO UGLY SWORD STICKS!)
    // =========================================================================
    public static void renderTenraiSkyStars(PoseStack ps, MultiBufferSource buffers,
                                            Vec3 groundCenter, double apexY, float lookYaw,
                                            int seed, int bTicks, float pt, float timeTicks) {
        float chargeP = Mth.clamp((bTicks + pt) / 100.0F, 0.0F, 1.0F);
        float fadeOut = bTicks > 140 ? Mth.clamp(1.0F - (bTicks - 140 + pt) / 16.0F, 0.0F, 1.0F) : 1.0F;
        if (fadeOut <= 0.02F) return;

        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);

        // 1) Smooth glowing circular Sun-Ring under Kizaru's feet in the sky & ground perimeter ring (25b)!
        ps.pushPose();
        ps.translate(groundCenter.x, apexY - 0.12, groundCenter.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 3.5F));
        emitCenteredQuadBoth(mirVc, ps, 4.4F * Math.min(1.0F, chargeP * 4.0F), 1.0F, 0.96F, 0.52F, 0.85F * fadeOut);
        ps.popPose();

        ps.pushPose();
        ps.translate(groundCenter.x, groundCenter.y + 0.14, groundCenter.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(-timeTicks * 2.0F));
        emitCenteredQuadBoth(ringVc, ps, 25.0F * (0.40F + 0.60F * Math.min(1.0F, chargeP * 2.5F)),
                1.0F, 0.92F, 0.35F, 0.65F * fadeOut);
        ps.popPose();

        // 2) 36 BLAZING '+' STARS SPREAD WIDE ACROSS THE SKY CANOPY BEHIND & ABOVE KIZARU!
        for (int i = 0; i < 36; i++) {
            float appearFrac = (i / 36.0F) * 0.45F;
            if (chargeP < appearFrac) continue;
            float gGrow = Mth.clamp((chargeP - appearFrac) / 0.14F, 0.0F, 1.0F);
            Vec3 starPos = PikaSkillManager.computeTenraiSkyStarPos(groundCenter, apexY, lookYaw, seed, i);

            float twinkle = 0.72F + 0.28F * Mth.sin(timeTicks * (0.55F + (i % 5) * 0.18F) + i * 1.7F);
            float sScale = (1.65F + 1.45F * chargeP) * gGrow * twinkle;
            float vib = (bTicks >= 60 && bTicks < 100) ? Mth.sin(timeTicks * 4.2F + i) * 0.16F : 0.0F;

            // Razor 4-point '+' Star shining in the sky!
            render3DCrossFlare(ps, starVc, (float) starPos.x + vib, (float) starPos.y, (float) starPos.z,
                    sScale, sScale * 1.18F, 0.95F * fadeOut * gGrow);

            // Thin smooth circular halo ring around every star!
            ps.pushPose();
            ps.translate(starPos.x + vib, starPos.y, starPos.z);
            ps.mulPose(Axis.YP.rotationDegrees(-lookYaw + (i % 3 - 1) * 18.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (i % 2 == 0 ? 6F : -6F)));
            emitCenteredQuadBoth(ringVc, ps, sScale * 0.62F, 1.0F, 0.94F, 0.48F, 0.68F * fadeOut * gGrow);
            ps.popPose();
        }
    }

    /** Supernova '+' flash on sky star / Yata mirror the instant it fires a laser! */
    public static void renderSkyStarFlash(PoseStack ps, MultiBufferSource buffers,
                                          Vec3 pos, float maxScale, float progress, float timeTicks) {
        float s = Mth.sin(progress * (float) Math.PI);
        float alpha = (1.0F - progress) * 0.96F;
        if (alpha <= 0.03F) return;
        float r = maxScale * (0.45F + 0.85F * s);
        render3DCrossFlare(ps, glow(buffers, TEX_SPARKLE_STAR), (float) pos.x, (float) pos.y, (float) pos.z, r, r * 1.15F, alpha);
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        for (int k = 0; k < 2; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 12.0F + k * 90.0F));
            emitCenteredQuadBoth(glow(buffers, TEX_SOLAR_RING), ps, r * 0.68F, 1.0F, 0.96F, 0.55F, alpha * 0.85F);
            ps.popPose();
        }
        ps.popPose();
    }

    /** Yata no Kagami Frame 1 thin dashed glowing guide-lines (image_38109e.jpg!) */
    public static void renderDashedGuideLine(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 start, Vec3 end, float width, float progress, float timeTicks, int showTargetDot) {
        Vec3 delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.2F) return;
        float alpha = (progress < 0.18F ? progress / 0.18F : (1.0F - progress)) * 0.88F;
        if (alpha <= 0.03F) return;

        VertexConsumer auraVc = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        Vec3 dir = delta.scale(1.0 / len);

        float dashLen = 1.4F;
        float gapLen = 1.6F;
        float step = dashLen + gapLen;
        float scroll = (timeTicks * 0.35F) % step;
        for (float d = scroll; d < len - 0.3F; d += step) {
            float d2 = Math.min(len, d + dashLen);
            MaguProceduralMeshes.renderTaperedLightningSegment(ps, auraVc, start.add(dir.scale(d)), start.add(dir.scale(d2)),
                    width, width, 1.0F, 0.96F, 0.55F, alpha);
        }
        if (showTargetDot == 1) {
            render3DCrossFlare(ps, starVc, (float) end.x, (float) end.y, (float) end.z, 1.45F, 1.45F, alpha);
        }
    }

    public static void renderTenraiFinalCrossBeam(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 groundCenter, Vec3 skyTop, float maxRadius,
                                                  float progress, float timeTicks) {
        // Draw single clean grand sky beam (avoid overlapping duplicate needle inside renderStarDomeBlast!)
        renderVolumetricGoldenLaser(ps, buffers, skyTop, groundCenter, 3.0F, progress, timeTicks, 2);
        renderStarDomeBlastInternal(ps, buffers, groundCenter, maxRadius, progress, timeTicks, false, false);
    }

    // =========================================================================
    // 5. ROUNDED 12-PETAL SUN-MIRRORS, SMOOTH LIGHT CLONES, RETICLES, SWORD ARCS
    // =========================================================================
    public static void renderOctagonalMirror(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 pos, float radius, float progress, float yawDeg, float timeTicks) {
        float grow = progress < 0.12F ? (progress / 0.12F) : (progress > 0.82F ? (1.0F - progress) / 0.18F : 1.0F);
        if (grow <= 0.02F) return;
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.XP.rotationDegrees(22.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 4.5F));
        emitCenteredQuadBoth(mirVc, ps, radius * grow, 1.0F, 0.96F, 0.52F, 0.94F * grow);
        render3DCrossFlare(ps, starVc, 0, 0, 0, radius * 0.55F * grow, radius * 0.55F * grow, 0.82F * grow);
        ps.popPose();
    }

    /** Smooth rounded luminous golden silhouette (no blocky sharp brown-shaded cubes!) */
    public static void renderGoldenAfterimage(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 feetPos, float yawDeg, float starScale, float progress, float timeTicks) {
        float alpha = (1.0F - progress) * 0.86F;
        if (alpha <= 0.04F) return;
        VertexConsumer auraVc = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);

        ps.pushPose();
        ps.translate(feetPos.x, feetPos.y, feetPos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        // Smooth rounded glowing torso/legs aura cylinder + radiant sphere head!
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        renderRoundTubeZ(ps, auraVc, 0.05F, 1.38F, 0.32F, 0.26F, 12, 1.0F, 0.94F, 0.42F, alpha * 0.82F, -(timeTicks * 0.2F) % 1.0F, 1.0F);
        ps.popPose();
        ps.translate(0, 1.56F, 0);
        renderSmoothUnlitSphere(ps, auraVc, 0.26F, 8, 12, 1.0F, 0.98F, 0.78F, alpha * 0.92F);
        ps.popPose();

        if (progress < 0.48F) {
            render3DCrossFlare(ps, starVc, (float) feetPos.x, (float) feetPos.y + 1.0F, (float) feetPos.z,
                    starScale * (1.0F - progress * 1.7F), starScale * (1.0F - progress * 1.7F), alpha);
        }
    }

    public static void renderLightClones(PoseStack ps, MultiBufferSource buffers,
                                         Vec3 center, int rTicks, int recastTicks, float timeTicks) {
        float conv = recastTicks > 0 ? Mth.clamp(recastTicks / 7.0F, 0.0F, 1.0F) : 0.0F;
        float orbitR = Mth.lerp(conv, 5.2F, 0.85F);
        float prog = recastTicks > 7 ? Mth.clamp((recastTicks - 7) / 9.0F, 0.0F, 1.0F) : 0.15F;
        for (int i = 0; i < 4; i++) {
            double ang = (Math.PI * 0.5 * i) + timeTicks * 0.08;
            Vec3 cPos = center.add(Math.cos(ang) * orbitR, 0.05, Math.sin(ang) * orbitR);
            float yaw = (float) Math.toDegrees(Math.atan2(-Math.cos(ang), -Math.sin(ang)));
            renderGoldenAfterimage(ps, buffers, cPos, yaw, 1.8F, prog, timeTicks);
        }
    }

    public static void renderYasakaniHalo(PoseStack ps, MultiBufferSource buffers, Vec3 playerPos, float timeTicks) {
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);
        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        ps.pushPose();
        ps.translate(playerPos.x, playerPos.y + 1.45, playerPos.z);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 6.0F));
        emitCenteredQuadBoth(ringVc, ps, 3.4F, 1.0F, 0.95F, 0.45F, 0.82F);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        emitCenteredQuadBoth(mirVc, ps, 2.5F, 1.0F, 0.96F, 0.55F, 0.76F);
        render3DCrossFlare(ps, starVc, 0, 0, 0, 2.6F, 2.6F, 0.88F);
        ps.popPose();
    }

    public static void renderShockwaveRing(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float maxRadius, float progress, float timeTicks) {
        float ease = 1.0F - (1.0F - progress) * (1.0F - progress);
        float r = Math.max(0.25F, maxRadius * (0.15F + 0.85F * ease));
        float a = (1.0F - progress) * 0.88F;
        if (a <= 0.03F) return;
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 6.0F));
        emitCenteredQuadBoth(glow(buffers, TEX_SOLAR_RING), ps, r, 1.0F, 0.95F, 0.45F, a);
        ps.popPose();
    }

    public static void renderLightSwordArc(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float scale, float progress, float yawDeg) {
        float a = (1.0F - progress) * 0.92F;
        float r = scale * (0.62F + 0.38F * progress);
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(24.0F));
        ps.mulPose(Axis.XP.rotationDegrees(82.0F));
        emitCenteredQuadBoth(glow(buffers, TEX_SOLAR_RING), ps, r, 1.0F, 0.95F, 0.48F, a);
        emitCenteredQuadBoth(glow(buffers, TEX_SPARKLE_STAR), ps, r * 0.65F, 1.0F, 0.98F, 0.78F, a * 0.82F);
        ps.popPose();
    }

    public static void renderLightMarkReticle(PoseStack ps, MultiBufferSource buffers, Vec3 targetTop, float timeTicks) {
        float pulse = 0.82F + 0.12F * Mth.sin(timeTicks * 0.35F);
        ps.pushPose();
        ps.translate(targetTop.x, targetTop.y + 0.50, targetTop.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 5.0F));
        emitCenteredQuadBoth(trans(buffers, TEX_MARK_RETICLE), ps, pulse, 1.0F, 0.95F, 0.42F, 0.95F);
        ps.popPose();
    }

    // =========================================================================
    // LOW-LEVEL UNLIT SMOOTH SPHERES, UPWARD-NORMAL ERODED SPHERE, 16-SEG TUBES & CROSS FLARES
    // =========================================================================
    private static void renderSmoothUnlitSphere(PoseStack ps, VertexConsumer vc, float radius, int rings, int sectors,
                                                float r, float g, float b, float a) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        for (int i = 0; i < rings; i++) {
            float p0 = (float) (Math.PI * i / rings - Math.PI * 0.5);
            float p1 = (float) (Math.PI * (i + 1) / rings - Math.PI * 0.5);
            float v0 = i / (float) rings, v1 = (i + 1) / (float) rings;
            for (int j = 0; j < sectors; j++) {
                float t0 = (float) (2.0 * Math.PI * j / sectors);
                float t1 = (float) (2.0 * Math.PI * (j + 1) / sectors);
                float u0 = j / (float) sectors, u1 = (j + 1) / (float) sectors;
                emitSphColor(vc, m, n, radius, p0, t0, u0, v0, r, g, b, a, l);
                emitSphColor(vc, m, n, radius, p0, t1, u1, v0, r, g, b, a, l);
                emitSphColor(vc, m, n, radius, p1, t1, u1, v1, r, g, b, a, l);
                emitSphColor(vc, m, n, radius, p1, t0, u0, v1, r, g, b, a, l);
            }
        }
    }

    private static void renderFlipbookErodedSphere(PoseStack ps, VertexConsumer vc, float radius, int rings, int sectors, int frameIdx) {
        int col = frameIdx % 4;
        int row = frameIdx / 4;
        float uMin = col * 0.25F + 0.002F;
        float uMax = (col + 1) * 0.25F - 0.002F;
        float vMin = row * 0.25F + 0.002F;
        float vMax = (row + 1) * 0.25F - 0.002F;

        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;

        for (int i = 0; i < rings; i++) {
            float p0 = (float) (Math.PI * i / rings - Math.PI * 0.5);
            float p1 = (float) (Math.PI * (i + 1) / rings - Math.PI * 0.5);
            float vf0 = Mth.lerp(i / (float) rings, vMin, vMax);
            float vf1 = Mth.lerp((i + 1) / (float) rings, vMin, vMax);
            for (int j = 0; j < sectors; j++) {
                float t0 = (float) (2.0 * Math.PI * j / sectors);
                float t1 = (float) (2.0 * Math.PI * (j + 1) / sectors);
                float uf0 = Mth.lerp(j / (float) sectors, uMin, uMax);
                float uf1 = Mth.lerp((j + 1) / (float) sectors, uMin, uMax);
                // Upward-forced normal (0,1,0) eliminates muddy bottom shading on entityCutoutNoCull!
                emitSphColor(vc, m, n, radius, p0, t0, uf0, vf0, 1.0F, 1.0F, 1.0F, 1.0F, l);
                emitSphColor(vc, m, n, radius, p0, t1, uf1, vf0, 1.0F, 1.0F, 1.0F, 1.0F, l);
                emitSphColor(vc, m, n, radius, p1, t1, uf1, vf1, 1.0F, 1.0F, 1.0F, 1.0F, l);
                emitSphColor(vc, m, n, radius, p1, t0, uf0, vf1, 1.0F, 1.0F, 1.0F, 1.0F, l);
            }
        }
    }

    private static void emitSphColor(VertexConsumer vc, Matrix4f m, Matrix3f n, float r, float phi, float theta,
                                     float u, float v, float cr, float cg, float cb, float ca, int l) {
        float nx = Mth.cos(phi) * Mth.cos(theta);
        float ny = Mth.sin(phi);
        float nz = Mth.cos(phi) * Mth.sin(theta);
        // Upward normal (0, 1, 0) guarantees uniform radiant self-lit anime brightness!
        vc.vertex(m, nx * r, ny * r, nz * r).color(cr, cg, cb, ca).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, 1, 0).endVertex();
    }

    private static void render3DCrossFlare(PoseStack ps, VertexConsumer starVc,
                                           float x, float y, float z, float rx, float ry, float alpha) {
        if (alpha <= 0.04F || rx <= 0.04F) return;
        ps.pushPose();
        ps.translate(x, y, z);
        for (int k = 0; k < 2; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(k * 90.0F));
            emitQuadBoth(starVc, ps.last().pose(), ps.last().normal(),
                    -rx, -ry, 0, rx, -ry, 0, rx, ry, 0, -rx, ry, 0,
                    0, 0, 1, 1, 1.0F, 0.97F, 0.72F, alpha, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        emitCenteredQuadBoth(starVc, ps, rx, 1.0F, 0.97F, 0.72F, alpha * 0.90F);
        ps.popPose();
        ps.popPose();
    }

    private static void renderRoundTubeZ(PoseStack ps, VertexConsumer vc, float z0, float z1,
                                         float r0, float r1, int segs,
                                         float cr, float cg, float cb, float ca,
                                         float vScroll, float vTiles) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (2.0 * Math.PI * i / segs);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            emitQuadBoth(vc, m, n,
                    c0 * r0, s0 * r0, z0, c1 * r0, s1 * r0, z0,
                    c1 * r1, s1 * r1, z1, c0 * r1, s0 * r1, z1,
                    i / (float) segs, vScroll, (i + 1) / (float) segs, vScroll + vTiles, cr, cg, cb, ca, l);
        }
    }

    private static void emitCenteredQuadBoth(VertexConsumer vc, PoseStack ps, float r,
                                             float cr, float cg, float cb, float a) {
        emitQuadBoth(vc, ps.last().pose(), ps.last().normal(),
                -r, -r, 0, r, -r, 0, r, r, 0, -r, r, 0,
                0, 0, 1, 1, cr, cg, cb, a, LightTexture.FULL_BRIGHT);
    }

    private static void emitQuadBoth(VertexConsumer vc, Matrix4f m, Matrix3f n,
                                     float x0, float y0, float z0, float x1, float y1, float z1,
                                     float x2, float y2, float z2, float x3, float y3, float z3,
                                     float u0, float v0, float u1, float v1,
                                     float r, float g, float b, float a, int l) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, 1, 0).endVertex();

        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, -1, 0).endVertex();
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, -1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, -1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, -1, 0).endVertex();
    }
}
