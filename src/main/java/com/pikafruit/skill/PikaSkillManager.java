package com.pikafruit.skill;

import com.magufruit.config.MaguConfig;
import com.magufruit.config.SkillBalanceConfig;
import com.magufruit.network.MaguEffectS2C;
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
import net.minecraft.world.entity.Mob;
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
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PIKA PIKA NO MI — RADIANT PRISM & YATA OVERHAUL v7.3 (Admiral Kizaru):
 *  - [Z] 5-Stage Laser Finger (auto-marks hit targets -> [X]/[C] tele BAT KE KHOANG CACH!)
 *        + Combo [F] tren khong + giu [Z]: CONTINENTAL SWEEP 73 BLOCK + song loe sao '+' toc do cao -> no cau vang!
 *  - [X] Light-Speed Kick (neu co Mark -> tele thang toi muc tieu bi danh dau BAT KE KHOANG CACH de combo!)
 *  - [C] Dual-Mode:
 *        * 0 Mark: Yata no Kagami 5 Frame chuan anh mau (5 Guong Mat Troi rong & cao -> duong net dut -> phan xa tung buoc -> hat lui & roi cham!)
 *        * 1..3 Mark: Chuoi A->B->C cach nhip ro rang (6t/buoc, khong truot, bat ke khoang cach) -> Da thang len -> Laser ket lieu + hat lui & roi cham!
 *  - [G] Solar Flash (chop loa + Auto-Mark 3 ke dich)
 *  - [V] Yasakani no Magatama (tia laser mảnh trai rong canh quat SAU LUNG -> xa tap trung vao tam ngam!)
 *  - [R] 4 Light Clones (chu dong tan cong 0.45s/lan + auto-mark + Speed II & -25% CD cho chu nhan + Recast no lon!)
 *  - [F] 5-Stack Light-Step Teleport (+ lo lung giua troi de kich hoat [F+Z] 73 block!)
 *  - [B] TENRAI (100% Solar Radiance): 36 Ngoi Sao '+' loe sang tren bau troi sau lung -> mua laser hon loan kieu mua sao bang!
 */
public final class PikaSkillManager {
    public static final int CD_M1 = 8;
    public static final int CD_Z = 90;
    public static final int CD_Z_SWEEP = 280;      // 14.0s for 73-block Continental Sweep
    public static final int CD_X = 150;
    public static final int CD_C = 220;
    public static final int CD_G = 240;
    public static final int CD_V = 280;
    public static final int CD_R = 680;            // 34.0s (Light Clones: Egghead Legion — Mana + CD)
    public static final int CD_F_STEP = 5;
    public static final int F_STACK_RECHARGE = 70; // 3.5s / stack (max 5)
    public static final int F_AIR_HOVER_DURATION = 55;
    public static final int CD_B = 1800;           // 90.0s (TENRAI Ultimate)
    public static final int CD_SWORD = 200;
    public static final int CD_REFLEX = 120;

    // [Z] 5-Stage Overcharge Timings (0.0 -> 3.0s)
    public static final int Z_STAGE1_TICK = 7;     // 0.35s delay truoc khi bat dau tinh tang 1!
    public static final int Z_STAGE2_TICK = 15;    // 0.75s
    public static final int Z_STAGE3_TICK = 25;    // 1.25s
    public static final int Z_STAGE4_TICK = 37;    // 1.85s
    public static final int Z_STAGE5_TICK = 51;    // 2.55s -> MAX OVERLOAD!
    public static final int Z_MAX_CHARGE  = 67;    // 3.35s auto-release!
    public static final int SWEEP_DURATION = 34;   // 73-block horizontal sweep (15 points, ticks 2..30)

    public static final int X_WINDUP_TICKS = 7;
    public static final int X_END_TICKS = 14;
    public static final int C_HOLD_THRESHOLD = 7;       // 0.35s hold -> Mode A (5 Mirrors); Tap -> Mode B (A->B->C)!
    public static final int C_AERIAL_CHARGE_TICKS = 20; // 1.00s aerial laser charge before finisher shot!
    public static final int G_WINDUP_TICKS = 8;
    public static final int G_END_TICKS = 14;
    public static final int G_STUN_TICKS = 50;          // 2.50s true stun (2-3s)!
    public static final double G_RADIUS = 20.0;         // 20-block circular Solar Flash!
    public static final int V_CHARGE_TICKS = 20;        // 1.00s hover wait after teleporting into sky!
    public static final int V_END_TICKS = 52;           // 16 bursts x 2 = 32 sleek back-fan beams (t=21..51)!
    public static final int R_DURATION_TICKS = 200; // 10.0s
    public static final int R_RECAST_DURATION = 26; // 1.30s Hexagonal Omnislash Convergence!

    // [B] TENRAI Exact 5.0-Second Charge + Chaotic Sky Star-Flash Meteor Laser Rain!
    public static final int B_CHARGE_TICKS = 100;  // 5.00s
    public static final int B_RAIN_START   = 101;
    public static final int B_RAIN_END     = 180;  // 4.00s: 40 bursts x 2 chaotic lasers = 80 sky laser strikes!
    public static final int B_FINAL_TICK   = 188;
    public static final int B_END_TICK     = 204;

    private static final double GOLDEN_ANGLE = 2.399963229728653;

    private static final class PendingDetonation {
        final Vec3 pos;
        final float domeRadius;
        final float damage;
        final double craterR;
        final double craterD;
        final int debrisCount;
        final boolean armorPierce;
        final boolean markHits;
        int delayTicks;
        boolean starFlashed = false;

        PendingDetonation(Vec3 pos, float domeRadius, float damage, double craterR, double craterD,
                          int debrisCount, boolean armorPierce, boolean markHits, int delayTicks) {
            this.pos = pos; this.domeRadius = domeRadius; this.damage = damage;
            this.craterR = craterR; this.craterD = craterD;
            this.debrisCount = debrisCount; this.armorPierce = armorPierce;
            this.markHits = markHits;
            this.delayTicks = Math.max(0, delayTicks);
        }
    }

    private static final class YataMirrorPlan {
        final Vec3 origin;
        final Vec3[] mirrors = new Vec3[5];
        final Vec3[] grounds = new Vec3[5];
        YataMirrorPlan(Vec3 origin) { this.origin = origin; }
    }

    private static final class StunRecord {
        final ServerLevel level;
        final long expireTick;
        StunRecord(ServerLevel level, long expireTick) {
            this.level = level; this.expireTick = expireTick;
        }
    }

    private static final Map<UUID, List<PendingDetonation>> PENDING_DETONATIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, List<Vec3>> C_STOP_POINTS = new ConcurrentHashMap<>();
    private static final Map<UUID, YataMirrorPlan> YATA_PLANS = new ConcurrentHashMap<>();
    private static final Map<UUID, StunRecord> STUNNED = new ConcurrentHashMap<>();

    public static void clearStun(UUID uuid) {
        if (uuid != null) STUNNED.remove(uuid);
    }

    public static boolean isEntityStunned(UUID uuid, long gameTime) {
        StunRecord rec = STUNNED.get(uuid);
        return rec != null && rec.expireTick > gameTime;
    }

