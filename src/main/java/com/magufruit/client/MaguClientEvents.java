package com.magufruit.client;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.client.GuraClientVfxState;
import com.gurafruit.client.render.GuraProceduralMeshes;
import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.network.GuraInputC2S;
import com.gurafruit.registry.GuraItems;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.client.HieClientVfxState;
import com.hiefruit.client.render.HieProceduralMeshes;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieInputC2S;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieSkillManager;
import com.magufruit.MaguFruitMod;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.render.MaguProceduralMeshes;
import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguEffectS2C;
import com.magufruit.network.MaguInputC2S;
import com.magufruit.network.MaguNetwork;
import com.magufruit.network.RequestOpenConfigC2S;
import com.magufruit.skill.MaguSkillManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.client.PikaClientVfxState;
import com.pikafruit.client.render.PikaProceduralMeshes;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.network.PikaInputC2S;
import com.pikafruit.registry.PikaItems;
import com.pikafruit.skill.PikaSkillManager;
import com.yonkofruits.client.compat.EpicFightCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MaguFruitMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MaguClientEvents {
    private static boolean prevCastR = false;
    private static int heldSlotOnPress = -1;
    private static int heldFruitOnPress = 0;
    private static boolean prevSpace = false;

    private MaguClientEvents() {}

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        MaguClientVfxState.clearAll();
        GuraClientVfxState.clearAll();
        HieClientVfxState.clearAll();
        PikaClientVfxState.clearAll();
        EpicFightCompat.clearStateCache();
        prevCastR = false;
        heldSlotOnPress = -1;
        heldFruitOnPress = 0;
        prevSpace = false;
    }

    private static int getOwnedFruit(Player player) {
        if (player.getCapability(MaguDataProvider.MAGU_DATA).map(IMaguData::hasFruit).orElse(false)) return 1;
        if (player.getCapability(GuraDataProvider.GURA_DATA).map(IGuraData::hasFruit).orElse(false)) return 2;
        if (player.getCapability(HieDataProvider.HIE_DATA).map(IHieData::hasFruit).orElse(false)) return 3;
        if (player.getCapability(PikaDataProvider.PIKA_DATA).map(IPikaData::hasFruit).orElse(false)) return 4;
        return 0;
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (!MaguClientVfxState.combatMode || getOwnedFruit(mc.player) == 0) return;

        double delta = event.getScrollDelta();
        if (Math.abs(delta) > 0.01) {
            int dir = delta > 0 ? -1 : 1;
            int slotCount = (getOwnedFruit(mc.player) == 4) ? 8 : 7;
            MaguClientVfxState.selectedSlot = Math.floorMod(MaguClientVfxState.selectedSlot + dir, slotCount);
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.35F + MaguClientVfxState.selectedSlot * 0.05F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        MaguClientVfxState.tick();
        GuraClientVfxState.tick();
        HieClientVfxState.tick();
        PikaClientVfxState.tick();
        // Phat hoat anh khung xuong Epic Fight thuc su cho moi Player dang bat Battle Mode!
        if (mc.level != null && EpicFightCompat.isEpicFightLoaded()) {
            for (Player p : mc.level.players()) {
                EpicFightCompat.tickPlayerBattleAnimations(p);
            }
        }
        if (mc.player == null) return;
        if (mc.screen != null) {
            // Neu mo tui do / chat luc dang giu phim [R] -> nha gon charge ngay, khong bao gio ket phim!
            if (heldSlotOnPress >= 0) {
                dispatchSlotRelease(heldFruitOnPress, heldSlotOnPress);
                heldSlotOnPress = -1;
                heldFruitOnPress = 0;
            }
            prevCastR = false;
            return;
        }

        while (MaguClientRegistry.KEY_CONFIG.consumeClick()) {
            MaguNetwork.sendToServer(new RequestOpenConfigC2S());
        }

        int fruitId = getOwnedFruit(mc.player);
        if (fruitId == 0) {
            MaguClientVfxState.combatMode = false;
            prevCastR = false;
            heldSlotOnPress = -1;
            return;
        }

        // [TAB] Toggle Combat Mode (Giu Shift + TAB neu van muon xem bang nguoi choi vanilla!)
        if (!mc.player.isShiftKeyDown()) {
            while (MaguClientRegistry.KEY_COMBAT_MODE.consumeClick()) {
                MaguClientVfxState.toggleCombatMode();
                mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.55F, MaguClientVfxState.combatMode ? 1.45F : 0.85F);
                while (mc.options.keyPlayerList.consumeClick()) {}
            }
        }

        // [H] Summon / Dismiss Weapon
        while (MaguClientRegistry.KEY_SUMMON_WEAPON.consumeClick()) {
            if (fruitId == 3) MaguNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_SUMMON_SABER));
            else if (fruitId == 2) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_SUMMON_WEAPON));
            else if (fruitId == 4) MaguNetwork.sendToServer(new PikaInputC2S(PikaInputC2S.ACTION_SUMMON_SWORD));
        }

        // [B] Direct TENRAI & [Mouse 4] Manual Target Lock (Pika!)
        if (fruitId == 4) {
            while (MaguClientRegistry.KEY_TENRAI.consumeClick()) {
                MaguNetwork.sendToServer(new PikaInputC2S(PikaInputC2S.ACTION_B_PRESS));
            }
            while (MaguClientRegistry.KEY_TARGET_LOCK.consumeClick()) {
                MaguNetwork.sendToServer(new PikaInputC2S(PikaInputC2S.ACTION_MANUAL_LOCK));
            }
        } else {
            while (MaguClientRegistry.KEY_TENRAI.consumeClick()) {}
            while (MaguClientRegistry.KEY_TARGET_LOCK.consumeClick()) {}
        }

        // Spacebar jump ramp during Hie [F]
        boolean spaceDown = mc.options.keyJump.isDown();
        if (fruitId == 3 && spaceDown && !prevSpace) {
            boolean gliding = mc.player.getCapability(HieDataProvider.HIE_DATA).map(IHieData::isGlideActive).orElse(false);
            if (gliding) MaguNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_F_SKATE_JUMP));
        }
        prevSpace = spaceDown;

        // When Combat Mode [TAB] is ON: 1..7 select skill slot without changing vanilla hotbar!
        if (MaguClientVfxState.combatMode) {
            int slotCount = (fruitId == 4) ? 8 : 7;
            if (MaguClientVfxState.selectedSlot >= slotCount) MaguClientVfxState.selectedSlot = 0;
            for (int i = 0; i < slotCount; i++) {
                boolean pressed = false;
                while (mc.options.keyHotbarSlots[i].consumeClick()) {
                    pressed = true;
                }
                if (pressed) {
                    MaguClientVfxState.selectedSlot = i;
                    mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.28F, 1.30F + i * 0.05F);
                }
            }
        }

        // [R] Cast / Hold-Release selected skill
        boolean castDown = MaguClientRegistry.KEY_CAST_SKILL.isDown();
        if (castDown && !prevCastR && MaguClientVfxState.combatMode) {
            int slot = MaguClientVfxState.selectedSlot;
            heldSlotOnPress = slot;
            heldFruitOnPress = fruitId;
            dispatchSlotPress(fruitId, slot);
        } else if (!castDown && prevCastR && heldSlotOnPress >= 0) {
            dispatchSlotRelease(heldFruitOnPress, heldSlotOnPress);
            heldSlotOnPress = -1;
            heldFruitOnPress = 0;
        }
        prevCastR = castDown;
    }

    private static void dispatchSlotPress(int fruitId, int slot) {
        if (fruitId == 1) {
            int act = switch (slot) {
                case 0 -> MaguInputC2S.ACTION_Z_PRESS;
                case 1 -> MaguInputC2S.ACTION_X_PRESS;
                case 2 -> MaguInputC2S.ACTION_C_PRESS;
                case 3 -> MaguInputC2S.ACTION_G_PRESS;
                case 4 -> MaguInputC2S.ACTION_V_PRESS;
                case 5 -> MaguInputC2S.ACTION_R_PRESS;
                default -> MaguInputC2S.ACTION_F_TOGGLE;
            };
            MaguNetwork.sendToServer(new MaguInputC2S(act));
        } else if (fruitId == 2) {
            int act = switch (slot) {
                case 0 -> GuraInputC2S.ACTION_Z_PRESS;
                case 1 -> GuraInputC2S.ACTION_X_PRESS;
                case 2 -> GuraInputC2S.ACTION_C_PRESS;
                case 3 -> GuraInputC2S.ACTION_G_PRESS;
                case 4 -> GuraInputC2S.ACTION_V_PRESS;
                case 5 -> GuraInputC2S.ACTION_R_PRESS;
                default -> GuraInputC2S.ACTION_F_PRESS;
            };
            MaguNetwork.sendToServer(new GuraInputC2S(act));
        } else if (fruitId == 3) {
            int act = switch (slot) {
                case 0 -> HieInputC2S.ACTION_Z_PRESS;
                case 1 -> HieInputC2S.ACTION_X_PRESS;
                case 2 -> HieInputC2S.ACTION_C_PRESS;
                case 3 -> HieInputC2S.ACTION_G_PRESS;
                case 4 -> HieInputC2S.ACTION_V_PRESS;
                case 5 -> HieInputC2S.ACTION_R_PRESS;
                default -> HieInputC2S.ACTION_F_TOGGLE;
            };
            MaguNetwork.sendToServer(new HieInputC2S(act));
        } else if (fruitId == 4) {
            int act = switch (slot) {
                case 0 -> PikaInputC2S.ACTION_Z_PRESS;
                case 1 -> PikaInputC2S.ACTION_X_PRESS;
                case 2 -> PikaInputC2S.ACTION_C_PRESS;
                case 3 -> PikaInputC2S.ACTION_G_PRESS;
                case 4 -> PikaInputC2S.ACTION_V_PRESS;
                case 5 -> PikaInputC2S.ACTION_R_PRESS;
                case 6 -> PikaInputC2S.ACTION_F_PRESS;
                default -> PikaInputC2S.ACTION_B_PRESS;
            };
            MaguNetwork.sendToServer(new PikaInputC2S(act));
        }
    }

    private static void dispatchSlotRelease(int fruitId, int slot) {
        if (fruitId == 1) {
            if (slot == 0) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_Z_RELEASE));
            else if (slot == 2) MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_C_RELEASE));
        } else if (fruitId == 2) {
            if (slot == 0) MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_Z_RELEASE));
        } else if (fruitId == 3) {
            if (slot == 0) MaguNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_Z_RELEASE));
        } else if (fruitId == 4) {
            if (slot == 0) MaguNetwork.sendToServer(new PikaInputC2S(PikaInputC2S.ACTION_Z_RELEASE));
            else if (slot == 2) MaguNetwork.sendToServer(new PikaInputC2S(PikaInputC2S.ACTION_C_RELEASE));
        }
    }

    @SubscribeEvent
    public static void onAttackClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        int fruitId = getOwnedFruit(mc.player);
        if (fruitId == 0) return;

        // Shift + Chuot Phai khi tay khong -> Trieu hoi nhanh vu khi
        if (event.isUseItem() && mc.player.isShiftKeyDown() && mc.player.getMainHandItem().isEmpty()) {
            if (fruitId == 3) {
                MaguNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_SUMMON_SABER));
                event.setCanceled(true);
                return;
            } else if (fruitId == 2) {
                MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_SUMMON_WEAPON));
                event.setCanceled(true);
                return;
            } else if (fruitId == 4) {
                MaguNetwork.sendToServer(new PikaInputC2S(PikaInputC2S.ACTION_SUMMON_SWORD));
                event.setCanceled(true);
                return;
            }
        }

        if (!event.isAttack()) return;

        if (fruitId == 2) {
            boolean guraHover = mc.player.getCapability(GuraDataProvider.GURA_DATA)
                    .map(g -> g.getFState() == IGuraData.F_HOVER_AIM).orElse(false);
            if (guraHover) {
                MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_M1));
                event.setCanceled(true);
                return;
            }
        }

        // Tuong thich Epic Fight Battle Mode
        if (EpicFightCompat.isInBattleMode(mc.player) && MaguClientVfxState.epicFightYieldM1) {
            return;
        }

        if (fruitId == 1 && mc.player.getMainHandItem().isEmpty()) {
            MaguNetwork.sendToServer(new MaguInputC2S(MaguInputC2S.ACTION_M1));
            event.setCanceled(true);
            event.setSwingHand(true);
        } else if (fruitId == 2 && (mc.player.getMainHandItem().isEmpty() || mc.player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get()))) {
            MaguNetwork.sendToServer(new GuraInputC2S(GuraInputC2S.ACTION_M1));
            event.setCanceled(true);
            event.setSwingHand(true);
        } else if (fruitId == 3 && (mc.player.getMainHandItem().isEmpty() || mc.player.getMainHandItem().is(HieItems.ICE_SABER.get())
                || mc.player.getCapability(HieDataProvider.HIE_DATA).map(IHieData::isGlideActive).orElse(false))) {
            MaguNetwork.sendToServer(new HieInputC2S(HieInputC2S.ACTION_M1));
            event.setCanceled(true);
            event.setSwingHand(true);
        } else if (fruitId == 4 && (mc.player.getMainHandItem().isEmpty() || mc.player.getMainHandItem().is(PikaItems.AMA_NO_MURAKUMO.get()))) {
            MaguNetwork.sendToServer(new PikaInputC2S(PikaInputC2S.ACTION_M1));
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player p = event.getEntity();
        boolean lockMagu = p.getCapability(MaguDataProvider.MAGU_DATA)
                .map(d -> d.hasFruit() && (d.getDomainCastTicks() > 0 || d.getDomainPullTicks() > 0)).orElse(false);
        boolean lockGura = p.getCapability(GuraDataProvider.GURA_DATA)
                .map(d -> d.hasFruit() && (d.getShimaPhase() == 1 || d.getShimaPhase() == 2 || d.getShimaPhase() == 3)).orElse(false);
        boolean lockHie = p.getCapability(HieDataProvider.HIE_DATA)
                .map(d -> d.hasFruit() && d.getIceAgeCastTicks() > 0).orElse(false);
        boolean lockPika = p.getCapability(PikaDataProvider.PIKA_DATA)
                .map(d -> d.hasFruit() && (d.getBPhase() > 0 || d.getCPhase() > 0 || d.getSweepTicks() > 0)).orElse(false);
        if (lockMagu || lockGura || lockHie || lockPika) {
            event.getInput().forwardImpulse = 0; event.getInput().leftImpulse = 0;
            event.getInput().jumping = false; event.getInput().shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float cfg = MaguClientVfxState.clientCameraShakeScale;
        if (cfg <= 0.01F) return;

        float totalShake = 0.0F;
        if (MaguClientVfxState.shakeTicks > 0 && MaguClientVfxState.shakeIntensity > 0.01F) {
            float decay = MaguClientVfxState.shakeTicks / (float) Math.max(1, MaguClientVfxState.shakeMaxTicks);
            totalShake = Math.max(totalShake, MaguClientVfxState.shakeIntensity * decay);
        }
        if (totalShake > 0.01F) {
            float amp = totalShake * cfg;
            double t = (System.nanoTime() * 1e-9) * 58.0;
            event.setYaw(event.getYaw() + (float) (Math.sin(t) * amp * 2.1));
            event.setPitch(event.getPitch() + (float) (Math.cos(t * 1.3) * amp * 1.6));
            event.setRoll(event.getRoll() + (float) (Math.sin(t * 1.6) * amp * 2.2));
        }
        float tilt = GuraClientVfxState.getCurrentWorldTiltDeg();
        if (Math.abs(tilt) > 0.05F) {
            event.setRoll(event.getRoll() + tilt * cfg);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
            if (!d.hasFruit()) return;
            if (d.isSurgeActive()) event.setFOV(event.getFOV() + 8.0);
            else if (d.getDomainCastTicks() > 0) event.setFOV(event.getFOV() - 10.0);
            else if (d.getMeigoPhase() == 2) event.setFOV(event.getFOV() + 14.0);
        });
        mc.player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
            if (!g.hasFruit()) return;
            if (g.getFState() == IGuraData.F_SLAM_DIVE || g.getShimaPhase() == 3) event.setFOV(event.getFOV() + 16.0);
            else if (g.getShimaPhase() == 2) event.setFOV(event.getFOV() - 8.0);
        });
        mc.player.getCapability(HieDataProvider.HIE_DATA).ifPresent(h -> {
            if (!h.hasFruit()) return;
            if (h.getIceAgeCastTicks() > 0) event.setFOV(event.getFOV() - 10.0);
            else if (h.isGlideActive()) event.setFOV(event.getFOV() + 10.0);
            else if (h.getGlovePhase() == 2) event.setFOV(event.getFOV() + 14.0);
        });
        mc.player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(pk -> {
            if (!pk.hasFruit()) return;
            if (pk.getXPhase() == 2 || pk.getCPhase() > 0) event.setFOV(event.getFOV() + 15.0);
            else if (pk.getBPhase() > 0) event.setFOV(event.getFOV() - 8.0);
            else if (pk.isChargingZ() && pk.getZChargeTicks() >= PikaSkillManager.Z_STAGE4_TICK) event.setFOV(event.getFOV() - 7.0);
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

        // 1. PLAYER-BOUND 3D VFX (Using EpicFightCompat.resolveHandAnchor for Battle Mode!)
        for (Player p : mc.level.players()) {
            final Vec3 pPos = p.getPosition(pt);
            final float time = p.tickCount + pt;
            final Vec3 look = p.getViewVector(pt);
            final Vec3 eyePos = pPos.add(0, p.getEyeHeight(), 0);
            final Vec3 rightHandPos = EpicFightCompat.resolveHandAnchor(p, pt, true, 0.85);

            // --- MAGU ---
            p.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
                if (!data.hasFruit()) return;
                if (data.isSurgeActive()) {
                    ps.pushPose(); ps.translate(pPos.x, pPos.y, pPos.z);
                    MaguProceduralMeshes.renderMagmaJetVortex(ps, buffers, time); ps.popPose();
                }
                if (data.getChargingSkill() == IMaguData.CHARGE_Z && data.getChargeTicks() >= 4) {
                    float grow = Mth.clamp((data.getChargeTicks() + pt) / MaguSkillManager.Z_MAX_CHARGE, 0.25F, 1.0F);
                    ps.pushPose(); ps.translate(rightHandPos.x, rightHandPos.y, rightHandPos.z);
                    MaguProceduralMeshes.orientPoseAlong(ps, look);
                    MaguProceduralMeshes.renderMagmaFist(ps, buffers, 0.56F + grow * 0.68F, time, 0.96F); ps.popPose();
                }
                // [C] Inugami Guren: Tu dong chinh goc/do trong cho Goc Nhin Thu 1 (POV 1) de nhin ro muc tieu, POV 3 giu nguyen cuc dep!
                int hPhase = data.getHoundPhase();
                if (hPhase >= 1 && hPhase <= 3) {
                    boolean fpLocal = (p == mc.player && mc.options.getCameraType().isFirstPerson());
                    float baseScale = (hPhase == 3)
                            ? 3.25F + 0.65F * Mth.clamp((data.getHoundTicks() - 52 + pt) / 13.0F, 0.0F, 1.0F) : 3.15F;
                    float houndScale = fpLocal ? (baseScale * 0.54F) : baseScale;
                    float houndAlpha = fpLocal ? 0.38F : 0.97F;
                    Vec3 rawR = look.cross(new Vec3(0, 1, 0));
                    Vec3 rightVec = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
                    Vec3 headPos = fpLocal
                            ? eyePos.add(look.scale(3.65)).add(rightVec.scale(0.70)).add(0, -0.52, 0)
                            : pPos.add(0, 1.55, 0).add(look.scale(2.15));
                    ps.pushPose(); ps.translate(headPos.x, headPos.y, headPos.z);
                    MaguProceduralMeshes.orientPoseAlong(ps, look);
                    MaguProceduralMeshes.renderMagmaHoundHead(ps, buffers, houndScale, time, houndAlpha); ps.popPose();
                    if (hPhase == 3 && data.getCoreHeat() >= 100.0F) {
                        MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, headPos.add(look.scale(1.8)), time);
                    }
                }
                if (data.getMeigoPhase() == 1 || data.getMeigoPhase() == 2) {
                    MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, rightHandPos, time);
                }
                if (data.getReflexFlashTicks() > 0) {
                    float a = Mth.clamp((data.getReflexFlashTicks() - pt) / 12.0F, 0.0F, 1.0F);
                    ps.pushPose(); ps.translate(pPos.x, pPos.y + 1.0, pPos.z);
                    ps.scale(0.85F + (1.0F - a) * 0.45F, 1.15F, 0.85F + (1.0F - a) * 0.45F);
                    MaguProceduralMeshes.renderSphere(ps, MaguProceduralMeshes.translucent(buffers),
                            1.0F, 10, 14, 1.0F, 0.35F, 0.02F, a * 0.75F, LightTexture.FULL_BRIGHT); ps.popPose();
                }
                if (data.getDomainCastTicks() > 0) {
                    float castProg = Mth.clamp((data.getDomainCastTicks() + pt) / (float) MaguSkillManager.DOMAIN_CAST_DURATION, 0.0F, 1.0F);
                    MaguProceduralMeshes.renderUltimateChargeAura(ps, buffers, pPos,
                            new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ()), look, castProg, time);
                }
                if (data.getDomainTicks() > 0) {
                    Vec3 dCenter = new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ());
                    float domProg = Mth.clamp(data.getDomainTicks() / (float) MaguSkillManager.DOMAIN_DURATION, 0.0F, 1.0F);
                    float cool = (data.getDomainPullTicks() > 0) ? 0.0F : (domProg > 0.88F ? (domProg - 0.88F) / 0.12F : 0.0F);
                    ps.pushPose(); ps.translate(dCenter.x, dCenter.y, dCenter.z);
                    MaguProceduralMeshes.renderTerrainMagmaDisc(ps, buffers, mc.level, dCenter, 23.5F, cool, time, 8, 36, true); ps.popPose();
                }
                if (data.getDomainPullTicks() > 0) {
                    float pullProg = Mth.clamp((data.getDomainPullTicks() + pt) / (float) MaguSkillManager.DOMAIN_PULL_DURATION, 0.0F, 1.0F);
                    MaguProceduralMeshes.renderDomainPullVortex(ps, buffers,
                            new Vec3(data.getDomainX(), data.getDomainY(), data.getDomainZ()), pullProg, time);
                }
            });

            // --- GURA ---
            p.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
                if (!g.hasFruit()) return;
                if (g.getMeidoPhase() == 1 || g.getMeidoPhase() == 2) {
                    if (g.getMeidoPhase() == 1 && !p.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get())) {
                        ps.pushPose(); ps.translate(rightHandPos.x, rightHandPos.y + 0.4, rightHandPos.z);
                        ps.mulPose(Axis.YP.rotationDegrees(-p.getYRot()));
                        GuraProceduralMeshes.renderPhantomMurakumogiri(ps, buffers, time); ps.popPose();
                    }
                    MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, rightHandPos.add(0, 0.45, 0), time * 1.4F);
                }
                if (g.getShimaPhase() == 2) {
                    MaguProceduralMeshes.renderMeigoHandHaki(ps, buffers, pPos.add(0, 1.4, 0), time * 1.6F);
                }
                if (p == mc.player && g.getFState() == IGuraData.F_HOVER_AIM) {
                    Vec3 aimPt = com.gurafruit.skill.GuraSkillManager.computeSovereignAimPoint(mc.level, p);
                    boolean canEarlyLaunch = g.getFStateTicks() >= com.gurafruit.skill.GuraSkillManager.F_HOVER_MIN_LAUNCH;
                    GuraProceduralMeshes.renderLandingIndicator(ps, buffers, aimPt, canEarlyLaunch, time);
                }
                if (g.getShimaPhase() == 3 || g.getFState() == IGuraData.F_SLAM_DIVE) {
                    Vec3 diveVel = g.getShimaPhase() == 3
                            ? new Vec3(0, -1, 0)
                            : new Vec3(g.getFTargetX() - pPos.x, g.getFTargetY() - pPos.y, g.getFTargetZ() - pPos.z);
                    GuraProceduralMeshes.renderKineticDiveVfx(ps, buffers, pPos, diveVel, time);
                }
            });

            // --- HIE ---
            p.getCapability(HieDataProvider.HIE_DATA).ifPresent(h -> {
                if (!h.hasFruit()) return;
                if (h.isGlideActive()) {
                    ps.pushPose(); ps.translate(pPos.x, pPos.y, pPos.z);
                    HieProceduralMeshes.renderGlacialSurfWake(ps, buffers, time, p.getYRot()); ps.popPose();
                }
                if (h.isChargingZ() || h.getPartisanVolleyLeft() > 0) {
                    int visible = h.isChargingZ() ? Math.min(7, 2 + h.getZChargeTicks() / 3) : Math.min(7, h.getPartisanVolleyLeft());
                    boolean over = h.isChargingZ() ? (h.getZChargeTicks() >= HieSkillManager.Z_HOLD_THRESHOLD) : h.isPartisanOvercharged();
                    HieProceduralMeshes.renderFloatingPartisanHalo(ps, buffers, eyePos, look, visible, over, time);
                }
                if (h.getGlovePhase() == 1) {
                    HieProceduralMeshes.render2PassHakiFrostBurst(ps, buffers, rightHandPos, 1.15F, (h.getGloveTicks() % 10) / 10.0F, p.getId() * 31L);
                }
                if (h.getMeteorPhase() == 1) {
                    HieProceduralMeshes.renderGatheringGlacialMeteor(ps, buffers, pPos, h.getMeteorChargeRatio(), time);
                } else if (h.getMeteorPhase() == 2) {
                    float cr = h.getMeteorChargeRatio();
                    boolean full = HieSkillManager.isMeteorFullCharge(cr);
                    int throwTick = HieSkillManager.getMeteorThrowTick(cr);
                    int mt = h.getMeteorTicks();
                    if (mt < throwTick) {
                        boolean hovering = full && mt >= HieSkillManager.METEOR_HOVER_START;
                        float hoverProg = hovering
                                ? Mth.clamp((mt - HieSkillManager.METEOR_HOVER_START + pt) / (float) (HieSkillManager.METEOR_THROW_TICK - HieSkillManager.METEOR_HOVER_START), 0.0F, 1.0F)
                                : 0.0F;
                        float compress = hovering ? (0.86F + 0.22F * hoverProg) : 1.0F;
                        float orbR = (0.85F + cr * 4.55F) * compress;
                        double yOff = full ? (12.0 + cr * 4.5) : (9.0 + cr * 3.5);
                        ps.pushPose();
                        ps.translate(pPos.x, pPos.y + yOff, pPos.z);
                        HieProceduralMeshes.renderGeodesicGlacialCore(ps, buffers, orbR, cr, time * (hovering ? 3.4F : 2.2F));
                        ps.popPose();
                    }
                }
                if (h.getIceAgeCastTicks() > 0) {
                    Vec3 dc = new Vec3(h.getIceAgeX(), h.getIceAgeY(), h.getIceAgeZ());
                    float cp = Mth.clamp((h.getIceAgeCastTicks() + pt) / (float) HieSkillManager.ICE_AGE_CAST_DURATION, 0.0F, 1.0F);
                    HieProceduralMeshes.renderIceAgeCastSkyBeam(ps, buffers, dc, cp, time);
                }
                if (h.getIceAgeDomainTicks() > 0) {
                    Vec3 dc = new Vec3(h.getIceAgeX(), h.getIceAgeY(), h.getIceAgeZ());
                    HieProceduralMeshes.renderVolumetricDomainBlizzard(ps, buffers, dc, (float) HieSkillManager.ICE_AGE_RADIUS, time);
                    // Tu mui khoan bang tu tu ngay luc trien khai lanh dia o do cao +48b (xa x3)!
                    float domP = Mth.clamp((h.getIceAgeDomainTicks() + pt) / (float) HieSkillManager.ICE_AGE_DOMAIN_DURATION, 0.0F, 1.0F);
                    HieProceduralMeshes.renderDomainFormingDrill(ps, buffers, dc, domP, time);
                }
                if (h.getIceAgeCollapseTicks() > 0) {
                    Vec3 dc = new Vec3(h.getIceAgeX(), h.getIceAgeY(), h.getIceAgeZ());
                    HieProceduralMeshes.renderSpinningGlacialDrill(ps, buffers, dc, h.getIceAgeCollapseTicks() + pt, time);
                }
            });

            // --- PIKA PIKA NO MI (RADIANT SOLAR v7.2 VFX) ---
            p.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(pk -> {
                if (!pk.hasFruit()) return;
                if (pk.isChargingZ()) {
                    Vec3 fingerPos = EpicFightCompat.resolveHandAnchor(p, pt, true, 0.92);
                    PikaProceduralMeshes.renderFingerStageCharge(ps, buffers, fingerPos, pk.getZChargeTicks(), time);
                }
                if (pk.getCMode() == 2 && pk.getCPhase() == 3) {
                    Vec3 fingerPos = EpicFightCompat.resolveHandAnchor(p, pt, true, 0.92);
                    PikaProceduralMeshes.renderFingerStageCharge(ps, buffers, fingerPos, Math.min(PikaSkillManager.Z_MAX_CHARGE, pk.getCTicks() * 3), time * 1.4F);
                }
                if (pk.getVTicks() > 0 && pk.getVTicks() <= PikaSkillManager.V_CHARGE_TICKS) {
                    Vec3 chestPos = pPos.add(0, 1.35, 0).add(look.scale(0.65));
                    PikaProceduralMeshes.renderFingerStageCharge(ps, buffers, chestPos, Math.min(PikaSkillManager.Z_STAGE4_TICK, pk.getVTicks() * 2), time * 1.3F);
                }
                if (pk.getXPhase() == 1) {
                    PikaProceduralMeshes.renderFingerStageCharge(ps, buffers, pPos.add(0, 0.35, 0), PikaSkillManager.Z_STAGE3_TICK, time * 1.4F);
                }
                if (pk.getGPhase() == 1) {
                    PikaProceduralMeshes.renderFingerStageCharge(ps, buffers, pPos.add(0, 1.35, 0), PikaSkillManager.Z_STAGE4_TICK, time * 1.5F);
                }
                if (pk.getVTicks() > 0) {
                    PikaProceduralMeshes.renderYasakaniHalo(ps, buffers, pPos, time);
                }
                if (pk.getRTicks() > 0 || pk.getRRecastTicks() > 0) {
                    Vec3 rc = new Vec3(pk.getRCenterX(), pk.getRCenterY(), pk.getRCenterZ());
                    PikaProceduralMeshes.renderLightClones(ps, buffers, rc, p.getYRot(), pk.getRTicks(), pk.getRRecastTicks(), time);
                }
                if (pk.getBPhase() > 0) {
                    Vec3 bc = new Vec3(pk.getBCenterX(), pk.getBCenterY(), pk.getBCenterZ());
                    PikaProceduralMeshes.renderTenraiSkyStars(ps, buffers, bc, pk.getBApexY(), pk.getBLookYaw(), pk.getBSeed(), pk.getBTicks(), pt, time);
                }
                if (p == mc.player && pk.getMarkCount() > 0) {
                    int[] mids = {pk.getMarkEntityId0(), pk.getMarkEntityId1(), pk.getMarkEntityId2()};
                    for (int mid : mids) {
                        if (mid < 0) continue;
                        net.minecraft.world.entity.Entity target = mc.level.getEntity(mid);
                        if (target != null && target.isAlive()) {
                            PikaProceduralMeshes.renderLightMarkReticle(ps, buffers, target.getPosition(pt).add(0, target.getBbHeight(), 0), time);
                        }
                    }
                }
            });
        }

        // 2. MAGU WORLD BURSTS
        for (MaguClientVfxState.WorldBurst b : MaguClientVfxState.ACTIVE_BURSTS) {
            float mProg = Mth.clamp((b.age + pt) / b.maxAge, 0.0F, 1.0F);
            float mFade = 1.0F - mProg;
            switch (b.type) {
                case MaguEffectS2C.FX_CONQUEROR_HAKI -> MaguProceduralMeshes.renderConquerorHakiBurst(ps, buffers, b.pos, b.scale, mProg, b.seed);
                case MaguEffectS2C.FX_MAGMA_EXPLOSION -> MaguProceduralMeshes.renderLayeredMagmaExplosion(ps, buffers, b.pos, b.scale, mProg, b.seed);
                case MaguEffectS2C.FX_WARNING_RING -> {
                    ps.pushPose(); ps.translate(b.pos.x, b.pos.y + 0.06, b.pos.z);
                    MaguProceduralMeshes.renderCylinderY(ps, MaguProceduralMeshes.translucent(buffers),
                            0.0F, 0.16F, b.scale * (0.6F + mProg * 0.4F), b.scale * (0.6F + mProg * 0.4F),
                            22, 1.0F, 0.14F, 0.02F, mFade * 0.85F); ps.popPose();
                }
                case MaguEffectS2C.FX_THERMAL_IGNITION -> MaguProceduralMeshes.renderThermalIgnitionBurst(ps, buffers, b.pos, b.scale, mProg, b.age + pt);
                default -> {}
            }
        }

        // 3a. GURA PERSISTENT BLACK RIFT SCARS (45s spatial fracture scars)
        for (com.gurafruit.client.GuraClientVfxState.RiftScarVisual rs : com.gurafruit.client.GuraClientVfxState.ACTIVE_RIFT_SCARS) {
            float prog = net.minecraft.util.Mth.clamp(rs.age / (float) rs.maxAge, 0.0F, 1.0F);
            float fade = prog > 0.88F ? (1.0F - prog) / 0.12F : 1.0F;
            com.mojang.blaze3d.vertex.VertexConsumer scarVc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(com.gurafruit.client.render.GuraProceduralMeshes.TEX_QUAKE_CRACK));
            ps.pushPose();
            ps.translate(rs.pos.x, rs.pos.y, rs.pos.z);
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(rs.id * 37.0F + (rs.age + pt) * 0.4F));
            com.magufruit.client.render.MaguProceduralMeshes.renderSphere(ps, scarVc, rs.size * 0.55F, 8, 10, 0.04F, 0.03F, 0.07F, 0.88F * fade, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        // 3. GURA WORLD BURSTS
        float curTilt = GuraClientVfxState.getCurrentWorldTiltDeg();
        for (GuraClientVfxState.GuraBurst b : GuraClientVfxState.ACTIVE_BURSTS) {
            float gProg = Mth.clamp((b.age + pt) / b.maxAge, 0.0F, 1.0F);
            float gFade = 1.0F - gProg;
            switch (b.type) {
                case GuraEffectS2C.FX_QUAKE_RING -> {
                    float r = b.scale * (0.22F + gProg * 0.88F);
                    GuraProceduralMeshes.renderSmoothCircularShockwave(ps, buffers, b.pos, r, gFade * 0.92F, 0.88F, 0.99F, 1.0F);
                }
                case GuraEffectS2C.FX_VORONOI_SHATTER -> GuraProceduralMeshes.renderVoronoiShatterBurst(ps, buffers, b.pos, b.scale, gProg, b.seed);
                case GuraEffectS2C.FX_SKY_VORONOI_WEB -> GuraProceduralMeshes.renderSkyVoronoiWeb(ps, buffers, b.pos, b.scale, gProg, b.age + pt, curTilt);
                case GuraEffectS2C.FX_SKY_RAIN_SHARDS -> GuraProceduralMeshes.renderSkyRainShards(ps, buffers, b.pos, b.scale, gProg, b.seed);
                case GuraEffectS2C.FX_AIR_STEP_CRACK -> GuraProceduralMeshes.renderAirStepCrack(ps, buffers, b.pos, b.scale, gProg, b.yaw);
                case GuraEffectS2C.FX_RESONANCE_LINK -> GuraProceduralMeshes.renderResonanceLinkBeam(ps, buffers, b.pos, b.targetPos, gProg, b.seed);
                case GuraEffectS2C.FX_METEOR_TARGET -> GuraProceduralMeshes.renderMeteorTargetRing(ps, buffers, b.pos, b.scale, gProg, b.age + pt);
                case GuraEffectS2C.FX_PIERCE_GLASS_WALL -> GuraProceduralMeshes.renderPiercedGlassWall(ps, buffers, b.pos, b.targetPos, b.scale, gProg, b.seed);
                case GuraEffectS2C.FX_CONQUEROR_HAKI -> GuraProceduralMeshes.renderGuraConquerorHaki(ps, buffers, b.pos, b.scale, gProg, b.seed);
                case GuraEffectS2C.FX_BLADE_ARC -> GuraProceduralMeshes.renderBisentoCrescentArc(ps, buffers, b.pos, b.scale, gProg, b.yaw);
                case GuraEffectS2C.FX_QUAKE_EXPLOSION -> GuraProceduralMeshes.renderLayeredQuakeExplosion(ps, buffers, b.pos, b.scale, gProg, b.seed);
                case GuraEffectS2C.FX_WATER_COLLISION -> {
                    float h = 22.0F * Mth.sin(Math.min(1.0F, gProg * 1.15F) * (float) (Math.PI * 0.65));
                    float rad = b.scale * (0.35F + gProg * 0.55F);
                    ps.pushPose(); ps.translate(b.pos.x, b.pos.y, b.pos.z);
                    MaguProceduralMeshes.renderScrollingCylinderY(ps, GuraProceduralMeshes.trans(buffers, GuraProceduralMeshes.TEX_TSUNAMI_WATER),
                            0.0F, h, rad * 0.65F, rad * 0.95F, 18, 0.85F, 0.96F, 1.0F, gFade * 0.88F, -(b.age + pt) * 0.12F, 2.0F);
                    MaguProceduralMeshes.renderScrollingCylinderY(ps, GuraProceduralMeshes.glow(buffers, GuraProceduralMeshes.TEX_TSUNAMI_FOAM),
                            0.0F, h * 1.08F, rad * 0.82F, rad * 1.25F, 18, 0.96F, 1.0F, 1.0F, gFade * 0.85F, -(b.age + pt) * 0.16F, 2.2F);
                    ps.popPose();
                }
                default -> {}
            }
        }

        // 4. HIE WORLD BURSTS
        for (HieClientVfxState.HieBurst b : HieClientVfxState.ACTIVE_BURSTS) {
            float hProg = Mth.clamp((b.age + pt) / b.maxAge, 0.0F, 1.0F);
            switch (b.type) {
                case HieEffectS2C.FX_ICE_SLASH_4X4 -> HieProceduralMeshes.renderFlipbookIceSlash(ps, buffers, b.pos, b.scale, hProg, b.yaw);
                case HieEffectS2C.FX_EROSION_CLOUD -> HieProceduralMeshes.renderFlipbookErosionCloud(ps, buffers, b.pos, b.scale, hProg, b.seed);
                case HieEffectS2C.FX_GROUND_CRESCENT -> HieProceduralMeshes.renderGroundFrostCrescent(ps, buffers, b.pos, b.scale, hProg, b.yaw);
                case HieEffectS2C.FX_SHATTER_BURST -> HieProceduralMeshes.renderCrystalShatterBurst(ps, buffers, b.pos, b.scale, hProg, b.seed);
                case HieEffectS2C.FX_HAKI_FROST_BURST -> HieProceduralMeshes.render2PassHakiFrostBurst(ps, buffers, b.pos, b.scale, hProg, b.seed);
                case HieEffectS2C.FX_ICE_AGE_WAVE -> {
                    HieProceduralMeshes.renderGroundFrostCrescent(ps, buffers, b.pos, b.scale, hProg, 0.0F);
                    HieProceduralMeshes.renderGroundFrostCrescent(ps, buffers, b.pos.add(0, 0.06, 0), b.scale * 0.94F, hProg, 180.0F);
                }
                case HieEffectS2C.FX_LAYERED_EXPLOSION, HieEffectS2C.FX_ICE_AGE_CATACLYSM ->
                        HieProceduralMeshes.renderLayeredIceExplosion(ps, buffers, b.pos, b.scale, hProg, b.seed, b.age + pt);
                default -> {}
            }
        }

        // 5. PIKA RADIANT SOLAR v7.2 WORLD BURSTS (Star->Dome->Voxel Erosion->Cross '+', 3D Lasers, 6 Mirrors, Tenrai!)
        for (PikaClientVfxState.PikaBurst b : PikaClientVfxState.ACTIVE_BURSTS) {
            float pProg = Mth.clamp((b.age + pt) / b.maxAge, 0.0F, 1.0F);
            switch (b.type) {
                case PikaEffectS2C.FX_VOLUMETRIC_LASER ->
                        PikaProceduralMeshes.renderVolumetricGoldenLaser(ps, buffers, b.start, b.end, b.scale, pProg, b.age + pt, b.extra);
                case PikaEffectS2C.FX_STAR_DOME_BLAST ->
                        PikaProceduralMeshes.renderStarDomeBlast(ps, buffers, b.start, b.scale, pProg, b.age + pt, b.extra == 0);
                case PikaEffectS2C.FX_OCT_MIRROR ->
                        PikaProceduralMeshes.renderOctagonalMirror(ps, buffers, b.start, b.scale, pProg, b.yaw, b.age + pt);
                case PikaEffectS2C.FX_AFTERIMAGE ->
                        PikaProceduralMeshes.renderGoldenAfterimage(ps, buffers, b.start, b.yaw, b.scale, pProg, b.age + pt);
                case PikaEffectS2C.FX_SHOCKWAVE_RING ->
                        PikaProceduralMeshes.renderShockwaveRing(ps, buffers, b.start, b.scale, pProg, b.age + pt);
                case PikaEffectS2C.FX_SWORD_ARC ->
                        PikaProceduralMeshes.renderLightSwordArc(ps, buffers, b.start, b.scale, pProg, b.yaw);
                case PikaEffectS2C.FX_DASHED_GUIDE ->
                        PikaProceduralMeshes.renderDashedGuideLine(ps, buffers, b.start, b.end, b.scale, pProg, b.age + pt, b.extra);
                case PikaEffectS2C.FX_SKY_STAR_FLASH ->
                        PikaProceduralMeshes.renderSkyStarFlash(ps, buffers, b.start, b.scale, pProg, b.age + pt);
                case PikaEffectS2C.FX_STUN_ICON -> {
                    net.minecraft.world.entity.Entity stunnedEnt = mc.level.getEntity(b.extra);
                    if (stunnedEnt != null && stunnedEnt.isAlive()) {
                        Vec3 headTop = stunnedEnt.getPosition(pt).add(0, stunnedEnt.getBbHeight() + 0.42, 0);
                        PikaProceduralMeshes.renderStunIcon(ps, buffers, headTop, b.scale, pProg, b.age + pt);
                    }
                }
                case PikaEffectS2C.FX_CLONE_SLASH ->
                        PikaProceduralMeshes.renderCloneSlashBurst(ps, buffers, b.start, b.scale, pProg, b.yaw, b.age + pt, b.extra);
                case PikaEffectS2C.FX_TENRAI_FINAL ->
                        PikaProceduralMeshes.renderTenraiFinalCrossBeam(ps, buffers, b.start, b.end, b.scale, pProg, b.age + pt);
                default -> {}
            }
        }

        ps.popPose();
        buffers.endBatch();
    }

    private static void renderDamagePopups(RenderLevelStageEvent event) {
        if (MaguClientVfxState.DAMAGE_POPUPS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        Font font = mc.font;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (MaguClientVfxState.DamagePopup p : MaguClientVfxState.DAMAGE_POPUPS) {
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
            float baseScale = p.style == MaguDamageNumberS2C.STYLE_CRITICAL_HAKI ? 0.048F
                    : (p.style == MaguDamageNumberS2C.STYLE_HEAVY ? 0.038F : 0.032F);
            float finalScale = baseScale * bounce * (float) Mth.clamp(0.85 + dist * 0.045, 0.85, 2.25);
            int rgb = p.style == MaguDamageNumberS2C.STYLE_CRITICAL_HAKI ? 0xFF3355
                    : (p.style == MaguDamageNumberS2C.STYLE_HEAVY ? 0x5CE1FF : 0xFFF2D8);
            int col = (alphaInt << 24) | rgb;
            int bg = ((int) (alphaF * 110.0F) << 24) | 0x06101B;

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
