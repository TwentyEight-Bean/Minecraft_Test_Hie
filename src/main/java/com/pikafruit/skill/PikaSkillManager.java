package com.pikafruit.skill;

import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguNetwork;
import com.magufruit.skill.MaguSkillManager;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.network.PikaInputC2S;
import com.pikafruit.registry.PikaItems;
import com.yonkofruits.core.YonkoCombatCore;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PIKA PIKA NO MI — RADIANT SOLAR OVERHAUL v7.2 (Admiral Kizaru):
 *  - [M1]: Light Combat / Ama no Murakumo 3-Hit Combo
 *  - [H] : Ama no Murakumo (NBT Stash/Restore an toan + RMB Thien Quang Kiem Tram)
 *  - [Z] : 5-Stage Overcharge Laser Finger (Nấc 5 Quá Tải nổ Vòm Cầu Vàng & bay 26 block!)
 *          + COMBO BI MAT [F] tren khong + giu [Z]: LASER HUY DIET XUYEN LUC DIA 36 BLOCK (dao ranh sau 2b + no sao '+' lan luot trai -> phai!)
 *  - [X] : Light-Speed Kick (+ Light Mark)
 *  - [C] : Dual-Mode:
 *          * 0 Mark: 6 Guong 8 Canh tren cao & xa -> laser bat zig-zag -> luot qua 6 diem -> sao '+' loe lan luot -> 6 vu no cau vang!
 *          * 1..3 Mark: Chuoi dich chuyen laser lien tuc A->B->C -> Da len troi -> Tele tren dau -> Ban laser ket lieu -> No chuoi sao '+'!
 *  - [G] : Solar Flash (chop loa + tu dong Mark 3 ke dich)
 *  - [V] : Yasakani no Magatama (32 tia laser no cau vang "chiu!" + dao ho + block bay)
 *  - [R] : 4 Phan Than Anh Sang (8s) + Recast [R] hoi tu no cau vang + ho sau!
 *  - [F] : Dich Chuyen Anh Sang 5 Stack (bam la tele 15b theo huong nhin + 2.5s lo lung giua troi!)
 *  - [B] : TENRAI – THOUSAND LIGHT SPEARS (Can 100% Solar Radiance, 30 cong canh Gilgamesh, 5.0s tu luc, 3 dot xuyen dia hinh + Ho Khong Lo!)
 */
public final class PikaSkillManager {
    // Cooldowns (ticks)
    public static final int CD_M1 = 8;
    public static final int CD_Z = 90;           // 4.5s
    public static final int CD_Z_SWEEP = 280;    // 14.0s for 36-block Continental Sweep!
    public static final int CD_X = 150;          // 7.5s
    public static final int CD_C = 220;          // 11.0s
    public static final int CD_G = 240;          // 12.0s
    public static final int CD_V = 280;          // 14.0s
    public static final int CD_R = 800;          // 40.0s (Light Clones — Mana + CD, khong ton Solar Radiance!)
    public static final int CD_F_STEP = 5;       // 0.25s micro-CD giua cac stack [F]
    public static final int F_STACK_RECHARGE = 70; // 3.5s hoi 1 stack [F] (toi da 5 stack!)
    public static final int F_AIR_HOVER_DURATION = 55; // 2.75s lo lung giua troi sau moi cu tele [F]!
    public static final int CD_B = 1800;         // 90.0s (TENRAI Ultimate!)
    public static final int CD_SWORD = 200;      // 10.0s
    public static final int CD_REFLEX = 120;     // 6.0s

    // [Z] 5-Stage Overcharge Timings (0.0 -> 3.0s)
    public static final int Z_STAGE2_TICK = 8;   // 0.40s
    public static final int Z_STAGE3_TICK = 18;  // 0.90s
    public static final int Z_STAGE4_TICK = 30;  // 1.50s
    public static final int Z_STAGE5_TICK = 44;  // 2.20s -> OVERLOAD!
    public static final int Z_MAX_CHARGE  = 60;  // 3.00s auto-release!
    public static final int SWEEP_DURATION = 22; // 1.1s horizontal 36-block continental laser sweep!

    public static final int X_WINDUP_TICKS = 7;
    public static final int X_END_TICKS = 14;
    public static final int G_WINDUP_TICKS = 8;
    public static final int G_END_TICKS = 14;
    public static final int V_HOVER_START = 8;
    public static final int V_END_TICKS = 40;
    public static final int R_DURATION_TICKS = 160; // 8.0s
    public static final int R_RECAST_DURATION = 16;

    // [B] TENRAI Exact 5.0-Second Charge Timeline!
    public static final int B_CHARGE_TICKS = 100; // Exact 5.00 seconds!
    public static final int B_WAVE1_TICK = 102;
    public static final int B_WAVE2_TICK = 112;
    public static final int B_WAVE3_TICK = 122;
    public static final int B_FINAL_TICK = 136;
    public static final int B_END_TICK   = 150;

    private static final double GOLDEN_ANGLE = 2.399963229728653;

    // Scheduled Sequential Pre-Flash '+' -> Blazing Solar Dome Detonations (for [F+Z] Sweep, [C] 6-Mirror & A-B-C!)
    private static final class PendingDetonation {
        final Vec3 pos;
        final float domeRadius;
        final float damage;
        final double craterR;
        final double craterD;
        final int debrisCount;
        final boolean armorPierce;
        int delayTicks;
        boolean starFlashed = false;

        PendingDetonation(Vec3 pos, float domeRadius, float damage, double craterR, double craterD,
                          int debrisCount, boolean armorPierce, int delayTicks) {
            this.pos = pos; this.domeRadius = domeRadius; this.damage = damage;
            this.craterR = craterR; this.craterD = craterD;
            this.debrisCount = debrisCount; this.armorPierce = armorPierce;
            this.delayTicks = Math.max(0, delayTicks);
        }
    }

    private static final Map<UUID, List<PendingDetonation>> PENDING_DETONATIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, List<Vec3>> C_STOP_POINTS = new ConcurrentHashMap<>();

    private PikaSkillManager() {}

    public static void clearPlayerRuntime(UUID uuid) {
        PENDING_DETONATIONS.remove(uuid);
        C_STOP_POINTS.remove(uuid);
    }

    public static int getLaserStageForTicks(int t) {
        if (t >= Z_STAGE5_TICK) return 5;
        if (t >= Z_STAGE4_TICK) return 4;
        if (t >= Z_STAGE3_TICK) return 3;
        if (t >= Z_STAGE2_TICK) return 2;
        return 1;
    }

    public static int scaledCooldown(int base) {
        return Math.max(6, (int) Math.round(base * MaguConfig.COOLDOWN_MULTIPLIER.get()));
    }

    public static float getDamageMultiplier(ServerPlayer player) {
        return MaguConfig.DAMAGE_MULTIPLIER.get().floatValue();
    }

