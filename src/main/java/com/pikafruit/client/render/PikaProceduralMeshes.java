package com.pikafruit.client.render;

import com.magufruit.MaguFruitMod;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.pikafruit.config.PikaConfig;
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
 * He thong VFX 3D da lop cho Pika Pika no Mi (Official Amber-Gold Palette — ZERO Whiteout!):
 *  - Primary Amber #FFB703 | Golden Yellow #FFD60A | Bright Yellow #FFE45E
 *  - Dark Amber Outline #9C6200 | Narrow White-Gold Core #FFF8DB (<15% area!)
 *  - Ho tro LOD theo khoang cach camera (0-24b full, 24-48b 60%, 48-72b 25%, >72b simplified!).
 */
public final class PikaProceduralMeshes {
    public static final ResourceLocation TEX_BEAM_BODY = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_beam_body.png");
    public static final ResourceLocation TEX_PORTAL_HEX = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_portal_hex.png");
    public static final ResourceLocation TEX_LIGHT_RING = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_light_ring.png");
    public static final ResourceLocation TEX_CORE_STAR = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_core_star.png");
    public static final ResourceLocation TEX_MARK_RETICLE = new ResourceLocation(MaguFruitMod.MOD_ID, "textures/vfx/pika_mark_reticle.png");

    private static final double GOLDEN_ANGLE = 2.399963229728653;

    private PikaProceduralMeshes() {}

    public static VertexConsumer trans(MultiBufferSource buf, ResourceLocation tex) {
        return buf.getBuffer(RenderType.entityTranslucent(tex));
    }

    public static VertexConsumer glow(MultiBufferSource buf, ResourceLocation tex) {
        return buf.getBuffer(RenderType.eyes(tex));
    }

    /**
     * TIA LASER 4 LOP CHUAN PIKA (Dark Amber Edge -> Amber Outer -> Golden Inner -> Narrow White-Gold Core!):
     */
    public static void renderLayeredBeam(PoseStack ps, MultiBufferSource buffers,
                                         Vec3 start, Vec3 end, float width, float progress,
                                         float timeTicks, double camDist) {
        Vec3 delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.05F) return;

        float fade = progress > 0.65F ? Mth.clamp((1.0F - progress) / 0.35F, 0.0F, 1.0F) : 1.0F;
        float wScale = (progress < 0.14F ? Mth.lerp(progress / 0.14F, 0.45F, 1.15F) : 1.0F) * fade;
        float w = Math.max(0.03F, width * wScale);

        VertexConsumer beamVc = trans(buffers, TEX_BEAM_BODY);
        VertexConsumer starVc = glow(buffers, TEX_CORE_STAR);
        float vScroll = -(timeTicks * 0.22F) % 1.0F;
        float vTiles = Math.max(1.0F, len * 0.35F);

        ps.pushPose();
        ps.translate(start.x, start.y, start.z);
        MaguProceduralMeshes.orientPoseAlong(ps, delta.scale(1.0 / len));

        // Layer 1 & 2: Outer Amber-Gold body with dark amber contrast edge (#9C6200 -> #FFB703)
        emitCrossBeam(beamVc, ps, len, w * 1.45F, 1.0F, 0.78F, 0.12F, fade * 0.72F, vScroll, vTiles);
        // Layer 3: Saturated Golden Yellow inner beam (#FFD60A)
        if (camDist < 72.0) {
            emitCrossBeam(beamVc, ps, len, w * 0.82F, 1.0F, 0.90F, 0.36F, fade * 0.88F, vScroll * 1.4F, vTiles);
            // Layer 4: Narrow White-Gold Core (#FFF8DB — strictly narrow!)
            emitCrossBeam(beamVc, ps, len, w * 0.34F, 1.0F, 0.98F, 0.88F, fade * 0.95F, vScroll * 1.8F, vTiles);
        }
        ps.popPose();

