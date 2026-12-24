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

    public static void renderGoldenAfterimage(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 feetPos, float yawDeg, float starScale, float progress, float timeTicks) {
        float fade = (1.0F - progress) * 0.72F;
        if (fade <= 0.03F) return;
        VertexConsumer auraVc = glow(buffers, TEX_LASER_SHEATH);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);

        ps.pushPose();
        ps.translate(feetPos.x, feetPos.y, feetPos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        renderRoundTubeZ(ps, auraVc, 0.05F, 1.38F, 0.32F, 0.26F, 12,
                1.0F * fade, 0.94F * fade, 0.42F * fade, 1.0F, -(timeTicks * 0.2F) % 1.0F, 1.0F);
        ps.popPose();
        ps.translate(0, 1.56F, 0);
        renderSmoothUnlitSphere(ps, auraVc, 0.26F, 8, 12, 1.0F * fade, 0.98F * fade, 0.75F * fade, 1.0F);
        ps.popPose();

        if (progress < 0.48F) {
            render3DCrossFlare(ps, starVc, (float) feetPos.x, (float) feetPos.y + 1.0F, (float) feetPos.z,
                    starScale * (1.0F - progress * 1.7F), starScale * (1.0F - progress * 1.7F), fade);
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