    public static void addSolarRadiance(ServerPlayer player, float amount) {
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
            if (!d.hasFruit() || d.getBPhase() > 0) return;
            float mult = MaguConfig.HEAT_GAIN_MULTIPLIER.get().floatValue();
            d.setSolarRadiance(d.getSolarRadiance() + amount * mult);
            d.setCombatIdleTicks(0);
        });
    }

    public static void applyPikaDamage(ServerLevel sl, ServerPlayer caster, LivingEntity target, float baseDmg, boolean armorPierce) {
        if (!MaguSkillManager.isEnemyTarget(caster, target)) return;
        float total = baseDmg * getDamageMultiplier(caster);
        if (armorPierce) {
            float pierce = total * 0.45F;
            float normal = total - pierce;
            target.invulnerableTime = 0;
            YonkoCombatCore.dealSkillPlayerDamage(sl, caster, target, normal);
            if (target.isAlive() && pierce > 0.1F) {
                target.invulnerableTime = 0;
                target.hurt(sl.damageSources().indirectMagic(caster, caster), pierce);
            }
        } else {
            target.invulnerableTime = 0;
            YonkoCombatCore.dealSkillPlayerDamage(sl, caster, target, total);
        }
    }

    /** Dang ky 1 diem no theo chuoi (Loe sao '+' truoc 6 ticks + SFX "chiu!" -> No Cau Vang + Ho + Block Bay!). */
    private static void queueSequentialDetonation(ServerPlayer player, Vec3 pos, float domeRadius, float damage,
                                                  double craterR, double craterD, int debrisCount, boolean armorPierce, int delayTicks) {
        PENDING_DETONATIONS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>())
                .add(new PendingDetonation(pos, domeRadius, damage, craterR, craterD, debrisCount, armorPierce, delayTicks));
    }

    private static void tickPendingDetonations(ServerPlayer player) {
        List<PendingDetonation> list = PENDING_DETONATIONS.get(player.getUUID());
        if (list == null || list.isEmpty()) return;
        ServerLevel sl = player.serverLevel();
        Iterator<PendingDetonation> it = list.iterator();
        while (it.hasNext()) {
            PendingDetonation pd = it.next();
            if (pd.delayTicks > 0) {
                pd.delayTicks--;
                continue;
            }
            if (!pd.starFlashed) {
                // Phase 1: LOE SAO 4 CANH '+' + SFX "CHIU!" (truoc khi no dung 6 ticks = 0.30s!)
                pd.starFlashed = true;
                pd.delayTicks = 5; // Exact tick-6 sync with 20% of 30-tick FX_STAR_DOME_BLAST!
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST,
                        pd.pos.x, pd.pos.y, pd.pos.z, pd.domeRadius, 30), sl, pd.pos, 176.0);
                sl.playSound(null, pd.pos.x, pd.pos.y, pd.pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 1.85F);
                sl.playSound(null, pd.pos.x, pd.pos.y, pd.pos.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 1.75F);
                continue;
            }
            // Phase 2: PHAT NO CAU VANG + DAO HO DIA HINH + BLOCK BAY LEN TROI!
            if (pd.craterR > 0.5 && MaguConfig.isMapDestructionEnabled()) {
                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, pd.pos, pd.craterR, pd.craterD, 0.0F, 0.0F);
            }
            if (pd.debrisCount > 0) {
                MaguSkillManager.launchFlyingTerrainBlocks(sl, pd.pos, Math.max(3.0, pd.domeRadius * 0.65), pd.debrisCount, 0.88, 1.88);
            }
            double launchUp = 1.22 + Math.min(0.62, pd.domeRadius * 0.052);
            int hits = blastSolarSphere(sl, player, pd.pos, pd.domeRadius * 0.92, pd.damage, 1.42, launchUp, pd.armorPierce);
            if (hits > 0) addSolarRadiance(player, 4.5F);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, pd.pos.x, pd.pos.y, pd.pos.z,
                    Math.min(2.6F, 0.85F + pd.domeRadius * 0.14F), 10), sl, pd.pos, 112.0);
            sl.playSound(null, pd.pos.x, pd.pos.y, pd.pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2F, 0.85F);
            sl.playSound(null, pd.pos.x, pd.pos.y, pd.pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4F, 1.25F);
            it.remove();
        }
    }

    // =========================================================================
    // INPUT DISPATCH
    // =========================================================================
    public static void handleInput(ServerPlayer player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;

            if (action == PikaInputC2S.ACTION_SUMMON_SWORD) {
                toggleSummonAmaNoMurakumo(player);
                return;
            }
            if (action == PikaInputC2S.ACTION_MANUAL_LOCK) {
                triggerManualLock(player, data);
                PikaCapabilityEvents.syncToAll(player);
                return;
            }
            if (data.isInvulnerableCast() && action != PikaInputC2S.ACTION_R_PRESS) return;

            switch (action) {
                case PikaInputC2S.ACTION_M1 -> triggerM1(player, data);
                case PikaInputC2S.ACTION_Z_PRESS -> startChargeZ(player, data);
                case PikaInputC2S.ACTION_Z_RELEASE -> releaseChargeZ(player, data);
                case PikaInputC2S.ACTION_X_PRESS -> startLightSpeedKick(player, data);
                case PikaInputC2S.ACTION_C_PRESS -> startYataOrMarkedExecution(player, data);
                case PikaInputC2S.ACTION_G_PRESS -> startSolarFlash(player, data);
                case PikaInputC2S.ACTION_V_PRESS -> startYasakani(player, data);
                case PikaInputC2S.ACTION_R_PRESS -> triggerOrRecastLightClones(player, data);
                case PikaInputC2S.ACTION_F_PRESS -> triggerLightStepTeleport(player, data);
                case PikaInputC2S.ACTION_B_PRESS -> startTenrai(player, data);
                default -> {}
            }
            PikaCapabilityEvents.syncToAll(player);
        });
    }

    private static void triggerManualLock(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        LivingEntity locked = PikaLightMarkManager.tryManualLock(sl, player, data);
        if (locked != null) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.75F);
            player.displayClientMessage(Component.literal("[Light Mark " + data.getMarkCount() + "/3] Da khoa: " + locked.getDisplayName().getString())
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            player.displayClientMessage(Component.literal("[Light Mark] Khong co muc tieu hop le duoi tam ngam (<= 34b).").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // =========================================================================
    // [H] AMA NO MURAKUMO — SAFE NBT STASH / RESTORE + RMB THIEN QUANG KIEM TRAM
    // =========================================================================
    private static void syncInventoryNow(ServerPlayer player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) player.containerMenu.broadcastChanges();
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
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 20, 0.4, 0.4, 0.4, 0.06);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.55F);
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

        Vec3 p = player.position().add(0, 1.1, 0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, p.x, p.y, p.z, 3.2F, 10), sl, p, 64.0);
        sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 24, 0.45, 0.5, 0.45, 0.08);
        sl.playSound(null, p.x, p.y, p.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1F, 1.65F);
        sl.playSound(null, p.x, p.y, p.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.55F);
        String msg = stashedName.isEmpty()
                ? "[Pika] Da trieu hoi Ama no Murakumo! (Chuot Phai: Thien Quang Kiem Tram)"
                : "[Pika] Da trieu hoi Ama no Murakumo! (Da cat giu " + stashedName + " — bam [H] lay lai)";
        player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
    }

    public static boolean triggerMurakumoSolarSlash(ServerPlayer player, IPikaData data) {
        if (data.getCdSword() > 0 || !YonkoCombatCore.tryStartSkill(player, 110.0F)) return false;
        ServerLevel sl = player.serverLevel();
        data.setCdSword(scaledCooldown(CD_SWORD));
        data.setM1AnimTicks(10);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = eye.add(look.scale(1.1)).add(0, -0.1, 0);
        Vec3 end = resolveLaserEnd(sl, player, start, look, 26.0);

        int hits = hitCone(sl, player, eye, look, 9.5, 3.6, 15.0F, 1.05, true);
        hits += hitBeamEntities(sl, player, start, end, 1.25F, 15.5F, 0.85, true);
        if (hits > 0) addSolarRadiance(player, 12.0F);

        Vec3 arcPos = eye.add(look.scale(3.0)).add(0, -0.1, 0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SWORD_ARC, arcPos.x, arcPos.y, arcPos.z,
                arcPos.x, arcPos.y, arcPos.z, 6.2F, 12, player.getYRot(), 2), sl, arcPos, 96.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, start.x, start.y, start.z,
                end.x, end.y, end.z, 0.56F, 14, player.getYRot(), 1), sl, start, 128.0);
        queueSequentialDetonation(player, end, 5.2F, 12.0F, 3.6, 1.8, 10, true, 0);

        sl.playSound(null, arcPos.x, arcPos.y, arcPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.8F, 1.15F);
        sl.playSound(null, start.x, start.y, start.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6F, 1.35F);
        return true;
    }

    // =========================================================================
    // [M1] LIGHT COMBAT (Bare-hand sparkling sparks / Ama no Murakumo 3-Hit Combo)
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

        double reach = sword ? (step == 2 ? 6.2 : 5.5) : (step == 2 ? 4.8 : 4.2);
        float dmg = sword ? (step == 2 ? 11.8F : 8.6F) : (step == 2 ? 8.8F : 6.2F);
        int hits = hitCone(sl, player, eye, look, reach, sword ? 2.7 : 2.0, dmg, step == 2 ? 0.92 : 0.44, sword && step == 2);
        if (hits > 0) addSolarRadiance(player, step == 2 ? 7.5F : 4.5F);

        Vec3 fxPos = eye.add(look.scale(sword ? 2.8 : 2.0)).add(0, -0.15, 0);
        if (sword) {
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SWORD_ARC, fxPos.x, fxPos.y, fxPos.z,
                    fxPos.x, fxPos.y, fxPos.z, step == 2 ? 5.2F : 4.0F, 10, player.getYRot() + (step == 0 ? -24F : (step == 1 ? 24F : 0F)), step), sl, fxPos, 64.0);
            sl.playSound(null, fxPos.x, fxPos.y, fxPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.35F, step == 2 ? 1.0F : 1.32F);
            sl.playSound(null, fxPos.x, fxPos.y, fxPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.55F);
        } else {
            sl.sendParticles(ParticleTypes.END_ROD, fxPos.x, fxPos.y, fxPos.z, step == 2 ? 8 : 5, 0.26, 0.22, 0.26, 0.05);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, fxPos.x, fxPos.y, fxPos.z, 5, 0.22, 0.18, 0.22, 0.04);
            sl.playSound(null, fxPos.x, fxPos.y, fxPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75F, 1.75F);
        }

        data.setM1Combo((step + 1) % 3);
        data.setCdM1(step == 2 ? CD_M1 + 5 : CD_M1);
        data.setM1AnimTicks(9);
        data.setM1ResetTicks(48);
    }

    // =========================================================================
    // 1. [Z] 5-STAGE OVERCHARGE LASER FINGER + COMBO [F] AIRBORNE + HOLD [Z] = 36-BLOCK CONTINENTAL SWEEP!
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IPikaData data) {
        if (data.getCdZ() > 0 || data.isChargingZ() || data.getSweepTicks() > 0) return;
        if (!YonkoCombatCore.tryStartSkill(player, YonkoCombatCore.COST_SLOT_1_Z)) return;

        data.setChargingZ(true);
        data.setZChargeTicks(1);
        data.setZLastStageCued(1);
        player.serverLevel().playSound(null, player.getX(), player.getY() + 1.4, player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25F, 1.05F);
    }

    private static void releaseChargeZ(ServerPlayer player, IPikaData data) {
        if (!data.isChargingZ()) return;
        int held = data.getZChargeTicks();
        data.setChargingZ(false);
        data.setZChargeTicks(0);
        data.setZLastStageCued(0);

        ServerLevel sl = player.serverLevel();

        // COMBO [F] TREN KHONG + DE [Z] >= 0.40s -> LASER HUY DIET XUYEN LUC DIA QUET NGANG 36 BLOCK!
        boolean airborneAfterF = (data.getFAirHoverTicks() > 0 && !isStandingOnSolidGround(sl, player));
        if (airborneAfterF && held >= Z_STAGE2_TICK) {
            startContinentalSweepLaser(player, data);
            return;
        }

        int stage = getLaserStageForTicks(held);
        data.setZRecoilTicks(8 + stage);
        data.setCdZ(scaledCooldown(CD_Z + (stage - 1) * 16));
        YonkoCombatCore.applyPostCastGcd(player);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition().add(look.scale(0.95)).add(0, -0.08, 0);
        double range = 42.0 + stage * 6.0;
        Vec3 end = resolveLaserEnd(sl, player, start, look, range);

        float[] stageBeamDmg = {10.5F, 15.0F, 20.0F, 26.0F, 34.0F};
        float[] stageRadius  = {0.28F, 0.44F, 0.64F, 0.90F, 1.32F};
        float[] stageDomeR   = {3.0F,  4.4F,  6.2F,  8.6F,  12.2F};

        int hits = hitBeamEntities(sl, player, start, end, 0.55F + stage * 0.25F, stageBeamDmg[stage - 1], 0.55 + stage * 0.25, stage >= 3);
        if (hits > 0) addSolarRadiance(player, 6.0F + stage * 3.0F);

        // Moi cap trung dich/mat dat deu phat no cau vang + hieu ung "chiu!" (Cap 4-5 dao ho & bay block cuc manh!)
        double craterR = stage >= 5 ? 8.5 : (stage == 4 ? 5.5 : (stage == 3 ? 3.2 : 0.0));
        double craterD = stage >= 5 ? 3.6 : (stage == 4 ? 2.2 : (stage == 3 ? 1.4 : 0.0));
        int debris = stage >= 5 ? 26 : (stage == 4 ? 14 : (stage == 3 ? 6 : 0));

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, start.x, start.y, start.z,
                end.x, end.y, end.z, stageRadius[stage - 1], 10 + stage * 3, player.getYRot(), stage >= 4 ? 2 : (stage >= 2 ? 1 : 0)), sl, start, 176.0);
        // Phat no Star '+' -> Solar Dome ngay tai diem cham (crisp "chiu!" SFX!)
        queueSequentialDetonation(player, end, stageDomeR[stage - 1], stageBeamDmg[stage - 1] * 0.78F, craterR, craterD, debris, stage >= 4, 0);

        if (stage == 5) {
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SAKUGA_SHORT, end.x, end.y, end.z, 1.0F, 7), sl, end, 112.0);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.8F, 0.95F);
        }
        sl.playSound(null, start.x, start.y, start.z, stage >= 3 ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.3F + stage * 0.35F, 1.65F - stage * 0.12F);
    }

    /**
     * COMBO [F] TREN KHONG + GIU [Z] — CONTINENTAL SWEEP LASER (36 BLOCK NGANG, DAO RANH SAU 2b + NO SAO '+' TRAI -> PHAI!):
     */
    private static void startContinentalSweepLaser(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 32.0);
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(aim.x, aim.y + 4.0, aim.z));
        Vec3 center = new Vec3(aim.x, g.getY() + 1.0, aim.z);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();
        Vec3 right = horiz.cross(new Vec3(0, 1, 0)).normalize();

        data.setCdZ(scaledCooldown(CD_Z_SWEEP));
        data.setSweepTicks(1);
        data.setSweepOrigin(center.x, center.y, center.z, right.x, right.z);
        data.setFAirHoverTicks(SWEEP_DURATION + 18);
        data.setFallImmuneTicks(160);

        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.8F, 1.35F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.6F, 0.95F);
        player.displayClientMessage(Component.literal("[COMBO F+Z] LASER HUY DIET XUYEN LUC DIA (36 BLOCK)!").withStyle(ChatFormatting.GOLD), true);
    }

    private static void tickContinentalSweep(ServerPlayer player, IPikaData data) {
        int st = data.getSweepTicks();
        if (st <= 0) return;
        ServerLevel sl = player.serverLevel();
        st++;
        data.setSweepTicks(st);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(120);

        // Giu lo lung tren khong trong luc quet tia laser ngang 36 block!
        Vec3 vel = player.getDeltaMovement();
        player.setDeltaMovement(vel.x * 0.25, 0.025, vel.z * 0.25);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, vel.x * 0.25, 0.025, vel.z * 0.25, 1.0F, 1), player);

        Vec3 center = new Vec3(data.getSweepX(), data.getSweepY(), data.getSweepZ());
        Vec3 right = new Vec3(data.getSweepRightX(), 0, data.getSweepRightZ()).normalize();

        // Quet 9 diem tu TRAI (-18b) -> PHAI (+18b) = tong 36 block trong ticks 2..18 (moi 2 ticks 1 doan 4.5b)!
        if (st >= 2 && st <= 18 && st % 2 == 0) {
            int idx = (st - 2) / 2; // 0..8
            double offset = -18.0 + idx * 4.5; // -18.0 .. +18.0 (36 blocks!)
            Vec3 rawPt = center.add(right.scale(offset));
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(rawPt.x, rawPt.y + 6.0, rawPt.z));
            Vec3 groundPt = new Vec3(rawPt.x, g.getY() + 1.0, rawPt.z);

            Vec3 handStart = player.getEyePosition().add(player.getLookAngle().scale(1.1)).add(0, -0.1, 0);
            // Tia laser khong lo quet xuong mat dat + dao ranh sau 2 block ngay lap tuc!
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, handStart.x, handStart.y, handStart.z,
                    groundPt.x, groundPt.y, groundPt.z, 1.15F, 12, player.getYRot(), 2), sl, groundPt, 176.0);
            if (MaguConfig.isMapDestructionEnabled()) {
                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, groundPt, 3.2, 2.1, 0.0F, 0.0F);
            }
            MaguSkillManager.launchFlyingTerrainBlocks(sl, groundPt, 3.2, 4, 0.58, 1.15);
            hitBeamEntities(sl, player, handStart, groundPt, 2.0F, 16.0F, 0.65, true);

            // Xep hang PHAT NO TU TRAI SANG PHAI (sau khi quet xong tai tick 20 -> cach nhau 3 ticks 1 diem: loe sao '+' -> no cau vang!)
            int delayAfterSweep = (20 - st) + idx * 3;
            queueSequentialDetonation(player, groundPt.add(0, 0.4, 0), 7.2F, 22.0F, 4.4, 2.2, 5, true, delayAfterSweep);

            if (idx % 2 == 0) {
                sl.playSound(null, groundPt.x, groundPt.y, groundPt.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.8F, 1.20F + idx * 0.06F);
            }
        }

        if (st == 20) {
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SAKUGA_SHORT, center.x, center.y, center.z, 1.0F, 7), sl, center, 144.0);
            addSolarRadiance(player, 24.0F);
        }

        if (st >= SWEEP_DURATION) {
            data.setSweepTicks(0);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 2. [X] LIGHT-SPEED KICK (+ Light Mark + Golden Dome Blast!)
    // =========================================================================
    private static void startLightSpeedKick(ServerPlayer player, IPikaData data) {
        if (data.getCdX() > 0 || data.getXPhase() > 0 || !YonkoCombatCore.tryStartSkill(player, YonkoCombatCore.COST_SLOT_2_X)) return;

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        data.setCdX(scaledCooldown(CD_X));
        data.setXPhase(1);
        data.setXTicks(1);
        data.setXDir(horiz.x, horiz.z);
        data.setFallImmuneTicks(80);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6F, 1.50F);
    }

    private static void tickLightSpeedKick(ServerPlayer player, IPikaData data) {
        int phase = data.getXPhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getXTicks() + 1;
        data.setXTicks(t);

        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 2, false, false));
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.35, player.getZ(), 6, 0.45, 0.25, 0.45, 0.05);
            if (t >= X_WINDUP_TICKS) {
                data.setXPhase(2);
                Vec3 origin = player.position();
                Vec3 dir = new Vec3(data.getXDirX(), 0, data.getXDirZ()).normalize();

                AABB scan = new AABB(origin, origin.add(dir.scale(18.0))).inflate(3.2);
                LivingEntity target = sl.getEntitiesOfClass(LivingEntity.class, scan,
                                e -> MaguSkillManager.isEnemyTarget(player, e)
                                        && e.position().subtract(origin).normalize().dot(dir) > 0.50)
                        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);

                Vec3 dest = (target != null)
                        ? findSafeNear(sl, player, target.position(), dir.scale(-1.5))
                        : findSafeAlong(sl, player, origin, origin.add(dir.scale(14.0)), 14.0);

                if (dest != null) {
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z,
                            origin.x, origin.y, origin.z, 2.6F, 10, player.getYRot(), 1), sl, origin, 96.0);
                    teleportClean(sl, player, dest);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, origin.x, origin.y + 0.9, origin.z,
                            dest.x, dest.y + 0.9, dest.z, 0.48F, 14, player.getYRot(), 1), sl, dest, 128.0);
                }

                Vec3 impact = player.position().add(dir.scale(2.1)).add(0, 0.9, 0);
                AABB hitBox = new AABB(impact, impact).inflate(4.4);
                int hits = 0;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hitBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                    applyPikaDamage(sl, player, e, 19.5F, true);
                    PikaLightMarkManager.applyMark(sl, player, e, data);
                    e.setDeltaMovement(dir.scale(2.35).add(0, 1.28, 0));
                    e.hurtMarked = true;
                    hits++;
                }
                if (hits > 0) addSolarRadiance(player, 14.0F);
                queueSequentialDetonation(player, impact, 5.8F, 8.0F, 3.8, 1.8, 10, true, 0);

                sl.playSound(null, impact.x, impact.y, impact.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5F, 1.65F);
                sl.playSound(null, impact.x, impact.y, impact.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 1.15F);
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
    // 3. [C] DUAL-MODE: HIGH-ALTITUDE 6-MIRROR YATA NO KAGAMI OR MARK-3 (A->B->C->AIR KICK->AERIAL LASER)!
    //    Both modes leave continuous golden laser path + sequential '+' star-flash -> blazing Solar Domes!
    // =========================================================================
    private static void startYataOrMarkedExecution(ServerPlayer player, IPikaData data) {
        if (data.getCdC() > 0 || data.getCPhase() > 0 || !YonkoCombatCore.tryStartSkill(player, YonkoCombatCore.COST_SLOT_3_C)) return;

        ServerLevel sl = player.serverLevel();
        List<LivingEntity> marked = PikaLightMarkManager.consumeOrderedMarks(sl, player, data);
        data.setCdC(scaledCooldown(CD_C));
        data.setFallImmuneTicks(140);

        if (!marked.isEmpty()) {
            // MODE B (cMode = 2): CHUOI HANH QUYET A -> B -> C -> DA LEN TROI -> TELE TREN DAU -> LASER KET LIEU!
            data.setCMode(2);
            data.setCPhase(1);
            data.setCTicks(0);
            data.setCTargetCount(marked.size());
            data.setCTargetIds(
                    marked.get(0).getId(),
                    marked.size() >= 2 ? marked.get(1).getId() : -1,
                    marked.size() >= 3 ? marked.get(2).getId() : -1
            );
            C_STOP_POINTS.put(player.getUUID(), new ArrayList<>());
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.8F, 1.60F);
            return;
        }

        // MODE A (cMode = 1): 6 GUONG 8 CANH TREN CAO & XA (huy hoang, kho doan!) -> LUOT LASER -> NO CHUOI 6 CAU VANG!
        data.setCMode(1);
        data.setCPhase(1);
        data.setCTicks(0);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 rawR = look.cross(new Vec3(0, 1, 0));
        Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
        Vec3 endRaw = resolveLaserEnd(sl, player, eye, look, 34.0);

        // 6 Guong dat CAO (+6..+15b) & XA rong 2 ben khong trung!
        double[] fracs   = {0.16, 0.34, 0.52, 0.70, 0.86, 1.00};
        double[] latOffs = { 6.5, -7.8,  8.5, -6.8,  5.8,  0.0};
        double[] altOffs = { 8.0, 14.5, 19.5, 16.0, 11.5,  7.0};

        List<Vec3> mirrors = new ArrayList<>();
        Vec3 prevPt = eye;
        for (int i = 0; i < 6; i++) {
            Vec3 mp = eye.lerp(endRaw, fracs[i]).add(right.scale(latOffs[i])).add(0, altOffs[i], 0);
            mirrors.add(mp);
            // Mo 6 guong bat giac khong lo tren cao!
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_OCT_MIRROR, mp.x, mp.y, mp.z,
                    mp.x, mp.y, mp.z, 3.2F + (i == 5 ? 0.8F : 0.0F), 32, player.getYRot() + (i % 2 == 0 ? 35F : -35F), 0), sl, mp, 160.0);
            // Ve duong tia laser noi lien tuc qua ca 6 guong!
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, prevPt.x, prevPt.y, prevPt.z,
                    mp.x, mp.y, mp.z, 0.38F, 26, 0, 1), sl, prevPt, 160.0);
            prevPt = mp;
        }
        C_STOP_POINTS.put(player.getUUID(), mirrors);
        sl.playSound(null, eye.x, eye.y, eye.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.2F, 1.55F);
        sl.playSound(null, eye.x, eye.y, eye.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.8F, 1.65F);
    }

    private static void tickYataOrMarkedExecution(ServerPlayer player, IPikaData data) {
        int phase = data.getCPhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getCTicks() + 1;
        data.setCTicks(t);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(120);

        // --- MODE A: 6-MIRROR HIGH-ALTITUDE YATA NO KAGAMI ---
        if (data.getCMode() == 1) {
            List<Vec3> mirrors = C_STOP_POINTS.get(player.getUUID());
            if (mirrors == null || mirrors.size() < 6) {
                data.setCPhase(0); data.setCTicks(0); data.setCMode(0);
                return;
            }
            if (phase == 1) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 3, false, false));
                if (t >= 10) {
                    data.setCPhase(2);
                    data.setCTicks(0);
                }
                return;
            }
            // Phase 2: Giu lo lung khong roi giua cac guong (t=2,4,6,8,10) & zip qua 6 guong vao t=1,3,5,7,9,11!
            if (phase == 2 && t < 11 && t % 2 == 0) {
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;
                MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, 0.0, 0.0, 0.0, 1.0F, 1), player);
            }
            if (phase == 2 && t <= 12 && t % 2 == 1) {
                int idx = (t - 1) / 2; // 0..5
                Vec3 from = player.position().add(0, 1.0, 0);
                Vec3 mp = mirrors.get(idx);
                if (idx < 5) {
                    if (isSafePos(sl, player, mp)) teleportClean(sl, player, mp);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, mp.x, mp.y - 0.8, mp.z,
                            mp.x, mp.y - 0.8, mp.z, 2.4F, 14, player.getYRot(), 1), sl, mp, 144.0);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                            mp.x, mp.y, mp.z, 0.52F, 18, 0, 1), sl, mp, 160.0);
                    sl.playSound(null, mp.x, mp.y, mp.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.3F, 1.55F + idx * 0.08F);
                } else {
                    // Guong 6 -> Dap got thang xuong mat dat ben duoi!
                    BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(mp.x, mp.y, mp.z));
                    Vec3 land = findSafeNear(sl, player, new Vec3(mp.x, g.getY() + 1.0, mp.z), Vec3.ZERO);
                    if (land != null) teleportClean(sl, player, land);
                    Vec3 slamPt = player.position();
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                            slamPt.x, slamPt.y + 0.2, slamPt.z, 0.85F, 18, 0, 2), sl, slamPt, 160.0);
                    sl.playSound(null, slamPt.x, slamPt.y, slamPt.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.4F, 1.05F);

                    // Sau khi ket thuc animation -> 5 Guong tren cao ban tia laser xuong mat dat -> LAN LUOT LOE SAO '+' & NO CAU VANG!
                    for (int k = 0; k < 5; k++) {
                        Vec3 mPos = mirrors.get(k);
                        BlockPos mg = MaguSkillManager.findGround(sl, BlockPos.containing(mPos.x, mPos.y, mPos.z));
                        Vec3 blastPos = new Vec3(mPos.x, mg.getY() + 1.1, mPos.z);
                        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, mPos.x, mPos.y, mPos.z,
                                blastPos.x, blastPos.y, blastPos.z, 0.42F, 18 + k * 3, 0, 1), sl, mPos, 160.0);
                        queueSequentialDetonation(player, blastPos, 4.8F, 11.0F, 3.0, 1.5, 4, true, 2 + k * 3);
                    }
                    queueSequentialDetonation(player, slamPt.add(0, 0.5, 0), 8.2F, 22.0F, 5.5, 2.4, 14, true, 18);
                    addSolarRadiance(player, 18.0F);
                }
            }
            if (phase == 2 && t >= 15) {
                C_STOP_POINTS.remove(player.getUUID());
                data.setCPhase(0); data.setCTicks(0); data.setCMode(0);
                YonkoCombatCore.applyPostCastGcd(player);
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- MODE B: MARK-3 A -> B -> C -> AIR KICK -> AERIAL LASER -> SEQUENTIAL STAR-FLASH DETONATIONS! ---
        int[] targetIds = {data.getCTargetId0(), data.getCTargetId1(), data.getCTargetId2()};
        int count = data.getCTargetCount();
        List<Vec3> stops = C_STOP_POINTS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());

        if (phase == 1) {
            if (t == 1 || t == 6 || t == 11) {
                int idx = (t - 1) / 5;
                if (idx < count) {
                    Entity raw = sl.getEntity(targetIds[idx]);
                    if (raw instanceof LivingEntity target && target.isAlive() && target.level() == sl
                            && target.distanceTo(player) <= 46.0 && MaguSkillManager.isEnemyTarget(player, target)) {
                        Vec3 from = player.position().add(0, 1.0, 0);
                        Vec3 dirTo = target.position().subtract(player.position());
                        Vec3 horiz = new Vec3(dirTo.x, 0, dirTo.z);
                        horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
                        Vec3 strikePos = findSafeNear(sl, player, target.position(), horiz.scale(-1.5));
                        if (strikePos != null) {
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, player.getX(), player.getY(), player.getZ(),
                                    player.getX(), player.getY(), player.getZ(), 2.6F, 16, player.getYRot(), 1), sl, from, 112.0);
                            teleportFacing(sl, player, strikePos, target.position().add(0, 1.0, 0));
                            Vec3 to = strikePos.add(0, 1.0, 0);
                            // Vet Laser Vang chieu lien tuc theo huong di chuyen A -> B -> C!
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                                    to.x, to.y, to.z, 0.56F, 24, 0, 2), sl, to, 144.0);
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, target.getX(), target.getY() + 1.0, target.getZ(),
                                    4.0F, 14), sl, to, 112.0);
                            applyPikaDamage(sl, player, target, 17.5F, true);
                            // Luu A va B de no chuoi (C se no chinh bang cu Laser Ket Lieu de khong trung 2 vu no chong nhau!)
                            if (idx < count - 1) stops.add(target.position().add(0, 1.0, 0));
                            sl.playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5F, 1.60F + idx * 0.12F);
                            sl.playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.75F);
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

        // Phase 2: Da muc tieu cuoi len troi -> Tele len tren no -> Ban phat Laser ket lieu -> No chuoi sao '+' A -> B -> C -> Final!
        int finalIdx = Math.max(0, count - 1);
        Entity rawFinal = sl.getEntity(targetIds[finalIdx]);
        LivingEntity finalTgt = (rawFinal instanceof LivingEntity le && le.isAlive() && le.level() == sl) ? le : null;

        if (t == 3 && finalTgt != null) {
            applyPikaDamage(sl, player, finalTgt, 12.0F, true);
            finalTgt.setDeltaMovement(0, 1.78, 0);
            finalTgt.hurtMarked = true;
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, finalTgt.getX(), finalTgt.getY() + 0.5, finalTgt.getZ(), 4.5F, 12), sl, finalTgt.position(), 112.0);
            sl.playSound(null, finalTgt.getX(), finalTgt.getY(), finalTgt.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.8F, 1.35F);
        } else if (t == 8) {
            Vec3 tgtCenter = (finalTgt != null) ? finalTgt.position() : player.position().add(player.getLookAngle().scale(3.0));
            Vec3 aerial = findSafeAerialAbove(sl, player, tgtCenter, 8.5, 14.5);
            Vec3 from = player.position().add(0, 1.0, 0);
            if (aerial != null) {
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, player.getX(), player.getY(), player.getZ(),
                        player.getX(), player.getY(), player.getZ(), 2.6F, 14, player.getYRot(), 1), sl, from, 112.0);
                teleportFacing(sl, player, aerial, tgtCenter);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                        aerial.x, aerial.y + 0.8, aerial.z, 0.48F, 18, 0, 2), sl, aerial, 144.0);
                sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5F, 1.80F);
            }
            // Ban phat Laser ket lieu thang tu tren troi xuong muc tieu!
            BlockPos fg = MaguSkillManager.findGround(sl, BlockPos.containing(tgtCenter.x, tgtCenter.y + 2.0, tgtCenter.z));
            Vec3 slamGround = new Vec3(tgtCenter.x, fg.getY() + 1.0, tgtCenter.z);
            Vec3 beamStart = player.position().add(0, 0.3, 0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, beamStart.x, beamStart.y, beamStart.z,
                    slamGround.x, slamGround.y, slamGround.z, 1.05F, 22, 0, 2), sl, slamGround, 160.0);
            hitBeamEntities(sl, player, beamStart, slamGround, 2.4F, 18.0F, 0.35, true);
            sl.playSound(null, beamStart.x, beamStart.y, beamStart.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.5F, 1.05F);
            if (finalTgt != null && finalTgt.isAlive()) {
                finalTgt.setDeltaMovement(0, -1.35, 0);
                finalTgt.hurtMarked = true;
            }

            // KET THUC ANIMATION -> LAN LUOT LOE SAO '+' VA PHAT NO CAU VANG TAI MOI DIEM DUNG (A -> B -> C -> FINAL)!
            int seqIdx = 0;
            for (Vec3 sp : stops) {
                queueSequentialDetonation(player, sp, 5.2F, 11.0F, 3.2, 1.5, 5, true, 2 + seqIdx * 4);
                seqIdx++;
            }
            queueSequentialDetonation(player, slamGround.add(0, 0.4, 0), 9.0F, 24.0F, 6.2, 2.8, 16, true, 2 + seqIdx * 4);
            addSolarRadiance(player, 22.0F);
        } else if (t >= 13) {
            C_STOP_POINTS.remove(player.getUUID());
            data.setCPhase(0); data.setCTicks(0); data.setCMode(0);
            data.setCTargetCount(0); data.setCTargetIds(-1, -1, -1);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 4. [G] SOLAR FLASH — OPTICAL BURST + AUTO-MARKS UP TO 3 ENEMIES!
    // =========================================================================
    private static void startSolarFlash(ServerPlayer player, IPikaData data) {
        if (data.getCdG() > 0 || data.getGPhase() > 0 || !YonkoCombatCore.tryStartSkill(player, YonkoCombatCore.COST_SLOT_4_G)) return;
        data.setCdG(scaledCooldown(CD_G));
        data.setGPhase(1);
        data.setGTicks(1);
        player.serverLevel().playSound(null, player.getX(), player.getY() + 1.2, player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.7F, 1.55F);
    }

    private static void tickSolarFlash(ServerPlayer player, IPikaData data) {
        int phase = data.getGPhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getGTicks() + 1;
        data.setGTicks(t);

        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 2, false, false));
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.3, player.getZ(), 8, 0.7, 0.5, 0.7, 0.08);
            if (t >= G_WINDUP_TICKS) {
                data.setGPhase(2);
                Vec3 center = player.position().add(0, 1.0, 0);
                AABB box = new AABB(center, center).inflate(11.0);
                List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(player, en));
                foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));

                int marked = 0;
                for (LivingEntity e : foes) {
                    if (e.distanceTo(player) > 11.2) continue;
                    applyPikaDamage(sl, player, e, 12.0F, false);
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 26, 0, false, true));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, false));
                    Vec3 out = e.position().subtract(player.position());
                    if (out.lengthSqr() < 0.04) out = new Vec3(0.4, 0, 0.4);
                    e.setDeltaMovement(out.normalize().scale(1.15).add(0, 0.78, 0));
                    e.hurtMarked = true;
                    if (marked < 3 && PikaLightMarkManager.applyMark(sl, player, e, data)) marked++;
                }
                if (!foes.isEmpty()) addSolarRadiance(player, 15.0F);

                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST, center.x, center.y, center.z, center.x, center.y, center.z, 8.8F, 22, 0.0F, 1), sl, center, 128.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SOLAR_SKY, center.x, center.y, center.z, 0.75F, 14), sl, center, 48.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 1.4F, 10), sl, center, 64.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.2F, 1.85F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.8F, 1.35F);
                if (marked > 0) {
                    player.displayClientMessage(Component.literal("[Solar Flash] Da danh dau " + marked + " muc tieu! Bam [C] de lao chuoi A->B->C!").withStyle(ChatFormatting.GOLD), true);
                }
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        if (t >= G_END_TICKS) {
            data.setGPhase(0);
            data.setGTicks(0);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 5. [V] YASAKANI NO MAGATAMA — 32 SPARKLING GOLDEN LASERS + "CHIU!" YELLOW DOME BLASTS + CRATERS!
    // =========================================================================
    private static void startYasakani(ServerPlayer player, IPikaData data) {
        if (data.getCdV() > 0 || data.getVTicks() > 0 || !YonkoCombatCore.tryStartSkill(player, YonkoCombatCore.COST_SLOT_5_V)) return;
        ServerLevel sl = player.serverLevel();
        data.setCdV(scaledCooldown(CD_V));
        data.setVTicks(1);
        data.setFallImmuneTicks(110);

        Vec3 leap = new Vec3(0.0, 1.52, 0.0);
        player.setOnGround(false);
        player.fallDistance = 0.0F;
        player.setDeltaMovement(leap);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, leap.x, leap.y, leap.z, 1.0F, 1), player);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, player.getX(), player.getY() + 0.15, player.getZ(), 6.5F, 14), sl, player.position(), 96.0);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.9F, 1.55F);
    }

    private static void tickYasakani(ServerPlayer player, IPikaData data) {
        int t = data.getVTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setVTicks(t);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(100);

        if (t >= V_HOVER_START && t < V_END_TICKS) {
            Vec3 vel = player.getDeltaMovement();
            double vx = vel.x * 0.35, vy = 0.025, vz = vel.z * 0.35;
            player.setDeltaMovement(vx, vy, vz);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, vx, vy, vz, 1.0F, 1), player);
        }

        if (t >= 9 && t <= 39 && t % 2 == 1) {
            Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 42.0);
            int hits = 0;
            for (int k = 0; k < 2; k++) {
                Vec3 start = player.getEyePosition().add((sl.random.nextDouble() - 0.5) * 2.4, (sl.random.nextDouble() - 0.2) * 1.1, (sl.random.nextDouble() - 0.5) * 2.4);
                Vec3 spread = aim.add((sl.random.nextDouble() - 0.5) * 9.0, (sl.random.nextDouble() - 0.5) * 1.5, (sl.random.nextDouble() - 0.5) * 9.0);
                Vec3 dir = spread.subtract(start).normalize();
                Vec3 end = resolveLaserEnd(sl, player, start, dir, 48.0);

                hits += blastSolarSphere(sl, player, end, 3.8, 8.5F, 0.50, 0.38, false);
                if (k == 0 && t % 4 == 1 && MaguConfig.isMapDestructionEnabled()) {
                    VolcanicTerrainDestroyer.carveVolcanicCrater(sl, end, 2.6, 1.3, 0.0F, 0.0F);
                    MaguSkillManager.launchFlyingTerrainBlocks(sl, end, 3.0, 3, 0.55, 1.05);
                }
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, start.x, start.y, start.z,
                        end.x, end.y, end.z, 0.36F, 10, 0, 0), sl, start, 144.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST, end.x, end.y, end.z, end.x, end.y, end.z, 3.8F, 14, 0.0F, 1), sl, end, 144.0);
            }
            if (hits > 0) addSolarRadiance(player, 4.5F);
            if (t % 4 == 1) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.85F);
                sl.playSound(null, aim.x, aim.y, aim.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 1.32F);
            }
        }

        if (t >= V_END_TICKS) {
            data.setVTicks(0);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 6. [R] LIGHT CLONES: ACCELERATION (4 Golden Clones + Recast Converge Solar Dome!)
    //    Uses Mana + CD (does NOT consume Solar Radiance -> saves 100% Radiance for TENRAI [B]!)
    // =========================================================================
    private static void triggerOrRecastLightClones(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        if (data.getRTicks() > 0 && data.getRRecastTicks() == 0) {
            data.setRRecastTicks(1);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.55F);
            return;
        }
        if (data.getCdR() > 0 || data.getRTicks() > 0 || data.getRRecastTicks() > 0) return;
        if (!YonkoCombatCore.tryStartSkill(player, YonkoCombatCore.COST_SLOT_6_R)) return;

        data.setCdR(scaledCooldown(CD_R));
        data.setRTicks(1);
        data.setRRecastTicks(0);
        data.setRCenter(player.getX(), player.getY(), player.getZ());

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, player.getX(), player.getY() + 0.2, player.getZ(), 10.0F, 18), sl, player.position(), 112.0);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.45F);
        player.displayClientMessage(Component.literal("[Light Clones] 4 Phan Than Anh Sang da xuat hien (8s) — bam [R] lan 2 de hoi tu ket lieu!").withStyle(ChatFormatting.GOLD), true);
    }

    private static void tickLightClones(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        int rt = data.getRTicks();
        int recT = data.getRRecastTicks();
        if (rt <= 0 && recT <= 0) return;

        if (recT > 0) {
            recT++;
            data.setRRecastTicks(recT);
            if (recT == 7) {
                Vec3 center = new Vec3(data.getRCenterX(), data.getRCenterY(), data.getRCenterZ());
                Vec3 converge = center.add(0, 0.8, 0);
                for (int i = 0; i < 4; i++) {
                    double a = (Math.PI * 0.5 * i) + 0.4;
                    Vec3 cStart = converge.add(Math.cos(a) * 9.5, 2.4, Math.sin(a) * 9.5);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, cStart.x, cStart.y, cStart.z,
                            converge.x, converge.y, converge.z, 0.58F, 14, 0, 2), sl, converge, 144.0);
                }
                queueSequentialDetonation(player, converge, 11.0F, 26.0F, 7.5, 2.8, 20, true, 0);
                addSolarRadiance(player, 18.0F);
            }
            if (recT >= R_RECAST_DURATION) {
                data.setRTicks(0); data.setRRecastTicks(0);
                YonkoCombatCore.applyPostCastGcd(player);
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        rt++;
        data.setRTicks(rt);
        data.setRCenter(player.getX(), player.getY(), player.getZ());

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
                    applyPikaDamage(sl, player, tgt, 8.2F, false);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, clonePos.x, clonePos.y, clonePos.z,
                            tPos.x, tPos.y, tPos.z, 0.26F, 9, 0, 0), sl, tPos, 112.0);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST, tPos.x, tPos.y, tPos.z, tPos.x, tPos.y, tPos.z, 2.6F, 11, 0.0F, 1), sl, tPos, 96.0);
                }
                addSolarRadiance(player, 5.0F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.70F);
            }
        }

        if (rt >= R_DURATION_TICKS) {
            data.setRTicks(0);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 7. [F] 5-STACK LIGHT-STEP TELEPORT (+ 2.75s MID-AIR HOVER FOR [F+Z] CONTINENTAL SWEEP!)
    // =========================================================================
    private static void triggerLightStepTeleport(ServerPlayer player, IPikaData data) {
        if (data.getCdF() > 0 || YonkoCombatCore.isAnySkillChanneling(player)) return;
        if (data.getFStacks() <= 0) {
            player.displayClientMessage(Component.literal(
                    String.format("[Light-Step] Het stack! Hoi stack tiep sau %.1fs", data.getFRechargeTicks() / 20.0F))
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        // Kiem tra diem den an toan TRUOC khi tru 35 Mana (khong mat oan Mana khi dung sat tuong!)
        ServerLevel sl = player.serverLevel();
        Vec3 origin = player.position();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 dest = findSafeAlong(sl, player, origin, origin.add(look.scale(15.5)), 15.5);
        if (dest == null) {
            player.displayClientMessage(Component.literal("[Light-Step] Bi chan — khong co vi tri trong phia truoc!").withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        // Chi tieu 35 Mana moi cu tele (bypass 1.25s GCD de cho phep chain 5 cu tele lien tuc!)
        var coreOpt = player.getCapability(com.yonkofruits.core.YonkoCoreProvider.CORE_DATA).resolve();
        if (coreOpt.isPresent()) {
            float cost = Math.round(35.0F * MaguConfig.ENERGY_COST_MULTIPLIER.get().floatValue());
            if (coreOpt.get().getEnergy() < cost) {
                player.displayClientMessage(Component.literal("Khong du Mana cho Light-Step!").withStyle(ChatFormatting.RED), true);
                return;
            }
            coreOpt.get().setEnergy(coreOpt.get().getEnergy() - cost);
            coreOpt.get().setEnergyIdleTicks(0);
            YonkoCombatCore.syncToSelf(player);
        }

        int newStacks = data.getFStacks() - 1;
        data.setFStacks(newStacks);
        if (data.getFRechargeTicks() <= 0 && newStacks < IPikaData.MAX_F_STACKS) {
            data.setFRechargeTicks(F_STACK_RECHARGE);
        }
        data.setCdF(CD_F_STEP);
        data.setFallImmuneTicks(120);

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z,
                origin.x, origin.y, origin.z, 2.4F, 12, player.getYRot(), 1), sl, origin, 96.0);
        teleportClean(sl, player, dest);

        boolean airborneDest = !isStandingOnSolidGround(sl, player);
        data.setFAirHoverTicks(airborneDest ? F_AIR_HOVER_DURATION : 0);

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, origin.x, origin.y + 0.9, origin.z,
                dest.x, dest.y + 0.9, dest.z, 0.36F, 12, player.getYRot(), 1), sl, dest, 128.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, dest.x, dest.y + 0.4, dest.z, 3.2F, 10), sl, dest, 96.0);
        sl.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.35F, 1.75F);
        sl.playSound(null, dest.x, dest.y, dest.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.80F);

        if (airborneDest) {
            player.displayClientMessage(Component.literal("[Light-Step " + newStacks + "/5] Dang tren khong — giu [Z] de ban LASER XUYEN LUC DIA 36B!").withStyle(ChatFormatting.GOLD), true);
        }
    }

    // =========================================================================
    // 8. [B] TENRAI – THOUSAND LIGHT SPEARS (GILGAMESH 30-GATE SKY ULTIMATE — 100% SOLAR RADIANCE!)
    // =========================================================================
    private static void startTenrai(ServerPlayer player, IPikaData data) {
        if (data.getCdB() > 0 || data.getBPhase() > 0) return;
        if (data.getSolarRadiance() < 100.0F) {
            player.displayClientMessage(Component.literal(
                    String.format("[TENRAI] Can 100%% Solar Radiance! (Hien co: %.0f%%)", data.getSolarRadiance()))
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        ServerLevel sl = player.serverLevel();
        Vec3 target = MaguSkillManager.raycastPoint(sl, player, 42.0);
        BlockPos tg = MaguSkillManager.findGround(sl, BlockPos.containing(target.x, target.y + 3.0, target.z));
        Vec3 groundCenter = new Vec3(target.x, tg.getY() + 1.0, target.z);
        Vec3 aerial = findSafeAerialAbove(sl, player, groundCenter, 18.0, 24.0);
        if (aerial == null) {
            player.displayClientMessage(Component.literal("[TENRAI] Khong du khoang troi phia tren de thang thien!").withStyle(ChatFormatting.RED), true);
            return;
        }
        // Kiem tra khoang troi TRUOC -> chi tru 380 Mana & GCD khi chac chan kich hoat thanh cong!
        if (!YonkoCombatCore.tryStartSkill(player, YonkoCombatCore.COST_SLOT_6_R)) return;

        data.setSolarRadiance(0.0F);
        data.setCdB(scaledCooldown(CD_B));
        data.setBPhase(1);
        data.setBTicks(0);
        data.setBSeed(sl.random.nextInt(1000000));
        data.setBLookYaw(player.getYRot());
        data.setBOrigin(groundCenter.x, groundCenter.y, groundCenter.z, aerial.y);
        data.setFallImmuneTicks(260);

        Vec3 orig = player.position();
        teleportFacing(sl, player, aerial, groundCenter);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, orig.x, orig.y + 0.5, orig.z,
                aerial.x, aerial.y + 0.5, aerial.z, 0.85F, 24, 0, 2), sl, aerial, 176.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, aerial.x, aerial.y - 0.1, aerial.z, 9.5F, 24), sl, aerial, 176.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SOLAR_SKY, groundCenter.x, groundCenter.y, groundCenter.z, 1.0F, B_END_TICK), sl, groundCenter, 192.0);
        sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.2F, 1.05F);
        sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 3.0F, 1.40F);
        player.displayClientMessage(Component.literal("[TENRAI — THIEN QUANG VAN XA] Dang mo 30 Cong Hoang Kim (5.0s)...").withStyle(ChatFormatting.GOLD), true);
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
        data.setFallImmuneTicks(180);

        if (t <= B_FINAL_TICK) {
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, apexY, center.z);
        }

        // Exact 5.0s countdown beats (5s, 4s, 3s, 2s, 1s)!
        if (t == 20 || t == 40 || t == 60 || t == 80) {
            int sec = t / 20;
            sl.playSound(null, center.x, apexY, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.8F, 0.90F + sec * 0.22F);
            sl.playSound(null, center.x, apexY, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.6F, 1.15F + sec * 0.18F);
            if (t >= 40) {
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.8F, 0.72F + sec * 0.10F);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, apexY, center.z, 0.55F + sec * 0.28F, 12), sl, center, 160.0);
            }
        }

        // Phase 4: Heavenfall — 3 staggered waves x 10 piercing golden spears!
        if (t == B_WAVE1_TICK || t == B_WAVE2_TICK || t == B_WAVE3_TICK) {
            data.setBPhase(2);
            int wave = (t == B_WAVE1_TICK) ? 0 : (t == B_WAVE2_TICK ? 1 : 2);
            if (wave == 0) {
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.6F, 0.95F);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.6F, 0.85F);
            }

            double radius = 17.5;
            double phaseOff = (data.getBSeed() % 360) * (Math.PI / 180.0);
            int startIdx = wave * 10;
            int endIdx = startIdx + 10;

            Map<UUID, Integer> waveHitCounts = new java.util.HashMap<>();
            for (int i = startIdx; i < endIdx; i++) {
                double r = radius * Math.sqrt((i + 0.5) / 30.0);
                double theta = i * GOLDEN_ANGLE + phaseOff;
                double gx = center.x + r * Math.cos(theta);
                double gz = center.z + r * Math.sin(theta);
                BlockPos gg = MaguSkillManager.findGround(sl, BlockPos.containing(gx, center.y + 8.0, gz));
                Vec3 imp = new Vec3(gx, gg.getY() + 1.0, gz);
                Vec3 top = new Vec3(gx, apexY + 4.0, gz);

                // Xuyen dia hinh sau 24b + gioi han toi da 2 hit/dot cho moi muc tieu (tranh one-shot loi 145 dmg!)
                hitBeamEntitiesCapped(sl, player, top, imp.add(0, -24.0, 0), 1.8F, 14.5F, 0.65, true, waveHitCounts, 2);
                if (i % 2 == 0) {
                    if (MaguConfig.isMapDestructionEnabled()) {
                        VolcanicTerrainDestroyer.carveVolcanicCrater(sl, imp, 4.2, 2.2, 0.0F, 0.0F);
                    }
                    MaguSkillManager.launchFlyingTerrainBlocks(sl, imp, 3.8, 3, 0.65, 1.35);
                }
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST, imp.x, imp.y, imp.z,
                        imp.x, imp.y, imp.z, 6.2F, 24, 0.0F, 1), sl, imp, 192.0);
            }
            // Truyen lookYaw qua tx de 10 tia phong TRUC TIEP tu 30 Cong Gilgamesh sau lung Kizaru!
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_TENRAI_WAVE, center.x, center.y, center.z,
                    data.getBLookYaw(), apexY, 0.0, (float) radius, 22, wave, data.getBSeed()), sl, center, 192.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.4F, 12), sl, center, 160.0);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.2F, 0.72F);
        }

        // Phase 5: TITANIC CENTRAL CONVERGENCE + MASSIVE CRATER (R=16, D=6.5) + 44 FLYING BLOCKS + 0.5s SAKUGA!
        if (t == B_FINAL_TICK) {
            data.setBPhase(3);
            if (MaguConfig.isMapDestructionEnabled()) {
                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, center, 16.0, 6.5, 0.0F, 0.0F);
            }
            MaguSkillManager.launchFlyingTerrainBlocks(sl, center, 15.0, 44, 1.15, 2.25);
            blastSolarSphere(sl, player, center, 22.0, 46.0F, 2.6, 2.15, true);

            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_TENRAI_FINAL, center.x, center.y + 0.3, center.z,
                    center.x, apexY + 45.0, center.z, 22.0F, 44, 0, 1), sl, center, 192.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 3.8F, 24), sl, center, 192.0);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.8F, 0.40F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.8F, 0.48F);
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.8F, 0.58F);
        }

        if (t >= B_END_TICK) {
            data.setBPhase(0);
            data.setBTicks(0);
            BlockPos landG = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 8.0, center.z));
            Vec3 safeLand = findSafeNear(sl, player, new Vec3(center.x, landG.getY() + 1.0, center.z), Vec3.ZERO);
            if (safeLand != null) {
                Vec3 from = player.position();
                teleportClean(sl, player, safeLand);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                        safeLand.x, safeLand.y + 0.8, safeLand.z, 0.55F, 14, 0, 1), sl, safeLand, 160.0);
                sl.playSound(null, safeLand.x, safeLand.y, safeLand.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5F, 1.65F);
            }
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
            if (data.getM1AnimTicks() > 0) { data.setM1AnimTicks(data.getM1AnimTicks() - 1); dirty = true; }
            if (data.getZRecoilTicks() > 0) { data.setZRecoilTicks(data.getZRecoilTicks() - 1); dirty = true; }
            if (data.getFallImmuneTicks() > 0) { data.setFallImmuneTicks(data.getFallImmuneTicks() - 1); }

            // [F] 5-Stack automatic recharge (1 stack every 3.5s)
            if (data.getFStacks() < IPikaData.MAX_F_STACKS) {
                int r = data.getFRechargeTicks();
                if (r <= 1) {
                    data.setFStacks(data.getFStacks() + 1);
                    data.setFRechargeTicks(data.getFStacks() < IPikaData.MAX_F_STACKS ? F_STACK_RECHARGE : 0);
                } else {
                    data.setFRechargeTicks(r - 1);
                }
                dirty = true;
            }

            // [F] Mid-Air Hover suspension (ZERO setNoGravity; tam dung dem nguoc khi dang giu [Z] de khong rot giua chung!)
            if (data.getFAirHoverTicks() > 0) {
                if (!data.isChargingZ() || data.getFAirHoverTicks() > 2) {
                    data.setFAirHoverTicks(data.getFAirHoverTicks() - 1);
                }
                dirty = true;
                boolean solidBelow = isStandingOnSolidGround(player.serverLevel(), player);
                if (!solidBelow && data.getSweepTicks() == 0 && data.getCPhase() == 0 && data.getBPhase() == 0 && data.getVTicks() == 0) {
                    player.setOnGround(false);
                    Vec3 v = player.getDeltaMovement();
                    double vy = Math.max(v.y, 0.018);
                    if (vy > 0.12) vy *= 0.55;
                    player.setDeltaMovement(v.x * 0.72, vy, v.z * 0.72);
                    player.fallDistance = 0.0F;
                    player.hurtMarked = true;
                    MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, v.x * 0.72, vy, v.z * 0.72, 1.0F, 1), player);
                } else if (solidBelow) {
                    data.setFAirHoverTicks(0);
                }
            }

            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            data.setCombatIdleTicks(data.getCombatIdleTicks() + 1);
            if (data.getCombatIdleTicks() > 180 && data.getSolarRadiance() > 0.0F && data.getBPhase() == 0) {
                data.setSolarRadiance(data.getSolarRadiance() - 0.10F);
                dirty = true;
            }

            if (player.tickCount % 5 == 0 && PikaLightMarkManager.tickAndPrune(player.serverLevel(), player, data)) dirty = true;

            // [Z] 5-Stage Overcharge ticks with escalating SFX cues at EVERY stage boundary (2, 3, 4, 5)!
            if (data.isChargingZ()) {
                int zt = data.getZChargeTicks() + 1;
                data.setZChargeTicks(zt);
                dirty = true;
                int stage = getLaserStageForTicks(zt);
                if (zt == Z_STAGE2_TICK && data.getFAirHoverTicks() > 0 && !isStandingOnSolidGround(player.serverLevel(), player)) {
                    player.displayClientMessage(Component.literal("[COMBO F+Z SAN SANG] Tha phim de quet LASER XUYEN LUC DIA 36 BLOCK!")
                            .withStyle(ChatFormatting.GOLD), true);
                }
                if (stage > data.getZLastStageCued()) {
                    data.setZLastStageCued(stage);
                    ServerLevel sl = player.serverLevel();
                    sl.playSound(null, player.getX(), player.getY() + 1.4, player.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F + stage * 0.25F, 0.90F + stage * 0.22F);
                    if (stage >= 3) {
                        sl.playSound(null, player.getX(), player.getY() + 1.4, player.getZ(),
                                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4F, 1.10F + stage * 0.16F);
                    }
                    if (stage >= 4) {
                        sl.playSound(null, player.getX(), player.getY() + 1.4, player.getZ(),
                                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.7F, 1.35F + (stage - 4) * 0.25F);
                        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(),
                                stage == 5 ? 0.95F : 0.45F, 8), sl, player.position(), 32.0);
                    }
                }
                if (stage == 5 && zt % 4 == 0) {
                    player.serverLevel().playSound(null, player.getX(), player.getY() + 1.4, player.getZ(),
                            SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 1.35F);
                }
                if (zt >= Z_MAX_CHARGE) {
                    releaseChargeZ(player, data);
                }
            }

            if (player.getMainHandItem().isEmpty() && player.tickCount % 8 == 0) {
                Vec3 rawR = player.getLookAngle().cross(new Vec3(0, 1, 0));
                Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
                Vec3 hand = player.position().add(0, 1.05, 0).add(right.scale(0.42));
                player.serverLevel().sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 1, 0.06, 0.06, 0.06, 0.01);
            }

            tickContinentalSweep(player, data);
            tickLightSpeedKick(player, data);
            tickYataOrMarkedExecution(player, data);
            tickSolarFlash(player, data);
            tickYasakani(player, data);
            tickLightClones(player, data);
            tickTenrai(player, data);
            tickPendingDetonations(player);

            boolean active = data.isChargingZ() || data.getSweepTicks() > 0 || data.getXPhase() > 0
                    || data.getCPhase() > 0 || data.getGPhase() > 0 || data.getVTicks() > 0
                    || data.getRTicks() > 0 || data.getRRecastTicks() > 0 || data.getBPhase() > 0;
            if (active || (dirty && player.tickCount % 2 == 0)) {
                PikaCapabilityEvents.syncToAll(player);
            }
        });
    }

    // =========================================================================
    // SHARED BEAM, COLLISION & SAFE TELEPORT HELPERS
    // =========================================================================
    private static Vec3 resolveLaserEnd(ServerLevel sl, ServerPlayer caster, Vec3 start, Vec3 dir, double maxRange) {
        Vec3 rawEnd = start.add(dir.scale(maxRange));
        BlockHitResult bhr = sl.clip(new ClipContext(start, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return bhr.getType() == HitResult.Type.BLOCK ? bhr.getLocation() : rawEnd;
    }

    private static int hitBeamEntities(ServerLevel sl, ServerPlayer caster, Vec3 start, Vec3 end,
                                       float radius, float dmg, double kb, boolean armorPierce) {
        AABB broad = new AABB(start, end).inflate(radius + 1.5);
        Vec3 dir = end.subtract(start).normalize();
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, broad, en -> MaguSkillManager.isEnemyTarget(caster, en))) {
            AABB box = e.getBoundingBox().inflate(radius);
            if (box.contains(start) || box.clip(start, end).isPresent()) {
                applyPikaDamage(sl, caster, e, dmg, armorPierce);
                e.setDeltaMovement(dir.scale(kb).add(0, 0.42, 0));
                e.hurtMarked = true;
                count++;
            }
        }
        return count;
    }

    private static int blastSolarSphere(ServerLevel sl, ServerPlayer caster, Vec3 center, double radius,
                                        float dmg, double kb, double up, boolean armorPierce) {
        AABB box = new AABB(center, center).inflate(radius);
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(caster, en))) {
            if (e.position().add(0, 0.8, 0).distanceTo(center) > radius + 0.8) continue;
            applyPikaDamage(sl, caster, e, dmg, armorPierce);
            Vec3 out = e.position().subtract(center);
            if (out.lengthSqr() < 0.04) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(kb).add(0, up, 0));
            e.hurtMarked = true;
            count++;
        }
        return count;
    }

    private static int hitCone(ServerLevel sl, ServerPlayer caster, Vec3 origin, Vec3 dir,
                               double reach, double radius, float dmg, double kb, boolean armorPierce) {
        AABB box = new AABB(origin, origin.add(dir.scale(reach))).inflate(radius + 0.8);
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(caster, en))) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj >= -0.4 && proj <= reach + 0.5) {
                Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
                if (closest.distanceTo(e.position().add(0, e.getBbHeight() * 0.5, 0)) <= radius + e.getBbWidth() * 0.5) {
                    applyPikaDamage(sl, caster, e, dmg, armorPierce);
                    e.setDeltaMovement(dir.scale(kb).add(0, 0.38, 0));
                    e.hurtMarked = true;
                    count++;
                }
            }
        }
        return count;
    }

    private static boolean isSafePos(ServerLevel sl, ServerPlayer player, Vec3 feet) {
        if (!sl.getWorldBorder().isWithinBounds(feet.x, feet.z)) return false;
        BlockPos bp = BlockPos.containing(feet.x, feet.y, feet.z);
        if (bp.getY() < sl.getMinBuildHeight() + 1 || bp.getY() > sl.getMaxBuildHeight() - 3 || !sl.hasChunkAt(bp)) return false;
        AABB box = player.getDimensions(player.getPose()).makeBoundingBox(feet.x, feet.y, feet.z).deflate(0.04);
        return sl.noCollision(player, box);
    }

    private static Vec3 findSafeAlong(ServerLevel sl, ServerPlayer player, Vec3 start, Vec3 target, double maxDist) {
        Vec3 delta = target.subtract(start);
        double len = Math.min(maxDist, delta.length());
        if (len < 0.1) return null;
        Vec3 dir = delta.normalize();
        int steps = Math.max(1, (int) Math.ceil(len / 0.25));
        Vec3 best = null;
        for (int i = 1; i <= steps; i++) {
            Vec3 c = start.add(dir.scale((len * i) / steps));
            if (isSafePos(sl, player, c)) best = c;
            else if (isSafePos(sl, player, c.add(0, 0.7, 0))) best = c.add(0, 0.7, 0);
            else break;
        }
        return best;
    }

    private static Vec3 findSafeNear(ServerLevel sl, ServerPlayer player, Vec3 anchor, Vec3 prefOffset) {
        Vec3 first = anchor.add(prefOffset);
        if (isSafePos(sl, player, first)) return first;
        for (double dy : new double[]{0.0, 1.0, 2.0, -0.5}) {
            for (int k = 0; k < 8; k++) {
                double a = (Math.PI * 2.0 * k) / 8.0;
                Vec3 c = anchor.add(Math.cos(a) * 1.6, dy, Math.sin(a) * 1.6);
                if (isSafePos(sl, player, c)) return c;
            }
        }
        return null;
    }

    private static Vec3 findSafeAerialAbove(ServerLevel sl, ServerPlayer player, Vec3 center, double minH, double prefH) {
        for (double h = prefH; h >= minH; h -= 1.0) {
            Vec3 c = new Vec3(center.x, center.y + h, center.z);
            if (isSafePos(sl, player, c)) return c;
        }
        for (double h = minH - 1.0; h >= 3.0; h -= 1.0) {
            Vec3 c = new Vec3(center.x, center.y + h, center.z);
            if (isSafePos(sl, player, c)) return c;
        }
        return null;
    }

    private static void hitBeamEntitiesCapped(ServerLevel sl, ServerPlayer caster, Vec3 start, Vec3 end,
                                              float radius, float dmg, double kb, boolean armorPierce,
                                              Map<UUID, Integer> counts, int maxHitsPerEntity) {
        AABB broad = new AABB(start, end).inflate(radius + 1.5);
        Vec3 dir = end.subtract(start).normalize();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, broad, en -> MaguSkillManager.isEnemyTarget(caster, en))) {
            int cur = counts.getOrDefault(e.getUUID(), 0);
            if (cur >= maxHitsPerEntity) continue;
            AABB box = e.getBoundingBox().inflate(radius);
            if (box.contains(start) || box.clip(start, end).isPresent()) {
                counts.put(e.getUUID(), cur + 1);
                applyPikaDamage(sl, caster, e, dmg, armorPierce);
                e.setDeltaMovement(dir.scale(kb).add(0, 0.42, 0));
                e.hurtMarked = true;
            }
        }
    }

    private static boolean isStandingOnSolidGround(ServerLevel sl, ServerPlayer player) {
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.18, player.getZ());
        return sl.hasChunkAt(below) && sl.getBlockState(below).blocksMotion();
    }

    private static void teleportClean(ServerLevel sl, ServerPlayer player, Vec3 dest) {
        player.fallDistance = 0.0F;
        player.teleportTo(sl, dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
        player.setOnGround(isStandingOnSolidGround(sl, player));
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
    }

    /** Dich chuyen va tu xoay camera nhin thang vao muc tieu (cho [C] A->B->C cuc muot!). */
    private static void teleportFacing(ServerLevel sl, ServerPlayer player, Vec3 dest, Vec3 lookTarget) {
        Vec3 eye = dest.add(0, player.getEyeHeight(), 0);
        Vec3 d = lookTarget.subtract(eye);
        double horiz = Math.hypot(d.x, d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(d.y, Math.max(1e-4, horiz))));
        player.fallDistance = 0.0F;
        player.teleportTo(sl, dest.x, dest.y, dest.z, yaw, pitch);
        player.setOnGround(isStandingOnSolidGround(sl, player));
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
    }
}
