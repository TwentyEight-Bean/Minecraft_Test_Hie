package com.pikafruit.skill;

import com.magufruit.config.MaguConfig;
import com.magufruit.entity.MaguFakeDebrisEntity;
import com.magufruit.network.MaguNetwork;
import com.magufruit.skill.MaguSkillManager;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.combat.LightMarkManager;
import com.pikafruit.combat.PhotonBeamHitResolver;
import com.pikafruit.combat.PhotonDamageResolver;
import com.pikafruit.config.PikaConfig;
import com.pikafruit.energy.PhotonEnergyManager;
import com.pikafruit.entity.PikaProjectileEntity;
import com.pikafruit.movement.SafeTeleportService;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.network.PikaInputC2S;
import com.pikafruit.registry.PikaItems;
import com.yonkofruits.core.IYonkoCoreData;
import com.yonkofruits.core.YonkoCombatCore;
import com.yonkofruits.core.YonkoCoreProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Bo dieu phoi ky nang Pika Pika no Mi (Admiral Kizaru — Light Speed Assassin / Precision Laser Marksman):
 *  M1: Light Combat / Ama no Murakumo 3-hit combo
 *  H : Ama no Murakumo (NBT Stash/Restore + RMB Light Spear)
 *  Z : Laser Finger 5-Stage Overcharge (0..3.2s)
 *  X : Light Speed Kick (controlled dash + Light Mark)
 *  C : Yata no Kagami (mirror teleport) / Photon Execution (ordered 1..3 marked targets)
 *  G : Solar Flash (optical flash + blindness + up to 3 Light Marks)
 *  V : Yasakani no Magatama (stationary aerial hover + 16 authoritative lanes / 30 visual streaks)
 *  R : Light Clones / Acceleration (Ultimate A — 720 Energy, 4 client clones, 8s recast finisher)
 *  F : Photon Glide (directional swept-collision light blinks, ZERO setNoGravity)
 *  B : Tenrai – Thousand Light Spears (Ultimate B — 1000 Energy, 30 hexagonal gates, 5.0s charge, 3 waves, block pierce)
 *  Mouse 4: Manual Target Lock (Light Mark)
 */
public final class PikaSkillManager {
    // Cooldowns (ticks)
    public static final int CD_M1 = 8;
    public static final int CD_Z = 70;         // 3.5s
    public static final int CD_X = 160;        // 8.0s
    public static final int CD_C_YATA = 120;   // 6.0s
    public static final int CD_C_EXEC = 360;   // 18.0s
    public static final int CD_G = 280;        // 14.0s
    public static final int CD_V = 300;        // 15.0s
    public static final int CD_R = 1400;       // 70.0s (Ultimate A)
    public static final int CD_F = 180;        // 9.0s
    public static final int CD_B = 2400;       // 120.0s (Ultimate B: Tenrai)
    public static final int CD_SWORD = 200;    // 10.0s (Ama no Murakumo RMB)
    public static final int CD_REFLEX = 120;   // 6.0s
    public static final int SHARED_ULT_LOCKOUT = 700; // 35.0s shared lockout between [R] and [B]!

    // [Z] Laser Finger 5-stage thresholds (ticks: 20t = 1s)
    public static final int Z_STAGE2_TICK = 7;   // 0.35s
    public static final int Z_STAGE3_TICK = 15;  // 0.75s
    public static final int Z_STAGE4_TICK = 26;  // 1.30s
    public static final int Z_STAGE5_TICK = 42;  // 2.10s
    public static final int Z_MAX_CHARGE  = 64;  // 3.20s auto-release!
    private static final float[] LASER_STAGE_MULTS = {0.45F, 0.65F, 0.90F, 1.25F, 1.65F};

    // [X] Light Speed Kick
    public static final int X_WINDUP_TICKS = 7;
    public static final int X_END_TICKS = 14;

    // [V] Yasakani
    public static final int V_WINDUP_TICKS = 8;
    public static final int V_END_TICKS = 34;

    // [R] Light Clones
    public static final int R_DURATION_TICKS = 160; // 8.0s
    public static final int R_RECAST_DURATION = 16;

    // [B] Tenrai – Thousand Light Spears
    public static final int B_CHARGE_TICKS = 100;   // Exact 5.00 seconds!
    public static final int B_WAVE1_TICK = 101;
    public static final int B_WAVE2_TICK = 109;
    public static final int B_WAVE3_TICK = 117;
    public static final int B_FINAL_TICK = 128;
    public static final int B_END_TICK   = 138;

    private static final double GOLDEN_ANGLE = 2.399963229728653;

    private PikaSkillManager() {}

    public static int scaledCooldown(int base) {
        return Math.max(8, (int) Math.round(base * MaguConfig.COOLDOWN_MULTIPLIER.get()));
    }

    public static int getLaserStageForTicks(int ticks) {
        if (ticks >= Z_STAGE5_TICK) return 5;
        if (ticks >= Z_STAGE4_TICK) return 4;
        if (ticks >= Z_STAGE3_TICK) return 3;
        if (ticks >= Z_STAGE2_TICK) return 2;
        return 1;
    }