    /** Choang that 2.5s (50 ticks) cho Quai, NPC & Nguoi choi — khoa di chuyen, chan tan cong, gan icon choang 3D! */
    public static void applyTrueStun(ServerLevel sl, LivingEntity target, int durationTicks) {
        if (target == null || !target.isAlive()) return;
        long expire = sl.getGameTime() + durationTicks;
        STUNNED.put(target.getUUID(), new StunRecord(sl, expire));

        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 127, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 127, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, durationTicks, 127, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, durationTicks, 0, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));

        target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
        target.hurtMarked = true;
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0.0);
        }
        // Icon choang 3D xoay tren dau muc tieu trong suot 2.5s!
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STUN_ICON,
                target.getX(), target.getY() + target.getBbHeight() + 0.5, target.getZ(),
                target.getX(), target.getY(), target.getZ(),
                Math.max(0.85F, target.getBbWidth() * 1.05F), durationTicks, 0.0F, target.getId()), sl, target.position(), 128.0);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || STUNNED.isEmpty()) return;
        Iterator<Map.Entry<UUID, StunRecord>> it = STUNNED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, StunRecord> entry = it.next();
            StunRecord rec = entry.getValue();
            ServerLevel sl = rec.level;
            if (sl == null || sl.getGameTime() >= rec.expireTick) {
                it.remove();
                continue;
            }
            Entity raw = sl.getEntity(entry.getKey());
            if (!(raw instanceof LivingEntity le) || !le.isAlive() || le.level() != sl) {
                it.remove();
                continue;
            }
            // Khoa di chuyen & AI moi tick (an toan 100%, khong dung NoAI vinh vien!)
            Vec3 v = le.getDeltaMovement();
            le.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
            le.hurtMarked = true;
            if (le instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
                mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0.0);
            }
        }
    }

    private PikaSkillManager() {}

    public static void clearPlayerRuntime(UUID uuid) {
        PENDING_DETONATIONS.remove(uuid);
        C_STOP_POINTS.remove(uuid);
        YATA_PLANS.remove(uuid);
    }

    public static int getLaserStageForTicks(int t) {
        if (t >= Z_STAGE5_TICK) return 5;
        if (t >= Z_STAGE4_TICK) return 4;
        if (t >= Z_STAGE3_TICK) return 3;
        if (t >= Z_STAGE2_TICK) return 2;
        if (t >= Z_STAGE1_TICK) return 1;
        return 0; // Dang trong 0.35s (7 ticks) cho dau chiêu!
    }

    public static int scaledCooldown(int base, boolean clonesActive) {
        double m = MaguConfig.COOLDOWN_MULTIPLIER.get() * (clonesActive ? 0.75 : 1.0);
        return Math.max(6, (int) Math.round(base * m));
    }

    public static float getDamageMultiplier(ServerPlayer player) {
        return MaguConfig.DAMAGE_MULTIPLIER.get().floatValue() * SkillBalanceConfig.getActiveDamageMult(player);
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

    private static void queueSequentialDetonation(ServerPlayer player, Vec3 pos, float domeRadius, float damage,
                                                  double craterR, double craterD, int debrisCount, boolean armorPierce,
                                                  boolean markHits, int delayTicks) {
        PENDING_DETONATIONS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>())
                .add(new PendingDetonation(pos, domeRadius, damage, craterR, craterD, debrisCount, armorPierce, markHits, delayTicks));
    }

    private static void tickPendingDetonations(ServerPlayer player, IPikaData data) {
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
                pd.starFlashed = true;
                pd.delayTicks = 5; // Exact tick-6 sync with 20% of 30-tick FX_STAR_DOME_BLAST!
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST,
                        pd.pos.x, pd.pos.y, pd.pos.z, pd.domeRadius, 30), sl, pd.pos, 192.0);
                sl.playSound(null, pd.pos.x, pd.pos.y, pd.pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 1.85F);
                sl.playSound(null, pd.pos.x, pd.pos.y, pd.pos.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5F, 1.75F);
                continue;
            }
            if (pd.craterR > 0.5 && MaguConfig.isMapDestructionEnabled()) {
                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, pd.pos, pd.craterR, pd.craterD, 0.0F, 0.0F);
            }
            if (pd.debrisCount > 0) {
                MaguSkillManager.launchFlyingTerrainBlocks(sl, pd.pos, Math.max(3.0, pd.domeRadius * 0.65), pd.debrisCount, 0.88, 1.88);
            }
            double launchUp = 1.22 + Math.min(0.62, pd.domeRadius * 0.052);
            int hits = blastSolarSphere(sl, player, data, pd.pos, pd.domeRadius * 0.92, pd.damage, 1.42, launchUp, pd.armorPierce, pd.markHits);
            if (hits > 0) addSolarRadiance(player, 4.5F);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, pd.pos.x, pd.pos.y, pd.pos.z,
                    Math.min(2.6F, 0.85F + pd.domeRadius * 0.14F), 10), sl, pd.pos, 128.0);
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
                case PikaInputC2S.ACTION_C_PRESS -> startHoldC(player, data);
                case PikaInputC2S.ACTION_C_RELEASE -> releaseHoldC(player, data);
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
            player.displayClientMessage(Component.literal("[Light Mark " + data.getMarkCount() + "/3] Da khoa: " + locked.getDisplayName().getString() + " (tele bat ke khoang cach!)")
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            player.displayClientMessage(Component.literal("[Light Mark] Khong co muc tieu hop le duoi tam ngam (<= 48b).").withStyle(ChatFormatting.GRAY), true);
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
        data.setCdSword(scaledCooldown(CD_SWORD, data.getRTicks() > 0));
        data.setM1AnimTicks(10);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = eye.add(look.scale(1.1)).add(0, -0.1, 0);
        Vec3 end = resolveLaserEnd(sl, player, start, look, 28.0);

        int hits = hitCone(sl, player, eye, look, 9.5, 3.6, 15.0F, 1.05, true);
        hits += hitBeamEntities(sl, player, data, start, end, 1.25F, 15.5F, 0.85, true, true);
        if (hits > 0) addSolarRadiance(player, 12.0F);

        Vec3 arcPos = eye.add(look.scale(3.0)).add(0, -0.1, 0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SWORD_ARC, arcPos.x, arcPos.y, arcPos.z,
                arcPos.x, arcPos.y, arcPos.z, 6.2F, 12, player.getYRot(), 2), sl, arcPos, 96.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, start.x, start.y, start.z,
                end.x, end.y, end.z, 0.44F, 14, player.getYRot(), 1), sl, start, 128.0);
        queueSequentialDetonation(player, end, 5.2F, 12.0F, 3.6, 1.8, 10, true, true, 0);

        sl.playSound(null, arcPos.x, arcPos.y, arcPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.8F, 1.15F);
        sl.playSound(null, start.x, start.y, start.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6F, 1.35F);
        return true;
    }

    // =========================================================================
    // [M1] LIGHT COMBAT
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
    // 1. [Z] 5-STAGE LASER FINGER (AUTO-MARKS FOR UNLIMITED-RANGE [X]/[C]!)
    //        + COMBO [F] AIRBORNE + HOLD [Z] = 73-BLOCK CONTINENTAL SWEEP!
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IPikaData data) {
        if (data.getCdZ() > 0 || data.isChargingZ() || data.getSweepTicks() > 0) return;
        if (!YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(4, 0))) return;
        SkillBalanceConfig.setActiveSkill(player, 4, 0);

        data.setChargingZ(true);
        data.setZChargeTicks(1);
        data.setZLastStageCued(0);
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

        // COMBO [F] TREN KHONG + DE [Z] >= 0.40s -> LASER HUY DIET XUYEN LUC DIA QUET NGANG 73 BLOCK!
        boolean airborneAfterF = (data.getFAirHoverTicks() > 0 && !isStandingOnSolidGround(sl, player));
        if (airborneAfterF && held >= Z_STAGE2_TICK) {
            startContinentalSweepLaser(player, data);
            return;
        }

        int stage = Math.max(1, getLaserStageForTicks(held));
        data.setZRecoilTicks(8 + stage);
        data.setCdZ(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 0) + (stage - 1) * 16, data.getRTicks() > 0));
        YonkoCombatCore.applyPostCastGcd(player);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition().add(look.scale(0.95)).add(0, -0.08, 0);
        double range = 52.0 + stage * 8.0;
        Vec3 end = resolveLaserEnd(sl, player, start, look, range);

        // Sleek weightless glowing beam widths (matching image_38f296.png!)
        float[] stageBeamDmg = {10.5F, 15.0F, 20.0F, 26.0F, 34.0F};
        float[] stageRadius  = {0.20F, 0.32F, 0.46F, 0.66F, 0.94F};
        float[] stageDomeR   = {3.2F,  4.6F,  6.4F,  8.8F,  12.6F};

        // AUTO-MARK any target hit by [Z] so [X] or [C] teleports directly to them at ANY distance!
        int hits = hitBeamEntities(sl, player, data, start, end, 0.65F + stage * 0.25F, stageBeamDmg[stage - 1], 0.55 + stage * 0.25, stage >= 3, true);
        if (hits > 0) {
            addSolarRadiance(player, 6.0F + stage * 3.0F);
            player.displayClientMessage(Component.literal("[Laser Mark] Da danh dau muc tieu! Bam [X] hoac [C] de dich chuyen combo bat ke khoang cach!")
                    .withStyle(ChatFormatting.GOLD), true);
        }

        double craterR = stage >= 5 ? 8.5 : (stage == 4 ? 5.5 : (stage == 3 ? 3.2 : 0.0));
        double craterD = stage >= 5 ? 3.6 : (stage == 4 ? 2.2 : (stage == 3 ? 1.4 : 0.0));
        int debris = stage >= 5 ? 26 : (stage == 4 ? 14 : (stage == 3 ? 6 : 0));

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, start.x, start.y, start.z,
                end.x, end.y, end.z, stageRadius[stage - 1], 12 + stage * 3, player.getYRot(), stage >= 4 ? 2 : (stage >= 2 ? 1 : 0)), sl, start, 192.0);
        queueSequentialDetonation(player, end, stageDomeR[stage - 1], stageBeamDmg[stage - 1] * 0.78F, craterR, craterD, debris, stage >= 4, true, 0);

        if (stage == 5) {
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SAKUGA_SHORT, end.x, end.y, end.z, 1.0F, 7), sl, end, 128.0);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.8F, 0.95F);
        }
        sl.playSound(null, start.x, start.y, start.z, stage >= 3 ? SoundEvents.WARDEN_SONIC_BOOM : SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.3F + stage * 0.35F, 1.65F - stage * 0.12F);
    }

    /**
     * COMBO [F] TREN KHONG + GIU [Z] — CONTINENTAL SWEEP 73 BLOCK (-36.5 -> +36.5, 15 DIEM)!
     *  - Quet laser ranh sau 2 block dai 73 block (ticks 2..30).
     *  - Sau do song loe sao '+' luot NHANH (1 tick/diem = 0.75s) tu Trai -> Phai roi moi phat no cau vang noi tiep!
     */
    private static void startContinentalSweepLaser(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 36.0);
        BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(aim.x, aim.y + 4.0, aim.z));
        Vec3 center = new Vec3(aim.x, g.getY() + 1.0, aim.z);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();
        Vec3 right = horiz.cross(new Vec3(0, 1, 0)).normalize();

        data.setCdZ(scaledCooldown(CD_Z_SWEEP, data.getRTicks() > 0));
        data.setSweepTicks(1);
        data.setSweepOrigin(center.x, center.y, center.z, right.x, right.z);
        data.setFAirHoverTicks(SWEEP_DURATION + 12);
        data.setFallImmuneTicks(180);

        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.8F, 1.35F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.6F, 0.95F);
        player.displayClientMessage(Component.literal("[COMBO F+Z] LASER HUY DIET XUYEN LUC DIA — 73 BLOCK!").withStyle(ChatFormatting.GOLD), true);
    }

    private static void tickContinentalSweep(ServerPlayer player, IPikaData data) {
        int st = data.getSweepTicks();
        if (st <= 0) return;
        ServerLevel sl = player.serverLevel();
        st++;
        data.setSweepTicks(st);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(140);

        Vec3 vel = player.getDeltaMovement();
        player.setDeltaMovement(vel.x * 0.25, 0.025, vel.z * 0.25);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, vel.x * 0.25, 0.025, vel.z * 0.25, 1.0F, 1), player);

        Vec3 center = new Vec3(data.getSweepX(), data.getSweepY(), data.getSweepZ());
        Vec3 right = new Vec3(data.getSweepRightX(), 0, data.getSweepRightZ()).normalize();

        // 15 diem quet tu -36.5b -> +36.5b = TONG 73 BLOCK (ticks 2..30, moi 2 ticks 1 diem!)
        if (st >= 2 && st <= 30 && st % 2 == 0) {
            int idx = (st - 2) / 2; // 0..14
            double offset = -36.5 + (73.0 * idx) / 14.0;
            Vec3 rawPt = center.add(right.scale(offset));
            BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(rawPt.x, rawPt.y + 8.0, rawPt.z));
            Vec3 groundPt = new Vec3(rawPt.x, g.getY() + 1.0, rawPt.z);

            Vec3 handStart = player.getEyePosition().add(player.getLookAngle().scale(1.1)).add(0, -0.1, 0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, handStart.x, handStart.y, handStart.z,
                    groundPt.x, groundPt.y, groundPt.z, 0.88F, 12, player.getYRot(), 2), sl, groundPt, 192.0);
            if (MaguConfig.isMapDestructionEnabled()) {
                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, groundPt, 3.3, 2.2, 0.0F, 0.0F);
            }
            MaguSkillManager.launchFlyingTerrainBlocks(sl, groundPt, 3.2, 4, 0.72, 1.35);
            hitBeamEntities(sl, player, data, handStart, groundPt, 2.2F, 17.0F, 0.65, true, true);

            // Song loe sao '+' luot CUC NHANH (1 tick/diem!) tu Trai -> Phai ngay tai tick 32 -> 46, roi no cau vang noi tiep!
            int fastWaveDelay = (32 - st) + idx;
            queueSequentialDetonation(player, groundPt.add(0, 0.4, 0), 7.6F, 22.0F, 4.6, 2.2, 4, true, false, fastWaveDelay);

            if (idx % 3 == 0) {
                sl.playSound(null, groundPt.x, groundPt.y, groundPt.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.8F, 1.20F + idx * 0.04F);
            }
        }

        if (st == 32) {
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SAKUGA_SHORT, center.x, center.y, center.z, 1.0F, 7), sl, center, 160.0);
            addSolarRadiance(player, 26.0F);
        }

        if (st >= SWEEP_DURATION) {
            data.setSweepTicks(0);
            data.setSlowFallTicks(32); // Roi cham muot ma sau khi quet 73 block!
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 2. [X] LIGHT-SPEED KICK (UNLIMITED-DISTANCE TELEPORT TO MARKED TARGET!)
    // =========================================================================
    private static void startLightSpeedKick(ServerPlayer player, IPikaData data) {
        if (data.getCdX() > 0 || data.getXPhase() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(4, 1))) return;
        SkillBalanceConfig.setActiveSkill(player, 4, 1);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        data.setCdX(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 1), data.getRTicks() > 0));
        data.setXPhase(1);
        data.setXTicks(1);
        data.setXDir(horiz.x, horiz.z);
        data.setFallImmuneTicks(90);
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

                // UU TIEN 1: Ke dich dang bi Light Mark (tu [Z]/[G]/[Mouse 4]) — BAT KE KHOANG CACH!
                LivingEntity target = PikaLightMarkManager.getLatestMarkedTarget(sl, player, data);
                if (target != null) {
                    Vec3 toT = target.position().subtract(origin);
                    Vec3 h = new Vec3(toT.x, 0, toT.z);
                    if (h.lengthSqr() > 1e-4) dir = h.normalize();
                } else {
                    final Vec3 scanDir = dir;
                    AABB scan = new AABB(origin, origin.add(scanDir.scale(20.0))).inflate(3.4);
                    target = sl.getEntitiesOfClass(LivingEntity.class, scan,
                                    e -> MaguSkillManager.isEnemyTarget(player, e)
                                            && e.position().subtract(origin).normalize().dot(scanDir) > 0.50)
                            .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
                }

                Vec3 dest = (target != null)
                        ? findSafeNear(sl, player, target.position(), dir.scale(-1.55))
                        : findSafeAlong(sl, player, origin, origin.add(dir.scale(15.0)), 15.0);

                // Chan loi da tu xa neu muc tieu bi bit kin khong co vi tri tele an toan!
                if (target != null && dest == null) {
                    data.setXPhase(0);
                    data.setXTicks(0);
                    data.setCdX(20);
                    player.displayClientMessage(Component.literal("[Light-Speed Kick] Vi tri quanh muc tieu bi bit kin — khong the dich chuyen!").withStyle(ChatFormatting.YELLOW), true);
                    PikaCapabilityEvents.syncToAll(player);
                    return;
                }

                if (dest != null) {
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z,
                            origin.x, origin.y, origin.z, 2.6F, 12, player.getYRot(), 1), sl, origin, 112.0);
                    if (target != null) teleportFacing(sl, player, dest, target.position().add(0, 1.0, 0));
                    else teleportClean(sl, player, dest);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, origin.x, origin.y + 0.9, origin.z,
                            dest.x, dest.y + 0.9, dest.z, 0.34F, 16, player.getYRot(), 1), sl, dest, 192.0);
                }

                Vec3 impact = (target != null) ? target.position().add(0, 0.9, 0) : player.position().add(dir.scale(2.1)).add(0, 0.9, 0);
                AABB hitBox = new AABB(impact, impact).inflate(4.6);
                int hits = 0;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hitBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                    applyPikaDamage(sl, player, e, 22.0F, true);
                    PikaLightMarkManager.applyMark(sl, player, e, data);
                    e.setDeltaMovement(dir.scale(2.35).add(0, 1.32, 0));
                    e.hurtMarked = true;
                    hits++;
                }
                if (hits > 0) {
                    addSolarRadiance(player, 15.0F);
                    // HAKI BA VUONG DO-DEN bung no khi da trung ke dich!
                    MaguNetwork.sendNear(new MaguEffectS2C(MaguEffectS2C.FX_CONQUEROR_HAKI,
                            impact.x, impact.y + 0.25, impact.z, 13.5F, 24), sl, impact, 128.0);
                    sl.playSound(null, impact.x, impact.y, impact.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.6F, 0.78F);
                }
                BlockPos ig = MaguSkillManager.findGround(sl, BlockPos.containing(impact.x, impact.y + 2.0, impact.z));
                queueSequentialDetonation(player, new Vec3(impact.x, ig.getY() + 1.0, impact.z), 6.0F, 9.0F, 3.8, 1.8, 10, true, false, 0);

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
    // 3. [C] DUAL-TRIGGER: DE (HOLD >= 0.35s) = 5 GUONG HON LOAN (+ TU KHOA DICH DINH AN)
    //                      CLICK (TAP < 0.35s) = TELE A->B->C + 1.0s TU LASER TREN KHONG!
    // =========================================================================
    private static void startHoldC(ServerPlayer player, IPikaData data) {
        if (data.getCdC() > 0 || data.getCPhase() > 0 || data.isHoldingC()) return;
        if (!YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(4, 2))) return;
        SkillBalanceConfig.setActiveSkill(player, 4, 2);
        data.setHoldingC(true);
        data.setCHoldTicks(1);
        player.serverLevel().playSound(null, player.getX(), player.getY() + 1.2, player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.15F, 1.55F);
    }

    private static void releaseHoldC(ServerPlayer player, IPikaData data) {
        if (!data.isHoldingC()) return;
        int held = data.getCHoldTicks();
        data.setHoldingC(false);
        data.setCHoldTicks(0);
        if (held >= C_HOLD_THRESHOLD) {
            launchYataHoldModeA(player, data);
        } else {
            launchMarkedTapModeB(player, data);
        }
    }

    /** TAP (< 0.35s): Tele danh lan luot 1..3 ke dich dinh An (neu chua co An -> tu fallback sang 5 Guong!). */
    private static void launchMarkedTapModeB(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        List<LivingEntity> marked = PikaLightMarkManager.consumeOrderedMarks(sl, player, data);
        if (marked.isEmpty()) {
            launchYataHoldModeA(player, data);
            return;
        }
        data.setCdC(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 2), data.getRTicks() > 0));
        data.setFallImmuneTicks(180);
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
    }

    /** HOLD (>= 0.35s): 5 Guong Mat Troi 12 canh hon loan — neu co dich dinh An trong pham vi 68b thi tia tu be trung dich! */
    private static void launchYataHoldModeA(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        data.setCdC(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 2), data.getRTicks() > 0));
        data.setFallImmuneTicks(160);
        data.setCMode(1);
        data.setCPhase(1);
        data.setCTicks(0);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();
        Vec3 right = horiz.cross(new Vec3(0, 1, 0)).normalize();

        // Lay danh sach ke dich dang dinh An trong pham vi 68b (KHONG xoa An!) de be tia hon loan trung dich!
        List<LivingEntity> markedInRange = PikaLightMarkManager.getOrderedMarksInRange(sl, player, 68.0, data);

        YataMirrorPlan plan = new YataMirrorPlan(eye);
        double[] fwdDists  = { 12.0,  23.0,  34.0,  44.0,  54.0};
        double[] latMirror = {  8.5, -14.5,  15.5, -13.0,   4.5};
        double[] altMirror = { 12.0,  16.5,  19.5,  14.5,  13.0};
        double[] latGround = {  3.5,  -7.5,   9.0,  -8.5,   0.0};

        Vec3 prevPt = eye;
        for (int i = 0; i < 5; i++) {
            Vec3 base = player.position().add(horiz.scale(fwdDists[i]));
            Vec3 mp = base.add(right.scale(latMirror[i])).add(0, altMirror[i], 0);
            Vec3 gp;
            if (!markedInRange.isEmpty() && i < Math.min(5, markedInRange.size() * 2)) {
                LivingEntity mk = markedInRange.get(i % markedInRange.size());
                gp = mk.position().add(0, 0.35, 0);
                // Dat guong cao lech phia tren muc tieu de tia phan xa tu tren troi giang trung dich!
                mp = mk.position().add(right.scale(latMirror[i] * 0.65)).add(0, altMirror[i], 0);
            } else {
                Vec3 rawG = base.add(right.scale(latGround[i]));
                BlockPos gg = MaguSkillManager.findGround(sl, BlockPos.containing(rawG.x, rawG.y + 10.0, rawG.z));
                gp = new Vec3(rawG.x, gg.getY() + 1.0, rawG.z);
            }

            plan.mirrors[i] = mp;
            plan.grounds[i] = gp;

            // Moi guong ton tai dung den luc no dot 2 (52 + i*3 ticks -> loe '+' xong bung cau vang roi bien mat!)
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_OCT_MIRROR, mp.x, mp.y, mp.z,
                    mp.x, mp.y, mp.z, 4.2F + (i == 0 ? 0.8F : 0.0F), 52 + i * 3, player.getYRot() + (i % 2 == 0 ? 30F : -30F), i), sl, mp, 192.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_DASHED_GUIDE, prevPt.x, prevPt.y, prevPt.z,
                    mp.x, mp.y, mp.z, 0.14F, 14 + i * 5, 0, 0), sl, prevPt, 192.0);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_DASHED_GUIDE, mp.x, mp.y, mp.z,
                    gp.x, gp.y + 0.5, gp.z, 0.14F, 14 + i * 5, 0, 1), sl, mp, 192.0);
            prevPt = gp.add(0, 0.5, 0);
        }

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SKY_STAR_FLASH, eye.x, eye.y, eye.z, 4.8F, 14), sl, eye, 128.0);
        YATA_PLANS.put(player.getUUID(), plan);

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
        data.setFallImmuneTicks(160);

        // --- MODE A (HOLD): CHOREOGRAPHED 5-MIRROR WIDE YATA NO KAGAMI ---
        if (data.getCMode() == 1) {
            YataMirrorPlan plan = YATA_PLANS.get(player.getUUID());
            if (plan == null) { data.setCPhase(0); data.setCTicks(0); data.setCMode(0); return; }

            if (!isStandingOnSolidGround(sl, player) && t < 38) {
                player.setDeltaMovement(0.0, 0.015, 0.0);
                player.hurtMarked = true;
                MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, 0.0, 0.015, 0.0, 1.0F, 1), player);
            }

            if (t >= 11 && t <= 35 && (t - 11) % 6 == 0) {
                int idx = (t - 11) / 6; // 0..4
                Vec3 from = (idx == 0) ? player.getEyePosition() : plan.grounds[idx - 1].add(0, 0.6, 0);
                Vec3 mp = plan.mirrors[idx];
                Vec3 gp = plan.grounds[idx];

                int beamDur = Math.max(16, 56 - t); // Luon ket thuc truoc khi guong tat (tick 64)!
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                        mp.x, mp.y, mp.z, 0.42F, beamDur, 0, 1), sl, mp, 192.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SKY_STAR_FLASH, mp.x, mp.y, mp.z, 5.2F, 12), sl, mp, 192.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, mp.x, mp.y, mp.z,
                        gp.x, gp.y + 0.2, gp.z, idx == 4 ? 0.60F : 0.42F, beamDur, 0, idx == 4 ? 2 : 1), sl, gp, 192.0);

                // Sat thuong ca doan di len (from->mp) lan di xuong (mp->gp)!
                hitBeamEntities(sl, player, data, from, mp, 1.6F, 11.0F, 0.45, true, false);
                hitBeamEntities(sl, player, data, mp, gp, 2.0F, 16.5F, 0.65, true, false);

                float domeR = (idx == 4) ? 9.2F : 5.8F;
                double cR = (idx == 4) ? 6.0 : 3.6;
                double cD = (idx == 4) ? 2.6 : 1.7;
                int deb = (idx == 4) ? 16 : 6;
                queueSequentialDetonation(player, gp.add(0, 0.4, 0), domeR, idx == 4 ? 22.0F : 13.5F, cR, cD, deb, true, false, 0);

                sl.playSound(null, mp.x, mp.y, mp.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 1.50F + idx * 0.10F);
                sl.playSound(null, gp.x, gp.y, gp.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6F, 1.25F - idx * 0.06F);
            }

            if (t == 38) {
                addSolarRadiance(player, 20.0F);
                // DOT NO LAN 2 TAI 5 GUONG PHAN CHIEU TREN KHONG (loe sao '+' -> no cau vang -> loe '+' lan luot giong F+Z!)
                for (int i = 0; i < 5; i++) {
                    Vec3 mPos = plan.mirrors[i];
                    float mDomeR = (i == 4) ? 7.2F : 5.4F;
                    queueSequentialDetonation(player, mPos, mDomeR, 12.0F, 0.0, 0.0, 0, true, false, 5 + i * 3);
                }
                if (!isStandingOnSolidGround(sl, player)) {
                    Vec3 back = player.getLookAngle().scale(-0.55).add(0, 0.36, 0);
                    player.setDeltaMovement(back);
                    player.hurtMarked = true;
                    MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, back.x, back.y, back.z, 1.0F, 1), player);
                    data.setSlowFallTicks(34);
                }
            }

            if (t >= 42) {
                YATA_PLANS.remove(player.getUUID());
                data.setCPhase(0); data.setCTicks(0); data.setCMode(0);
                YonkoCombatCore.applyPostCastGcd(player);
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- MODE B (TAP): A -> B -> C -> DA LEN TROI -> TELE TREN KHONG -> TU LASER 1.0s -> BAN XUONG -> HAT LUI & ROI CHAM! ---
        int[] targetIds = {data.getCTargetId0(), data.getCTargetId1(), data.getCTargetId2()};
        int count = data.getCTargetCount();
        List<Vec3> stops = C_STOP_POINTS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());

        if (phase == 1) {
            if (t == 1 || t == 7 || t == 13) {
                int idx = (t - 1) / 6;
                if (idx < count) {
                    Entity raw = sl.getEntity(targetIds[idx]);
                    if (raw instanceof LivingEntity target && target.isAlive() && target.level() == sl
                            && MaguSkillManager.isEnemyTarget(player, target)) {
                        Vec3 from = player.position().add(0, 1.0, 0);
                        Vec3 dirTo = target.position().subtract(player.position());
                        Vec3 horiz = new Vec3(dirTo.x, 0, dirTo.z);
                        horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
                        Vec3 strikePos = findSafeNear(sl, player, target.position(), horiz.scale(-1.55));
                        if (strikePos != null) {
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, player.getX(), player.getY(), player.getZ(),
                                    player.getX(), player.getY(), player.getZ(), 2.6F, 18, player.getYRot(), 1), sl, from, 144.0);
                            teleportFacing(sl, player, strikePos, target.position().add(0, 1.0, 0));
                            Vec3 to = strikePos.add(0, 1.0, 0);

                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                                    to.x, to.y, to.z, 0.36F, 28, 0, 1), sl, to, 192.0);
                            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, target.getX(), target.getY() + 0.15, target.getZ(),
                                    4.2F, 16), sl, to, 128.0);

                            applyPikaDamage(sl, player, target, 18.5F, true);
                            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 18, 6, false, false));
                            target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
                            target.hurtMarked = true;

                            if (idx < count - 1) {
                                BlockPos sg = MaguSkillManager.findGround(sl, BlockPos.containing(target.getX(), target.getY() + 2.0, target.getZ()));
                                stops.add(new Vec3(target.getX(), sg.getY() + 1.0, target.getZ()));
                            }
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

        int finalIdx = Math.max(0, count - 1);
        Entity rawFinal = sl.getEntity(targetIds[finalIdx]);
        LivingEntity finalTgt = (rawFinal instanceof LivingEntity le && le.isAlive() && le.level() == sl) ? le : null;

        // Phase 2: Da muc tieu cuoi len troi (t=3) -> Tele len tren khong lech sau (t=8) -> chuyen sang Phase 3 tu laser 1.0s!
        if (phase == 2) {
            if (t == 3 && finalTgt != null) {
                Vec3 nearT = findSafeNear(sl, player, finalTgt.position(), player.getLookAngle().scale(-1.4));
                if (nearT != null) teleportFacing(sl, player, nearT, finalTgt.position().add(0, 1.0, 0));
                applyPikaDamage(sl, player, finalTgt, 14.0F, true);
                finalTgt.setDeltaMovement(0.0, 1.68, 0.0);
                finalTgt.hurtMarked = true;
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, finalTgt.getX(), finalTgt.getY() + 0.3, finalTgt.getZ(), 4.8F, 14), sl, finalTgt.position(), 128.0);
                sl.playSound(null, finalTgt.getX(), finalTgt.getY(), finalTgt.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.8F, 1.35F);
            } else if (t >= 8) {
                Vec3 tgtPos = (finalTgt != null) ? finalTgt.position().add(0, finalTgt.getBbHeight() * 0.5, 0) : player.position().add(player.getLookAngle().scale(4.0));
                Vec3 lookH = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
                lookH = lookH.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : lookH.normalize();
                Vec3 aerialAnchor = tgtPos.subtract(lookH.scale(4.2));
                Vec3 aerial = findSafeAerialAbove(sl, player, aerialAnchor, 7.5, 11.5);
                if (aerial == null) aerial = findSafeAerialAbove(sl, player, tgtPos, 6.0, 11.0);
                Vec3 from = player.position().add(0, 1.0, 0);
                if (aerial != null) {
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, player.getX(), player.getY(), player.getZ(),
                            player.getX(), player.getY(), player.getZ(), 2.6F, 14, player.getYRot(), 1), sl, from, 128.0);
                    teleportFacing(sl, player, aerial, tgtPos);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                            aerial.x, aerial.y + 0.8, aerial.z, 0.32F, 18, 0, 1), sl, aerial, 160.0);
                    sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5F, 1.80F);
                }
                data.setCPhase(3); // Phase 3: Dung tren khong tu laser 1.0s (20 ticks) roi ban xuong!
                data.setCTicks(0);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.8F, 1.35F);
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // Phase 3: DUNG LO LUNG TREN KHONG TU LASER 1.0s (t = 1..20) -> BAN PHAT CUOI XUONG MUC TIEU -> HAT LUI & ROI CHAM!
        if (t < C_AERIAL_CHARGE_TICKS) {
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, 0.0, 0.0, 0.0, 1.0F, 1), player);
            // Ham roi nhe cho muc tieu cuoi trong 1s tu luc de luon nam gon trong tam ban!
            if (finalTgt != null && finalTgt.isAlive()) {
                Vec3 tv = finalTgt.getDeltaMovement();
                if (tv.y < -0.05) {
                    finalTgt.setDeltaMovement(tv.x * 0.5, -0.05, tv.z * 0.5);
                    finalTgt.hurtMarked = true;
                }
            }
            if (t == 8 || t == 15) {
                sl.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.8F, t == 8 ? 1.45F : 1.85F);
            }
            return;
        }

        if (t == C_AERIAL_CHARGE_TICKS) {
            Vec3 tgtPos = (finalTgt != null)
                    ? finalTgt.position().add(0, finalTgt.getBbHeight() * 0.5, 0)
                    : MaguSkillManager.raycastPoint(sl, player, 32.0);
            teleportFacing(sl, player, player.position(), tgtPos);
            Vec3 beamStart = player.getEyePosition().add(player.getLookAngle().scale(0.8));
            Vec3 dirDown = tgtPos.subtract(beamStart).normalize();
            Vec3 slamGround = resolveLaserEnd(sl, player, beamStart, dirDown, 48.0);

            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, beamStart.x, beamStart.y, beamStart.z,
                    slamGround.x, slamGround.y, slamGround.z, 0.78F, 24, 0, 2), sl, slamGround, 176.0);
            if (finalTgt != null && finalTgt.isAlive()) {
                applyPikaDamage(sl, player, finalTgt, 24.0F, true);
                finalTgt.setDeltaMovement(dirDown.x * 0.65, -1.60, dirDown.z * 0.65);
                finalTgt.hurtMarked = true;
            }
            hitBeamEntities(sl, player, data, beamStart, slamGround, 3.0F, 14.0F, 0.45, true, false);
            sl.playSound(null, beamStart.x, beamStart.y, beamStart.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.6F, 1.02F);

            // Hat lui ve sau & roi cham muot ma!
            Vec3 recoil = dirDown.scale(-0.62).add(0, 0.42, 0);
            player.setDeltaMovement(recoil);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, recoil.x, recoil.y, recoil.z, 1.0F, 1), player);
            data.setSlowFallTicks(38);

            int seqIdx = 0;
            for (Vec3 sp : stops) {
                queueSequentialDetonation(player, sp, 5.4F, 12.0F, 3.2, 1.5, 5, true, false, 2 + seqIdx * 4);
                seqIdx++;
            }
            queueSequentialDetonation(player, slamGround.add(0, 0.4, 0), 9.4F, 24.0F, 6.4, 2.8, 18, true, false, 2 + seqIdx * 4);
            addSolarRadiance(player, 24.0F);
        } else if (t >= C_AERIAL_CHARGE_TICKS + 3) {
            C_STOP_POINTS.remove(player.getUUID());
            data.setCPhase(0); data.setCTicks(0); data.setCMode(0);
            data.setCTargetCount(0); data.setCTargetIds(-1, -1, -1);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 4. [G] SOLAR FLASH — BAN KINH 20B, TOI DA 3 MUC TIEU: CHOANG THAT 2.5s + ICON 3D + TICH AN!
    // =========================================================================
    private static void startSolarFlash(ServerPlayer player, IPikaData data) {
        if (data.getCdG() > 0 || data.getGPhase() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(4, 3))) return;
        SkillBalanceConfig.setActiveSkill(player, 4, 3);
        data.setCdG(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 3), data.getRTicks() > 0));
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
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.3, player.getZ(), 10, 0.9, 0.6, 0.9, 0.10);
            if (t >= G_WINDUP_TICKS) {
                data.setGPhase(2);
                Vec3 center = player.position().add(0, 1.0, 0);
                AABB box = new AABB(center, center).inflate(G_RADIUS);
                List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(player, en));
                foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));

                int stunnedAndMarked = 0;
                for (LivingEntity e : foes) {
                    if (stunnedAndMarked >= 3) break;
                    if (Math.hypot(e.getX() - player.getX(), e.getZ() - player.getZ()) > G_RADIUS) continue;
                    applyPikaDamage(sl, player, e, 18.0F, true);
                    applyTrueStun(sl, e, G_STUN_TICKS);
                    PikaLightMarkManager.applyMark(sl, player, e, data);
                    stunnedAndMarked++;
                }
                if (stunnedAndMarked > 0) addSolarRadiance(player, 16.0F);

                // Vom sang lon 18.5b + vong tron 20b khop dung tam choang!
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST, center.x, center.y, center.z, center.x, center.y, center.z, 15.5F, 24, 0.0F, 1), sl, center, 160.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, player.getX(), player.getY() + 0.18, player.getZ(), (float) G_RADIUS, 20), sl, center, 160.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SOLAR_SKY, center.x, center.y, center.z, 0.85F, 16), sl, center, 64.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 1.6F, 10), sl, center, 80.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.4F, 1.85F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 1.30F);
                if (stunnedAndMarked > 0) {
                    player.displayClientMessage(Component.literal("[Solar Flash] Choang that 2.5s & Gan An " + stunnedAndMarked + "/3 muc tieu! Click [C] de combo A->B->C!").withStyle(ChatFormatting.GOLD), true);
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
    // 5. [V] YASAKANI NO MAGATAMA — DICH CHUYEN LEN KHONG -> DOI 1.0s -> XA 32 TIA SAU LUNG!
    // =========================================================================
    private static void startYasakani(ServerPlayer player, IPikaData data) {
        if (data.getCdV() > 0 || data.getVTicks() > 0) return;
        ServerLevel sl = player.serverLevel();
        Vec3 origin = player.position();
        Vec3 aerial = findSafeAerialAbove(sl, player, origin, 12.0, 18.0);
        if (aerial == null) {
            player.displayClientMessage(Component.literal("[Yasakani] Khong du khoang troi phia tren de dich chuyen!").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(4, 4))) return;
        SkillBalanceConfig.setActiveSkill(player, 4, 4);

        data.setCdV(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 4), data.getRTicks() > 0));
        data.setVTicks(1);
        data.setFallImmuneTicks(160);

        // Dich chuyen anh sang tuc thoi len tren khong (khong bay/nhay cham!)
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z,
                origin.x, origin.y, origin.z, 2.6F, 14, player.getYRot(), 1), sl, origin, 128.0);
        teleportClean(sl, player, aerial);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, origin.x, origin.y + 0.5, origin.z,
                aerial.x, aerial.y + 0.5, aerial.z, 0.42F, 18, player.getYRot(), 1), sl, aerial, 160.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, aerial.x, aerial.y - 0.1, aerial.z, 6.8F, 16), sl, aerial, 128.0);
        sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.7F, 1.70F);
        sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.9F, 1.55F);
    }

    private static void tickYasakani(ServerPlayer player, IPikaData data) {
        int t = data.getVTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setVTicks(t);
        player.fallDistance = 0.0F;
        data.setFallImmuneTicks(130);

        // Giu lo lung on dinh suot pha doi 1.0s (t=1..20) va pha xa tia (t=21..51)!
        if (t < V_END_TICKS) {
            player.setDeltaMovement(0.0, 0.015, 0.0);
            player.hurtMarked = true;
            MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, 0.0, 0.015, 0.0, 1.0F, 1), player);
        }

        // 1.0s doi tu luc tren khong (t=1..20)
        if (t <= V_CHARGE_TICKS) {
            if (t == 10 || t == 17) {
                sl.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.7F, t == 10 ? 1.45F : 1.85F);
            }
            return;
        }

        // Sau 1.0s (t=21..51): 16 dot x 2 tia = 32 tia laser manh trai rong canh quat sau lung xa xuong!
        if (t >= V_CHARGE_TICKS + 1 && t <= V_END_TICKS - 1 && t % 2 == 1) {
            Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 54.0);
            Vec3 look = player.getLookAngle();
            Vec3 fwd = new Vec3(look.x, 0, look.z);
            fwd = fwd.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : fwd.normalize();
            Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();

            int hits = 0;
            for (int k = 0; k < 2; k++) {
                double sideSign = (k == 0) ? -1.0 : 1.0;
                double lat = sideSign * (1.8 + sl.random.nextDouble() * 5.2);
                double back = 2.0 + sl.random.nextDouble() * 2.4 + Math.abs(lat) * 0.25;
                double high = 1.6 + sl.random.nextDouble() * 4.2;
                Vec3 start = player.position().add(right.scale(lat)).subtract(fwd.scale(back)).add(0, high, 0);

                Vec3 spread = aim.add((sl.random.nextDouble() - 0.5) * 9.5, (sl.random.nextDouble() - 0.5) * 1.5, (sl.random.nextDouble() - 0.5) * 9.5);
                Vec3 dir = spread.subtract(start).normalize();
                Vec3 end = resolveLaserEnd(sl, player, start, dir, 64.0);

                hits += blastSolarSphere(sl, player, data, end, 3.8, 9.2F, 0.52, 0.52, false, false);
                if (k == 0 && t % 4 == 1 && MaguConfig.isMapDestructionEnabled()) {
                    VolcanicTerrainDestroyer.carveVolcanicCrater(sl, end, 2.6, 1.3, 0.0F, 0.0F);
                    MaguSkillManager.launchFlyingTerrainBlocks(sl, end, 3.0, 3, 0.65, 1.25);
                }
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SKY_STAR_FLASH, start.x, start.y, start.z, 2.2F, 8), sl, start, 144.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, start.x, start.y, start.z,
                        end.x, end.y, end.z, 0.22F, 11, 0, 0), sl, start, 160.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST, end.x, end.y, end.z,
                        end.x, end.y, end.z, 3.8F, 15, 0.0F, 1), sl, end, 160.0);
            }
            if (hits > 0) addSolarRadiance(player, 4.5F);
            if (t % 4 == 1) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.85F);
                sl.playSound(null, aim.x, aim.y, aim.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 1.32F);
            }
        }

        if (t >= V_END_TICKS) {
            data.setVTicks(0);
            data.setSlowFallTicks(28);
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 6. [R] LIGHT CLONES REWORK (v7.4.4 — EGGHEAD 6-CLONE AMA NO MURAKUMO LEGION!)
    //    - Cast 1: Tach 6 Phan Than Kiem Anh Sang theo doi hinh V-Wing 3D (10s, +Speed II, -25% CD)
    //              Moi 0.6s, 2-3 phan than luot BLITZ xuyen dich chem Ama no Murakumo + tu dong gan Light Mark!
    //    - Cast 2 (Recast): Bao vay luc giac 6 dinh quanh muc tieu -> 6 duong chem cheo Omnislash -> No Mat Troi!
    // =========================================================================
    private static void triggerOrRecastLightClones(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        if (data.getRTicks() > 0 && data.getRRecastTicks() == 0) {
            // LOCK TARGET FOR HEXAGONAL OMNISLASH CONVERGENCE!
            LivingEntity marked = PikaLightMarkManager.getLatestMarkedTarget(sl, player, data);
            Vec3 lockPos;
            if (marked != null && marked.distanceTo(player) <= 40.0) {
                lockPos = marked.position();
            } else {
                Vec3 aim = MaguSkillManager.raycastPoint(sl, player, 32.0);
                BlockPos g = MaguSkillManager.findGround(sl, BlockPos.containing(aim.x, aim.y + 4.0, aim.z));
                lockPos = new Vec3(aim.x, g.getY() + 1.0, aim.z);
            }
            data.setRCenter(lockPos.x, lockPos.y, lockPos.z);
            data.setRRecastTicks(1);

            // Spawn 6 dashed hexagonal targeting lines + Sun-Mirror flash + slow enemies inside the hexagon!
            for (int i = 0; i < 6; i++) {
                double ang = (Math.PI / 3.0) * i;
                double yOff = (i % 2 == 0) ? 1.1 : 4.0;
                Vec3 vtx = lockPos.add(Math.cos(ang) * 7.5, yOff, Math.sin(ang) * 7.5);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_DASHED_GUIDE, vtx.x, vtx.y, vtx.z,
                        lockPos.x, lockPos.y + 1.0, lockPos.z, 0.14F, 12, 0, i == 0 ? 1 : 0), sl, lockPos, 160.0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SKY_STAR_FLASH, vtx.x, vtx.y, vtx.z, 2.4F, 10), sl, vtx, 144.0);
            }
            AABB trap = new AABB(lockPos, lockPos).inflate(8.5, 5.0, 8.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, trap, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 5, false, false));
                PikaLightMarkManager.applyMark(sl, player, e, data);
            }

            sl.playSound(null, lockPos.x, lockPos.y, lockPos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.2F, 1.55F);
            sl.playSound(null, lockPos.x, lockPos.y, lockPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 1.70F);
            player.displayClientMessage(Component.literal("[Thien Quang Loan Tram] 6 Phan Than bao vay luc giac — OMNISLASH!").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        if (data.getCdR() > 0 || data.getRTicks() > 0 || data.getRRecastTicks() > 0) return;
        if (!YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(4, 5))) return;
        SkillBalanceConfig.setActiveSkill(player, 4, 5);

        data.setCdR(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 5), false));
        data.setRTicks(1);
        data.setRRecastTicks(0);
        data.setRCenter(player.getX(), player.getY(), player.getZ());
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, R_DURATION_TICKS, 1, false, false));

        // LIGHT-SPLIT REFRACTION VFX: Sun-Mirror flash behind Kizaru + 6 golden split beams bursting into V-wing!
        Vec3 origin = player.position().add(0, 1.1, 0);
        double yawRad = Math.toRadians(player.getYRot());
        double fwdX = -Math.sin(yawRad), fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad), rightZ = Math.sin(yawRad);
        double[] latOff = { -3.4,  3.4, -5.8,  5.8, -2.6,  2.6 };
        double[] fwdOff = { -1.2, -1.2, -3.0, -3.0, -4.4, -4.4 };
        double[] altOff = {  0.8,  0.8,  2.5,  2.5,  4.0,  4.0 };

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_OCT_MIRROR,
                origin.x - fwdX * 1.4, origin.y + 0.3, origin.z - fwdZ * 1.4,
                origin.x, origin.y, origin.z, 3.8F, 22, player.getYRot(), 0), sl, origin, 144.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, player.getX(), player.getY() + 0.18, player.getZ(), 9.5F, 18), sl, origin, 128.0);
        for (int i = 0; i < 6; i++) {
            Vec3 dst = new Vec3(player.getX() + rightX * latOff[i] + fwdX * fwdOff[i],
                    player.getY() + altOff[i],
                    player.getZ() + rightZ * latOff[i] + fwdZ * fwdOff[i]);
            MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, origin.x, origin.y, origin.z,
                    dst.x, dst.y, dst.z, 0.24F, 12, player.getYRot(), 1), sl, origin, 144.0);
        }

        sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.7F, 1.65F);
        sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.45F);
        player.displayClientMessage(Component.literal("[Light Clones] 6 Phan Than Kiem Anh Sang (+Speed II, -25% CD, 10s) — bam [R] lan 2 de Omnislash!").withStyle(ChatFormatting.GOLD), true);
    }

    private static void tickLightClones(ServerPlayer player, IPikaData data) {
        ServerLevel sl = player.serverLevel();
        int rt = data.getRTicks();
        int recT = data.getRRecastTicks();
        if (rt <= 0 && recT <= 0) return;

        // --- RECAST: 3-BEAT HEXAGONAL OMNISLASH CONVERGENCE ---
        if (recT > 0) {
            recT++;
            data.setRRecastTicks(recT);
            Vec3 converge = new Vec3(data.getRCenterX(), data.getRCenterY(), data.getRCenterZ());

            // Beat 2 (recT = 11, 13, 15): 3 pairs of opposing clones crisscross-slash straight through the center!
            if (recT == 11 || recT == 13 || recT == 15) {
                int pairIdx = (recT - 11) / 2; // 0, 1, 2
                for (int k = 0; k < 2; k++) {
                    int vIdx = pairIdx + k * 3;
                    double ang = (Math.PI / 3.0) * vIdx;
                    double yStart = (vIdx % 2 == 0) ? 1.0 : 3.6;
                    Vec3 pStart = converge.add(Math.cos(ang) * 7.8, yStart, Math.sin(ang) * 7.8);
                    Vec3 pEnd   = converge.add(-Math.cos(ang) * 7.8, 0.8 + (1 - k) * 1.4, -Math.sin(ang) * 7.8);
                    float slashYaw = (float) Math.toDegrees(Math.atan2(-(pEnd.x - pStart.x), pEnd.z - pStart.z));

                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER,
                            pStart.x, pStart.y, pStart.z, pEnd.x, pEnd.y, pEnd.z, 0.34F, 12, slashYaw, 1), sl, converge, 160.0);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CLONE_SLASH,
                            converge.x + Math.cos(ang) * 1.4, converge.y + 0.9, converge.z + Math.sin(ang) * 1.4,
                            converge.x, converge.y, converge.z, 3.4F, 11, slashYaw, pairIdx + k), sl, converge, 160.0);
                }
                AABB slashBox = new AABB(converge, converge).inflate(8.2, 4.5, 8.2);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, slashBox, en -> MaguSkillManager.isEnemyTarget(player, en))) {
                    applyPikaDamage(sl, player, e, 10.0F, true);
                    PikaLightMarkManager.applyMark(sl, player, e, data);
                    e.setDeltaMovement(0.0, 0.22, 0.0);
                    e.hurtMarked = true;
                }
                sl.playSound(null, converge.x, converge.y, converge.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 1.35F + pairIdx * 0.14F);
                sl.playSound(null, converge.x, converge.y, converge.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.8F, 1.65F + pairIdx * 0.12F);
            }

            // Beat 3 (recT = 20): All 6 clones converge -> Solar Cross Implosion + 350ms Sakuga!
            if (recT == 20) {
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SAKUGA_SHORT, converge.x, converge.y + 0.8, converge.z, 1.0F, 7), sl, converge, 128.0);
                queueSequentialDetonation(player, converge.add(0, 0.8, 0), 11.5F, 26.0F, 6.5, 2.6, 18, true, true, 0);
                addSolarRadiance(player, 22.0F);
                sl.playSound(null, converge.x, converge.y, converge.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.4F, 1.08F);
            }

            if (recT >= R_RECAST_DURATION) {
                data.setRTicks(0); data.setRRecastTicks(0);
                YonkoCombatCore.applyPostCastGcd(player);
                PikaCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- ACTIVE AUTONOMOUS BLITZ-SLASH FORMATION (10s) ---
        rt++;
        data.setRTicks(rt);
        data.setRCenter(player.getX(), player.getY(), player.getZ());

        // Moi 12 ticks (0.60s): 3 phan than luot BLITZ-DASH tu doi hinh xuyen qua ke dich trong 26b + chem kiem Ama no Murakumo!
        if (rt >= 12 && rt % 12 == 0) {
            Vec3 center = player.position();
            AABB area = new AABB(center, center).inflate(26.0, 12.0, 26.0);
            List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, area, en -> MaguSkillManager.isEnemyTarget(player, en));
            if (!foes.isEmpty()) {
                foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
                float perSlashDmg = (foes.size() == 1) ? 8.5F : 13.5F;
                double yawRad = Math.toRadians(player.getYRot());
                double fwdX = -Math.sin(yawRad), fwdZ = Math.cos(yawRad);
                double rightX = Math.cos(yawRad), rightZ = Math.sin(yawRad);
                double[] latOff = { -3.4,  3.4, -5.8,  5.8, -2.6,  2.6 };
                double[] fwdOff = { -1.2, -1.2, -3.0, -3.0, -4.4, -4.4 };
                double[] altOff = {  0.8,  0.8,  2.2,  2.2,  3.6,  3.6 };

                int waveShift = (rt / 12) % 2;
                for (int k = 0; k < 3; k++) {
                    int cIdx = (waveShift * 3 + k) % 6;
                    LivingEntity tgt = foes.get(k % foes.size());
                    Vec3 clonePos = new Vec3(
                            center.x + rightX * latOff[cIdx] + fwdX * fwdOff[cIdx],
                            center.y + altOff[cIdx],
                            center.z + rightZ * latOff[cIdx] + fwdZ * fwdOff[cIdx]
                    );
                    Vec3 tPos = tgt.position().add(0, tgt.getBbHeight() * 0.55, 0);
                    Vec3 dVec = tPos.subtract(clonePos);
                    Vec3 dir = dVec.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : dVec.normalize();
                    Vec3 overshoot = tPos.add(dir.scale(3.6));
                    float slashYaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));

                    applyPikaDamage(sl, player, tgt, perSlashDmg, true);
                    PikaLightMarkManager.applyMark(sl, player, tgt, data);

                    // Golden light-speed dash beam through target + mid-slash 3D clone & crescent arc!
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER,
                            clonePos.x, clonePos.y, clonePos.z, overshoot.x, overshoot.y, overshoot.z, 0.24F, 10, slashYaw, 1), sl, tPos, 144.0);
                    MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CLONE_SLASH,
                            tPos.x, tPos.y, tPos.z, overshoot.x, overshoot.y, overshoot.z, 2.7F, 11, slashYaw, cIdx), sl, tPos, 144.0);
                }
                addSolarRadiance(player, 5.5F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 1.55F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.80F);
            }
        }

        if (rt >= R_DURATION_TICKS) {
            data.setRTicks(0);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 7. [F] 5-STACK LIGHT-STEP TELEPORT (+ MID-AIR HOVER FOR [F+Z] 73B SWEEP!)
    // =========================================================================
    private static void triggerLightStepTeleport(ServerPlayer player, IPikaData data) {
        if (data.getCdF() > 0 || YonkoCombatCore.isAnySkillChanneling(player)) return;
        if (data.getFStacks() <= 0) {
            player.displayClientMessage(Component.literal(
                    String.format("[Light-Step] Het stack! Hoi stack tiep sau %.1fs", data.getFRechargeTicks() / 20.0F))
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        ServerLevel sl = player.serverLevel();
        Vec3 origin = player.position();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 dest = findSafeAlong(sl, player, origin, origin.add(look.scale(16.0)), 16.0);
        if (dest == null) {
            player.displayClientMessage(Component.literal("[Light-Step] Bi chan — khong co vi tri trong phia truoc!").withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        var coreOpt = player.getCapability(com.yonkofruits.core.YonkoCoreProvider.CORE_DATA).resolve();
        if (coreOpt.isPresent()) {
            float cost = Math.round(SkillBalanceConfig.getManaCost(4, 6) * MaguConfig.ENERGY_COST_MULTIPLIER.get().floatValue());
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
            data.setFRechargeTicks(SkillBalanceConfig.getCooldownTicks(4, 6));
        }
        data.setCdF(CD_F_STEP);
        data.setFallImmuneTicks(120);

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, origin.x, origin.y, origin.z,
                origin.x, origin.y, origin.z, 2.4F, 12, player.getYRot(), 1), sl, origin, 96.0);
        teleportClean(sl, player, dest);

        boolean airborneDest = !isStandingOnSolidGround(sl, player);
        data.setFAirHoverTicks(airborneDest ? F_AIR_HOVER_DURATION : 0);

        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, origin.x, origin.y + 0.9, origin.z,
                dest.x, dest.y + 0.9, dest.z, 0.28F, 12, player.getYRot(), 1), sl, dest, 128.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, dest.x, dest.y + 0.4, dest.z, 3.2F, 10), sl, dest, 96.0);
        sl.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.35F, 1.75F);
        sl.playSound(null, dest.x, dest.y, dest.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.80F);

        if (airborneDest) {
            player.displayClientMessage(Component.literal("[Light-Step " + newStacks + "/5] Dang tren khong — giu [Z] de ban LASER XUYEN LUC DIA 73B!").withStyle(ChatFormatting.GOLD), true);
        }
    }

    // =========================================================================
    // 8. [B] TENRAI — SKY OF 36 '+' STARS & CHAOTIC METEOR LASER RAIN (100% SOLAR RADIANCE!)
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
        Vec3 target = MaguSkillManager.raycastPoint(sl, player, 44.0);
        BlockPos tg = MaguSkillManager.findGround(sl, BlockPos.containing(target.x, target.y + 3.0, target.z));
        Vec3 groundCenter = new Vec3(target.x, tg.getY() + 1.0, target.z);
        Vec3 aerial = findSafeAerialAbove(sl, player, groundCenter, 18.0, 24.0);
        if (aerial == null) {
            player.displayClientMessage(Component.literal("[TENRAI] Khong du khoang troi phia tren de thang thien!").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(4, 7))) return;
        SkillBalanceConfig.setActiveSkill(player, 4, 7);

        data.setSolarRadiance(0.0F);
        data.setCdB(scaledCooldown(SkillBalanceConfig.getCooldownTicks(4, 7), false));
        data.setBPhase(1);
        data.setBTicks(0);
        data.setBSeed(sl.random.nextInt(1000000));
        data.setBLookYaw(player.getYRot());
        data.setBOrigin(groundCenter.x, groundCenter.y, groundCenter.z, aerial.y);
        data.setFallImmuneTicks(340);

        Vec3 orig = player.position();
        // PERMANENT FIX: groundCenter (NOT tgtCenter!)
        teleportFacing(sl, player, aerial, groundCenter);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, orig.x, orig.y + 0.5, orig.z,
                aerial.x, aerial.y + 0.5, aerial.z, 0.72F, 24, 0, 2), sl, aerial, 192.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE_RING, aerial.x, aerial.y - 0.1, aerial.z, 9.5F, 24), sl, aerial, 192.0);
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SOLAR_SKY, groundCenter.x, groundCenter.y, groundCenter.z, 1.0F, B_END_TICK), sl, groundCenter, 192.0);
        sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.2F, 1.05F);
        sl.playSound(null, aerial.x, aerial.y, aerial.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 3.0F, 1.40F);
        player.displayClientMessage(Component.literal("[TENRAI] 36 Ngoi Sao '+' dang thap sang bau troi (5.0s)...").withStyle(ChatFormatting.GOLD), true);
    }

    /** Tinh toa do deterministically cua Ngoi Sao '+' thu i (0..35) trai rong tren bau troi sau lung Kizaru! */
    public static Vec3 computeTenraiSkyStarPos(Vec3 groundCenter, double apexY, float lookYawDeg, int seed, int idx) {
        double yawRad = Math.toRadians(lookYawDeg);
        double fwdX = -Math.sin(yawRad), fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad), rightZ = Math.sin(yawRad);

        // Trai rong hinh vom bau troi phia sau & tren dau (ban kinh ngang 26b, cao +4..+18b tren apexY!)
        double phase = (seed % 360) * (Math.PI / 180.0);
        double frac = (idx + 0.5) / 36.0;
        double lat = (Math.sin(idx * GOLDEN_ANGLE + phase)) * (6.0 + 21.0 * Math.sqrt(frac));
        double back = -2.5 - (Math.abs(Math.cos(idx * 1.7 + phase)) * 14.0) - (idx % 3) * 2.5;
        double elev = 3.5 + (idx % 6) * 2.4 + Math.sqrt(frac) * 5.0;

        return new Vec3(
                groundCenter.x + rightX * lat + fwdX * back,
                apexY + elev,
                groundCenter.z + rightZ * lat + fwdZ * back
        );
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
        data.setFallImmuneTicks(200);

        if (t <= B_FINAL_TICK) {
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, apexY, center.z);
        }

        // 5-second ascending tension cues
        if (t == 20 || t == 40 || t == 60 || t == 80) {
            int sec = t / 20;
            sl.playSound(null, center.x, apexY, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.8F, 0.90F + sec * 0.22F);
            sl.playSound(null, center.x, apexY, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.6F, 1.15F + sec * 0.18F);
            if (t >= 40) {
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.8F, 0.72F + sec * 0.10F);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, apexY, center.z, 0.55F + sec * 0.28F, 12), sl, center, 160.0);
            }
        }

        // Phase 4: CHAOTIC METEOR-SHOWER LASER RAIN (ticks 101..136, moi 2 ticks 2 sao '+' tren troi LOE SANG & ban tia hon loan!)
        if (t >= B_RAIN_START && t <= B_RAIN_END && t % 2 == 1) {
            if (t == B_RAIN_START) {
                data.setBPhase(2);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.6F, 0.95F);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.6F, 0.85F);
            }
            int burstIdx = (t - B_RAIN_START) / 2; // 0..17
            Random rand = new Random(data.getBSeed() + burstIdx * 131L);
            Map<UUID, Integer> burstCap = new HashMap<>();

            for (int k = 0; k < 2; k++) {
                int starIdx = (burstIdx * 2 + k) % 36;
                Vec3 skyOrigin = computeTenraiSkyStarPos(center, apexY, data.getBLookYaw(), data.getBSeed(), starIdx);

                // Chaotic wide ground impact across 26-block radius!
                double r = Math.sqrt(rand.nextDouble()) * 25.0;
                double ang = rand.nextDouble() * Math.PI * 2.0;
                double gx = center.x + Math.cos(ang) * r;
                double gz = center.z + Math.sin(ang) * r;
                BlockPos gg = MaguSkillManager.findGround(sl, BlockPos.containing(gx, center.y + 10.0, gz));
                Vec3 imp = new Vec3(gx, gg.getY() + 1.0, gz);
                Vec3 pierceEnd = imp.add(imp.subtract(skyOrigin).normalize().scale(22.0));

                hitBeamEntitiesCapped(sl, player, skyOrigin, pierceEnd, 2.0F, 15.0F, 0.72, true, burstCap, 2);
                if (k == 0 && burstIdx % 2 == 0 && MaguConfig.isMapDestructionEnabled()) {
                    VolcanicTerrainDestroyer.carveVolcanicCrater(sl, imp, 4.4, 2.2, 0.0F, 0.0F);
                    MaguSkillManager.launchFlyingTerrainBlocks(sl, imp, 3.8, 3, 0.75, 1.55);
                }
                // 1) Ngoi sao '+' tren troi LOE SANG 1 phat ruc ro ngay luc ban!
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SKY_STAR_FLASH, skyOrigin.x, skyOrigin.y, skyOrigin.z, 5.5F, 12), sl, skyOrigin, 192.0);
                // 2) Tia laser vang-trang muot phong xuyen tu ngoi sao '+' tren troi xuong dat!
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, skyOrigin.x, skyOrigin.y, skyOrigin.z,
                        imp.x, imp.y - 3.0, imp.z, 0.44F, 14, 0, 1), sl, imp, 192.0);
                // 3) No cau vang an mon pixel tai diem cham!
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_STAR_DOME_BLAST, imp.x, imp.y, imp.z,
                        imp.x, imp.y, imp.z, 6.2F, 24, 0.0F, 1), sl, imp, 192.0);
            }
            if (burstIdx % 2 == 0) {
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 2.2F, 9), sl, center, 176.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0F, 0.78F);
                sl.playSound(null, center.x, apexY, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.4F, 1.75F);
            }
        }

        // Phase 5: TITANIC CENTRAL CONVERGENCE + MASSIVE CRATER (R=18, D=7.0) + 48 FLYING BLOCKS + 0.5s SAKUGA!
        if (t == B_FINAL_TICK) {
            data.setBPhase(3);
            if (MaguConfig.isMapDestructionEnabled()) {
                VolcanicTerrainDestroyer.carveVolcanicCrater(sl, center, 18.0, 7.0, 0.0F, 0.0F);
            }
            MaguSkillManager.launchFlyingTerrainBlocks(sl, center, 16.0, 48, 1.15, 2.30);
            blastSolarSphere(sl, player, data, center, 24.0, 48.0F, 2.6, 2.15, true, false);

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
            data.setSlowFallTicks(38); // Roi cham muot ma hoac luot xuong an toan!
            BlockPos landG = MaguSkillManager.findGround(sl, BlockPos.containing(center.x, center.y + 8.0, center.z));
            Vec3 safeLand = findSafeNear(sl, player, new Vec3(center.x, landG.getY() + 1.0, center.z), Vec3.ZERO);
            if (safeLand != null) {
                Vec3 from = player.position();
                teleportClean(sl, player, safeLand);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_VOLUMETRIC_LASER, from.x, from.y, from.z,
                        safeLand.x, safeLand.y + 0.8, safeLand.z, 0.42F, 14, 0, 1), sl, safeLand, 160.0);
                sl.playSound(null, safeLand.x, safeLand.y, safeLand.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5F, 1.65F);
            }
            YonkoCombatCore.applyPostCastGcd(player);
            PikaCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // MAIN SERVER PLAYER TICK (FIXED: ALWAYS SYNC WHEN DIRTY -> ZERO 0.1s/1 STUCK COOLDOWNS!)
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

            // Graceful slow feather-fall after aerial [C], [V], [F+Z], [B] (ZERO sudden rock drop!)
            if (data.getSlowFallTicks() > 0) {
                data.setSlowFallTicks(data.getSlowFallTicks() - 1);
                if (isStandingOnSolidGround(player.serverLevel(), player)) {
                    data.setSlowFallTicks(0);
                } else if (data.getCPhase() == 0 && data.getBPhase() == 0 && data.getSweepTicks() == 0 && data.getVTicks() == 0) {
                    Vec3 v = player.getDeltaMovement();
                    if (v.y < -0.10) {
                        double ny = -0.10;
                        player.setDeltaMovement(v.x * 0.94, ny, v.z * 0.94);
                        player.fallDistance = 0.0F;
                        player.hurtMarked = true;
                        MaguNetwork.sendToPlayer(new PikaEffectS2C(PikaEffectS2C.FX_PLAYER_VELOCITY, v.x * 0.94, ny, v.z * 0.94, 1.0F, 1), player);
                    }
                }
            }

            if (data.getFStacks() < IPikaData.MAX_F_STACKS) {
                int r = data.getFRechargeTicks();
                if (r <= 1) {
                    data.setFStacks(data.getFStacks() + 1);
                    data.setFRechargeTicks(data.getFStacks() < IPikaData.MAX_F_STACKS ? SkillBalanceConfig.getCooldownTicks(4, 6) : 0);
                } else {
                    data.setFRechargeTicks(r - 1);
                }
                dirty = true;
            }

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

            if (data.isHoldingC()) {
                int ct = data.getCHoldTicks() + 1;
                data.setCHoldTicks(ct);
                dirty = true;
                if (ct >= C_HOLD_THRESHOLD) {
                    data.setHoldingC(false);
                    data.setCHoldTicks(0);
                    launchYataHoldModeA(player, data);
                }
            }

            if (data.isChargingZ()) {
                int zt = data.getZChargeTicks() + 1;
                data.setZChargeTicks(zt);
                dirty = true;
                int stage = getLaserStageForTicks(zt);
                if (zt == Z_STAGE2_TICK && data.getFAirHoverTicks() > 0 && !isStandingOnSolidGround(player.serverLevel(), player)) {
                    player.displayClientMessage(Component.literal("[COMBO F+Z SAN SANG] Tha phim de quet LASER XUYEN LUC DIA 73 BLOCK!")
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
            tickPendingDetonations(player, data);

            boolean active = data.isChargingZ() || data.isHoldingC() || data.getSweepTicks() > 0 || data.getXPhase() > 0
                    || data.getCPhase() > 0 || data.getGPhase() > 0 || data.getVTicks() > 0
                    || data.getRTicks() > 0 || data.getRRecastTicks() > 0 || data.getBPhase() > 0;
            // FIX BUG ANH 3: Dong bo ngay moi khi dirty (khong bo lo nhip 1 -> 0 nen KHONG BAO GIO ket 0.1s / 1!)
            if (active || dirty || player.tickCount % 5 == 0) {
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

    private static int hitBeamEntities(ServerLevel sl, ServerPlayer caster, IPikaData data, Vec3 start, Vec3 end,
                                       float radius, float dmg, double kb, boolean armorPierce, boolean applyMark) {
        AABB broad = new AABB(start, end).inflate(radius + 1.5);
        Vec3 dir = end.subtract(start).normalize();
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, broad, en -> MaguSkillManager.isEnemyTarget(caster, en))) {
            AABB box = e.getBoundingBox().inflate(radius);
            if (box.contains(start) || box.clip(start, end).isPresent()) {
                applyPikaDamage(sl, caster, e, dmg, armorPierce);
                if (applyMark && data != null) PikaLightMarkManager.applyMark(sl, caster, e, data);
                e.setDeltaMovement(dir.scale(kb).add(0, 0.42, 0));
                e.hurtMarked = true;
                count++;
            }
        }
        return count;
    }

    private static int blastSolarSphere(ServerLevel sl, ServerPlayer caster, IPikaData data, Vec3 center, double radius,
                                        float dmg, double kb, double up, boolean armorPierce, boolean applyMark) {
        AABB box = new AABB(center, center).inflate(radius);
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(caster, en))) {
            if (e.position().add(0, 0.8, 0).distanceTo(center) > radius + 0.8) continue;
            applyPikaDamage(sl, caster, e, dmg, armorPierce);
            if (applyMark && data != null) PikaLightMarkManager.applyMark(sl, caster, e, data);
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
