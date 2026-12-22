package com.hiefruit.client;

import com.hiefruit.HieFruitMod;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.client.render.HieProceduralMeshes;
import com.hiefruit.network.HieDamageNumberS2C;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieInputC2S;
import com.hiefruit.network.HieNetwork;
import com.hiefruit.network.RequestOpenHieConfigC2S;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieSkillManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HieFruitMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HieClientEvents {
    private static boolean prevZ = false;
    private static boolean prevSpace = false;

    private HieClientEvents() {}

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        HieClientVfxState.clearAll();
        prevZ = false;
        prevSpace = false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        HieClientVfxState.tick();
        if (mc.player == null || mc.screen != null) return;

        while (HieClientRegistry.KEY_CONFIG.consumeClick()) {
            HieNetwork.sendToServer(new RequestOpenHieConfigC2S());
        }

        var opt = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (opt.isEmpty() || !opt.get().hasFruit()) {
            prevZ = false;
            prevSpace = false;
            return;
        }
        IHieData d = opt.get();

        while (mc.options.keySwapOffhand.consumeClick()) {}

        // Spacebar khi dang luot [F] Glacial Flash-Skate -> Dung doc bang 3D phong cao!
        boolean spaceDown = mc.options.keyJump.isDown();
        if (d.isGlideActive() && spaceDown && !prevSpace) {
            HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_F_SKATE_JUMP));
        }
        prevSpace = spaceDown;

        boolean zDown = HieClientRegistry.KEY_Z.isDown();
        if (zDown && !prevZ) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_Z_PRESS));
        else if (!zDown && prevZ) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_Z_RELEASE));
        prevZ = zDown;

        while (HieClientRegistry.KEY_X.consumeClick()) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_X_PRESS));
        while (HieClientRegistry.KEY_C.consumeClick()) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_C_PRESS));
        while (HieClientRegistry.KEY_G.consumeClick()) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_G_PRESS));
        while (HieClientRegistry.KEY_V.consumeClick()) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_V_PRESS));
        while (HieClientRegistry.KEY_R.consumeClick()) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_R_PRESS));
        while (HieClientRegistry.KEY_F.consumeClick()) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_F_TOGGLE));
        while (HieClientRegistry.KEY_SABER.consumeClick()) HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_SUMMON_SABER));
    }

    @SubscribeEvent
    public static void onAttackClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        // Shift + Chuot Phai khi tay khong -> Trieu hoi nhanh Ice Saber 2.0!
        if (event.isUseItem() && mc.player.isShiftKeyDown() && mc.player.getMainHandItem().isEmpty()) {
            boolean hasHie = mc.player.getCapability(HieDataProvider.HIE_DATA).map(IHieData::hasFruit).orElse(false);
            if (hasHie) {
                HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_SUMMON_SABER));
                event.setCanceled(true);
                return;
            }
        }
        if (!event.isAttack()) return;
        var opt = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (opt.isEmpty() || !opt.get().hasFruit()) return;
        IHieData d = opt.get();
        if (d.isGlideActive() || mc.player.getMainHandItem().isEmpty() || mc.player.getMainHandItem().is(HieItems.ICE_SABER.get())) {
            HieNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_M1));
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player p = event.getEntity();
        boolean lock = p.getCapability(HieDataProvider.HIE_DATA).map(d -> d.hasFruit() && d.getIceAgeCastTicks() > 0).orElse(false);
        if (lock) {
            event.getInput().forwardImpulse = 0; event.getInput().leftImpulse = 0;
            event.getInput().jumping = false; event.getInput().shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float cfg = HieClientVfxState.clientCameraShakeScale;
        if (cfg <= 0.01F || HieClientVfxState.shakeTicks <= 0 || HieClientVfxState.shakeIntensity <= 0.01F) return;
        float decay = HieClientVfxState.shakeTicks / (float) HieClientVfxState.shakeMaxTicks;
        float amp = HieClientVfxState.shakeIntensity * decay * cfg;
        double t = (System.nanoTime() * 1e-9) * 56.0;
        event.setYaw(event.getYaw() + (float) (Math.sin(t) * amp * 2.1));
        event.setPitch(event.getPitch() + (float) (Math.cos(t * 1.3) * amp * 1.6));
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 1.6) * amp * 2.2));
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
            if (!d.hasFruit()) return;
            if (d.getIceAgeCastTicks() > 0) event.setFOV(event.getFOV() - 10.0);
            else if (d.isGlideActive()) event.setFOV(event.getFOV() + 11.0);
            else if (d.getGlovePhase() == 2) event.setFOV(event.getFOV() + 15.0);
        });
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            renderDamagePopups(event);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        // 1) PLAYER-BOUND 3D VFX (Floating Partisan Halo, Glacial Flash-Skate Vortex, Persistent 36b Domain!)
        for (Player p : mc.level.players()) {
            Vec3 pPos = p.getPosition(pt);
            float time = p.tickCount + pt;
            Vec3 look = p.getViewVector(pt);
            Vec3 eyePos = pPos.add(0, p.getEyeHeight(), 0);

            p.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                if (!d.hasFruit()) return;

                // [F] Glacial Slipstream: Song luot bang 3D sat mat dat + ranh truot aurora (KHONG che chan!)
                if (d.isGlideActive()) {
                    ps.pushPose();
                    ps.translate(pPos.x, pPos.y, pPos.z);
                    HieProceduralMeshes.renderGlacialSurfWake(ps, buffers, time, p.getYRot());
                    ps.popPose();
                }

                // [V] Glacial Meteor Pha 1 (Tu cau bang khong lo tren troi + hut khoi bang/khi lanh!) & Pha 2 (Chuan bi nem!)
                if (d.getMeteorPhase() == 1) {
                    HieProceduralMeshes.renderGatheringGlacialMeteor(ps, buffers, pPos, d.getMeteorChargeRatio(), time);
                } else if (d.getMeteorPhase() == 2 && d.getMeteorTicks() < 29) {
                    // Trong 1.0s khung tren khong (ticks 9..28): qua cau bang nen chat va co vong xoay bao hieu sap nem!
                    int mt = d.getMeteorTicks();
                    float pulse = mt >= 9 ? (1.0F + 0.06F * Mth.sin((mt + pt) * 1.6F)) : 1.0F;
                    float orbR = (2.1F + d.getMeteorChargeRatio() * 3.5F) * pulse;
                    ps.pushPose();
                    ps.translate(pPos.x, pPos.y + 6.8, pPos.z);
                    HieProceduralMeshes.renderGlacialMeteorSphere(ps, buffers, orbR, time * 2.4F);
                    ps.popPose();
                }

                // [Z] Ice Partisan: Vong Hao Quang 7 Ngon Thuong Bang lo lung sau vai!
                if (d.isChargingZ() || d.getPartisanVolleyLeft() > 0) {
                    int visible = d.isChargingZ()
                            ? Math.min(7, 2 + d.getZChargeTicks() / 3)
                            : Math.min(7, d.getPartisanVolleyLeft());
                    boolean over = d.isChargingZ() ? (d.getZChargeTicks() >= HieSkillManager.Z_HOLD_THRESHOLD) : d.isPartisanOvercharged();
                    HieProceduralMeshes.renderFloatingPartisanHalo(ps, buffers, eyePos, look, visible, over, time);
                }

                // [G] Ice Glove Pha 1: Tia set Haki Ba Vuong 2-pass cuon quanh tay phai!
                if (d.getGlovePhase() == 1) {
                    Vec3 rawR = look.cross(new Vec3(0, 1, 0));
                    Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
                    Vec3 handPos = eyePos.add(right.scale(0.55)).add(look.scale(0.55)).add(0, -0.25, 0);
                    HieProceduralMeshes.render2PassHakiFrostBurst(ps, buffers, handPos, 1.15F, (d.getGloveTicks() % 10) / 10.0F, p.getId() * 31L);
                }

                // [R] ICE AGE Pha 1 (Tu luc): Cot sang troi + 2 vong hoi tu nhu anh [57] Panel 2!
                if (d.getIceAgeCastTicks() > 0) {
                    Vec3 domCenter = new Vec3(d.getIceAgeX(), d.getIceAgeY(), d.getIceAgeZ());
                    float cp = Mth.clamp((d.getIceAgeCastTicks() + pt) / (float) HieSkillManager.ICE_AGE_CAST_DURATION, 0.0F, 1.0F);
                    HieProceduralMeshes.renderIceAgeCastSkyBeam(ps, buffers, domCenter, cp, time);
                }

                // [R] ICE AGE — Persistent 36-Block Eternal Glacial Domain & Collapse Obelisk!
                if (d.getIceAgeDomainTicks() > 0) {
                    Vec3 domCenter = new Vec3(d.getIceAgeX(), d.getIceAgeY(), d.getIceAgeZ());
                    HieProceduralMeshes.renderVolumetricDomainBlizzard(ps, buffers, domCenter, (float) HieSkillManager.ICE_AGE_RADIUS, time);
                }
                if (d.getIceAgeCollapseTicks() > 0) {
                    Vec3 domCenter = new Vec3(d.getIceAgeX(), d.getIceAgeY(), d.getIceAgeZ());
                    HieProceduralMeshes.renderSpinningGlacialDrill(ps, buffers, domCenter, d.getIceAgeCollapseTicks() + pt, time);
                }
            });
        }

        // 2) WORLD BURSTS
        for (HieClientVfxState.HieBurst b : HieClientVfxState.ACTIVE_BURSTS) {
            float prog = Mth.clamp((b.age + pt) / b.maxAge, 0.0F, 1.0F);
            switch (b.type) {
                case HieEffectS2C.FX_ICE_SLASH_4X4 ->
                        HieProceduralMeshes.renderFlipbookIceSlash(ps, buffers, b.pos, b.scale, prog, b.yaw);
                case HieEffectS2C.FX_EROSION_CLOUD ->
                        HieProceduralMeshes.renderFlipbookErosionCloud(ps, buffers, b.pos, b.scale, prog, b.seed);
                case HieEffectS2C.FX_GROUND_CRESCENT ->
                        HieProceduralMeshes.renderGroundFrostCrescent(ps, buffers, b.pos, b.scale, prog, b.yaw);
                case HieEffectS2C.FX_SHATTER_BURST ->
                        HieProceduralMeshes.renderCrystalShatterBurst(ps, buffers, b.pos, b.scale, prog, b.seed);
                case HieEffectS2C.FX_HAKI_FROST_BURST ->
                        HieProceduralMeshes.render2PassHakiFrostBurst(ps, buffers, b.pos, b.scale, prog, b.seed);
                case HieEffectS2C.FX_LAYERED_EXPLOSION, HieEffectS2C.FX_ICE_AGE_CATACLYSM ->
                        HieProceduralMeshes.renderLayeredIceExplosion(ps, buffers, b.pos, b.scale, prog, b.seed, b.age + pt);
                case HieEffectS2C.FX_ICE_AGE_WAVE -> {
                    HieProceduralMeshes.renderGroundFrostCrescent(ps, buffers, b.pos, b.scale, prog, 0.0F);
                    HieProceduralMeshes.renderGroundFrostCrescent(ps, buffers, b.pos.add(0, 0.06, 0), b.scale * 0.94F, prog, 180.0F);
                }
                default -> {}
            }
        }

        ps.popPose();
        buffers.endBatch();
    }

    private static void renderDamagePopups(RenderLevelStageEvent event) {
        if (HieClientVfxState.DAMAGE_POPUPS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        Font font = mc.font;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (HieClientVfxState.DamagePopup p : HieClientVfxState.DAMAGE_POPUPS) {
            float age = p.age + pt;
            float prog = Mth.clamp(age / p.maxAge, 0.0F, 1.0F);
            float alphaF = prog > 0.65F ? Mth.clamp((1.0F - prog) / 0.35F, 0.0F, 1.0F) : 1.0F;
            int alphaInt = (int) (alphaF * 255.0F);
            if (alphaInt <= 6) continue;

            double rx = Mth.lerp(pt, p.prevX, p.x) - cam.x;
            double ry = Mth.lerp(pt, p.prevY, p.y) - cam.y;
            double rz = Mth.lerp(pt, p.prevZ, p.z) - cam.z;
            double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
            if (dist > 56.0) continue;

            float bounce = age < 4.0F ? Mth.lerp(age / 4.0F, 0.45F, 1.42F)
                    : (age < 8.0F ? Mth.lerp((age - 4.0F) / 4.0F, 1.42F, 1.0F) : 1.0F);
            float baseScale = p.style == HieDamageNumberS2C.STYLE_SHATTER_CRIT ? 0.048F
                    : (p.style == HieDamageNumberS2C.STYLE_FROST ? 0.038F : 0.032F);
            float finalScale = baseScale * bounce * (float) Mth.clamp(0.85 + dist * 0.045, 0.85, 2.25);
            int rgb = p.style == HieDamageNumberS2C.STYLE_SHATTER_CRIT ? 0xFF3366
                    : (p.style == HieDamageNumberS2C.STYLE_FROST ? 0x5CE1FF : 0xE8FCFF);
            int col = (alphaInt << 24) | rgb;
            int bg = ((int) (alphaF * 110.0F) << 24) | 0x061424;

            ps.pushPose();
            ps.translate(rx, ry, rz);
            ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            ps.scale(-finalScale, -finalScale, finalScale);
            float hw = font.width(p.text) / 2.0F;
            font.drawInBatch(p.text, -hw, -4.0F, col, true, ps.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, bg, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        buffers.endBatch();
    }
}
