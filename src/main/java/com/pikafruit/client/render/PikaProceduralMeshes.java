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
 * ENGINE VFX LASER PHAT SANG KHONG NHUA — PIKA PIKA NO MI v7.3.2:
 *  - Thu gon duong kinh ong laser hinh tru (~0.72x) cho thanh manh, sac net nhu anh 2!
 *  - Sua triet de loi fade cua RenderType.eyes (GL_ONE, GL_ONE bo qua alpha -> nhan truc tiep he so mo vao RGB!).
 *  - Loi tru trang (beaconBeam) thu nho muot ban kinh theo fade thay vi tat phut dot ngot!
 *  - Them Icon Choang 3D (pika_stun_icon.png) quay tren dau muc tieu bi [G] Solar Flash lam choang 2.5s!
 *  - Toi uu FPS cho 15 vu no lien hoan cua [F+Z] 73 block!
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
    public static final ResourceLocation TEX_STUN_ICON    = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_stun_icon.png");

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
    // 1. SLEEK WEIGHTLESS 16-SEGMENT ROUND CYLINDRICAL LASER (RGB-FADED ADDITIVE!)
    // =========================================================================
    public static void renderVolumetricGoldenLaser(PoseStack ps, MultiBufferSource buffers,
                                                   Vec3 start, Vec3 end, float radius,
                                                   float progress, float timeTicks, int tier) {
        Vec3 delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.08F) return;

        float fade = progress > 0.56F ? Mth.clamp((1.0F - progress) / 0.44F, 0.0F, 1.0F) : 1.0F;
        if (fade <= 0.02F) return;
        float snap = progress < 0.10F ? Mth.lerp(progress / 0.10F, 0.42F, 1.10F) : 1.0F;
        // Thu gon duong kinh ong laser (~0.72x) cho nhe nhang, thanh thoat, khong bi nang ne!
        float r = Math.max(0.024F, radius * 0.72F * snap * (0.28F + 0.72F * fade));

        VertexConsumer whiteCoreVc = coreUnlit(buffers, TEX_LASER_CORE);
        VertexConsumer auraVc      = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer ringVc      = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc      = glow(buffers, TEX_SPARKLE_STAR);

        float scroll = -(timeTicks * 0.42F) % 1.0F;
        float vTiles = Math.max(1.0F, len * 0.24F);

        ps.pushPose();
        ps.translate(start.x, start.y, start.z);
        MaguProceduralMeshes.orientPoseAlong(ps, delta.scale(1.0 / len));

        // LAYER 1: Pure Incandescent WHITE Core Cylinder — tapers smoothly to 0 with fade (no abrupt pop!)
        float coreR = r * 0.40F * fade;
        if (coreR > 0.008F) {
            renderRoundTubeZ(ps, whiteCoreVc, 0.0F, len, coreR, coreR * 0.90F, 16,
                    1.0F, 0.99F, 0.94F, 1.0F, scroll * 1.5F, vTiles);
        }

        // LAYER 2: Luminous Weightless Lemon-Gold Plasma Cylinder (RGB scaled by fade*0.62 for airy glow!)
        float g2 = fade * 0.62F;
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 11.0F));
        renderRoundTubeZ(ps, auraVc, 0.0F, len, r * 0.80F, r * 0.72F, 16,
                1.0F * g2, 0.95F * g2, 0.34F * g2, 1.0F, scroll, vTiles);
        ps.popPose();

        // LAYER 3: Soft Ethereal Feather Halo (RGB scaled by fade*0.24!)
        float g3 = fade * 0.24F;
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotationDegrees(-timeTicks * 7.0F));
        renderRoundTubeZ(ps, auraVc, 0.0F, len, r * 1.28F, r * 1.15F, 16,
                1.0F * g3, 0.88F * g3, 0.20F * g3, 1.0F, scroll * 0.7F, vTiles * 0.8F);
        ps.popPose();

        // Delicate spiral plasma filaments for tier >= 1
        if (tier >= 1 && len > 2.2F) {
            float gf = fade * 0.65F;
            int segs = Math.min(26, Math.max(10, (int) (len * 0.72F)));
            for (int h = 0; h < 2; h++) {
                Vec3 prev = null;
                float hPhase = h * (float) Math.PI + timeTicks * 0.62F;
                for (int s = 0; s <= segs; s++) {
                    float f = s / (float) segs;
                    float z = f * len;
                    float ang = f * len * 0.85F + hPhase;
                    float hr = r * (1.22F + 0.20F * Mth.sin(f * (float) Math.PI));
                    Vec3 pt = new Vec3(Mth.cos(ang) * hr, Mth.sin(ang) * hr, z);
                    if (prev != null) {
                        MaguProceduralMeshes.renderTaperedLightningSegment(ps, auraVc, prev, pt,
                                r * 0.10F, r * 0.10F, 1.0F * gf, 0.98F * gf, 0.65F * gf, 1.0F);
                    }
                    prev = pt;
                }
            }
        }

        // Razor-thin smooth circular Recoil Rings (RGB faded smoothly!)
        int ringCount = tier >= 2 ? 4 : (tier == 1 ? 3 : 2);
        for (int k = 0; k < ringCount; k++) {
            float rz = Math.min(len * 0.82F, 0.45F + k * (tier >= 2 ? 2.4F : 1.5F) + progress * 1.7F);
            float rr = r * (2.4F + k * 0.44F) * (0.78F + 0.36F * progress);
            float gr = fade * (0.64F - k * 0.10F);
            if (gr <= 0.02F) continue;
            ps.pushPose();
            ps.translate(0, 0, rz);
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k % 2 == 0 ? 12F : -12F) + k * 35F));
            emitCenteredQuadBoth(ringVc, ps, rr, 1.0F * gr, 0.96F * gr, 0.54F * gr, 1.0F);
            ps.popPose();
        }

        // Razor '+' Muzzle Starburst + Twinkling Sparkles
        render3DCrossFlare(ps, starVc, 0, 0, 0.12F, r * 3.3F, r * 3.3F, fade * 0.85F);
        int spCount = Math.min(7, Math.max(2, (int) (len / 5.8F)));
        for (int sp = 0; sp < spCount; sp++) {
            float sf = (sp + 0.5F) / spCount;
            float sz = sf * len;
            float tw = 0.48F + 0.52F * Mth.sin(timeTicks * 2.2F + sp * 2.5F);
            float sa = sp * 2.3F + timeTicks * 0.22F;
            float sr = r * (1.18F + (sp % 3) * 0.42F);
            render3DCrossFlare(ps, starVc, Mth.cos(sa) * sr, Mth.sin(sa) * sr, sz, r * 1.2F * tw, r * 1.2F * tw, fade * tw * 0.72F);
        }

        ps.popPose();
    }

    // =========================================================================
    // 2. SIGNATURE 4-PHASE ANIME SOLAR DOME BLAST (RGB-FADED + FPS OPTIMIZED!)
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
            float starSc = maxRadius * (0.48F + 1.05F * sSin);
            render3DCrossFlare(ps, starVc, 0, 0, 0, starSc, starSc * 1.18F, 0.92F * sSin);
            float gr = 0.72F * sSin;
            for (int k = 0; k < 2; k++) {
                float rr = maxRadius * (0.36F + 0.48F * p) * (k == 0 ? 1.0F : 0.68F);
                for (int pl = 0; pl < 2; pl++) {
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (k == 0 ? 10F : -14F) + pl * 90.0F));
                    emitCenteredQuadBoth(ringVc, ps, rr, 1.0F * gr, 0.95F * gr, 0.50F * gr, 1.0F);
                    ps.popPose();
                }
            }
            if (progress < 0.20F) {
                ps.popPose();
                return;
            }
        }

        // --- PHASE B & C: BLAZING SPHERE -> PIXEL VOXEL EROSION + FLANK SUB-DOMES + 3D SHARDS! ---
        float detP = withPreFlash ? Mth.clamp((progress - 0.20F) / 0.80F, 0.0F, 1.0F) : progress;
        float ease = 1.0F - (1.0F - detP) * (1.0F - detP) * (1.0F - detP);
        float curR = Math.max(0.35F, maxRadius * (0.32F + 0.68F * ease));
        float fade = detP > 0.72F ? Mth.clamp((1.0F - detP) / 0.28F, 0.0F, 1.0F) : 1.0F;

        int sphR = maxRadius >= 10.0F ? 14 : 11;
        int sphS = maxRadius >= 10.0F ? 20 : 16;

        if (detP < 0.86F) {
            int frameIdx = Math.min(14, Math.max(0, (int) Math.floor((detP / 0.86F) * 14.99F)));
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 2.2F));
            if (detP < 0.34F) {
                float coreR = curR * (0.86F - detP * 0.65F);
                renderSmoothUnlitSphere(ps, coreVc, coreR, sphR - 2, sphS - 4, 1.0F, 0.99F, 0.90F, 1.0F);
            }
            renderFlipbookErodedSphere(ps, erodeVc, curR, sphR, sphS, frameIdx);
            float bloomI = Mth.clamp((1.0F - detP / 0.75F) * 0.38F, 0.0F, 0.38F);
            if (bloomI > 0.02F) {
                renderSmoothUnlitSphere(ps, domeGlow, curR * 1.10F, sphR - 2, sphS - 4,
                        1.0F * bloomI, 0.92F * bloomI, 0.28F * bloomI, 1.0F);
            }
            ps.popPose();

            if (maxRadius >= 9.0F && detP < 0.74F) {
                int subFrame = Math.min(14, frameIdx + 1);
                for (int s = 0; s < 2; s++) {
                    float side = (s == 0) ? -1.0F : 1.0F;
                    float sr = curR * (0.34F + s * 0.05F);
                    ps.pushPose();
                    ps.translate(side * curR * 0.98F, -curR * 0.18F, side * curR * 0.22F);
                    renderFlipbookErodedSphere(ps, erodeVc, sr, 9, 13, subFrame);
                    if (bloomI > 0.04F) {
                        renderSmoothUnlitSphere(ps, domeGlow, sr * 1.10F, 8, 12,
                                0.85F * bloomI, 0.78F * bloomI, 0.24F * bloomI, 1.0F);
                    }
                    ps.popPose();
                }
            }
        }

        // Detached 3D Glowing Shards flying outward (FPS-balanced count!)
        if (detP > 0.24F) {
            float sp = Mth.clamp((detP - 0.24F) / 0.76F, 0.0F, 1.0F);
            float sFade = (1.0F - sp) * 0.82F;
            int shardCount = maxRadius >= 9.0F ? 16 : 9;
            for (int i = 0; i < shardCount; i++) {
                float a = (float) (2.0 * Math.PI * i / shardCount) + (i % 3) * 0.35F;
                float elev = 0.14F + (i % 5) * 0.24F;
                float cosE = Mth.cos(elev);
                float dist = curR * (0.85F + 0.72F * sp) + (i % 3) * 0.45F;
                float sx = Mth.cos(a) * cosE * dist;
                float sy = Mth.sin(elev) * dist + sp * 1.4F;
                float sz = Mth.sin(a) * cosE * dist;
                float szScale = (0.28F + maxRadius * 0.042F) * (0.6F + 0.4F * (1.0F - sp));
                ps.pushPose();
                ps.translate(sx, sy, sz);
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 14.0F + i * 47.0F));
                ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 11.0F + i * 31.0F));
                emitQuadBoth(auraVc, ps.last().pose(), ps.last().normal(),
                        -szScale, -szScale * 0.55F, 0, szScale, -szScale * 0.40F, 0,
                        szScale * 0.75F, szScale * 0.65F, 0, -szScale * 0.65F, szScale * 0.50F, 0,
                        0, 0, 1, 1, 1.0F * sFade, (0.68F + (i % 2) * 0.22F) * sFade, (0.08F + (i % 2) * 0.14F) * sFade, 1.0F, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }
        }

        // --- PHASE D: RAZOR SKY-PIERCING NEEDLE + GIANT CRISP '+' CROSS ---
        float crossAlpha = detP > 0.74F ? Mth.clamp((1.0F - detP) / 0.26F, 0.0F, 1.0F) : 0.94F;
        if (drawVerticalNeedle && crossAlpha > 0.04F) {
            float needleH = maxRadius * (2.5F + 1.4F * ease);
            ps.pushPose();
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
            renderRoundTubeZ(ps, coreVc, -maxRadius * 0.25F, needleH, curR * 0.055F * crossAlpha, 0.012F, 10,
                    1.0F, 0.99F, 0.90F, 1.0F, -(timeTicks * 0.30F) % 1.0F, 2.0F);
            float ga = crossAlpha * 0.65F;
            renderRoundTubeZ(ps, auraVc, -maxRadius * 0.25F, needleH, curR * 0.12F * crossAlpha, 0.025F, 10,
                    1.0F * ga, 0.92F * ga, 0.30F * ga, 1.0F, -(timeTicks * 0.30F) % 1.0F, 2.0F);
            ps.popPose();
        }
        if (detP > 0.34F) {
            float cf = Mth.clamp((detP - 0.34F) / 0.22F, 0.0F, 1.0F) * crossAlpha;
            render3DCrossFlare(ps, starVc, 0, curR * 0.14F, 0, maxRadius * 1.90F, maxRadius * 2.25F, cf);
        }

        // 2 Razor-thin smooth circular ground rings (RGB faded!)
        for (int k = 0; k < 2; k++) {
            float rr = curR * (1.28F + k * 0.24F);
            float gr = fade * (k == 0 ? 0.75F : 0.48F);
            if (gr <= 0.02F) continue;
            ps.pushPose();
            ps.translate(0, 0.10F + k * 0.06F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k == 0 ? 5F : -7F)));
            emitCenteredQuadBoth(ringVc, ps, rr, 1.0F * gr, 0.94F * gr, 0.45F * gr, 1.0F);
            ps.popPose();
        }

        // Radiating razor light-needle streaks (RGB faded!)
        int needles = maxRadius >= 9.0F ? 12 : 7;
        float gn = fade * 0.80F;
        for (int i = 0; i < needles; i++) {
            float a = (float) (2.0 * Math.PI * i / needles) + (i % 3) * 0.22F;
            float elev = 0.12F + (i % 4) * 0.28F;
            float cosE = Mth.cos(elev);
            Vec3 dir = new Vec3(Mth.cos(a) * cosE, Mth.sin(elev), Mth.sin(a) * cosE);
            Vec3 p0 = dir.scale(curR * (0.72F + 0.35F * detP));
            Vec3 p1 = dir.scale(curR * (1.44F + 0.65F * detP));
            MaguProceduralMeshes.renderTaperedLightningSegment(ps, auraVc, p0, p1,
                    0.065F * fade, 0.014F, 1.0F * gn, 0.98F * gn, 0.70F * gn, 1.0F);
        }

        ps.popPose();
    }

    // =========================================================================
    // 3. [Z] / [C] Phase 3 / [V] FINGERTIP STARBURST CHARGE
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

        float starR = (0.28F + stage * 0.26F) * pulse;
        render3DCrossFlare(ps, starVc, 0, 0, 0, starR, starR, 0.92F);

        if (stage >= 2) {
            int rings = Math.min(3, stage - 1);
            for (int k = 0; k < rings; k++) {
                float cyc = ((timeTicks * (0.07F + stage * 0.02F) + k / (float) rings) % 1.0F);
                float rr = Mth.lerp(cyc, 0.90F + stage * 0.34F, 0.14F);
                float ra = Mth.sin(cyc * (float) Math.PI) * 0.72F;
                ps.pushPose();
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (k % 2 == 0 ? 12F : -14F)));
                ps.mulPose(Axis.XP.rotationDegrees(35F + k * 45F));
                emitCenteredQuadBoth(ringVc, ps, rr, 1.0F * ra, 0.95F * ra, 0.48F * ra, 1.0F);
                ps.popPose();
            }
        }

        if (stage >= 3) {
            int cnt = stage * 2;
            for (int i = 0; i < cnt; i++) {
                float cyc = ((timeTicks * (0.08F + stage * 0.015F) + i / (float) cnt) % 1.0F);
                float orbR = (1.0F - cyc) * (0.88F + stage * 0.32F);
                float ang = i * 1.15F + cyc * 7.5F + timeTicks * 0.35F;
                float sA = Mth.sin(cyc * (float) Math.PI) * 0.85F;
                render3DCrossFlare(ps, starVc, Mth.cos(ang) * orbR, Mth.sin(ang * 1.4F) * orbR * 0.55F, Mth.sin(ang) * orbR,
                        0.26F * sA, 0.26F * sA, sA);
            }
        }

        if (stage >= 5) {
            float gm = 0.78F;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 16.0F));
            ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 8.0F));
            emitCenteredQuadBoth(mirVc, ps, 1.38F * pulse, 1.0F * gm, 0.96F * gm, 0.55F * gm, 1.0F);
            ps.popPose();
        }
        ps.popPose();
    }

    // =========================================================================
    // 4. [B] TENRAI — SKY OF 36 GLOWING '+' STARS & SMOOTH RINGS (RGB-FADED!)
    // =========================================================================
    public static void renderTenraiSkyStars(PoseStack ps, MultiBufferSource buffers,
                                            Vec3 groundCenter, double apexY, float lookYaw,
                                            int seed, int bTicks, float pt, float timeTicks) {
        float chargeP = Mth.clamp((bTicks + pt) / 100.0F, 0.0F, 1.0F);
        float fadeOut = bTicks > PikaSkillManager.B_FINAL_TICK ? Mth.clamp(1.0F - (bTicks - PikaSkillManager.B_FINAL_TICK + pt) / 16.0F, 0.0F, 1.0F) : 1.0F;
        if (fadeOut <= 0.02F) return;

        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);

        float fm = 0.72F * fadeOut;
        ps.pushPose();
        ps.translate(groundCenter.x, apexY - 0.12, groundCenter.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 3.5F));
        emitCenteredQuadBoth(mirVc, ps, 4.4F * Math.min(1.0F, chargeP * 4.0F), 1.0F * fm, 0.96F * fm, 0.52F * fm, 1.0F);
        ps.popPose();

        float fg = 0.55F * fadeOut;
        ps.pushPose();
        ps.translate(groundCenter.x, groundCenter.y + 0.14, groundCenter.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(-timeTicks * 2.0F));
        emitCenteredQuadBoth(ringVc, ps, 25.0F * (0.40F + 0.60F * Math.min(1.0F, chargeP * 2.5F)),
                1.0F * fg, 0.92F * fg, 0.35F * fg, 1.0F);
        ps.popPose();

        for (int i = 0; i < 36; i++) {
            float appearFrac = (i / 36.0F) * 0.45F;
            if (chargeP < appearFrac) continue;
            float gGrow = Mth.clamp((chargeP - appearFrac) / 0.14F, 0.0F, 1.0F);
            Vec3 starPos = PikaSkillManager.computeTenraiSkyStarPos(groundCenter, apexY, lookYaw, seed, i);

            float twinkle = 0.72F + 0.28F * Mth.sin(timeTicks * (0.55F + (i % 5) * 0.18F) + i * 1.7F);
            float sScale = (1.65F + 1.45F * chargeP) * gGrow * twinkle;
            float vib = (bTicks >= 60 && bTicks < 100) ? Mth.sin(timeTicks * 4.2F + i) * 0.16F : 0.0F;
            float sa = 0.88F * fadeOut * gGrow;

            render3DCrossFlare(ps, starVc, (float) starPos.x + vib, (float) starPos.y, (float) starPos.z,
                    sScale, sScale * 1.18F, sa);

            float sr = 0.56F * fadeOut * gGrow;
            ps.pushPose();
            ps.translate(starPos.x + vib, starPos.y, starPos.z);
            ps.mulPose(Axis.YP.rotationDegrees(-lookYaw + (i % 3 - 1) * 18.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (i % 2 == 0 ? 6F : -6F)));
            emitCenteredQuadBoth(ringVc, ps, sScale * 0.62F, 1.0F * sr, 0.94F * sr, 0.48F * sr, 1.0F);
            ps.popPose();
        }
    }

    public static void renderSkyStarFlash(PoseStack ps, MultiBufferSource buffers,
                                          Vec3 pos, float maxScale, float progress, float timeTicks) {
        float s = Mth.sin(progress * (float) Math.PI);
        float alpha = (1.0F - progress) * 0.90F;
        if (alpha <= 0.03F) return;
        float r = maxScale * (0.45F + 0.85F * s);
        render3DCrossFlare(ps, glow(buffers, TEX_SPARKLE_STAR), (float) pos.x, (float) pos.y, (float) pos.z, r, r * 1.15F, alpha);
        float gr = alpha * 0.72F;
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        for (int k = 0; k < 2; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 12.0F + k * 90.0F));
            emitCenteredQuadBoth(glow(buffers, TEX_SOLAR_RING), ps, r * 0.68F, 1.0F * gr, 0.96F * gr, 0.55F * gr, 1.0F);
            ps.popPose();
        }
        ps.popPose();
    }

    public static void renderDashedGuideLine(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 start, Vec3 end, float width, float progress, float timeTicks, int showTargetDot) {
        Vec3 delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.2F) return;
        float alpha = (progress < 0.18F ? progress / 0.18F : (1.0F - progress)) * 0.78F;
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
                    width, width, 1.0F * alpha, 0.96F * alpha, 0.55F * alpha, 1.0F);
        }
        if (showTargetDot == 1) {
            render3DCrossFlare(ps, starVc, (float) end.x, (float) end.y, (float) end.z, 1.40F, 1.40F, alpha);
        }
    }

    public static void renderTenraiFinalCrossBeam(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 groundCenter, Vec3 skyTop, float maxRadius,
                                                  float progress, float timeTicks) {
        renderVolumetricGoldenLaser(ps, buffers, skyTop, groundCenter, 2.8F, progress, timeTicks, 2);
        renderStarDomeBlastInternal(ps, buffers, groundCenter, maxRadius, progress, timeTicks, false, false);
    }

    // =========================================================================
    // 5. AIRY 12-PETAL SUN-MIRRORS, STUN ICON 3D, AFTERIMAGES, CLONES, RETICLES
    // =========================================================================
    public static void renderOctagonalMirror(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 pos, float radius, float progress, float yawDeg, float timeTicks) {
        float grow = progress < 0.12F ? (progress / 0.12F) : (progress > 0.82F ? (1.0F - progress) / 0.18F : 1.0F);
        if (grow <= 0.02F) return;
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        float gm = 0.80F * grow;

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.XP.rotationDegrees(22.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 4.5F));
        emitCenteredQuadBoth(mirVc, ps, radius * grow, 1.0F * gm, 0.95F * gm, 0.48F * gm, 1.0F);
        render3DCrossFlare(ps, starVc, 0, 0, 0, radius * 0.42F * grow, radius * 0.42F * grow, 0.58F * grow);
        ps.popPose();
    }

    /** 3D Spinning Golden Dizzy-Star Stun Icon hovering right above stunned mobs/NPCs/players! */
    public static void renderStunIcon(PoseStack ps, MultiBufferSource buffers,
                                      Vec3 headTopPos, float scale, float progress, float timeTicks) {
        float fade = progress > 0.85F ? Mth.clamp((1.0F - progress) / 0.15F, 0.0F, 1.0F) : 1.0F;
        if (fade <= 0.03F) return;
        float bob = Mth.sin(timeTicks * 0.40F) * 0.09F;
        float r = Math.max(0.75F, scale) * (0.95F + 0.08F * Mth.sin(timeTicks * 0.55F));

        ps.pushPose();
        ps.translate(headTopPos.x, headTopPos.y + bob, headTopPos.z);
        // Slightly tilted spinning cartoon/anime dizzy-star ring right over the target's head!
        ps.mulPose(Axis.XP.rotationDegrees(72.0F + Mth.sin(timeTicks * 0.30F) * 8.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 14.0F));
        emitCenteredQuadBoth(trans(buffers, TEX_STUN_ICON), ps, r, 1.0F, 0.96F, 0.72F, fade * 0.96F);
        ps.popPose();

        // Twin orbiting '+' sparkles for clear visibility at long range!
        float ga = fade * 0.75F;
        for (int k = 0; k < 2; k++) {
            float a = timeTicks * 0.25F + k * (float) Math.PI;
            render3DCrossFlare(ps, glow(buffers, TEX_SPARKLE_STAR),
                    (float) headTopPos.x + Mth.cos(a) * r * 0.75F,
                    (float) headTopPos.y + bob + 0.12F,
                    (float) headTopPos.z + Mth.sin(a) * r * 0.75F,
                    0.34F, 0.34F, ga);
        }
    }

    /**
     * HU ANH PHAN THAN ANH SANG MO AO (v7.5.1 — Ethereal Blinking Mirage Rework):
     *  - Bo hoan toan khoi dac (coreVc) gay tho cung -> dung 100% lop plasma cong sang mo ao (glow)
     *    voi do trong suot dao dong (phase-flicker) & bong ma nho nhe nhu anh sang khong on dinh!
     */
    private static void renderLightWarriorClone(PoseStack ps, MultiBufferSource buffers,
                                                Vec3 feetPos, float yawDeg, float scale,
                                                float intensity, float timeTicks, boolean withSword, float slashSwing) {
        if (intensity <= 0.025F) return;
        VertexConsumer auraVc = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);

        // Phase-flicker shimmer so the clone feels like a weightless light mirage, never a solid mannequin!
        float flicker = 0.78F + 0.22F * Mth.sin(timeTicks * 1.35F + (float) (feetPos.x * 1.7 + feetPos.z * 1.3));
        float a = intensity * flicker * 0.56F;
        if (a <= 0.02F) return;

        float scroll = -(timeTicks * 0.36F) % 1.0F;
        float rA = 1.0F * a, gA = 0.90F * a, bA = 0.28F * a;
        float rS = 1.0F * a * 1.18F, gS = 0.97F * a * 1.18F, bS = 0.62F * a * 1.18F;

        ps.pushPose();
        ps.translate(feetPos.x, feetPos.y, feetPos.z);
        ps.scale(scale, scale, scale);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));

        // Faint dissolving photon ring under feet
        ps.pushPose();
        ps.translate(0, 0.06F, 0);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 10.0F));
        emitCenteredQuadBoth(ringVc, ps, 0.68F, rA * 0.52F, gA * 0.52F, bA * 0.52F, 1.0F);
        ps.popPose();

        // Dynamic forward dash lean
        ps.mulPose(Axis.XP.rotationDegrees(slashSwing > 0.01F ? 22.0F : 13.0F));

        // 1) Ethereal legs in dash stride
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            ps.translate(side * 0.13F, 0.74F, 0.0F);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F + (side == 1 ? -20.0F : 22.0F)));
            renderRoundTubeZ(ps, auraVc, 0.0F, 0.68F, 0.085F, 0.055F, 8, rA * 0.78F, gA * 0.78F, bA * 0.78F, 1.0F, scroll, 1.0F);
            ps.popPose();
        }

        // 2) Airy translucent torso (NO opaque coreVc!)
        ps.pushPose();
        ps.translate(0, 0.70F, 0);
        ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        renderRoundTubeZ(ps, auraVc, 0.0F, 0.72F, 0.17F, 0.21F, 10, rA, gA, bA, 1.0F, scroll, 1.0F);
        ps.popPose();

        // 3) Wispy fluttering coat-tail ribbons
        float flutter = Mth.sin(timeTicks * 0.65F) * 11.0F;
        for (int side = -1; side <= 1; side += 2) {
            ps.pushPose();
            ps.translate(side * 0.18F, 1.34F, -0.14F);
            ps.mulPose(Axis.XP.rotationDegrees(112.0F + flutter * side * 0.45F));
            ps.mulPose(Axis.YP.rotationDegrees(side * 14.0F));
            emitQuadBoth(auraVc, ps.last().pose(), ps.last().normal(),
                    -0.09F, 0.0F, 0.0F, 0.09F, 0.0F, 0.0F,
                    0.16F, 0.0F, 0.92F, -0.16F, 0.0F, 0.92F,
                    0, 0, 1, 1, rA * 0.50F, gA * 0.46F, bA * 0.24F, 1.0F, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }

        // 4) Soft luminous head silhouette + crisp '+' visor glint
        ps.pushPose();
        ps.translate(0, 1.62F, 0.02F);
        renderSmoothUnlitSphere(ps, auraVc, 0.19F, 8, 10, rA * 0.92F, gA * 0.92F, bA * 0.92F, 1.0F);
        render3DCrossFlare(ps, starVc, 0.0F, 0.03F, 0.16F, 0.28F, 0.14F, intensity * 0.65F);
        ps.popPose();

        // 5) Left balance arm
        ps.pushPose();
        ps.translate(-0.25F, 1.32F, 0.0F);
        ps.mulPose(Axis.XP.rotationDegrees(54.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(-26.0F));
        renderRoundTubeZ(ps, auraVc, 0.0F, 0.54F, 0.070F, 0.050F, 8, rA * 0.80F, gA * 0.80F, bA * 0.80F, 1.0F, scroll, 1.0F);
        ps.popPose();

        // 6) Right sword arm + sleek ethereal Ama no Murakumo light-blade
        ps.pushPose();
        ps.translate(0.25F, 1.32F, 0.04F);
        float armPitch = withSword ? (-26.0F + slashSwing * 112.0F) : 35.0F;
        float armYaw   = withSword ? (24.0F - slashSwing * 92.0F) : 12.0F;
        ps.mulPose(Axis.YP.rotationDegrees(armYaw));
        ps.mulPose(Axis.XP.rotationDegrees(armPitch));
        renderRoundTubeZ(ps, auraVc, 0.0F, 0.56F, 0.070F, 0.050F, 8, rA * 0.85F, gA * 0.85F, bA * 0.85F, 1.0F, scroll, 1.0F);

        if (withSword) {
            ps.translate(0.0F, 0.0F, 0.54F);
            ps.mulPose(Axis.XP.rotationDegrees(-14.0F));
            render3DCrossFlare(ps, starVc, 0.0F, 0.0F, 0.04F, 0.36F, 0.36F, intensity * 0.72F);
            renderRoundTubeZ(ps, auraVc, 0.0F, 1.95F, 0.068F, 0.012F, 8, rS, gS, bS, 1.0F, scroll * 1.5F, 2.0F);
        }
        ps.popPose();

        ps.popPose();
    }

    public static void renderGoldenAfterimage(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 feetPos, float yawDeg, float starScale, float progress, float timeTicks) {
        float fade = (1.0F - progress) * 0.76F;
        if (fade <= 0.03F) return;
        renderLightWarriorClone(ps, buffers, feetPos, yawDeg, 0.98F, fade, timeTicks, false, 0.0F);
        if (progress < 0.45F) {
            render3DCrossFlare(ps, glow(buffers, TEX_SPARKLE_STAR), (float) feetPos.x, (float) feetPos.y + 1.05F, (float) feetPos.z,
                    starScale * (1.0F - progress * 1.7F), starScale * (1.0F - progress * 1.7F), fade * 0.85F);
        }
    }

    /** Deterministic pseudo-random blink anchor around Kizaru so clones continuously teleport & weave! */
    private static Vec3 computeCloneBlinkPos(Vec3 center, double fwdX, double fwdZ, double rightX, double rightZ, int cloneIdx, int epoch) {
        int h1 = (cloneIdx * 73856093) ^ (epoch * 19349663);
        int h2 = (cloneIdx * 83492791) ^ (epoch * 297121507);
        double ang = ((h1 & 0xFFFF) / 65535.0) * Math.PI * 2.0 + cloneIdx * (Math.PI / 3.0);
        double rad = 3.2 + ((h2 & 0xFF) / 255.0) * 3.8;
        double alt = 0.20 + (((h2 >>> 8) & 0xFF) / 255.0) * 3.4;
        double lx = Math.cos(ang) * rad;
        double fz = Math.sin(ang) * rad - 0.8;
        return new Vec3(
                center.x + rightX * lx + fwdX * fz,
                center.y + alt,
                center.z + rightZ * lx + fwdZ * fz
        );
    }

    /**
     * 6 PHAN THAN HU ANH DICH CHUYEN LIEN TUC (v7.5.1):
     *  - Moi phan than lien tuc DICH CHUYEN (blink) qua lai quanh nguoi choi moi 0.45s - 0.65s (lech nhip nhau!),
     *    de lai tia photon vang noi giua 2 diem + 3 lop hu anh mo dan (afterimage smear) + chop '+' moi lan tele!
     *  - Pha Recast (Omnislash): Bao vay luc giac 6 dinh + de lai 2 lop hu anh lao xuyen tam!
     */
    public static void renderLightClones(PoseStack ps, MultiBufferSource buffers,
                                         Vec3 center, float ownerYawDeg, int rTicks, int recastTicks, float timeTicks) {
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);
        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer auraVc = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);

        if (recastTicks > 0) {
            float fadeOut = recastTicks > 20 ? Mth.clamp(1.0F - (recastTicks - 20) / 6.0F, 0.0F, 1.0F) : 1.0F;
            if (fadeOut <= 0.02F) return;

            float sealI = 0.72F * fadeOut;
            ps.pushPose();
            ps.translate(center.x, center.y + 0.12, center.z);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 8.0F));
            emitCenteredQuadBoth(mirVc, ps, 7.6F, 1.0F * sealI, 0.95F * sealI, 0.46F * sealI, 1.0F);
            emitCenteredQuadBoth(ringVc, ps, 8.6F, 1.0F * sealI * 0.70F, 0.92F * sealI * 0.70F, 0.35F * sealI * 0.70F, 1.0F);
            ps.popPose();

            float rush = recastTicks >= 11 ? Mth.clamp((recastTicks - 11) / 9.0F, 0.0F, 1.0F) : 0.0F;
            float hexR = Mth.lerp(rush, 7.5F, 0.65F);
            float swing = recastTicks >= 11 ? Mth.clamp((recastTicks - 11) / 6.0F, 0.0F, 1.0F) : 0.0F;

            for (int i = 0; i < 6; i++) {
                double ang = (Math.PI / 3.0) * i + timeTicks * 0.03;
                double yOff = (i % 2 == 0) ? 0.15 : Mth.lerp(rush, 3.2, 0.35);
                Vec3 cPos = center.add(Math.cos(ang) * hexR, yOff, Math.sin(ang) * hexR);
                float inwardYaw = (float) Math.toDegrees(Math.atan2(center.x - cPos.x, center.z - cPos.z));
                // Main ethereal clone + 2 trailing rush afterimages
                renderLightWarriorClone(ps, buffers, cPos, -inwardYaw, 1.02F, 0.95F * fadeOut, timeTicks + i * 7.0F, true, swing);
                if (rush > 0.05F) {
                    for (int g = 1; g <= 2; g++) {
                        float gr = Math.min(7.5F, hexR + g * 1.4F);
                        Vec3 gPos = center.add(Math.cos(ang) * gr, yOff + g * 0.18, Math.sin(ang) * gr);
                        renderLightWarriorClone(ps, buffers, gPos, -inwardYaw, 0.96F, (0.48F / g) * fadeOut, timeTicks + i * 7.0F, true, swing * 0.7F);
                    }
                }
            }
            return;
        }

        // ACTIVE PHASE: 6 Ethereal Clones continuously blinking & leaving phantom light afterimages!
        float endFade = rTicks > (PikaSkillManager.R_DURATION_TICKS - 16)
                ? Mth.clamp((PikaSkillManager.R_DURATION_TICKS - rTicks) / 16.0F, 0.0F, 1.0F) : 1.0F;
        if (endFade <= 0.02F) return;

        double yawRad = Math.toRadians(ownerYawDeg);
        double fwdX = -Math.sin(yawRad), fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad), rightZ = Math.sin(yawRad);

        for (int i = 0; i < 6; i++) {
            float period = 9.0F + (i % 3) * 2.5F; // Staggered blink cycle: 9t, 11.5t, 14t!
            float shifted = timeTicks + i * 3.7F;
            int epoch = (int) Math.floor(shifted / period);
            float phase = (shifted % period) / period; // 0.0 -> 1.0 within current blink

            Vec3 prevPos = computeCloneBlinkPos(center, fwdX, fwdZ, rightX, rightZ, i, epoch - 1);
            Vec3 curPos  = computeCloneBlinkPos(center, fwdX, fwdZ, rightX, rightZ, i, epoch);

            // Fast zip transition during first 28% of cycle, then micro-drift hover
            float zipP = Mth.clamp(phase / 0.28F, 0.0F, 1.0F);
            float zipEase = 1.0F - (1.0F - zipP) * (1.0F - zipP);
            float bob = Mth.sin(timeTicks * 0.24F + i * 1.3F) * 0.16F;
            Vec3 livePos = prevPos.lerp(curPos, zipEase).add(0, bob, 0);

            Vec3 moveDir = curPos.subtract(prevPos);
            float faceYaw = moveDir.lengthSqr() > 0.25 && zipP < 0.65F
                    ? (float) Math.toDegrees(Math.atan2(-moveDir.x, moveDir.z))
                    : ownerYawDeg;

            // 1) Golden photon-thread connecting previous blink spot -> new spot!
            if (phase < 0.45F) {
                float threadA = (1.0F - phase / 0.45F) * 0.58F * endFade;
                MaguProceduralMeshes.renderTaperedLightningSegment(ps, auraVc,
                        prevPos.add(0, 1.0, 0), curPos.add(0, 1.0, 0),
                        0.055F, 0.025F, 1.0F * threadA, 0.94F * threadA, 0.36F * threadA, 1.0F);
            }

            // 2) Crisp '+' flash at departure & arrival!
            if (phase < 0.22F) {
                float fl = (1.0F - phase / 0.22F) * 0.85F * endFade;
                render3DCrossFlare(ps, starVc, (float) prevPos.x, (float) prevPos.y + 1.0F, (float) prevPos.z, 1.15F * fl, 1.15F * fl, fl);
                render3DCrossFlare(ps, starVc, (float) curPos.x, (float) curPos.y + 1.0F, (float) curPos.z, 1.35F * fl, 1.35F * fl, fl);
            }

            // 3) 3 Fading Phantom Afterimages smeared along the blink path!
            if (phase < 0.52F) {
                float trailDecay = 1.0F - (phase / 0.52F);
                for (int g = 0; g < 3; g++) {
                    float frac = g * 0.32F;
                    Vec3 ghostPos = prevPos.lerp(curPos, frac);
                    float gInt = (0.42F - g * 0.11F) * trailDecay * endFade;
                    renderLightWarriorClone(ps, buffers, ghostPos, faceYaw, 0.92F, gInt, timeTicks - g * 2.0F, true, 0.15F);
                }
            }

            // 4) Main shimmering ethereal clone (fades in smoothly after blink, fades out right before next blink!)
            float visEnv = phase < 0.15F ? (phase / 0.15F) : (phase > 0.85F ? (1.0F - phase) / 0.15F : 1.0F);
            renderLightWarriorClone(ps, buffers, livePos, faceYaw, 0.95F, 0.86F * visEnv * endFade, timeTicks + i * 5.0F, true, zipP < 0.35F ? 0.45F : 0.0F);
        }
    }

    /** Mid-slash Light-Sword Clone silhouette + wide 3D glowing Ama no Murakumo crescent arc + '+' impact! */
    public static void renderCloneSlashBurst(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 pos, float scale, float progress, float yawDeg, float timeTicks, int tiltIdx) {
        float fade = (1.0F - progress);
        if (fade <= 0.03F) return;

        // 1) Articulated clone mid-slash right at the strike point
        renderLightWarriorClone(ps, buffers, pos.add(0, -0.75, 0), yawDeg, 1.02F, fade * 0.88F, timeTicks, true, Math.min(1.0F, progress * 2.2F));

        // 2) Wide tilted 3D golden crescent sword slash arc!
        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        float arcR = scale * (0.68F + 0.55F * progress);
        float tilt = (tiltIdx % 3 == 0) ? 28.0F : ((tiltIdx % 3 == 1) ? -32.0F : 8.0F);
        float g = fade * 0.88F;

        ps.pushPose();
        ps.translate(pos.x, pos.y + 0.25, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(tilt));
        ps.mulPose(Axis.XP.rotationDegrees(82.0F));
        emitCenteredQuadBoth(ringVc, ps, arcR, 1.0F * g, 0.95F * g, 0.42F * g, 1.0F);
        emitCenteredQuadBoth(ringVc, ps, arcR * 0.72F, 1.0F * g, 0.99F * g, 0.78F * g, 1.0F);
        ps.popPose();

        // 3) Crisp '+' star flash at slash intersection
        render3DCrossFlare(ps, starVc, (float) pos.x, (float) pos.y + 0.25F, (float) pos.z,
                scale * 0.85F * fade, scale * 0.85F * fade, fade * 0.92F);
    }

    public static void renderYasakaniHalo(PoseStack ps, MultiBufferSource buffers, Vec3 playerPos, float timeTicks) {
        VertexConsumer mirVc  = glow(buffers, TEX_MIRROR_OCT);
        VertexConsumer ringVc = glow(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        ps.pushPose();
        ps.translate(playerPos.x, playerPos.y + 1.45, playerPos.z);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 6.0F));
        emitCenteredQuadBoth(ringVc, ps, 3.4F, 0.72F, 0.68F, 0.34F, 1.0F);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        emitCenteredQuadBoth(mirVc, ps, 2.5F, 0.68F, 0.65F, 0.36F, 1.0F);
        render3DCrossFlare(ps, starVc, 0, 0, 0, 2.5F, 2.5F, 0.75F);
        ps.popPose();
    }

    public static void renderShockwaveRing(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float maxRadius, float progress, float timeTicks) {
        float ease = 1.0F - (1.0F - progress) * (1.0F - progress);
        float r = Math.max(0.25F, maxRadius * (0.15F + 0.85F * ease));
        float g = (1.0F - progress) * 0.78F;
        if (g <= 0.02F) return;
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 6.0F));
        emitCenteredQuadBoth(glow(buffers, TEX_SOLAR_RING), ps, r, 1.0F * g, 0.95F * g, 0.45F * g, 1.0F);
        ps.popPose();
    }

    public static void renderLightSwordArc(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float scale, float progress, float yawDeg) {
        float g = (1.0F - progress) * 0.82F;
        if (g <= 0.02F) return;
        float r = scale * (0.62F + 0.38F * progress);
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(24.0F));
        ps.mulPose(Axis.XP.rotationDegrees(82.0F));
        emitCenteredQuadBoth(glow(buffers, TEX_SOLAR_RING), ps, r, 1.0F * g, 0.95F * g, 0.48F * g, 1.0F);
        emitCenteredQuadBoth(glow(buffers, TEX_SPARKLE_STAR), ps, r * 0.65F, 0.82F * g, 0.80F * g, 0.64F * g, 1.0F);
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
    // LOW-LEVEL PRIMITIVES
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
        vc.vertex(m, nx * r, ny * r, nz * r).color(cr, cg, cb, ca).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, 0, 1, 0).endVertex();
    }

    /** Multiplies intensity directly into RGB because RenderType.eyes uses GL_ONE, GL_ONE additive blend! */
    private static void render3DCrossFlare(PoseStack ps, VertexConsumer starVc,
                                           float x, float y, float z, float rx, float ry, float intensity) {
        if (intensity <= 0.03F || rx <= 0.03F) return;
        float r = 1.0F * intensity, g = 0.97F * intensity, b = 0.72F * intensity;
        ps.pushPose();
        ps.translate(x, y, z);
        for (int k = 0; k < 2; k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(k * 90.0F));
            emitQuadBoth(starVc, ps.last().pose(), ps.last().normal(),
                    -rx, -ry, 0, rx, -ry, 0, rx, ry, 0, -rx, ry, 0,
                    0, 0, 1, 1, r, g, b, 1.0F, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        emitCenteredQuadBoth(starVc, ps, rx, r * 0.88F, g * 0.88F, b * 0.88F, 1.0F);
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
