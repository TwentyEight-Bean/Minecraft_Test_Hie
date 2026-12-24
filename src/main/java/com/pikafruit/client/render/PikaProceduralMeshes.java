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
 * ENGINE VFX LASER & VU NO CAU VANG CHUAN ANIME-MINECRAFT (Pika v7.2):
 *  - renderStarDomeBlast:
 *      (A) 0..22% : Loe Ngoi Sao 4 Canh '+' kem 2 vong hao quang dong tam ("Chiu!")
 *      (B) 22..52%: Bong Cau Vang Trang ruc chay + kim sang ban len troi + 14 tia kim ban toa + 2 vong dat
 *      (C) 52..84%: Vo Cau an mon theo khoi pixel cam-vang (pika_dome_erosion_4x4.png, entityCutoutNoCull) de lo dau '+' ben trong!
 *      (D) 84..100%: Dau Chu Thap '+' Khong Lo xuyen troi tren mieng ho!
 *  - renderTenraiGilgameshArsenal: 30 Cong Hoang Kim xep thanh 3 canh cung sau lung Kizaru + 30 Mui Thuong Laser!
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

    private static final double GOLDEN_ANGLE = 2.399963229728653;

    private PikaProceduralMeshes() {}

    public static VertexConsumer trans(MultiBufferSource buf, ResourceLocation tex) {
        return buf.getBuffer(RenderType.entityTranslucent(tex));
    }

    public static VertexConsumer glow(MultiBufferSource buf, ResourceLocation tex) {
        return buf.getBuffer(RenderType.eyes(tex));
    }

    // =========================================================================
    // 1. SIGNATURE 4-PHASE ANIME SOLAR STAR -> BLAZING DOME -> PIXEL EROSION -> GIANT '+' CROSS!
    // =========================================================================
    public static void renderStarDomeBlast(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 center, float maxRadius, float progress, float timeTicks,
                                           boolean withPreFlash) {
        VertexConsumer starVc   = glow(buffers, TEX_SPARKLE_STAR);
        VertexConsumer coreVc   = glow(buffers, TEX_LASER_CORE);
        VertexConsumer ringVc   = trans(buffers, TEX_SOLAR_RING);
        VertexConsumer erodeVc  = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_DOME_EROSION));
        VertexConsumer domeGlow = trans(buffers, TEX_SOLAR_DOME);

        ps.pushPose();
        ps.translate(center.x, center.y, center.z);

        // --- PHASE A (0.00 .. 0.22): PRE-FLASH 4-POINT CROSS-STAR '+' + 3D PERPENDICULAR CONCENTRIC RINGS! ---
        if (withPreFlash && progress < 0.24F) {
            float p = Mth.clamp(progress / 0.22F, 0.0F, 1.0F);
            float sSin = Mth.sin(p * (float) Math.PI);
            float starSc = maxRadius * (0.45F + 1.05F * sSin);
            render3DCrossFlare(ps, starVc, 0, 0, 0, starSc, starSc * 1.15F, 0.98F);
            for (int k = 0; k < 2; k++) {
                float rr = maxRadius * (0.35F + 0.45F * p) * (k == 0 ? 1.0F : 0.68F);
                for (int pl = 0; pl < 2; pl++) {
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (k == 0 ? 10F : -14F) + pl * 90.0F));
                    emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.94F, 0.42F, 0.88F * sSin);
                    ps.popPose();
                }
            }
            if (progress < 0.20F) {
                ps.popPose();
                return;
            }
        }

        // --- PHASE B & C: BLAZING SOLID SOLAR SPHERE -> 1:1 SQUARE PIXELATED VOXEL EROSION PEEL-AWAY! ---
        float detP = withPreFlash ? Mth.clamp((progress - 0.20F) / 0.80F, 0.0F, 1.0F) : progress;
        float ease = 1.0F - (1.0F - detP) * (1.0F - detP) * (1.0F - detP);
        float curR = Math.max(0.35F, maxRadius * (0.32F + 0.68F * ease));
        float fade = detP > 0.72F ? Mth.clamp((1.0F - detP) / 0.28F, 0.0F, 1.0F) : 1.0F;

        if (detP < 0.82F) {
            int frameIdx = Math.min(14, Math.max(0, (int) Math.floor((detP / 0.82F) * 14.99F)));
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 2.2F));
            // Blinding white-yellow inner core during early solid burst (image_485bb6!)
            if (detP < 0.36F) {
                float cA = (1.0F - detP / 0.36F) * 0.88F;
                MaguProceduralMeshes.renderSphere(ps, coreVc, curR * 0.78F, 10, 14, 1.0F, 0.99F, 0.88F, cA, LightTexture.FULL_BRIGHT);
            }
            renderFlipbookErodedSphere(ps, erodeVc, curR, 12, 18, frameIdx);
            if (frameIdx <= 5) {
                float haloA = (1.0F - frameIdx / 6.0F) * 0.45F;
                MaguProceduralMeshes.renderSphere(ps, domeGlow, curR * 1.06F, 10, 14, 1.0F, 0.88F, 0.18F, haloA, LightTexture.FULL_BRIGHT);
            }
            ps.popPose();
        }

        // --- TALL VERTICAL SKY-PIERCING NEEDLE + GIANT CENTRAL '+' CROSS (image_485b8f & image_485b6f!) ---
        float crossAlpha = detP > 0.75F ? Mth.clamp((1.0F - detP) / 0.25F, 0.0F, 1.0F) : 0.96F;
        float needleH = maxRadius * (2.4F + 1.4F * ease);
        // Tall razor vertical beam shooting straight up into the sky!
        MaguProceduralMeshes.renderScrollingCylinderY(ps, coreVc, -maxRadius * 0.35F, needleH,
                curR * 0.14F * crossAlpha, curR * 0.025F, 8,
                1.0F, 0.98F, 0.78F, crossAlpha * 0.95F, -(timeTicks * 0.28F) % 1.0F, 2.0F);
        // Wide blazing horizontal + vertical '+' cross flare (visible cleanly as voxel dome erodes away!)
        if (detP > 0.35F) {
            float cf = Mth.clamp((detP - 0.35F) / 0.25F, 0.0F, 1.0F) * crossAlpha;
            render3DCrossFlare(ps, starVc, 0, curR * 0.15F, 0, maxRadius * 1.75F, maxRadius * 2.15F, cf);
        }

        // --- 2 CONCENTRIC THIN GOLDEN GROUND RINGS ---
        for (int k = 0; k < 2; k++) {
            float rr = curR * (1.28F + k * 0.24F);
            ps.pushPose();
            ps.translate(0, 0.12F + k * 0.06F, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k == 0 ? 5F : -7F)));
            emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.92F, 0.35F, fade * (k == 0 ? 0.88F : 0.58F));
            ps.popPose();
        }

        // --- 14 RADIATING RAZOR-THIN LIGHT-NEEDLE STREAKS SHOOTING OUTWARD! ---
        int needles = maxRadius >= 7.0F ? 14 : 8;
        for (int i = 0; i < needles; i++) {
            float a = (float) (2.0 * Math.PI * i / needles) + (i % 3) * 0.22F;
            float elev = 0.12F + (i % 4) * 0.28F;
            float cosE = Mth.cos(elev);
            Vec3 dir = new Vec3(Mth.cos(a) * cosE, Mth.sin(elev), Mth.sin(a) * cosE);
            Vec3 p0 = dir.scale(curR * (0.72F + 0.35F * detP));
            Vec3 p1 = dir.scale(curR * (1.42F + 0.65F * detP));
            MaguProceduralMeshes.renderTaperedLightningSegment(ps, coreVc, p0, p1,
                    0.09F * fade, 0.02F, 1.0F, 0.96F, 0.65F, fade * 0.90F);
        }

        ps.popPose();
    }

    // =========================================================================
    // 2. TRUE 3D VOLUMETRIC RADIANT SPARKLING GOLDEN LASER BEAM
    // =========================================================================
    public static void renderVolumetricGoldenLaser(PoseStack ps, MultiBufferSource buffers,
                                                   Vec3 start, Vec3 end, float radius,
                                                   float progress, float timeTicks, int tier) {
        Vec3 delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.08F) return;

        float fade = progress > 0.60F ? Mth.clamp((1.0F - progress) / 0.40F, 0.0F, 1.0F) : 1.0F;
        float snap = progress < 0.12F ? Mth.lerp(progress / 0.12F, 0.35F, 1.18F) : 1.0F;
        float r = Math.max(0.04F, radius * snap * (0.35F + 0.65F * fade));

        VertexConsumer coreVc   = glow(buffers, TEX_LASER_CORE);
        VertexConsumer sheathVc = trans(buffers, TEX_LASER_SHEATH);
        VertexConsumer ringVc   = trans(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc   = glow(buffers, TEX_SPARKLE_STAR);

        float scrollFast = -(timeTicks * 0.36F) % 1.0F;
        float vTiles = Math.max(1.0F, len * 0.28F);

        ps.pushPose();
        ps.translate(start.x, start.y, start.z);
        MaguProceduralMeshes.orientPoseAlong(ps, delta.scale(1.0 / len));

        renderTubeAlongZ(ps, coreVc, 0.0F, len, r * 0.52F, r * 0.48F, 8,
                1.0F, 0.98F, 0.86F, fade * 0.96F, scrollFast * 1.6F, vTiles);

        ps.pushPose();
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 9.5F));
        renderTubeAlongZ(ps, sheathVc, 0.0F, len, r * 1.18F, r * 1.05F, 10,
                1.0F, 0.90F, 0.22F, fade * 0.80F, scrollFast, vTiles * 1.2F);
        ps.popPose();

        if (tier >= 1 && len > 2.0F) {
            int segs = Math.min(26, Math.max(8, (int) (len * 0.80F)));
            for (int h = 0; h < 2; h++) {
                Vec3 prev = null;
                float hPhase = h * (float) Math.PI + timeTicks * 0.55F;
                for (int s = 0; s <= segs; s++) {
                    float f = s / (float) segs;
                    float z = f * len;
                    float ang = f * len * 0.95F + hPhase;
                    float hr = r * (1.35F + 0.30F * Mth.sin(f * (float) Math.PI));
                    Vec3 pt = new Vec3(Mth.cos(ang) * hr, Mth.sin(ang) * hr, z);
                    if (prev != null) {
                        MaguProceduralMeshes.renderTaperedLightningSegment(ps, coreVc, prev, pt,
                                r * 0.16F, r * 0.16F, 1.0F, 0.96F, 0.55F, fade * 0.88F);
                    }
                    prev = pt;
                }
            }
        }

        int ringCount = tier >= 2 ? 5 : (tier == 1 ? 3 : 2);
        for (int k = 0; k < ringCount; k++) {
            float rz = Math.min(len * 0.85F, 0.45F + k * (tier >= 2 ? 2.4F : 1.5F) + progress * 1.6F);
            float rr = r * (2.6F + k * 0.45F) * (0.75F + 0.45F * progress);
            ps.pushPose();
            ps.translate(0, 0, rz);
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * (k % 2 == 0 ? 12F : -12F) + k * 40F));
            emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.94F, 0.42F, fade * (0.86F - k * 0.11F));
            ps.popPose();
        }

        render3DCrossFlare(ps, starVc, 0, 0, 0.15F, r * 3.8F, r * 3.8F, fade);
        int sparkleCount = Math.min(9, Math.max(3, (int) (len / 4.5F)));
        for (int sp = 0; sp < sparkleCount; sp++) {
            float sf = (sp + 0.5F) / sparkleCount;
            float sz = sf * len;
            float tw = 0.55F + 0.45F * Mth.sin(timeTicks * 2.0F + sp * 2.7F);
            float sa = sp * 2.4F + timeTicks * 0.25F;
            float sr = r * (1.25F + (sp % 3) * 0.52F);
            render3DCrossFlare(ps, starVc, Mth.cos(sa) * sr, Mth.sin(sa) * sr, sz, r * 1.4F * tw, r * 1.4F * tw, fade * tw);
        }

        ps.popPose();
    }

    // =========================================================================
    // 3. [Z] 5-STAGE OVERCHARGE FINGERTIP VISUALS (Stage 1 -> Stage 5 OVERLOAD!)
    // =========================================================================
    public static void renderFingerStageCharge(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 pos, int chargeTicks, float timeTicks) {
        int stage = PikaSkillManager.getLaserStageForTicks(chargeTicks);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        VertexConsumer ringVc = trans(buffers, TEX_SOLAR_RING);
        VertexConsumer mirVc  = trans(buffers, TEX_MIRROR_OCT);
        float pulse = 1.0F + 0.10F * Mth.sin(timeTicks * (0.8F + stage * 0.45F));

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);

        // Stage 1+: Pinpoint -> Giant blazing '+' cross star on fingertip!
        float starR = (0.28F + stage * 0.26F) * pulse;
        render3DCrossFlare(ps, starVc, 0, 0, 0, starR, starR, 0.96F);

        // Stage 2+: Shrinking golden focus rings pulling light inward (more rings & faster at higher stages!)
        if (stage >= 2) {
            int rings = Math.min(3, stage - 1);
            for (int k = 0; k < rings; k++) {
                float cyc = ((timeTicks * (0.07F + stage * 0.02F) + k / (float) rings) % 1.0F);
                float rr = Mth.lerp(cyc, 0.95F + stage * 0.36F, 0.15F);
                float ra = Mth.sin(cyc * (float) Math.PI) * 0.88F;
                ps.pushPose();
                ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (k % 2 == 0 ? 12F : -14F)));
                ps.mulPose(Axis.XP.rotationDegrees(35F + k * 45F));
                emitCenteredQuadBoth(ringVc, ps, rr, 1.0F, 0.94F, 0.38F, ra);
                ps.popPose();
            }
        }

        // Stage 3+: Orbiting diamond sparkles spiraling fast into fingertip!
        if (stage >= 3) {
            int cnt = stage * 2;
            for (int i = 0; i < cnt; i++) {
                float cyc = ((timeTicks * (0.08F + stage * 0.015F) + i / (float) cnt) % 1.0F);
                float orbR = (1.0F - cyc) * (0.9F + stage * 0.35F);
                float ang = i * 1.15F + cyc * 7.5F + timeTicks * 0.35F;
                render3DCrossFlare(ps, starVc, Mth.cos(ang) * orbR, Mth.sin(ang * 1.4F) * orbR * 0.55F, Mth.sin(ang) * orbR,
                        0.28F * Mth.sin(cyc * (float) Math.PI), 0.28F * Mth.sin(cyc * (float) Math.PI), 0.94F);
            }
        }

        // Stage 5 OVERLOAD: Golden Octagonal Focus Mirror materializes right in front of fingertip!
        if (stage >= 5) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 16.0F));
            ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 8.0F));
            emitCenteredQuadBoth(mirVc, ps, 1.45F * pulse, 1.0F, 0.96F, 0.52F, 0.92F);
            ps.popPose();
        }
        ps.popPose();
    }

    // =========================================================================
    // 4. [B] TENRAI — GILGAMESH 30-GATE WINGED SKY ARSENAL + 3 WAVES + FINAL CROSS!
    // =========================================================================
    public static void renderTenraiGilgameshArsenal(PoseStack ps, MultiBufferSource buffers,
                                                   Vec3 groundCenter, double apexY, float lookYaw,
                                                   int bTicks, float pt, float timeTicks) {
        float chargeP = Mth.clamp((bTicks + pt) / 100.0F, 0.0F, 1.0F);
        float fadeOut = bTicks > 134 ? Mth.clamp(1.0F - (bTicks - 134 + pt) / 16.0F, 0.0F, 1.0F) : 1.0F;
        if (fadeOut <= 0.02F) return;

        VertexConsumer ringVc = trans(buffers, TEX_SOLAR_RING);
        VertexConsumer mirVc  = trans(buffers, TEX_MIRROR_OCT);
        VertexConsumer coreVc = glow(buffers, TEX_LASER_CORE);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);

        // 1) Golden geometric magic circle beneath Kizaru's feet in the sky (+16b) & ground perimeter ring (17.5b)!
        ps.pushPose();
        ps.translate(groundCenter.x, apexY - 0.12, groundCenter.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 3.5F));
        emitCenteredQuadBoth(mirVc, ps, 4.2F * Math.min(1.0F, chargeP * 4.0F), 1.0F, 0.94F, 0.45F, 0.85F * fadeOut);
        ps.popPose();

        ps.pushPose();
        ps.translate(groundCenter.x, groundCenter.y + 0.14, groundCenter.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(-timeTicks * 2.0F));
        emitCenteredQuadBoth(ringVc, ps, 17.5F * (0.45F + 0.55F * Math.min(1.0F, chargeP * 2.5F)),
                1.0F, 0.90F, 0.30F, 0.65F * fadeOut);
        ps.popPose();

        // 2) 30 GILGAMESH GATE-OF-BABYLON GOLDEN PORTALS IN 3 GRAND CURVED WINGS BEHIND KIZARU!
        float yawRad = (float) Math.toRadians(lookYaw);
        float fwdX = -Mth.sin(yawRad), fwdZ = Mth.cos(yawRad);
        float rightX = Mth.cos(yawRad), rightZ = Mth.sin(yawRad);

        for (int i = 0; i < 30; i++) {
            float appearFrac = (i / 30.0F) * 0.25F;
            if (chargeP < appearFrac) continue;
            float gGrow = Mth.clamp((chargeP - appearFrac) / 0.12F, 0.0F, 1.0F);

            int layer = i / 10;          // 0 (inner), 1 (mid), 2 (outer grand wing!)
            int idxInLayer = i % 10;     // 0..9 spread across semi-circle arc!
            float arcFrac = (idxInLayer / 9.0F) - 0.5F; // -0.5 .. +0.5
            float lat = arcFrac * (11.0F + layer * 6.5F);
            float back = -3.8F - layer * 2.8F - Math.abs(arcFrac) * 4.5F;
            float elev = 2.8F + layer * 3.4F + (1.0F - Math.abs(arcFrac) * 1.4F) * 2.8F;

            double gx = groundCenter.x + rightX * lat + fwdX * back;
            double gy = apexY + elev;
            double gz = groundCenter.z + rightZ * lat + fwdZ * back;

            float gRad = (1.55F + 0.40F * chargeP) * gGrow;
            renderOctagonalMirror(ps, buffers, new Vec3(gx, gy, gz), gRad, 0.45F, lookYaw, timeTicks + i * 9);

            // Lightweight sharp tapered Gilgamesh Golden Light Spear emerging from each gate (8x faster than full laser tube!)
            if (bTicks <= 128) {
                float vib = (bTicks >= 40 && bTicks < 100) ? Mth.sin(timeTicks * 3.8F + i) * 0.14F : 0.0F;
                float spearLen = (3.6F + 3.4F * chargeP) * gGrow;
                float downLock = Mth.clamp((bTicks - 55 + pt) / 25.0F, 0.0F, 1.0F);
                Vec3 sStart = new Vec3(gx + vib, gy, gz);
                Vec3 sDir = new Vec3(fwdX * (1.0F - downLock * 0.72F), -(0.35F + downLock * 1.15F), fwdZ * (1.0F - downLock * 0.72F)).normalize();
                renderLightSpearMesh(ps, coreVc, trans(buffers, TEX_LASER_SHEATH), sStart, sDir, spearLen, (0.20F + 0.14F * chargeP) * gGrow, fadeOut);
                if (bTicks >= 80 && i % 3 == 0) {
                    Vec3 sTip = sStart.add(sDir.scale(spearLen));
                    render3DCrossFlare(ps, starVc, (float) sTip.x, (float) sTip.y, (float) sTip.z, 1.15F, 1.15F, 0.90F * fadeOut);
                }
            }
        }
    }

    /** Dedicated tapered 4-faceted Gilgamesh Spear primitive (sharp tip, ultra-lightweight for 30 simultaneous gates!). */
    private static void renderLightSpearMesh(PoseStack ps, VertexConsumer coreVc, VertexConsumer sheathVc,
                                             Vec3 start, Vec3 dir, float len, float baseR, float alpha) {
        if (len < 0.1F || alpha <= 0.04F) return;
        ps.pushPose();
        ps.translate(start.x, start.y, start.z);
        MaguProceduralMeshes.orientPoseAlong(ps, dir);
        // Tapered golden sheath (4 sides -> razor point at z=len!)
        renderTubeAlongZ(ps, sheathVc, 0.0F, len * 0.72F, baseR * 0.95F, baseR * 1.15F, 4, 1.0F, 0.90F, 0.22F, alpha * 0.85F, 0.0F, 1.0F);
        renderTubeAlongZ(ps, coreVc,   len * 0.72F, len, baseR * 1.10F, 0.02F, 4, 1.0F, 0.99F, 0.86F, alpha * 0.96F, 0.0F, 1.0F);
        // Bright inner core shaft
        renderTubeAlongZ(ps, coreVc,   0.0F, len * 0.75F, baseR * 0.45F, baseR * 0.48F, 4, 1.0F, 0.99F, 0.88F, alpha * 0.96F, 0.0F, 1.0F);
        ps.popPose();
    }

    /** Wave beams shoot DIRECTLY OUT OF the 30 Gilgamesh gates behind Kizaru straight down to the 30 impact points! */
    public static void renderTenraiWaveBeams(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 groundCenter, double apexY, float radius,
                                             double lookYawDeg, double unusedZ,
                                             int waveIdx, int seed, float progress, float timeTicks) {
        double phaseOff = (seed % 360) * (Math.PI / 180.0);
        float yawRad = (float) Math.toRadians(lookYawDeg);
        float fwdX = -Mth.sin(yawRad), fwdZ = Mth.cos(yawRad);
        float rightX = Mth.cos(yawRad), rightZ = Mth.sin(yawRad);

        int startIdx = waveIdx * 10;
        for (int i = startIdx; i < startIdx + 10; i++) {
            // Exact origin of gate i in the 3 Gilgamesh wings behind Kizaru!
            int layer = i / 10;
            int idxInLayer = i % 10;
            float arcFrac = (idxInLayer / 9.0F) - 0.5F;
            float lat = arcFrac * (11.0F + layer * 6.5F);
            float back = -3.8F - layer * 2.8F - Math.abs(arcFrac) * 4.5F;
            float elev = 2.8F + layer * 3.4F + (1.0F - Math.abs(arcFrac) * 1.4F) * 2.8F;
            Vec3 gateOrigin = new Vec3(groundCenter.x + rightX * lat + fwdX * back, apexY + elev, groundCenter.z + rightZ * lat + fwdZ * back);

            double r = radius * Math.sqrt((i + 0.5) / 30.0);
            double theta = i * GOLDEN_ANGLE + phaseOff;
            Vec3 impactPt = new Vec3(groundCenter.x + r * Math.cos(theta), groundCenter.y - 8.0, groundCenter.z + r * Math.sin(theta));
            renderVolumetricGoldenLaser(ps, buffers, gateOrigin, impactPt, 0.54F, progress, timeTicks + i, 1);
        }
    }

    public static void renderTenraiFinalCrossBeam(PoseStack ps, MultiBufferSource buffers,
                                                  Vec3 groundCenter, Vec3 skyTop, float maxRadius,
                                                  float progress, float timeTicks) {
        renderVolumetricGoldenLaser(ps, buffers, skyTop, groundCenter, 3.8F, progress, timeTicks, 2);
        renderStarDomeBlast(ps, buffers, groundCenter, maxRadius, progress, timeTicks, false);
    }

    // =========================================================================
    // 5. MIRRORS, AFTERIMAGES, LIGHT CLONES, RETICLES, SWORD ARCS
    // =========================================================================
    public static void renderOctagonalMirror(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 pos, float radius, float progress, float yawDeg, float timeTicks) {
        float grow = progress < 0.15F ? (progress / 0.15F) : (progress > 0.78F ? (1.0F - progress) / 0.22F : 1.0F);
        if (grow <= 0.02F) return;
        VertexConsumer mirVc  = trans(buffers, TEX_MIRROR_OCT);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 5.0F));
        emitCenteredQuadBoth(mirVc, ps, radius * grow, 1.0F, 0.94F, 0.42F, 0.92F * grow);
        render3DCrossFlare(ps, starVc, 0, 0, 0, radius * 0.90F * grow, radius * 0.90F * grow, 0.88F * grow);
        ps.popPose();
    }

    public static void renderGoldenAfterimage(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 feetPos, float yawDeg, float starScale, float progress, float timeTicks) {
        float alpha = (1.0F - progress) * 0.85F;
        if (alpha <= 0.04F) return;
        VertexConsumer vc = trans(buffers, TEX_LASER_SHEATH);
        ps.pushPose();
        ps.translate(feetPos.x, feetPos.y, feetPos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        MaguProceduralMeshes.renderBox(ps, vc, 0.46F, 0.72F, 0.30F, 1.0F, 0.90F, 0.35F, alpha * 0.78F, LightTexture.FULL_BRIGHT);
        ps.translate(0, 0.95F, 0);
        MaguProceduralMeshes.renderBox(ps, vc, 0.56F, 0.72F, 0.28F, 1.0F, 0.94F, 0.45F, alpha * 0.85F, LightTexture.FULL_BRIGHT);
        ps.translate(0, 0.55F, 0);
        MaguProceduralMeshes.renderBox(ps, vc, 0.46F, 0.46F, 0.46F, 1.0F, 0.98F, 0.75F, alpha * 0.92F, LightTexture.FULL_BRIGHT);
        ps.popPose();
        if (progress < 0.45F) {
            render3DCrossFlare(ps, glow(buffers, TEX_SPARKLE_STAR), (float) feetPos.x, (float) feetPos.y + 1.0F, (float) feetPos.z,
                    starScale * (1.0F - progress * 1.8F), starScale * (1.0F - progress * 1.8F), alpha);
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
        VertexConsumer mirVc  = trans(buffers, TEX_MIRROR_OCT);
        VertexConsumer ringVc = trans(buffers, TEX_SOLAR_RING);
        VertexConsumer starVc = glow(buffers, TEX_SPARKLE_STAR);
        ps.pushPose();
        ps.translate(playerPos.x, playerPos.y + 1.35, playerPos.z);
        ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 6.0F));
        emitCenteredQuadBoth(ringVc, ps, 2.8F, 1.0F, 0.92F, 0.35F, 0.82F);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        emitCenteredQuadBoth(mirVc, ps, 2.2F, 1.0F, 0.95F, 0.48F, 0.76F);
        render3DCrossFlare(ps, starVc, 0, 0, 0, 2.6F, 2.6F, 0.90F);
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
        emitCenteredQuadBoth(trans(buffers, TEX_SOLAR_RING), ps, r, 1.0F, 0.92F, 0.35F, a);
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
        emitCenteredQuadBoth(trans(buffers, TEX_SOLAR_RING), ps, r, 1.0F, 0.94F, 0.42F, a);
        emitCenteredQuadBoth(glow(buffers, TEX_SPARKLE_STAR), ps, r * 0.65F, 1.0F, 0.98F, 0.78F, a * 0.82F);
        ps.popPose();
    }

    public static void renderLightMarkReticle(PoseStack ps, MultiBufferSource buffers, Vec3 targetTop, float timeTicks) {
        float pulse = 0.78F + 0.12F * Mth.sin(timeTicks * 0.35F);
        ps.pushPose();
        ps.translate(targetTop.x, targetTop.y + 0.48, targetTop.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 5.0F));
        emitCenteredQuadBoth(trans(buffers, TEX_MARK_RETICLE), ps, pulse, 1.0F, 0.92F, 0.32F, 0.94F);
        ps.popPose();
    }

    // =========================================================================
    // LOW-LEVEL FLIPBOOK ERODED SPHERE, 3D CROSS FLARE & TUBE PRIMITIVES
    // =========================================================================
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
                emitSph(vc, m, n, radius, p0, t0, uf0, vf0, l);
                emitSph(vc, m, n, radius, p0, t1, uf1, vf0, l);
                emitSph(vc, m, n, radius, p1, t1, uf1, vf1, l);
                emitSph(vc, m, n, radius, p1, t0, uf0, vf1, l);
            }
        }
    }

    private static void emitSph(VertexConsumer vc, Matrix4f m, Matrix3f n, float r, float phi, float theta, float u, float v, int l) {
        float nx = Mth.cos(phi) * Mth.cos(theta);
        float ny = Mth.sin(phi);
        float nz = Mth.cos(phi) * Mth.sin(theta);
        vc.vertex(m, nx * r, ny * r, nz * r).color(1.0F, 1.0F, 1.0F, 1.0F).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(n, nx, ny, nz).endVertex();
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
                    0, 0, 1, 1, 1.0F, 0.96F, 0.68F, alpha, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        emitCenteredQuadBoth(starVc, ps, rx, 1.0F, 0.96F, 0.68F, alpha * 0.90F);
        ps.popPose();
        ps.popPose();
    }

    private static void renderTubeAlongZ(PoseStack ps, VertexConsumer vc, float z0, float z1,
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