        // Origin & impact starburst flash
        if (camDist < 64.0 && fade > 0.25F) {
            float starR = w * 2.8F;
            ps.pushPose();
            ps.translate(start.x, start.y, start.z);
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 12.0F));
            emitDoubleQuadCentered(starVc, ps, starR, 1.0F, 0.88F, 0.42F, fade * 0.80F);
            ps.popPose();
        }
    }

    private static void emitCrossBeam(VertexConsumer vc, PoseStack ps, float len, float halfW,
                                      float r, float g, float b, float a, float vScroll, float vTiles) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int l = LightTexture.FULL_BRIGHT;
        // Plane 1 (Horizontal)
        emitQuadBoth(vc, m, n, -halfW, 0, 0, halfW, 0, 0, halfW, 0, len, -halfW, 0, len,
                0, vScroll, 1, vScroll + vTiles, r, g, b, a, l);
        // Plane 2 (Vertical)
        emitQuadBoth(vc, m, n, 0, -halfW, 0, 0, halfW, 0, 0, halfW, len, 0, -halfW, len,
                0, vScroll, 1, vScroll + vTiles, r, g, b, a, l);
    }

    /**
     * [Z] LASER FINGER — 5 CAP DO TU LUC PHAN BIET RO RANG (Stage 1..5):
     */
    public static void renderLaserFingerCharge(PoseStack ps, MultiBufferSource buffers,
                                               Vec3 handPos, int chargeTicks, float timeTicks) {
        int stage = com.pikafruit.skill.PikaSkillManager.getLaserStageForTicks(chargeTicks);
        VertexConsumer starVc = glow(buffers, TEX_CORE_STAR);
        VertexConsumer ringVc = trans(buffers, TEX_LIGHT_RING);
        VertexConsumer hexVc  = trans(buffers, TEX_PORTAL_HEX);

        float pulse = 1.0F + 0.08F * Mth.sin(timeTicks * (0.6F + stage * 0.35F));
        float coreSz = (0.20F + stage * 0.16F) * pulse;

        ps.pushPose();
        ps.translate(handPos.x, handPos.y, handPos.z);

        // Stage 1+: Fingertip white-gold star core
        for (int k = 0; k < (stage >= 3 ? 3 : 2); k++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * (4.0F + stage * 3.0F) + k * 60.0F));
            if (k == 2) ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            emitDoubleQuadCentered(starVc, ps, coreSz, 1.0F, 0.88F + stage * 0.02F, 0.42F + stage * 0.08F, 0.85F);
            ps.popPose();
        }

        // Stage 2+: Rotating golden charge ring around fingertip
        if (stage >= 2) {
            float rr = (0.38F + stage * 0.22F) * pulse;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(-timeTicks * (7.0F + stage * 3.0F)));
            ps.mulPose(Axis.XP.rotationDegrees(timeTicks * 4.0F));
            emitDoubleQuadCentered(ringVc, ps, rr, 1.0F, 0.84F, 0.18F, 0.78F);
            ps.popPose();
        }

        // Stage 4 & 5: Hexagonal condensation ring + outer overload halo!
        if (stage >= 4) {
            float hr = (0.65F + (stage == 5 ? 0.42F : 0.18F)) * pulse;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(timeTicks * 14.0F));
            ps.mulPose(Axis.XP.rotationDegrees(72.0F));
            emitDoubleQuadCentered(hexVc, ps, hr, 1.0F, 0.90F, 0.38F, 0.82F);
            ps.popPose();
        }
        ps.popPose();
    }

    /**
     * GUONG LUC GIAC 3D (Yata no Kagami & Tenrai Gates):
     */
    public static void renderHexPortal(PoseStack ps, MultiBufferSource buffers,
                                       Vec3 pos, float radius, float alpha, float rotDeg,
                                       boolean faceDown, float timeTicks) {
        if (alpha <= 0.03F || radius <= 0.05F) return;
        VertexConsumer hexVc = trans(buffers, TEX_PORTAL_HEX);
        VertexConsumer starVc = glow(buffers, TEX_CORE_STAR);

        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        if (faceDown) {
            ps.mulPose(Axis.XP.rotationDegrees(90.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(rotDeg + timeTicks * 3.2F));
        } else {
            ps.mulPose(Axis.YP.rotationDegrees(-rotDeg));
            ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 2.4F));
        }
        emitDoubleQuadCentered(hexVc, ps, radius, 1.0F, 0.86F, 0.24F, alpha);
        // Subtle center star
        emitDoubleQuadCentered(starVc, ps, radius * 0.48F, 1.0F, 0.94F, 0.65F, alpha * 0.65F);
        ps.popPose();
    }

    /**
     * [B] TENRAI — 30 CONG LUC GIAC XOAN OC GOLDEN-ANGLE + THUONG ANH SANG TU LUC 5.0 GIAY!
     */
    public static void renderTenraiArsenal(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 groundCenter, double apexY, int gateCount,
                                           int seed, int bTicks, float pt, float timeTicks, double camDist) {
        double radius = PikaConfig.TENRAI_RADIUS.get();
        double phaseOff = (seed % 360) * (Math.PI / 180.0);
        float chargeProg = Mth.clamp((bTicks + pt) / 100.0F, 0.0F, 1.0F);
        float fadeOut = bTicks > 124 ? Mth.clamp(1.0F - (bTicks - 124 + pt) / 14.0F, 0.0F, 1.0F) : 1.0F;
        if (fadeOut <= 0.02F) return;

        // LOD scaling for gate density at long range
        int step = (camDist > 72.0) ? 3 : ((camDist > 48.0 || PikaConfig.VFX_QUALITY.get() == PikaConfig.VFX_LOW) ? 2 : 1);
        VertexConsumer beamVc = trans(buffers, TEX_BEAM_BODY);
        VertexConsumer ringVc = trans(buffers, TEX_LIGHT_RING);

        // Ground bombardment perimeter indicator ring
        ps.pushPose();
        ps.translate(groundCenter.x, groundCenter.y + 0.10, groundCenter.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 2.2F));
        emitDoubleQuadCentered(ringVc, ps, (float) radius * (0.45F + 0.55F * Math.min(1.0F, chargeProg * 2.2F)),
                1.0F, 0.82F, 0.16F, 0.55F * fadeOut);
        ps.popPose();

        // 30 deterministic spiral hexagonal gates + downward-pointing light spears!
        for (int i = 0; i < gateCount; i += step) {
            float appearFrac = (i / (float) Math.max(1, gateCount)) * 0.35F;
            if (chargeProg < appearFrac) continue;
            float gGrow = Mth.clamp((chargeProg - appearFrac) / 0.15F, 0.0F, 1.0F);

            double r = radius * Math.sqrt((i + 0.5) / (double) gateCount);
            double theta = i * GOLDEN_ANGLE + phaseOff;
            double gx = groundCenter.x + r * Math.cos(theta);
            double gz = groundCenter.z + r * Math.sin(theta);
            double py = apexY + 3.5 + (i % 3) * 2.2;
            Vec3 gatePos = new Vec3(gx, py, gz);

            float gRad = (1.65F + 0.45F * chargeProg) * gGrow;
            renderHexPortal(ps, buffers, gatePos, gRad, 0.88F * fadeOut * gGrow, i * 24.0F, true, timeTicks);

            // Downward light spear materializing & vibrating during charge!
            if (bTicks <= 122) {
                float vib = (bTicks >= 20 && bTicks < 100) ? Mth.sin(timeTicks * 3.0F + i) * 0.14F : 0.0F;
                float spearLen = (3.6F + 2.8F * chargeProg) * gGrow;
                ps.pushPose();
                ps.translate(gx + vib, py - spearLen, gz);
                emitQuadBoth(beamVc, ps.last().pose(), ps.last().normal(),
                        -0.28F, 0, 0, 0.28F, 0, 0, 0.06F, spearLen, 0, -0.06F, spearLen, 0,
                        0, 0, 1, 1, 1.0F, 0.92F, 0.45F, 0.92F * fadeOut, LightTexture.FULL_BRIGHT);
                emitQuadBoth(beamVc, ps.last().pose(), ps.last().normal(),
                        0, 0, -0.28F, 0, 0, 0.28F, 0, spearLen, 0.06F, 0, spearLen, -0.06F,
                        0, 0, 1, 1, 1.0F, 0.92F, 0.45F, 0.92F * fadeOut, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }
        }
    }

    /** Render 10 falling beams for a Tenrai wave from deterministic seed! */
    public static void renderTenraiWaveBeams(PoseStack ps, MultiBufferSource buffers,
                                             Vec3 groundCenter, double apexY, float radius,
                                             int waveIdx, int seed, float progress, float timeTicks, double camDist) {
        int totalGates = PikaConfig.TENRAI_GATE_COUNT.get();
        double phaseOff = (seed % 360) * (Math.PI / 180.0);
        int perWave = (int) Math.ceil(totalGates / 3.0);
        int startIdx = waveIdx * perWave;
        int endIdx = Math.min(totalGates, startIdx + perWave);

        for (int i = startIdx; i < endIdx; i++) {
            double r = radius * Math.sqrt((i + 0.5) / (double) totalGates);
            double theta = i * GOLDEN_ANGLE + phaseOff;
            double gx = groundCenter.x + r * Math.cos(theta);
            double gz = groundCenter.z + r * Math.sin(theta);
            double py = apexY + 3.5 + (i % 3) * 2.2;
            renderLayeredBeam(ps, buffers, new Vec3(gx, py, gz), new Vec3(gx, groundCenter.y, gz),
                    0.55F, progress, timeTicks + i, camDist);
            if (camDist < 64.0) {
                renderShockwaveRing(ps, buffers, new Vec3(gx, groundCenter.y + 0.12, gz), 4.2F, progress, timeTicks + i * 7);
            }
        }
    }

    /**
     * [R] 4 PHAN THAN ANH SANG (Client-Side Silhouette Geometry — ZERO Server AI Entities!):
     */
    public static void renderLightClones(PoseStack ps, MultiBufferSource buffers,
                                         Vec3 center, int rTicks, int recastTicks, float timeTicks) {
        float converge = recastTicks > 0 ? Mth.clamp(recastTicks / 8.0F, 0.0F, 1.0F) : 0.0F;
        float orbitR = Mth.lerp(converge, 5.2F, 0.9F);
        float alpha = recastTicks > 8 ? Mth.clamp(1.0F - (recastTicks - 8) / 8.0F, 0.0F, 1.0F) : 0.78F;

        for (int i = 0; i < 4; i++) {
            double ang = (Math.PI * 0.5 * i) + timeTicks * 0.08;
            Vec3 cPos = center.add(Math.cos(ang) * orbitR, 0.05, Math.sin(ang) * orbitR);
            float yaw = (float) Math.toDegrees(Math.atan2(-Math.cos(ang), -Math.sin(ang)));
            renderGoldenAfterimage(ps, buffers, cPos, yaw, alpha);
        }
    }

    /** Bong anh sang vang (Player silhouette without spawning entities!). */
    public static void renderGoldenAfterimage(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 feetPos, float yawDeg, float alpha) {
        if (alpha <= 0.04F) return;
        VertexConsumer vc = trans(buffers, TEX_BEAM_BODY);
        ps.pushPose();
        ps.translate(feetPos.x, feetPos.y, feetPos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        // Head + Torso + Arms + Legs golden glowing silhouette
        MaguProceduralMeshes.renderBox(ps, vc, 0.44F, 0.44F, 0.44F, 1.0F, 0.92F, 0.45F, alpha * 0.85F, LightTexture.FULL_BRIGHT);
        ps.translate(0, 1.15F, 0);
        MaguProceduralMeshes.renderBox(ps, vc, 0.54F, 0.72F, 0.28F, 1.0F, 0.78F, 0.14F, alpha * 0.82F, LightTexture.FULL_BRIGHT);
        ps.translate(0, 0.55F, 0);
        MaguProceduralMeshes.renderBox(ps, vc, 0.46F, 0.46F, 0.46F, 1.0F, 0.95F, 0.62F, alpha * 0.90F, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    /** Vong song xung kich vang ho phach (ground/aerial). */
    public static void renderShockwaveRing(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float maxRadius, float progress, float timeTicks) {
        VertexConsumer ringVc = trans(buffers, TEX_LIGHT_RING);
        float ease = 1.0F - (1.0F - progress) * (1.0F - progress);
        float r = Math.max(0.2F, maxRadius * (0.18F + 0.82F * ease));
        float a = (1.0F - progress) * 0.85F;
        if (a <= 0.03F) return;
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 6.0F));
        emitDoubleQuadCentered(ringVc, ps, r, 1.0F, 0.86F, 0.24F, a);
        ps.popPose();
    }

    /** [G] Solar Flash expanding optical sphere + golden ring. */
    public static void renderSolarFlash(PoseStack ps, MultiBufferSource buffers,
                                        Vec3 center, float maxRadius, float progress, float timeTicks) {
        renderShockwaveRing(ps, buffers, center, maxRadius, progress, timeTicks);
        if (progress < 0.35F) {
            float p = progress / 0.35F;
            float sz = maxRadius * (0.25F + 0.55F * Mth.sin(p * (float) Math.PI));
            VertexConsumer starVc = glow(buffers, TEX_CORE_STAR);
            for (int k = 0; k < 3; k++) {
                ps.pushPose();
                ps.translate(center.x, center.y, center.z);
                if (k == 0) ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                else ps.mulPose(Axis.YP.rotationDegrees(k * 60.0F));
                emitDoubleQuadCentered(starVc, ps, sz, 1.0F, 0.90F, 0.45F, (1.0F - p) * 0.85F);
                ps.popPose();
            }
        }
    }

    /** Ama no Murakumo golden sword slash arc. */
    public static void renderLightSwordArc(PoseStack ps, MultiBufferSource buffers,
                                           Vec3 pos, float scale, float progress, float yawDeg) {
        VertexConsumer ringVc = trans(buffers, TEX_LIGHT_RING);
        float a = (1.0F - progress) * 0.88F;
        float r = scale * (0.65F + 0.35F * progress);
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(26.0F));
        ps.mulPose(Axis.XP.rotationDegrees(82.0F));
        emitDoubleQuadCentered(ringVc, ps, r, 1.0F, 0.90F, 0.32F, a);
        ps.popPose();
    }

    /** Light Mark 3D Golden Optical Target Reticle above marked enemies! */
    public static void renderLightMarkReticle(PoseStack ps, MultiBufferSource buffers,
                                              Vec3 targetTopPos, float timeTicks) {
        VertexConsumer retVc = trans(buffers, TEX_MARK_RETICLE);
        float pulse = 0.72F + 0.10F * Mth.sin(timeTicks * 0.35F);
        ps.pushPose();
        ps.translate(targetTopPos.x, targetTopPos.y + 0.45, targetTopPos.z);
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.ZP.rotationDegrees(timeTicks * 5.0F));
        emitDoubleQuadCentered(retVc, ps, pulse, 1.0F, 0.88F, 0.25F, 0.92F);
        ps.popPose();
    }

    private static void emitDoubleQuadCentered(VertexConsumer vc, PoseStack ps, float r,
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