    private static boolean checkGcdAndExclusive(ServerPlayer player) {
        if (YonkoCombatCore.isAnySkillChanneling(player)) {
            player.displayClientMessage(Component.literal("Dang van ky nang khac — cho xong roi hay dung tiep!")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        var opt = player.getCapability(YonkoCoreProvider.CORE_DATA).resolve();
        if (opt.isPresent() && opt.get().getGlobalCooldown() > 0) {
            player.displayClientMessage(Component.literal(
                    String.format("Cho nhip hoi chung: %.2fs", opt.get().getGlobalCooldown() / 20.0F))
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        return true;
    }

    private static void triggerStartGcd(ServerPlayer player) {
        player.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(core -> {
            core.setGlobalCooldown(IYonkoCoreData.GLOBAL_COOLDOWN_TICKS);
            YonkoCombatCore.syncToSelf(player);
        });
    }

    public static void handleInput(ServerPlayer player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            if (action == PikaInputC2S.ACTION_SUMMON_SWORD) {
                toggleSummonAmaNoMurakumo(player);
                return;
            }
            if (action == PikaInputC2S.ACTION_MANUAL_LOCK) {
                triggerManualTargetLock(player, data);
                PikaCapabilityEvents.syncToAll(player);
                return;
            }
            if (data.isInvulnerableCast() && action != PikaInputC2S.ACTION_R_PRESS) return;

            switch (action) {
                case PikaInputC2S.ACTION_M1 -> triggerM1(player, data);
                case PikaInputC2S.ACTION_Z_PRESS -> startLaserCharge(player, data);
                case PikaInputC2S.ACTION_Z_RELEASE -> releaseLaserCharge(player, data);
                case PikaInputC2S.ACTION_X_PRESS -> startLightSpeedKick(player, data);
                case PikaInputC2S.ACTION_C_PRESS -> triggerYataOrExecution(player, data);
                case PikaInputC2S.ACTION_G_PRESS -> triggerSolarFlash(player, data);
                case PikaInputC2S.ACTION_V_PRESS -> startYasakani(player, data);
                case PikaInputC2S.ACTION_R_PRESS -> triggerOrRecastLightClones(player, data);
                case PikaInputC2S.ACTION_F_TOGGLE -> togglePhotonGlide(player, data);
                case PikaInputC2S.ACTION_B_PRESS -> startTenrai(player, data);
                default -> {}
            }
            PikaCapabilityEvents.syncToAll(player);
        });
    }

    // =========================================================================
    // [H] AMA NO MURAKUMO — SAFE NBT STASH / RESTORE + RMB LIGHT SPEAR
    // =========================================================================
    private static void syncInventoryNow(ServerPlayer player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) {
            player.containerMenu.broadcastChanges();
        }
    }

    public static ItemStack restoreStashedMainHand(ServerPlayer player) {
        var opt = player.getCapability(PikaDataProvider.PIKA_DATA).resolve();
        if (opt.isEmpty()) return ItemStack.EMPTY;
        IPikaData d = opt.get();
        ItemStack stashed = d.getStashedMainHand();
        int slot = d.getStashedSlot();
        d.setStashedMainHand(ItemStack.EMPTY);
        d.setStashedSlot(-1);
        if (stashed == null || stashed.isEmpty()) return ItemStack.EMPTY;

        ItemStack preview = stashed.copy();
        var inv = player.getInventory();
        if (slot >= 0 && slot < 9 && inv.getItem(slot).isEmpty()) {
            inv.setItem(slot, stashed);
        } else {
            boolean ok = inv.add(stashed);
            if (!ok && !stashed.isEmpty()) {
                player.drop(stashed, false);
                player.displayClientMessage(Component.literal("[Pika] Kho do day — da tha " + preview.getHoverName().getString() + " duoi chan!")
                        .withStyle(ChatFormatting.YELLOW), false);
            }
        }
        syncInventoryNow(player);
        return preview;
    }

    public static void toggleSummonAmaNoMurakumo(ServerPlayer player) {
        ServerLevel sl = player.serverLevel();
        var inv = player.getInventory();
        boolean hasSword = player.containerMenu.getCarried().is(PikaItems.AMA_NO_MURAKUMO.get());
        for (int i = 0; i < inv.getContainerSize() && !hasSword; i++) {
            if (inv.getItem(i).is(PikaItems.AMA_NO_MURAKUMO.get())) hasSword = true;
        }

        if (hasSword) {
            PikaCombatEvents.purgeAmaNoMurakumo(player);
            ItemStack restored = restoreStashedMainHand(player);
            syncInventoryNow(player);
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 18, 0.4, 0.4, 0.4, 0.06);
            PikaAudio.playTeleport(sl, player.position());
            String msg = restored.isEmpty()
                    ? "[Pika] Da thu hoi Ama no Murakumo."
                    : "[Pika] Da thu hoi Ama no Murakumo & khoi phuc " + restored.getHoverName().getString() + ".";
            player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GRAY), true);
            return;
        }

        restoreStashedMainHand(player);
        int curSlot = inv.selected;
        ItemStack curMain = inv.getItem(curSlot);
        String stashedName = "";
        if (!curMain.isEmpty()) {
            stashedName = curMain.getHoverName().getString();
            final ItemStack toStash = curMain.copy();
            final int savedSlot = curSlot;
            player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                d.setStashedMainHand(toStash);
                d.setStashedSlot(savedSlot);
            });
        }
        inv.setItem(curSlot, new ItemStack(PikaItems.AMA_NO_MURAKUMO.get()));
        syncInventoryNow(player);

        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 24, 0.45, 0.5, 0.45, 0.08);
        PikaAudio.playLightSword(sl, player.position(), 1.35F);
        String msg = stashedName.isEmpty()
                ? "[Pika] Da trieu hoi Ama no Murakumo! (Chuot Phai: Phong Thuong Anh Sang)"
                : "[Pika] Da trieu hoi Ama no Murakumo! (Da cat giu " + stashedName + " — bam [H] lay lai)";
        player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
    }

    public static boolean triggerMurakumoSpearThrust(ServerPlayer player, IPikaData data) {
        if (data.getCdSword() > 0 || !checkGcdAndExclusive(player)) return false;
        if (!PhotonEnergyManager.trySpend(player, data, 35, true)) return false;

        ServerLevel sl = player.serverLevel();
        data.setCdSword(scaledCooldown(CD_SWORD));
        data.setM1AnimTicks(10);
        triggerStartGcd(player);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 origin = player.getEyePosition().add(look.scale(1.4));
        int castId = PhotonDamageResolver.allocateCastId();
        PikaProjectileEntity.launch(sl, player, origin, look, 2.35, 1.15F, PhotonDamageResolver.D_SINGLE * 0.85F, 26, castId);
        PikaAudio.playLightSword(sl, origin, 1.50F);
        return true;
    }

    // =========================================================================
    // [Mouse 4] MANUAL TARGET LOCK (LIGHT MARK)
    // =========================================================================
    private static void triggerManualTargetLock(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        LivingEntity locked = LightMarkManager.tryManualLockUnderCrosshair(sl, player, data);
        if (locked != null) {
            PikaAudio.playChargeStage(sl, player.position(), 2);
            player.displayClientMessage(Component.literal(
                    "[Light Mark " + data.getMarkCount() + "/" + PikaConfig.MARK_MAX_TARGETS.get() + "] Da khoa: " + locked.getDisplayName().getString())
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            player.displayClientMessage(Component.literal("[Light Mark] Khong tim thay muc tieu hop le duoi tam ngam (<= 30b).")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    // =========================================================================
    // [M1] LIGHT COMBAT (Bare-hand localized sparks / Ama no Murakumo 3-hit)
    // =========================================================================
    private static void triggerM1(ServerPlayer player, IPikaData data) {
        boolean bare = player.getMainHandItem().isEmpty();
        boolean sword = player.getMainHandItem().is(PikaItems.AMA_NO_MURAKUMO.get());
        if (!bare && !sword) return;
        if (data.getCdM1() > 0 || YonkoCombatCore.isAnySkillChanneling(player)) return;

        ServerLevel sl = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        int step = data.getM1Combo();
        int castId = PhotonDamageResolver.allocateCastId();

        double reach = sword ? (step == 2 ? 6.0 : 5.4) : (step == 2 ? 4.8 : 4.2);
        float baseDmg = sword ? (step == 2 ? 11.5F : 8.5F) : (step == 2 ? 8.5F : 6.0F);

        int hits = hitCone(sl, player, data, castId, eye, look, reach, sword ? 2.6 : 1.9, baseDmg, step == 2 ? 0.90 : 0.42, sword && step == 2);
        if (hits > 0) {
            PhotonEnergyManager.rewardM1Hit(data);
        }

        Vec3 fxPos = eye.add(look.scale(sword ? 2.6 : 1.9)).add(0, -0.15, 0);
        if (sword) {
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SWORD_ARC, fxPos.x, fxPos.y, fxPos.z,
                    fxPos.x, fxPos.y, fxPos.z, step == 2 ? 4.8F : 3.8F, 9, player.getYRot() + (step == 0 ? -24F : (step == 1 ? 24F : 0F)), step), sl, fxPos, 64.0);
            PikaAudio.playLightSword(sl, fxPos, step == 2 ? 1.05F : (step == 0 ? 1.25F : 1.38F));
        } else {
            // Bare-hand: chi bat tia sang vang nho gon tai diem cham (KHONG vet laser gia!)
            sl.sendParticles(ParticleTypes.END_ROD, fxPos.x, fxPos.y, fxPos.z, step == 2 ? 8 : 5, 0.25, 0.22, 0.25, 0.04);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, fxPos.x, fxPos.y, fxPos.z, 4, 0.20, 0.18, 0.20, 0.03);
            PikaAudio.playLightSword(sl, fxPos, 1.55F);
        }

        data.setM1Combo((step + 1) % 3);
        data.setCdM1(step == 2 ? CD_M1 + 5 : CD_M1);
        data.setM1AnimTicks(9);
        data.setM1ResetTicks(48);
    }

    // =========================================================================
    // [Z] LASER FINGER — 5-STAGE PHOTON OVERCHARGE (Tap & Hold 0.00s..3.20s)
    // =========================================================================
    private static void startLaserCharge(ServerPlayer player, IPikaData data) {
        if (data.getCdZ() > 0 || data.getZState() == IPikaData.Z_CHARGING) return;
        if (!checkGcdAndExclusive(player)) return;
        if (!PhotonEnergyManager.canAfford(data, PhotonEnergyManager.LASER_STAGE_COSTS[0])) {
            PhotonEnergyManager.trySpend(player, data, PhotonEnergyManager.LASER_STAGE_COSTS[0], true);
            return;
        }
        if (data.isGlideActive()) stopPhotonGlide(player, data, true);

        data.setZState(IPikaData.Z_CHARGING);
        data.setZChargeTicks(1);
        data.setZCastId(PhotonDamageResolver.allocateCastId());
        data.setZLastStageCued(1);
        PikaAudio.playChargeStage(player.serverLevel(), player.getEyePosition(), 1);
    }

    private static void releaseLaserCharge(ServerPlayer player, IPikaData data) {
        if (data.getZState() != IPikaData.Z_CHARGING) return;
        int held = data.getZChargeTicks();
        int castId = data.getZCastId();
        data.setZState(IPikaData.Z_IDLE);
        data.setZChargeTicks(0);
        data.setZCastId(0);
        data.setZLastStageCued(0);

        int reqStage = getLaserStageForTicks(held);
        int stage = PhotonEnergyManager.resolveAffordableLaserStage(data, reqStage);
        if (stage <= 0) {
            player.displayClientMessage(Component.literal("[Laser Finger] Huy chieu: Khong du Photon Energy cho Cap 1!")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (stage < reqStage) {
            player.displayClientMessage(Component.literal("[Laser Finger] Khong du Energy cho Cap " + reqStage + " -> Tu ha xuong Cap " + stage + "!")
                    .withStyle(ChatFormatting.YELLOW), true);
        }

        PhotonEnergyManager.trySpend(player, data, PhotonEnergyManager.LASER_STAGE_COSTS[stage - 1], false);
        data.setCdZ(scaledCooldown(CD_Z + (stage - 1) * 14));
        YonkoCombatCore.applyPostCastGcd(player);

        ServerLevel sl = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition().add(look.scale(0.85)).add(0, -0.10, 0);
        double range = 34.0 + stage * 7.0;
        float beamRadius = 0.35F + (stage - 1) * 0.28F;
        int maxPierce = (stage == 1) ? 1 : (stage + 2);
        int blockMode = (stage == 5 && PikaConfig.LASER_STAGE5_BLOCK_BREAK.get() && MaguConfig.isMapDestructionEnabled())
                ? PhotonBeamHitResolver.MODE_BLOCK_DESTRUCTION
                : PhotonBeamHitResolver.MODE_BLOCK_OCCLUSION;

        PhotonBeamHitResolver.BeamResult br = PhotonBeamHitResolver.resolveBeam(
                sl, player, start, start.add(look.scale(range)), beamRadius, maxPierce, blockMode, 0);

        float stageDmg = PhotonDamageResolver.D_SINGLE * LASER_STAGE_MULTS[stage - 1];
        for (LivingEntity target : br.hitEntities) {
            PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, target, castId,
                    stageDmg, stageDmg * 1.20F, 1, stage >= 4, true);
            target.setDeltaMovement(look.scale(0.35 + stage * 0.25).add(0, 0.15 + stage * 0.08, 0));
            target.hurtMarked = true;
        }

        // Stage 4 & 5: Impact AoE explosion + shockwave + visual terrain debris!
        Vec3 endPt = br.endPoint;
        if (stage >= 4) {
            double aoeR = (stage == 5) ? 7.5 : 4.2;
            AABB blastBox = new AABB(endPt, endPt).inflate(aoeR);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, blastBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, e, castId,
                        stageDmg * 0.65F, stageDmg * 1.20F, 1, stage == 5, false);
                Vec3 out = e.position().subtract(endPt);
                if (out.lengthSqr() < 0.04) out = look;
                e.setDeltaMovement(out.normalize().scale(stage == 5 ? 1.65 : 1.05).add(0, stage == 5 ? 0.95 : 0.45, 0));
                e.hurtMarked = true;
            }
            if (stage == 5) {
                spawnVisualLightDebris(sl, endPt, 5.0, 14);
                if (PikaConfig.LASER_STAGE5_BLOCK_BREAK.get() && MaguConfig.isMapDestructionEnabled()) {
                    VolcanicTerrainDestroyer.carveVolcanicCrater(sl, endPt, 4.5, 1.8, 0.0F, 0.0F);
                }
            }
        }

        // Visual beam + shockwave + audio
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, start.x, start.y, start.z,
                endPt.x, endPt.y, endPt.z, 0.18F + stage * 0.16F, 8 + stage * 3, player.getYRot(), stage), sl, start, 144.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, endPt.x, endPt.y, endPt.z,
                1.8F + stage * 1.6F, 10 + stage * 3), sl, endPt, 144.0);
        if (stage >= 4) {
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, endPt.x, endPt.y, endPt.z,
                    stage == 5 ? 2.2F : 1.2F, stage == 5 ? 14 : 9), sl, endPt, 96.0);
        }
        PikaAudio.playLaserRelease(sl, start, stage);
        PikaAudio.playLaserImpact(sl, endPt, stage);
    }

    // =========================================================================
    // [X] LIGHT SPEED KICK (90 Energy · 8s CD · 0.90 x D_SINGLE · Applies Light Mark)
    // =========================================================================
    private static void startLightSpeedKick(ServerPlayer player, IPikaData data) {
        if (data.getCdX() > 0 || data.getXPhase() > 0) return;
        if (!checkGcdAndExclusive(player)) return;
        if (!PhotonEnergyManager.trySpend(player, data, 90, true)) return;
        if (data.isGlideActive()) stopPhotonGlide(player, data, true);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        data.setCdX(scaledCooldown(CD_X));
        data.setXPhase(1);
        data.setXTicks(1);
        data.setXDir(horiz.x, horiz.z);
        data.setFallImmuneTicks(70);
        triggerStartGcd(player);

        PikaAudio.playChargeStage(player.serverLevel(), player.position(), 2);
    }

    private static void tickLightSpeedKick(ServerPlayer player, IPikaData data) {
        int phase = data.getXPhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getXTicks() + 1;
        data.setXTicks(t);

        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 2, false, false));
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.2, player.getZ(), 5, 0.4, 0.15, 0.4, 0.04);
            if (t >= X_WINDUP_TICKS) {
                data.setXPhase(2);
                Vec3 origin = player.position();
                Vec3 dir = new Vec3(data.getXDirX(), 0, data.getXDirZ()).normalize();

                // Tim muc tieu chinh truoc mat (<= 13b) hoac luot toi diem an toan xa nhat (11b)!
                AABB scan = new AABB(origin, origin.add(dir.scale(13.0))).inflate(2.6);
                LivingEntity primary = sl.getEntitiesOfClass(LivingEntity.class, scan,
                                e -> MaguSkillManager.isEnemyTarget(player, e)
                                        && e.position().subtract(origin).normalize().dot(dir) > 0.55)
                        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);

                Vec3 dest = (primary != null)
                        ? SafeTeleportService.findSafeStrikePosNear(sl, player, primary, 1.55)
                        : SafeTeleportService.findFurthestSafeAlongSegment(sl, player, origin, origin.add(dir.scale(11.0)), 11.0);
                if (dest != null) {
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z,
                            origin.x, origin.y, origin.z, 1.0F, 7, player.getYRot(), 0), sl, origin, 64.0);
                    SafeTeleportService.teleportSafely(sl, player, dest, false);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, origin.x, origin.y + 0.9, origin.z,
                            dest.x, dest.y + 0.9, dest.z, 0.42F, 9, player.getYRot(), 3), sl, dest, 96.0);
                }

                // Strike impact + Knockback + Light Mark!
                int castId = PhotonDamageResolver.allocateCastId();
                Vec3 strikeCenter = player.position().add(dir.scale(1.6)).add(0, 0.8, 0);
                AABB hitBox = new AABB(strikeCenter, strikeCenter).inflate(3.0, 2.2, 3.0);
                float dmg = PhotonDamageResolver.D_SINGLE * 0.90F;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hitBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                    PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, e, castId, dmg, dmg * 1.15F, 1, true, false);
                    LightMarkManager.applyMark(sl, player, e, LightMarkManager.SRC_KICK, data);
                    e.setDeltaMovement(dir.scale(2.1).add(0, 0.65, 0));
                    e.hurtMarked = true;
                }
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, strikeCenter.x, strikeCenter.y, strikeCenter.z, 5.2F, 14), sl, strikeCenter, 96.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, strikeCenter.x, strikeCenter.y, strikeCenter.z, 1.25F, 8), sl, strikeCenter, 64.0);
                PikaAudio.playLaserImpact(sl, strikeCenter, 3);
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        if (t >= X_END_TICKS) {
            data.setXPhase(0);
            data.setXTicks(0);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // [C] DUAL-MODE: YATA NO KAGAMI (Mode A: 50 MP, 6s) / PHOTON EXECUTION (Mode B: 240 MP, 18s)
    // =========================================================================
    private static void triggerYataOrExecution(ServerPlayer player, IPikaData data) {
        if (data.getCdC() > 0 || data.getCPhase() > 0) return;
        if (!checkGcdAndExclusive(player)) return;
        if (data.isGlideActive()) stopPhotonGlide(player, data, true);

        ServerLevel sl = player.serverLevel();
        List<LivingEntity> marked = LightMarkManager.getValidMarkedTargets(sl, player, PikaConfig.MARK_RANGE.get(), data);

        // MODE B: PHOTON EXECUTION (1..3 valid Light Marks!)
        if (!marked.isEmpty() && PhotonEnergyManager.canAfford(data, 240)) {
            List<LivingEntity> targets = LightMarkManager.consumeMarksForExecution(sl, player, PikaConfig.MARK_RANGE.get(), data);
            if (!targets.isEmpty()) {
                PhotonEnergyManager.trySpend(player, data, 240, false);
                data.setCdC(scaledCooldown(CD_C_EXEC));
                data.setCPhase(1);
                data.setCTicks(0);
                data.setCCastId(PhotonDamageResolver.allocateCastId());
                data.setCTargetCount(targets.size());
                int id0 = targets.get(0).getId();
                int id1 = targets.size() >= 2 ? targets.get(1).getId() : -1;
                int id2 = targets.size() >= 3 ? targets.get(2).getId() : -1;
                data.setCTargetIds(id0, id1, id2);
                data.setCStageIndex(0);
                data.setFallImmuneTicks(120);
                triggerStartGcd(player);
                PikaAudio.playPortalOpen(sl, player.position());
                return;
            }
        }

        // MODE A: STANDARD YATA NO KAGAMI (Mirror reflection safe short-range teleport!)
        if (!PhotonEnergyManager.trySpend(player, data, 50, true)) return;
        data.setCdC(scaledCooldown(CD_C_YATA));
        data.setFallImmuneTicks(80);
        triggerStartGcd(player);

        Vec3 origin = player.position();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 dest = SafeTeleportService.findFurthestSafeAlongSegment(sl, player, origin, origin.add(look.scale(16.0)), 16.0);
        if (dest == null) {
            player.displayClientMessage(Component.literal("[Yata no Kagami] Khong co vi tri dich chuyen an toan phia truoc!").withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        // Tao 2 guong phan xa luc giac trung gian (origin -> m1 -> m2 -> dest)
        Vec3 rawRight = look.cross(new Vec3(0, 1, 0));
        Vec3 right = rawRight.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawRight.normalize();
        Vec3 m1 = origin.lerp(dest, 0.34).add(right.scale(2.4)).add(0, 1.4, 0);
        Vec3 m2 = origin.lerp(dest, 0.68).add(right.scale(-2.2)).add(0, 1.8, 0);

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z, origin.x, origin.y, origin.z, 1.0F, 7, player.getYRot(), 0), sl, origin, 80.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_MIRROR_PORTAL, m1.x, m1.y, m1.z, m1.x, m1.y, m1.z, 2.2F, 18, player.getYRot() + 35F, 0), sl, m1, 96.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_MIRROR_PORTAL, m2.x, m2.y, m2.z, m2.x, m2.y, m2.z, 2.2F, 18, player.getYRot() - 35F, 0), sl, m2, 96.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, origin.x, origin.y + 1.0, origin.z, m1.x, m1.y, m1.z, 0.28F, 14, 0, 2), sl, origin, 96.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, m1.x, m1.y, m1.z, m2.x, m2.y, m2.z, 0.28F, 14, 0, 2), sl, m1, 96.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, m2.x, m2.y, m2.z, dest.x, dest.y + 1.0, dest.z, 0.28F, 14, 0, 2), sl, dest, 96.0);

        SafeTeleportService.teleportSafely(sl, player, dest, false);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, dest.x, dest.y + 0.2, dest.z, 3.8F, 12), sl, dest, 80.0);
        PikaAudio.playPortalOpen(sl, origin);
        PikaAudio.playTeleport(sl, dest);
    }

    private static void tickPhotonExecution(ServerPlayer player, IPikaData data) {
        int phase = data.getCPhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getCTicks() + 1;
        data.setCTicks(t);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(100);

        int castId = data.getCCastId();
        float maxBudget = PhotonDamageResolver.D_HEAVY * 2.4F; // 2.4 x D_HEAVY cap per target!
        int[] targetIds = {data.getCTargetId0(), data.getCTargetId1(), data.getCTargetId2()};
        int count = data.getCTargetCount();

        // Phase 1: Ordered light-speed strikes across targets 0..count-1 (every 5 ticks!)
        if (phase == 1) {
            if (t == 1 || t == 6 || t == 11) {
                int idx = (t - 1) / 5;
                if (idx < count) {
                    data.setCStageIndex(idx);
                    Entity raw = sl.getEntity(targetIds[idx]);
                    if (raw instanceof LivingEntity target && target.isAlive() && target.level() == sl
                            && target.distanceTo(player) <= 44.0 && MaguSkillManager.isEnemyTarget(player, target)) {
                        Vec3 from = player.position().add(0, 1.0, 0);
                        Vec3 strikePos = SafeTeleportService.findSafeStrikePosNear(sl, player, target, 1.5);
                        if (strikePos != null) {
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, player.getX(), player.getY(), player.getZ(),
                                    player.getX(), player.getY(), player.getZ(), 1.0F, 6, player.getYRot(), 0), sl, from, 96.0);
                            SafeTeleportService.teleportSafely(sl, player, strikePos, false);
                            Vec3 to = strikePos.add(0, 1.0, 0);
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, from.x, from.y, from.z,
                                    to.x, to.y, to.z, 0.42F, 14, 0, 3), sl, to, 112.0);
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, target.getX(), target.getY() + 1.0, target.getZ(), 4.2F, 12), sl, to, 96.0);
                            PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, target, castId,
                                    PhotonDamageResolver.D_HEAVY * 0.95F, maxBudget, 3, true, false);
                            PikaAudio.playTeleport(sl, to);
                            PikaAudio.playLaserImpact(sl, target.position(), 3);
                        }
                    }
                }
                if (idx >= count - 1) {
                    data.setCPhase(2);
                    data.setCTicks(0);
                    PikaCapabilityEvents.syncToAll(player);
                }
            }
            return;
        }

        // Phase 2: Final upward kick -> Aerial teleport above final target -> Downward laser finisher!
        int finalIdx = Math.max(0, count - 1);
        Entity rawFinal = sl.getEntity(targetIds[finalIdx]);
        LivingEntity finalTarget = (rawFinal instanceof LivingEntity le && le.isAlive() && le.level() == sl) ? le : null;

        if (t == 3 && finalTarget != null) {
            // Upward launch kick!
            PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, finalTarget, castId,
                    PhotonDamageResolver.D_HEAVY * 0.55F, maxBudget, 3, true, false);
            finalTarget.setDeltaMovement(0, 1.25, 0);
            finalTarget.hurtMarked = true;
            PikaAudio.playLightSword(sl, finalTarget.position(), 1.25F);
        } else if (t == 7) {
            Vec3 aimCenter = (finalTarget != null) ? finalTarget.position() : player.position().add(player.getLookAngle().scale(4.0));
            Vec3 aerial = SafeTeleportService.findSafeAerialPosAbove(sl, player, aimCenter, 6.0, 9.0);
            Vec3 from = player.position().add(0, 1.0, 0);
            if (aerial != null) {
                SafeTeleportService.teleportSafely(sl, player, aerial, true);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, from.x, from.y, from.z,
                        aerial.x, aerial.y + 0.8, aerial.z, 0.36F, 10, 0, 3), sl, aerial, 112.0);
                PikaAudio.playTeleport(sl, aerial);
            }
            // Downward finisher laser!
            Vec3 beamStart = player.position().add(0, 0.4, 0);
            Vec3 beamEnd = aimCenter.add(0, 0.2, 0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, beamStart.x, beamStart.y, beamStart.z,
                    beamEnd.x, beamEnd.y, beamEnd.z, 0.72F, 16, 0, 5), sl, beamEnd, 144.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, beamEnd.x, beamEnd.y + 0.2, beamEnd.z, 8.5F, 18), sl, beamEnd, 144.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, beamEnd.x, beamEnd.y, beamEnd.z, 1.9F, 12), sl, beamEnd, 96.0);
            PikaAudio.playLaserRelease(sl, beamStart, 5);
            PikaAudio.playLaserImpact(sl, beamEnd, 4);

            AABB finBox = new AABB(beamEnd, beamEnd).inflate(4.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, finBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, e, castId,
                        PhotonDamageResolver.D_HEAVY * 0.90F, maxBudget, 3, true, false);
                e.setDeltaMovement(0, -0.8, 0);
                e.hurtMarked = true;
            }
        } else if (t >= 11) {
            data.setCPhase(0);
            data.setCTicks(0);
            data.setCTargetCount(0);
            data.setCTargetIds(-1, -1, -1);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // [G] SOLAR FLASH (110 Energy · 14s CD · Optical Flash + Blindness + 3 Light Marks)
    // =========================================================================
    private static void triggerSolarFlash(ServerPlayer player, IPikaData data) {
        if (data.getCdG() > 0) return;
        if (!checkGcdAndExclusive(player)) return;
        if (!PhotonEnergyManager.trySpend(player, data, 110, true)) return;

        ServerLevel sl = player.serverLevel();
        data.setCdG(scaledCooldown(CD_G));
        triggerStartGcd(player);

        Vec3 center = player.position().add(0, 1.0, 0);
        int castId = PhotonDamageResolver.allocateCastId();
        float dmg = PhotonDamageResolver.D_SINGLE * 0.25F;

        AABB box = new AABB(center, center).inflate(8.0);
        List<LivingEntity> enemies = sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(player, en));
        enemies.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));

        int marked = 0;
        int maxMarks = Math.min(3, PikaConfig.MARK_MAX_TARGETS.get());
        for (LivingEntity e : enemies) {
            if (e.distanceTo(player) > 8.2) continue;
            PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, e, castId, dmg, dmg * 1.1F, 1, false, false);
            int blindTicks = (e instanceof Player) ? PikaConfig.SOLAR_BLIND_PVP_TICKS.get() : PikaConfig.SOLAR_BLIND_PVE_TICKS.get();
            if (blindTicks > 0) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blindTicks, 0, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 16, 2, false, false));
            Vec3 out = e.position().subtract(player.position());
            if (out.lengthSqr() < 0.04) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(0.85).add(0, 0.25, 0));
            e.hurtMarked = true;
            if (marked < maxMarks && LightMarkManager.applyMark(sl, player, e, LightMarkManager.SRC_SOLAR, data)) {
                marked++;
            }
        }

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SOLAR_FLASH, center.x, center.y, center.z, 8.2F, 16), sl, center, 96.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 1.1F, 8), sl, center, 48.0);
        PikaAudio.playLaserRelease(sl, center, 3);
        sl.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 28, 2.2, 1.4, 2.2, 0.16);
    }

    // =========================================================================
    // [V] YASAKANI NO MAGATAMA (160 Energy · 15s CD · Stationary Aerial Barrage · Cap 1.2 x D_SINGLE)
    // =========================================================================
    private static void startYasakani(ServerPlayer player, IPikaData data) {
        if (data.getCdV() > 0 || data.getVTicks() > 0) return;
        if (!checkGcdAndExclusive(player)) return;
        if (!PhotonEnergyManager.trySpend(player, data, 160, true)) return;
        if (data.isGlideActive()) stopPhotonGlide(player, data, true);

        ServerLevel sl = player.serverLevel();
        Vec3 target = MaguSkillManager.raycastPoint(sl, player, 36.0);
        data.setCdV(scaledCooldown(CD_V));
        data.setVTicks(1);
        data.setVCastId(PhotonDamageResolver.allocateCastId());
        data.setVSeed(sl.random.nextInt(1000000));
        data.setVTarget(target.x, target.y, target.z);
        data.setFallImmuneTicks(100);
        triggerStartGcd(player);

        // Nhay thang len khong (khong lao vao dich!)
        Vec3 leap = new Vec3(0.0, 0.95, 0.0);
        player.setOnGround(false);
        player.fallDistance = 0.0F;
        player.setDeltaMovement(leap);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, leap.x, leap.y, leap.z, 1.0F, 1), player);
        PikaAudio.playChargeStage(sl, player.position(), 3);
    }

    private static void tickYasakani(ServerPlayer player, IPikaData data) {
        int t = data.getVTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setVTicks(t);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(90);

        // Stationary velocity-clamped mid-air hover (ZERO setNoGravity, ZERO lunging!)
        if (t >= V_WINDUP_TICKS && t < V_END_TICKS) {
            Vec3 vel = player.getDeltaMovement();
            double vx = vel.x * 0.35, vy = 0.025, vz = vel.z * 0.35;
            player.setDeltaMovement(vx, vy, vz);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, vx, vy, vz, 1.0F, 1), player);
        }

        // 16 authoritative attack lanes across ticks 10..30 (plus 2 visual streaks per lane = ~32 streaks!)
        if (t >= 10 && t <= 30 && t % 2 == 0) {
            int waveIdx = (t - 10) / 2; // 0..10
            Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 38.0);
            List<LivingEntity> marked = LightMarkManager.getValidMarkedTargets(sl, player, 40.0, data);
            Random rand = new Random(data.getVSeed() + waveIdx * 97L);

            int castId = data.getVCastId();
            float laneDmg = PhotonDamageResolver.D_SINGLE * 0.42F;
            float perTargetCap = PhotonDamageResolver.D_SINGLE * 1.20F; // Exact cap: 1.2 x D_SINGLE!

            for (int k = 0; k < 2; k++) {
                Vec3 start = player.getEyePosition().add((rand.nextDouble() - 0.5) * 2.2, (rand.nextDouble() - 0.3) * 1.2, (rand.nextDouble() - 0.5) * 2.2);
                Vec3 tgtPt;
                if (!marked.isEmpty() && (k == 0 || rand.nextBoolean())) {
                    LivingEntity m = marked.get((waveIdx + k) % marked.size());
                    tgtPt = m.position().add(0, m.getBbHeight() * 0.5, 0);
                } else {
                    tgtPt = aim.add((rand.nextDouble() - 0.5) * 6.5, (rand.nextDouble() - 0.5) * 1.8, (rand.nextDouble() - 0.5) * 6.5);
                }
                Vec3 dir = tgtPt.subtract(start).normalize();
                PhotonBeamHitResolver.BeamResult br = PhotonBeamHitResolver.resolveBeam(
                        sl, player, start, start.add(dir.scale(42.0)), 0.72F, 2, PhotonBeamHitResolver.MODE_BLOCK_OCCLUSION, 0);

                for (LivingEntity hit : br.hitEntities) {
                    PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, hit, castId, laneDmg, perTargetCap, 3, false, false);
                }
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_YASAKANI_STREAK, start.x, start.y, start.z,
                        br.endPoint.x, br.endPoint.y, br.endPoint.z, 0.24F, 8, 0, waveIdx), sl, start, 128.0);
                // Extra decorative parallel streak on client (no extra entity or extra damage!)
                Vec3 decStart = start.add((rand.nextDouble() - 0.5) * 0.9, 0.3, (rand.nextDouble() - 0.5) * 0.9);
                Vec3 decEnd = br.endPoint.add((rand.nextDouble() - 0.5) * 1.8, 0.1, (rand.nextDouble() - 0.5) * 1.8);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_YASAKANI_STREAK, decStart.x, decStart.y, decStart.z,
                        decEnd.x, decEnd.y, decEnd.z, 0.16F, 6, 0, waveIdx), sl, start, 96.0);
            }
            if (waveIdx % 2 == 0) {
                PikaAudio.playLaserRelease(sl, player.position(), 2);
            }
        }

        if (t >= V_END_TICKS) {
            data.setVTicks(0);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // [R] LIGHT CLONES / ACCELERATION — ULTIMATE A (720 Energy · 70s CD · 35s Shared Ult Lockout)
    // =========================================================================
    private static void triggerOrRecastLightClones(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        // Recast window while clones are active!
        if (data.getRTicks() > 0 && data.getRRecastTicks() == 0) {
            data.setRRecastTicks(1);
            PikaAudio.playPortalOpen(sl, player.position());
            return;
        }
        if (data.getCdR() > 0 || data.getRTicks() > 0 || data.getRRecastTicks() > 0) return;
        if (data.getUltLockoutTicks() > 0) {
            player.displayClientMessage(Component.literal(
                    String.format("[Ultimate Lockout] Con %.1fs moi dung duoc Ultimate tiep!", data.getUltLockoutTicks() / 20.0F))
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (!checkGcdAndExclusive(player)) return;
        if (!PhotonEnergyManager.trySpend(player, data, 720, true)) return;

        data.setCdR(scaledCooldown(CD_R));
        data.setUltLockoutTicks(SHARED_ULT_LOCKOUT);
        data.setRTicks(1);
        data.setRRecastTicks(0);
        data.setRCastId(PhotonDamageResolver.allocateCastId());
        data.setRSeed(sl.random.nextInt(1000000));
        data.setRCenter(player.getX(), player.getY(), player.getZ());
        triggerStartGcd(player);

        PikaAudio.playPortalOpen(sl, player.position());
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, player.getX(), player.getY() + 0.2, player.getZ(), 10.0F, 18), sl, player.position(), 112.0);
        player.displayClientMessage(Component.literal("[Light Clones] 4 Phan Than Anh Sang da xuat hien (8s) — bam [R] lan 2 de hoi tu ket lieu!").withStyle(ChatFormatting.GOLD), true);
    }

    private static void tickLightClones(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        int rt = data.getRTicks();
        int recT = data.getRRecastTicks();
        if (rt <= 0 && recT <= 0) return;

        int castId = data.getRCastId();
        float perTargetCap = PhotonDamageResolver.D_ULTIMATE * 0.85F; // Exact cap: 0.85 x D_ULTIMATE!

        if (recT > 0) {
            recT++;
            data.setRRecastTicks(recT);
            if (recT == 8) {
                // All 4 clones converge on central/marked target for high-speed finisher!
                Vec3 center = new Vec3(data.getRCenterX(), data.getRCenterY(), data.getRCenterZ());
                List<LivingEntity> marked = LightMarkManager.getValidMarkedTargets(sl, player, 28.0, data);
                Vec3 converge = !marked.isEmpty() ? marked.get(0).position().add(0, 1.0, 0) : center.add(0, 1.0, 0);

                for (int i = 0; i < 4; i++) {
                    double a = (Math.PI * 0.5 * i) + 0.4;
                    Vec3 cStart = converge.add(Math.cos(a) * 9.0, 2.2, Math.sin(a) * 9.0);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, cStart.x, cStart.y, cStart.z,
                            converge.x, converge.y, converge.z, 0.48F, 14, 0, 4), sl, converge, 128.0);
                }
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, converge.x, converge.y, converge.z, 12.0F, 22), sl, converge, 144.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, converge.x, converge.y, converge.z, 2.2F, 14), sl, converge, 96.0);
                PikaAudio.playTenraiImpact(sl, converge);

                AABB finBox = new AABB(converge, converge).inflate(11.0, 6.0, 11.0);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, finBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                    PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, e, castId,
                            PhotonDamageResolver.D_ULTIMATE * 0.45F, perTargetCap, 8, true, false);
                    Vec3 out = e.position().subtract(converge);
                    if (out.lengthSqr() < 0.04) out = new Vec3(0.4, 0, 0.4);
                    e.setDeltaMovement(out.normalize().scale(1.8).add(0, 1.05, 0));
                    e.hurtMarked = true;
                }
            }
            if (recT >= R_RECAST_DURATION) {
                data.setRTicks(0);
                data.setRRecastTicks(0);
                YonkoCombatCore.applyPostCastGcd(player);
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        rt++;
        data.setRTicks(rt);
        data.setRCenter(player.getX(), player.getY(), player.getZ());

        // Every 14 ticks (~0.7s): 4 client clones execute coordinated strikes on nearby enemies!
        if (rt % 14 == 0) {
            Vec3 center = player.position();
            AABB area = new AABB(center, center).inflate(16.0, 8.0, 16.0);
            List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, area, en -> MaguSkillManager.isEnemyTarget(player, en));
            if (!foes.isEmpty()) {
                for (int c = 0; c < Math.min(4, foes.size() + 1); c++) {
                    LivingEntity tgt = foes.get(c % foes.size());
                    double ang = (Math.PI * 0.5 * c) + rt * 0.08;
                    Vec3 clonePos = center.add(Math.cos(ang) * 5.2, 1.1, Math.sin(ang) * 5.2);
                    Vec3 tPos = tgt.position().add(0, tgt.getBbHeight() * 0.5, 0);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, clonePos.x, clonePos.y, clonePos.z,
                            tPos.x, tPos.y, tPos.z, 0.24F, 9, 0, 2), sl, tPos, 112.0);
                    PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, tgt, castId,
                            PhotonDamageResolver.D_SINGLE * 0.42F, perTargetCap, 8, false, false);
                }
                PikaAudio.playCloneAttack(sl, center);
            }
        }

        if (rt >= R_DURATION_TICKS) {
            data.setRTicks(0);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // [F] PHOTON GLIDE (Directional Swept-Collision Light Blinks — ZERO setNoGravity!)
    // =========================================================================
    private static void togglePhotonGlide(ServerPlayer player, IPikaData data) {
        if (data.isGlideActive()) {
            stopPhotonGlide(player, data, true);
            return;
        }
        if (data.getCdF() > 0 || !checkGcdAndExclusive(player)) return;
        if (!PhotonEnergyManager.trySpend(player, data, 25, true)) return;

        data.setGlideActive(true);
        data.setGlideTicks(0);
        data.setGlideBlinksUsed(0);
        data.setGlideBlinkCd(0);
        data.setFallImmuneTicks(140);
        triggerStartGcd(player);
        PikaAudio.playTeleport(player.serverLevel(), player.position());
    }

    public static void stopPhotonGlide(ServerPlayer player, IPikaData data, boolean applyCooldown) {
        if (!data.isGlideActive()) return;
        data.setGlideActive(false);
        data.setGlideTicks(0);
        data.setGlideBlinksUsed(0);
        data.setGlideBlinkCd(0);
        data.setFallImmuneTicks(120); // 6s fall immunity on exit!
        player.fallDistance = 0.0F;
        if (applyCooldown) {
            data.setCdF(scaledCooldown(CD_F));
        }
    }

    private static void tickPhotonGlide(ServerPlayer player, IPikaData data) {
        if (!data.isGlideActive()) return;
        ServerLevel sl = player.serverLevel();
        int gt = data.getGlideTicks() + 1;
        data.setGlideTicks(gt);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(120);

        if (gt >= PikaConfig.GLIDE_MAX_DURATION_TICKS.get() || data.getGlideBlinksUsed() >= PikaConfig.GLIDE_MAX_BLINKS.get()) {
            stopPhotonGlide(player, data, true);
            PikaCapabilityEvents.syncToAll(player);
            return;
        }

        // Sustain cost: 3 energy/sec (every 20 ticks)
        if (gt % 20 == 0 && !PhotonEnergyManager.trySpend(player, data, 3, false)) {
            stopPhotonGlide(player, data, true);
            PikaCapabilityEvents.syncToAll(player);
            return;
        }

        // Gentle velocity suspension between blinks (no permanent setNoGravity!)
        Vec3 look = player.getLookAngle().normalize();
        Vec3 glideVel = look.scale(0.35).add(0, 0.04, 0);
        player.setOnGround(false);
        player.setDeltaMovement(glideVel);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, glideVel.x, glideVel.y, glideVel.z, 1.0F, 1), player);

        int bcd = data.getGlideBlinkCd();
        if (bcd > 0) {
            data.setGlideBlinkCd(bcd - 1);
            return;
        }

        // Execute validated swept light blink along camera look direction!
        if (!PhotonEnergyManager.trySpend(player, data, 15, false)) {
            stopPhotonGlide(player, data, true);
            PikaCapabilityEvents.syncToAll(player);
            return;
        }
        double blinkDist = PikaConfig.GLIDE_BLINK_DIST.get();
        Vec3 origin = player.position();
        Vec3 dest = SafeTeleportService.findFurthestSafeAlongSegment(sl, player, origin, origin.add(look.scale(blinkDist)), 20.0);
        if (dest == null) {
            stopPhotonGlide(player, data, true);
            PikaCapabilityEvents.syncToAll(player);
            return;
        }

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z, origin.x, origin.y, origin.z, 1.0F, 5, player.getYRot(), 0), sl, origin, 80.0);
        SafeTeleportService.teleportSafely(sl, player, dest, false);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, origin.x, origin.y + 0.9, origin.z, dest.x, dest.y + 0.9, dest.z, 0.30F, 7, 0, 2), sl, dest, 96.0);
        PikaAudio.playTeleport(sl, dest);

        data.setGlideBlinksUsed(data.getGlideBlinksUsed() + 1);
        data.setGlideBlinkCd(PikaConfig.GLIDE_BLINK_INTERVAL.get());
    }

    // =========================================================================
    // [B] TENRAI – THOUSAND LIGHT SPEARS (Ultimate B — Exact 1000 Energy · 120s CD · 5.0s Charge · 30 Gates!)
    // =========================================================================
    private static void startTenrai(ServerPlayer player, IPikaData data) {
        if (data.getCdB() > 0 || data.getBPhase() > 0) return;
        if (data.getUltLockoutTicks() > 0) {
            player.displayClientMessage(Component.literal(
                    String.format("[Ultimate Lockout] Con %.1fs moi dung duoc Tenrai!", data.getUltLockoutTicks() / 20.0F))
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (!checkGcdAndExclusive(player)) return;

        int req = PikaConfig.MAX_ENERGY.get();
        if (data.getPhotonEnergy() < req) {
            player.displayClientMessage(Component.literal(
                    String.format("[TENRAI] Can dung %d Photon Energy! (Hien co %d/%d)", req, data.getPhotonEnergy(), req))
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        ServerLevel sl = player.serverLevel();
        Vec3 target = MaguSkillManager.raycastPoint(sl, player, 48.0);
        BlockPos tg = MaguSkillManager.findGround(sl, BlockPos.containing(target.x, target.y + 2.0, target.z));
        Vec3 groundCenter = new Vec3(target.x, tg.getY() + 1.0, target.z);

        Vec3 aerial = SafeTeleportService.findSafeAerialPosAbove(sl, player, groundCenter, 12.0, 16.0);
        if (aerial == null) {
            player.displayClientMessage(Component.literal("[TENRAI] Khong co khong gian an toan tren cao de thang thien!").withStyle(ChatFormatting.RED), true);
            return;
        }

        if (data.isGlideActive()) stopPhotonGlide(player, data, false);
        data.setPhotonEnergy(0); // Consume exact 1000 Photon Energy!
        data.setCdB(scaledCooldown(CD_B));
        data.setUltLockoutTicks(SHARED_ULT_LOCKOUT);
        data.setBPhase(1); // Phase 1: Ascension & 5.0s Charge (100 ticks!)
        data.setBTicks(0);
        data.setBCastId(PhotonDamageResolver.allocateCastId());
        data.setBSeed(sl.random.nextInt(1000000));
        data.setBGateCount(PikaConfig.TENRAI_GATE_COUNT.get());
        data.setBOrigin(groundCenter.x, groundCenter.y, groundCenter.z, aerial.y);
        data.setFallImmuneTicks(260);
        triggerStartGcd(player);

        // Ascension flash & vertical beam!
        Vec3 orig = player.position();
        SafeTeleportService.teleportSafely(sl, player, aerial, true);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_BEAM, orig.x, orig.y + 0.5, orig.z,
                aerial.x, aerial.y + 0.5, aerial.z, 0.65F, 22, 0, 5), sl, aerial, 160.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, aerial.x, aerial.y - 0.1, aerial.z, 8.5F, 22), sl, aerial, 160.0);
        PikaAudio.playTenraiCharge(sl, aerial, 0);
        player.displayClientMessage(Component.literal("[TENRAI — THIEN QUANG THUONG] Dang mo " + data.getBGateCount() + " Cong Anh Sang (5.0s)...").withStyle(ChatFormatting.GOLD), true);
    }

    private static void tickTenrai(ServerPlayer player, IPikaData data) {
        int phase = data.getBPhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getBTicks() + 1;
        data.setBTicks(t);

        Vec3 center = new Vec3(data.getBCenterX(), data.getBCenterY(), data.getBCenterZ());
        double apexY = data.getBApexY();
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(160);

        // Timed aerial suspension (no permanent setNoGravity — restored immediately at end/death/logout!)
        if (t <= B_FINAL_TICK) {
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, apexY, center.z);
        }

        // Exact 5.0-second Charge Timeline (0..100 ticks!)
        if (t == 20 || t == 40 || t == 60 || t == 80) {
            int cue = t / 20;
            PikaAudio.playTenraiCharge(sl, new Vec3(center.x, apexY, center.z), cue);
            if (t >= 40) {
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, apexY, center.z, 0.55F + cue * 0.25F, 12), sl, center, 160.0);
            }
        }

        // Phase 4: Heavenfall — 3 staggered waves of 10 beams (ticks 101, 109, 117) using deterministic Golden-Angle spiral!
        if (t == B_WAVE1_TICK || t == B_WAVE2_TICK || t == B_WAVE3_TICK) {
            data.setBPhase(2);
            int wave = (t == B_WAVE1_TICK) ? 0 : (t == B_WAVE2_TICK ? 1 : 2);
            if (wave == 0) PikaAudio.playTenraiRelease(sl, new Vec3(center.x, apexY, center.z));

            int totalGates = data.getBGateCount();
            double radius = PikaConfig.TENRAI_RADIUS.get();
            int seed = data.getBSeed();
            double phaseOff = (seed % 360) * (Math.PI / 180.0);
            int castId = data.getBCastId();
            int blockMode = PikaConfig.TENRAI_BLOCK_PIERCE_ENABLED.get()
                    ? PhotonBeamHitResolver.MODE_DAMAGE_PIERCE
                    : PhotonBeamHitResolver.MODE_BLOCK_OCCLUSION;
            int pierceDepth = PikaConfig.TENRAI_MAX_PIERCE_DEPTH.get();
            int maxHits = PikaConfig.TENRAI_MAX_HITS_PER_ENTITY.get();

            int perWave = (int) Math.ceil(totalGates / 3.0);
            int startIdx = wave * perWave;
            int endIdx = Math.min(totalGates, startIdx + perWave);

            for (int i = startIdx; i < endIdx; i++) {
                double r = radius * Math.sqrt((i + 0.5) / (double) totalGates);
                double theta = i * GOLDEN_ANGLE + phaseOff;
                double gx = center.x + r * Math.cos(theta);
                double gz = center.z + r * Math.sin(theta);
                double portalY = apexY + 3.5 + (i % 3) * 2.2;
                Vec3 pStart = new Vec3(gx, portalY, gz);
                Vec3 pEnd = new Vec3(gx, center.y - 2.0, gz);

                PhotonBeamHitResolver.BeamResult br = PhotonBeamHitResolver.resolveBeam(
                        sl, player, pStart, pEnd, 1.45F, 8, blockMode, pierceDepth);

                for (LivingEntity hit : br.hitEntities) {
                    boolean central = hit.position().distanceTo(center) <= 6.5
                            || LightMarkManager.isMarkedBy(player.getUUID(), hit.getUUID(), sl.getGameTime());
                    float cap = PhotonDamageResolver.D_ULTIMATE * (central ? 1.75F : 1.10F);
                    PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, hit, castId,
                            PhotonDamageResolver.D_ULTIMATE * 0.42F, cap, maxHits, true, false);
                }
            }

            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_TENRAI_WAVE, center.x, center.y, center.z,
                    center.x, apexY, center.z, (float) radius, 22, wave, seed), sl, center, 192.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.2F, 12), sl, center, 160.0);
            PikaAudio.playLaserImpact(sl, center, 4);
        }

        // Phase 5: Final Concentrated Convergence Cluster!
        if (t == B_FINAL_TICK) {
            data.setBPhase(3);
            int castId = data.getBCastId();
            double radius = PikaConfig.TENRAI_RADIUS.get();
            AABB finBox = new AABB(center, center).inflate(radius, 24.0, radius);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, finBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                if (Math.hypot(e.getX() - center.x, e.getZ() - center.z) > radius) continue;
                boolean central = Math.hypot(e.getX() - center.x, e.getZ() - center.z) <= 7.0;
                float cap = PhotonDamageResolver.D_ULTIMATE * (central ? 1.75F : 1.10F);
                PhotonDamageResolver.applyCappedSkillDamage(sl, player, data, e, castId,
                        PhotonDamageResolver.D_ULTIMATE * 0.65F, cap, PikaConfig.TENRAI_MAX_HITS_PER_ENTITY.get() + 1, true, false);
                Vec3 out = e.position().subtract(center);
                if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                e.setDeltaMovement(out.normalize().scale(2.2).add(0, 1.45, 0));
                e.hurtMarked = true;
            }

            spawnVisualLightDebris(sl, center, radius * 0.75, 28);
            if (PikaConfig.TENRAI_BLOCK_DESTRUCTION_ENABLED.get() && MaguConfig.isMapDestructionEnabled()) {
                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, center, 10.0, 3.0, 0.0F, 0.0F);
            }
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_TENRAI_FINAL, center.x, center.y + 0.3, center.z,
                    center.x, apexY, center.z, (float) radius, 34, 0, PikaConfig.ENABLE_AMBER_SAKUGA.get() ? 1 : 0), sl, center, 192.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 3.2F, 22), sl, center, 192.0);
            PikaAudio.playTenraiImpact(sl, center);
        }

        if (t >= B_END_TICK) {
            data.setBPhase(0);
            data.setBTicks(0);
            // Safely return caster near ground or let fallImmuneTicks cushion smooth landing
            player.setDeltaMovement(0, -0.35, 0);
            player.hurtMarked = true;
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // MAIN SERVER PLAYER TICK
    // =========================================================================
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.isSpectator() || !player.isAlive()) return;

        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            boolean dirty = false;

            if (data.getCdM1() > 0) { data.setCdM1(data.getCdM1() - 1); dirty = true; }
            if (data.getCdZ() > 0) { data.setCdZ(data.getCdZ() - 1); dirty = true; }
            if (data.getCdX() > 0) { data.setCdX(data.getCdX() - 1); dirty = true; }
            if (data.getCdC() > 0) { data.setCdC(data.getCdC() - 1); dirty = true; }
            if (data.getCdG() > 0) { data.setCdG(data.getCdG() - 1); dirty = true; }
            if (data.getCdV() > 0) { data.setCdV(data.getCdV() - 1); dirty = true; }
            if (data.getCdR() > 0) { data.setCdR(data.getCdR() - 1); dirty = true; }
            if (data.getCdF() > 0) { data.setCdF(data.getCdF() - 1); dirty = true; }
            if (data.getCdB() > 0) { data.setCdB(data.getCdB() - 1); dirty = true; }
            if (data.getCdSword() > 0) { data.setCdSword(data.getCdSword() - 1); dirty = true; }
            if (data.getCdReflex() > 0) { data.setCdReflex(data.getCdReflex() - 1); dirty = true; }
            if (data.getReflexFlashTicks() > 0) { data.setReflexFlashTicks(data.getReflexFlashTicks() - 1); dirty = true; }
            if (data.getUltLockoutTicks() > 0) { data.setUltLockoutTicks(data.getUltLockoutTicks() - 1); dirty = true; }
            if (data.getM1AnimTicks() > 0) { data.setM1AnimTicks(data.getM1AnimTicks() - 1); dirty = true; }
            if (data.getFallImmuneTicks() > 0) { data.setFallImmuneTicks(data.getFallImmuneTicks() - 1); }

            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            if (PhotonEnergyManager.tickRegen(player, data)) dirty = true;
            if (player.tickCount % 5 == 0 && LightMarkManager.tickAndPrune(player.serverLevel(), player, data)) dirty = true;

            // Tick [Z] 5-Stage Laser Charge with distinct sound cue ONLY when crossing stage boundary!
            if (data.getZState() == IPikaData.Z_CHARGING) {
                int zt = data.getZChargeTicks() + 1;
                data.setZChargeTicks(zt);
                dirty = true;
                int stage = getLaserStageForTicks(zt);
                if (stage > data.getZLastStageCued()) {
                    data.setZLastStageCued(stage);
                    PikaAudio.playChargeStage(player.serverLevel(), player.getEyePosition(), stage);
                    if (stage >= 4) {
                        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(),
                                stage == 5 ? 0.75F : 0.40F, 6), player.serverLevel(), player.position(), 32.0);
                    }
                }
                if (zt >= Z_MAX_CHARGE) {
                    releaseLaserCharge(player, data);
                }
            }

            tickLightSpeedKick(player, data);
            tickPhotonExecution(player, data);
            tickYasakani(player, data);
            tickLightClones(player, data);
            tickPhotonGlide(player, data);
            tickTenrai(player, data);

            boolean active = data.getZState() == IPikaData.Z_CHARGING || data.getXPhase() > 0 || data.getCPhase() > 0
                    || data.getVTicks() > 0 || data.getRTicks() > 0 || data.getRRecastTicks() > 0
                    || data.isGlideActive() || data.getBPhase() > 0;
            if (active || (dirty && player.tickCount % 2 == 0)) {
                PikaCapabilityEvents.syncToAll(player);
            }
        });
    }

    private static int hitCone(ServerLevel sl, ServerPlayer caster, IPikaData data, int castId,
                               Vec3 origin, Vec3 dir, double reach, double radius, float dmg, double kb, boolean pierce) {
        AABB box = new AABB(origin, origin.add(dir.scale(reach))).inflate(radius + 0.8);
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(caster, en))) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj >= -0.4 && proj <= reach + 0.5) {
                Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
                if (closest.distanceTo(e.position().add(0, e.getBbHeight() * 0.5, 0)) <= radius + e.getBbWidth() * 0.5) {
                    PhotonDamageResolver.applyCappedSkillDamage(sl, caster, data, e, castId, dmg, dmg * 1.15F, 1, pierce, false);
                    e.setDeltaMovement(dir.scale(kb).add(0, 0.22, 0));
                    e.hurtMarked = true;
                    count++;
                }
            }
        }
        return count;
    }

    private static void spawnVisualLightDebris(ServerLevel sl, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2.0 * i) / Math.max(1, count) + (sl.random.nextDouble() - 0.5) * 0.4;
            double r = 0.8 + sl.random.nextDouble() * radius;
            double wx = center.x + Math.cos(a) * r, wz = center.z + Math.sin(a) * r;
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(wx, center.y + 3.0, wz));
            BlockState st = sl.getBlockState(g);
            if (!st.blocksMotion()) st = Blocks.SANDSTONE.defaultBlockState();
            double spd = 0.25 + sl.random.nextDouble() * 0.45;
            double vy = 0.72 + sl.random.nextDouble() * 0.75;
            MaguFakeDebrisEntity.spawnDebris(sl, new Vec3(wx, g.getY() + 1.15, wz),
                    new Vec3(Math.cos(a) * spd, vy, Math.sin(a) * spd), st, 0.65F + sl.random.nextFloat() * 0.35F, 48 + sl.random.nextInt(18));
        }
    }
}
