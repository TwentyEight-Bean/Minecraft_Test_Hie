package com.hiefruit.skill;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.config.HieConfig;
import com.hiefruit.entity.HieIceDebrisEntity;
import com.hiefruit.entity.HiePrisonEntity;
import com.hiefruit.entity.HieProjectileEntity;
import com.hiefruit.entity.HieSpireEntity;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieInputC2S;
import com.hiefruit.network.HieNetwork;
import com.hiefruit.registry.HieItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.UUID;

/**
 * Hie Hie no Mi (Pilot Devil Fruit — Built with minecraft-stylized-vfx standards):
 *  - [M1] Ice Saber / Frost Palm (3-hit combo: 4x4 Slash Flipbook + 3 Faceted Spires)
 *  - [Z]  Ice Partisan (Tap 3 spears / Hold 0.4..1.2s -> 7 spears staggered volley)
 *  - [X]  Ice Block: Pheasant Beak (0.6s wind-up -> Colossal 3D Ice Bird soaring 28b!)
 *  - [C]  Ice Time Capsule (Surface frost wave -> Hexagonal Ice Prison 3.5s -> +40% Shatter Combo!)
 *  - [G]  Ice Glove: Conqueror's Frost (0.7s wind-up -> 2-Pass Black/Crimson-Ice Haki + 3-Tick Impact Frame!)
 *  - [V]  Ice Ball (Giant faceted ice globe freezes 1.5s -> Shatters into 8 tilted glacier spires!)
 *  - [R]  ICE AGE Ultimate (1.6s crouch freeze -> 26b Glacial Wasteland + 18 giant tilted spires + Blizzard!)
 *  - [F]  Glacial Glide (Toggle — ZERO setNoGravity! Glides over land & freezes ocean bridges cleanly!)
 */
public final class HieSkillManager {
    public static final int CD_M1 = 10;
    public static final int CD_Z = 100;   // 5.0s
    public static final int CD_X = 160;   // 8.0s
    public static final int CD_C = 170;   // 8.5s
    public static final int CD_G = 230;   // 11.5s
    public static final int CD_V = 260;   // 13.0s
    public static final int CD_R = 420;   // 21.0s
    public static final int CD_F = 100;   // 5.0s
    public static final int CD_REFLEX = 120; // 6.0s

    public static final int Z_HOLD_THRESHOLD = 8;  // 0.4s
    public static final int Z_MAX_CHARGE = 24;     // 1.2s
    public static final int PHEASANT_WINDUP = 12;  // 0.6s
    public static final int GLOVE_WINDUP = 14;     // 0.7s
    public static final int GLOVE_END = 22;        // 1.1s
    public static final int ICE_AGE_WINDUP = 32;   // 1.6s
    public static final int ICE_AGE_END = 52;
    public static final int GLIDE_MAX_TICKS = 320; // 16.0s

    private static final UUID GLIDE_STEP_UUID = UUID.fromString("92f6c114-50e4-43c1-a9e8-2381c041e777");

    private HieSkillManager() {}

    public static void handleInput(ServerPlayer player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableCast()) return;

            switch (action) {
                case HieInputC2S.ACTION_M1 -> triggerM1(player, data);
                case HieInputC2S.ACTION_Z_PRESS -> startChargeZ(player, data);
                case HieInputC2S.ACTION_Z_RELEASE -> releaseChargeZ(player, data);
                case HieInputC2S.ACTION_X_PRESS -> startPheasantBeak(player, data);
                case HieInputC2S.ACTION_C_PRESS -> triggerIceTimeCapsule(player, data);
                case HieInputC2S.ACTION_G_PRESS -> startIceGlove(player, data);
                case HieInputC2S.ACTION_V_PRESS -> triggerIceBall(player, data);
                case HieInputC2S.ACTION_R_PRESS -> startIceAge(player, data);
                case HieInputC2S.ACTION_F_TOGGLE -> toggleGlacialGlide(player, data);
                default -> {}
            }
            HieCapabilityEvents.syncToAll(player);
        });
    }

    public static boolean isEnemyTarget(ServerPlayer caster, LivingEntity entity) {
        if (!entity.isAlive() || entity.getUUID().equals(caster.getUUID())) return false;
        if (entity instanceof TamableAnimal pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        return true;
    }

    private static int scaledCooldown(int base) {
        return Math.max(2, Math.round(base * HieConfig.COOLDOWN_MULTIPLIER.get().floatValue()));
    }

    public static void applyHieDamage(ServerLevel sl, ServerPlayer caster, LivingEntity target,
                                      float rawDamage, boolean armorPierce, boolean isShatterCrit) {
        float total = rawDamage * HieConfig.DAMAGE_MULTIPLIER.get().floatValue();
        HieCombatEvents.markNextHitShatter(target.getUUID(), isShatterCrit);
        if (armorPierce) {
            float pierce = total * 0.50F;
            float normal = total - pierce;
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().playerAttack(caster), normal);
            if (target.isAlive() && pierce > 0.1F) {
                target.invulnerableTime = 0;
                target.hurt(sl.damageSources().freeze(), pierce);
            }
        } else {
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().playerAttack(caster), total);
        }
    }

    /**
     * Kiem tra neu target dang bi nhot trong HiePrisonEntity -> kich hoat COMBO VO BANG (+40% True Shatter Bonus)!
     */
    public static void hitWithShatterCheck(ServerLevel sl, ServerPlayer caster, LivingEntity target,
                                           float baseDamage, boolean armorPierce) {
        AABB scan = target.getBoundingBox().inflate(2.0);
        HiePrisonEntity prison = null;
        for (HiePrisonEntity p : sl.getEntitiesOfClass(HiePrisonEntity.class, scan)) {
            if (target.getUUID().equals(p.getVictimUuid())) {
                prison = p;
                break;
            }
        }
        if (prison != null && prison.isAlive()) {
            applyHieDamage(sl, caster, target, baseDamage, armorPierce, true);
            prison.triggerComboShatter(sl, caster, target, baseDamage * 0.40F);
        } else {
            applyHieDamage(sl, caster, target, baseDamage, armorPierce, false);
        }
    }

    // =========================================================================
    // 1. [M1] ICE SABER / FROST PALM (4x4 Slash Flipbook + 3 Tilted Glacier Spires)
    // =========================================================================
    private static void triggerM1(ServerPlayer player, IHieData data) {
        if (data.getCdM1() > 0 || data.isChargingZ() || data.getPheasantTicks() > 0 || data.getGlovePhase() > 0) return;

        ServerLevel sl = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        boolean saber = player.getMainHandItem().is(HieItems.ICE_SABER.get());
        int step = data.getM1Combo();

        if (step == 0 || step == 1) {
            double reach = saber ? 6.0 : 4.5;
            float dmg = saber ? 9.5F : 6.8F;
            Vec3 slashPos = eye.add(look.scale(saber ? 2.8 : 2.1)).add(0, -0.15, 0);
            hitCone(sl, player, eye, look, reach, 2.5, dmg, 0.55, 0.20, saber);
            HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_ICE_SLASH_4X4, slashPos.x, slashPos.y, slashPos.z,
                    saber ? 4.4F : 3.2F, 11, player.getYRot() + (step == 0 ? -20F : 20F)), sl, slashPos, 64.0);
            sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, step == 0 ? 1.15F : 1.32F);
            sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.0F, 1.25F);
            data.setM1Combo(step + 1);
            data.setCdM1(CD_M1);
        } else {
            // Finisher: Dam bang day troi 3 tru pha le nghieng lech goc!
            Vec3 targetPt = eye.add(look.scale(4.2));
            BlockPos g = findGround(sl, BlockPos.containing(targetPt.x, targetPt.y + 2.0, targetPt.z));
            Vec3 ground = new Vec3(targetPt.x, g.getY() + 1.0, targetPt.z);
            GlacialTerrainFreezer.clearFoliageInRadius(sl, ground, 4.5);

            Vec3 horiz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
            horiz = horiz.normalize();
            Vec3 side = horiz.cross(new Vec3(0, 1, 0)).normalize();

            for (int k = -1; k <= 1; k++) {
                Vec3 sp = ground.add(side.scale(k * 1.45)).add(horiz.scale(Math.abs(k) * 0.6));
                float yaw = (float) Math.toDegrees(Math.atan2(horiz.x, horiz.z)) + k * 24.0F;
                HieSpireEntity.spawn(sl, sp.add(0, -0.3, 0), 4.2F + (1 - Math.abs(k)) * 1.4F, 0.85F, yaw, 16.0F + Math.abs(k) * 10.0F, 36);
            }
            hitCone(sl, player, eye, look, saber ? 7.5 : 6.0, 3.0, saber ? 14.0F : 11.0F, 1.15, 0.55, true);
            HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, ground.x, ground.y + 0.08, ground.z, 5.2F, 16, player.getYRot()), sl, ground, 64.0);
            HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, ground.x, ground.y + 0.8, ground.z, 4.2F, 18), sl, ground, 64.0);
            sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.8F, 0.78F);
            data.setM1Combo(0);
            data.setCdM1(CD_M1 + 7);
        }
        data.setM1AnimTicks(9);
        data.setM1ResetTicks(50);
    }

    // =========================================================================
    // 2. [Z] ICE PARTISAN (Tap 3 Spears / Hold 0.4..1.2s -> 7 Spears Volley!)
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IHieData data) {
        if (data.getCdZ() > 0 || data.isChargingZ() || data.getPartisanVolleyLeft() > 0) return;
        data.setChargingZ(true);
        data.setZChargeTicks(1);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.25F);
    }

    private static void releaseChargeZ(ServerPlayer player, IHieData data) {
        if (!data.isChargingZ()) return;
        int held = data.getZChargeTicks();
        data.setChargingZ(false);
        data.setZChargeTicks(0);
        data.setCdZ(scaledCooldown(CD_Z));

        int count = (held >= Z_HOLD_THRESHOLD) ? 7 : 3;
        data.setPartisanVolleyLeft(count);
        data.setPartisanVolleyTimer(1);
    }

    private static void tickIcePartisan(ServerPlayer player, IHieData data) {
        ServerLevel sl = player.serverLevel();
        if (data.isChargingZ()) {
            int ct = data.getZChargeTicks() + 1;
            data.setZChargeTicks(ct);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.5, player.getZ(), 5, 0.8, 0.6, 0.8, 0.02);
            if (ct == Z_HOLD_THRESHOLD) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.2F, 1.4F);
            }
            if (ct >= Z_MAX_CHARGE + 4) {
                releaseChargeZ(player, data);
            }
            return;
        }

        int left = data.getPartisanVolleyLeft();
        if (left <= 0) return;
        int timer = data.getPartisanVolleyTimer() - 1;
        if (timer <= 0) {
            Vec3 look = player.getLookAngle().normalize();
            Vec3 rawR = look.cross(new Vec3(0, 1, 0));
            Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
            // Bo tri fan 7 ngon thuong quanh 2 ben vai khong trung lap!
            double slot = (left % 2 == 0 ? 1 : -1) * (0.85 + (left / 2) * 0.52);
            double dy = 0.25 + (left % 3) * 0.38;
            Vec3 spawnPos = player.getEyePosition().add(right.scale(slot)).add(0, dy, 0).add(look.scale(0.8));
            Vec3 targetPt = raycastPoint(sl, player, 32.0);
            Vec3 aimDir = targetPt.subtract(spawnPos).normalize();

            HieProjectileEntity.launch(sl, player, HieProjectileEntity.TYPE_PARTISAN, spawnPos, aimDir, 2.25, 1.15F, 8.5F, 26);
            sl.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.1F, 1.35F + (left * 0.05F));

            data.setPartisanVolleyLeft(left - 1);
            data.setPartisanVolleyTimer(3); // ban cach nhau 3 tick (0.15s) cuc da tay!
        } else {
            data.setPartisanVolleyTimer(timer);
        }
    }

    // =========================================================================
    // 3. [X] ICE BLOCK: PHEASANT BEAK (Tri Bang 3D Khong Lo!)
    // =========================================================================
    private static void startPheasantBeak(ServerPlayer player, IHieData data) {
        if (data.getCdX() > 0 || data.getPheasantTicks() > 0 || data.getGlovePhase() > 0) return;
        data.setCdX(scaledCooldown(CD_X));
        data.setPheasantTicks(1);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PHEASANT_WINDUP + 2, 3, false, false));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6F, 0.72F);
    }

    private static void tickPheasantBeak(ServerPlayer player, IHieData data) {
        int t = data.getPheasantTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setPheasantTicks(t);

        if (t % 3 == 0) {
            Vec3 p = player.getEyePosition().add(player.getLookAngle().scale(1.6));
            sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 10, 0.7, 0.6, 0.7, 0.04);
        }

        if (t >= PHEASANT_WINDUP) {
            Vec3 look = player.getLookAngle().normalize();
            Vec3 start = player.getEyePosition().add(look.scale(2.4));
            HieProjectileEntity.launch(sl, player, HieProjectileEntity.TYPE_PHEASANT, start, look, 1.55, 2.2F, 18.0F, 22);
            HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, player.getX(), player.getY() + 0.08, player.getZ(), 5.5F, 16, player.getYRot()), sl, player.position(), 80.0);
            HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, start.x, start.y, start.z, 1.4F, 10), sl, start, 64.0);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.2F, 0.68F);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.8F, 0.75F);

            data.setPheasantTicks(0);
            GuraSafeSync(player);
        }
    }

    // =========================================================================
    // 4. [C] ICE TIME CAPSULE (Song Bang Bam Dat -> Nhoc Trong Long Bang 3.5s + Combo +40% Shatter!)
    // =========================================================================
    private static void triggerIceTimeCapsule(ServerPlayer player, IHieData data) {
        if (data.getCdC() > 0 || data.getGlovePhase() > 0) return;
        ServerLevel sl = player.serverLevel();
        data.setCdC(scaledCooldown(CD_C));

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        // Song bang lan doc mat dat 20 block (don sach co/hoa & dong bang be mat)
        for (int s = 2; s <= 20; s += 3) {
            Vec3 pt = player.position().add(horiz.scale(s));
            BlockPos g = findGround(sl, BlockPos.containing(pt.x, pt.y + 3.0, pt.z));
            Vec3 ground = new Vec3(pt.x, g.getY() + 1.0, pt.z);
            GlacialTerrainFreezer.freezeArea(sl, ground, 2.5, false);
            if (s % 6 == 2) {
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, ground.x, ground.y + 0.08, ground.z, 4.0F, 16, player.getYRot()), sl, ground, 72.0);
            }
            sl.sendParticles(ParticleTypes.SNOWFLAKE, ground.x, ground.y + 0.4, ground.z, 12, 1.2, 0.3, 1.2, 0.05);
        }

        // Nhoc tat ca muc tieu tren duong bang vao HiePrisonEntity (3.5s = 70 ticks)!
        Vec3 end = player.position().add(horiz.scale(20.0));
        AABB box = new AABB(player.position(), end).inflate(3.0, 4.0, 3.0);
        int frozenCount = 0;
        final Vec3 originPos = player.position();
        final Vec3 lineDir = horiz;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> isEnemyTarget(player, en))) {
            Vec3 rel = e.position().subtract(originPos);
            double proj = rel.dot(lineDir);
            if (proj < 0.0 || proj > 21.0) continue;
            Vec3 closest = originPos.add(lineDir.scale(proj));
            if (Math.hypot(e.getX() - closest.x, e.getZ() - closest.z) <= 3.2) {
                applyHieDamage(sl, player, e, 10.0F, false, false);
                HiePrisonEntity.encase(sl, player, e, 70);
                frozenCount++;
            }
        }
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.0F, 0.65F);
        if (frozenCount == 0) {
            // Tao 1 cum gai bang nho tai cuoi tam 18b cho dep mat
            BlockPos fg = findGround(sl, BlockPos.containing(end.x, end.y + 3.0, end.z));
            HieSpireEntity.spawn(sl, new Vec3(end.x, fg.getY() + 0.7, end.z), 5.0F, 1.1F, player.getYRot(), 18.0F, 48);
        }
    }

    // =========================================================================
    // 5. [G] ICE GLOVE: CONQUEROR'S FROST (Haki Ba Vuong 2-Pass + 3-Tick Impact Frame!)
    // =========================================================================
    private static void startIceGlove(ServerPlayer player, IHieData data) {
        if (data.getCdG() > 0 || data.getGlovePhase() > 0) return;
        data.setCdG(scaledCooldown(CD_G));
        data.setGlovePhase(1);
        data.setGloveTicks(0);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.62F);
    }

    private static void tickIceGlove(ServerPlayer player, IHieData data) {
        int phase = data.getGlovePhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getGloveTicks() + 1;
        data.setGloveTicks(t);

        if (phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 4, false, false));
            if (t >= GLOVE_WINDUP) {
                data.setGlovePhase(2);
                Vec3 look = player.getLookAngle().normalize();
                Vec3 vel = new Vec3(look.x * 1.85, Math.max(0.10, look.y * 0.9), look.z * 1.85);
                player.setDeltaMovement(vel);
                player.hurtMarked = true;
                HieNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, vel.x, vel.y, vel.z, 1.0F, 1), player);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.8F, 0.65F);
                GuraSafeSync(player);
            }
            return;
        }

        if (phase == 2) {
            AABB scan = player.getBoundingBox().inflate(2.2);
            List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, scan, en -> isEnemyTarget(player, en));
            if (!hits.isEmpty() || t >= GLOVE_END) {
                Vec3 center = hits.isEmpty() ? player.getEyePosition().add(player.getLookAngle().scale(2.2)) : hits.get(0).position().add(0, 1.1, 0);
                BlockPos g = findGround(sl, BlockPos.containing(center.x, center.y + 2.0, center.z));
                Vec3 ground = new Vec3(center.x, g.getY() + 1.0, center.z);
                GlacialTerrainFreezer.freezeArea(sl, ground, 7.0, false);

                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_HAKI_FROST_BURST, center.x, center.y, center.z, 14.0F, 30), sl, center, 144.0);
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, ground.x, ground.y + 0.08, ground.z, 10.5F, 22, player.getYRot()), sl, ground, 112.0);
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, center.x, center.y, center.z, 6.5F, 26), sl, center, 112.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.5F, 0.55F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.2F, 0.62F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.4F, 0.52F);

                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(8.5), en -> isEnemyTarget(player, en))) {
                    hitWithShatterCheck(sl, player, e, 25.0F, true);
                    Vec3 out = e.position().subtract(player.position());
                    if (out.lengthSqr() < 0.05) out = player.getLookAngle();
                    e.setDeltaMovement(out.normalize().scale(2.1).add(0, 0.95, 0));
                    e.hurtMarked = true;
                    e.setTicksFrozen(220);
                }

                data.setGlovePhase(0);
                data.setGloveTicks(0);
                GuraSafeSync(player);
            }
        }
    }

    // =========================================================================
    // 6. [V] ICE BALL (Cau Bang Da Dien Nhot 1.5s -> No Gai Tu Phia!)
    // =========================================================================
    private static void triggerIceBall(ServerPlayer player, IHieData data) {
        if (data.getCdV() > 0) return;
        ServerLevel sl = player.serverLevel();
        data.setCdV(scaledCooldown(CD_V));

        Vec3 aim = raycastPoint(sl, player, 22.0);
        BlockPos g = findGround(sl, BlockPos.containing(aim.x, aim.y + 2.0, aim.z));
        Vec3 center = new Vec3(aim.x, g.getY() + 2.2, aim.z);

        // HieProjectileEntity TYPE_ICE_BALL dung yen 30 ticks (1.5s) ran nut -> no tung!
        HieProjectileEntity.launch(sl, player, HieProjectileEntity.TYPE_ICE_BALL, center, new Vec3(0, 1, 0), 0.0, 3.8F, 24.0F, 30);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.0F, 0.62F);

        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(5.2), en -> isEnemyTarget(player, en))) {
            HiePrisonEntity.encase(sl, player, e, 36);
        }
    }

    // =========================================================================
    // 7. [R] ICE AGE — ULTIMATE KY BANG HA (26b Glacial Wasteland + 18 Giant Tilted Spires + Blizzard!)
    // =========================================================================
    private static void startIceAge(ServerPlayer player, IHieData data) {
        if (data.getCdR() > 0 || data.getIceAgePhase() > 0) return;
        ServerLevel sl = player.serverLevel();
        BlockPos g = findGround(sl, player.blockPosition());
        data.setCdR(scaledCooldown(CD_R));
        data.setIceAgePhase(1);
        data.setIceAgeTicks(0);
        data.setIceAgeCenter(player.getX(), g.getY() + 1.0, player.getZ());

        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.6F, 0.48F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.4F, 0.50F);
    }

    private static void tickIceAge(ServerPlayer player, IHieData data) {
        int phase = data.getIceAgePhase();
        if (phase <= 0) return;
        ServerLevel sl = player.serverLevel();
        int t = data.getIceAgeTicks() + 1;
        data.setIceAgeTicks(t);

        Vec3 center = new Vec3(data.getIceAgeX(), data.getIceAgeY(), data.getIceAgeZ());

        if (phase == 1) {
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, center.y, center.z);
            if (t % 6 == 0) {
                float frac = t / (float) ICE_AGE_WINDUP;
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 0.8F + frac * 1.1F, 8), sl, center, 96.0);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1.0, center.z, 26, 2.8, 1.5, 2.8, 0.08);
            }
            if (t >= ICE_AGE_WINDUP) {
                // --- KICH NO KY BANG HA (26 BLOCK RADIUS!) ---
                data.setIceAgePhase(2);
                GlacialTerrainFreezer.freezeArea(sl, center, 26.0, true);

                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_ICE_AGE_WAVE, center.x, center.y + 0.15, center.z, 26.0F, 48), sl, center, 192.0);
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, center.x, center.y + 2.0, center.z, 22.0F, 34), sl, center, 192.0);
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, center.x, center.y + 1.2, center.z, 18.0F, 42), sl, center, 192.0);

                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.4F, 0.42F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.6F, 0.38F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.4F, 0.40F);

                // 18 Tru Bang Pha Le Khong Lo nghieng bat doi xung khap dau truong (cao 6..13 block!)
                for (int i = 0; i < 18; i++) {
                    double a = (Math.PI * 2.0 * i) / 18.0 + (sl.random.nextDouble() - 0.5) * 0.28;
                    double rad = 5.5 + (i % 3) * 6.2 + sl.random.nextDouble() * 3.0;
                    Vec3 p = center.add(Math.cos(a) * rad, 0, Math.sin(a) * rad);
                    BlockPos sg = findGround(sl, BlockPos.containing(p.x, p.y + 5.0, p.z));
                    float h = 6.5F + sl.random.nextFloat() * 6.8F;
                    float pitch = 14.0F + sl.random.nextFloat() * 26.0F;
                    HieSpireEntity.spawn(sl, new Vec3(p.x, sg.getY() + 0.5, p.z), h, 1.35F + sl.random.nextFloat() * 0.65F,
                            (float) Math.toDegrees(Math.atan2(Math.cos(a), Math.sin(a))), pitch, 110 + sl.random.nextInt(40));
                }

                // Dong bang + Sat thuong AoE hinh tron 26 block!
                AABB aoe = new AABB(center, center).inflate(26.0, 16.0, 26.0);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
                    if (Math.hypot(e.getX() - center.x, e.getZ() - center.z) > 26.0) continue;
                    hitWithShatterCheck(sl, player, e, 36.0F, true);
                    if (e.isAlive()) {
                        HiePrisonEntity.encase(sl, player, e, 90);
                    }
                }
                GuraSafeSync(player);
            }
            return;
        }

        if (phase == 2 && t >= ICE_AGE_END) {
            data.setIceAgePhase(0);
            data.setIceAgeTicks(0);
            GuraSafeSync(player);
        }
    }

    // =========================================================================
    // 8. [F] GLACIAL GLIDE (Toggle — ZERO setNoGravity! Luot bang & dong bang dai duong!)
    // =========================================================================
    private static void toggleGlacialGlide(ServerPlayer player, IHieData data) {
        if (data.isGlideActive()) {
            stopGlacialGlide(player, data, true);
            return;
        }
        if (data.getCdF() > 0) return;
        data.setGlideActive(true);
        data.setGlideTicks(0);
        data.setFallImmuneTicks(60);
        setGlideStepHeight(player, true);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.15F);
    }

    public static void stopGlacialGlide(ServerPlayer player, IHieData data, boolean applyCd) {
        if (data.isGlideActive()) {
            data.setGlideActive(false);
            data.setGlideTicks(0);
            setGlideStepHeight(player, false);
            if (applyCd) data.setCdF(scaledCooldown(CD_F));
        }
    }

    private static void tickGlacialGlideAndWalker(ServerPlayer player, IHieData data) {
        ServerLevel sl = player.serverLevel();
        // Noi tai Ice Age Walker: Di/chay tren nuoc tu dong dong bang cau tam 3 block!
        BlockPos feet = player.blockPosition();
        int bridgeR = data.isGlideActive() ? 3 : 2;
        for (int dx = -bridgeR; dx <= bridgeR; dx++) {
            for (int dz = -bridgeR; dz <= bridgeR; dz++) {
                if (dx * dx + dz * dz > bridgeR * bridgeR + 1) continue;
                BlockPos below = feet.offset(dx, -1, dz);
                if (sl.getFluidState(below).is(FluidTags.WATER)) {
                    BlockState ice = (dx == 0 && dz == 0) ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                    TemporaryIceManager.placeTempIce(sl, below, ice, data.isGlideActive() ? 90 : 60);
                }
            }
        }

        if (!data.isGlideActive()) return;
        int gt = data.getGlideTicks() + 1;
        data.setGlideTicks(gt);
        data.setFallImmuneTicks(40);
        player.fallDistance = 0;

        if (gt >= GLIDE_MAX_TICKS) {
            stopGlacialGlide(player, data, true);
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        double speed = 0.68;
        double curY = player.getDeltaMovement().y;
        double vy = player.onGround() ? 0.0 : Math.max(curY, -0.18);
        player.setDeltaMovement(horiz.x * speed, vy, horiz.z * speed);
        player.hurtMarked = true;
        HieNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, horiz.x * speed, vy, horiz.z * speed, 1.0F, 1), player);

        // Don co/hoa duoi chan + suong bang bam thap mat dat
        if (gt % 4 == 0) {
            GlacialTerrainFreezer.clearFoliageInRadius(sl, player.position(), 2.2);
            HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, player.getX(), player.getY() + 0.25, player.getZ(), 1.9F, 14), sl, player.position(), 48.0);
        }
        sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 0.2, player.getZ(), 4, 0.45, 0.1, 0.45, 0.03);
    }

    // =========================================================================
    // MAIN SERVER PLAYER TICK
    // =========================================================================
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.isSpectator() || !player.isAlive()) return;

        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            player.setTicksFrozen(0); // Sub-Zero Immunity

            boolean dirty = false;
            if (data.getCdM1() > 0) { data.setCdM1(data.getCdM1() - 1); dirty = true; }
            if (data.getCdZ() > 0) { data.setCdZ(data.getCdZ() - 1); dirty = true; }
            if (data.getCdX() > 0) { data.setCdX(data.getCdX() - 1); dirty = true; }
            if (data.getCdC() > 0) { data.setCdC(data.getCdC() - 1); dirty = true; }
            if (data.getCdG() > 0) { data.setCdG(data.getCdG() - 1); dirty = true; }
            if (data.getCdV() > 0) { data.setCdV(data.getCdV() - 1); dirty = true; }
            if (data.getCdR() > 0) { data.setCdR(data.getCdR() - 1); dirty = true; }
            if (data.getCdF() > 0) { data.setCdF(data.getCdF() - 1); dirty = true; }
            if (data.getCdReflex() > 0) { data.setCdReflex(data.getCdReflex() - 1); dirty = true; }
            if (data.getReflexFlashTicks() > 0) { data.setReflexFlashTicks(data.getReflexFlashTicks() - 1); dirty = true; }
            if (data.getFallImmuneTicks() > 0) { data.setFallImmuneTicks(data.getFallImmuneTicks() - 1); }
            if (data.getM1AnimTicks() > 0) { data.setM1AnimTicks(data.getM1AnimTicks() - 1); dirty = true; }
            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            tickIcePartisan(player, data);
            tickPheasantBeak(player, data);
            tickIceGlove(player, data);
            tickIceAge(player, data);
            tickGlacialGlideAndWalker(player, data);

            boolean activeCast = data.isChargingZ() || data.getPheasantTicks() > 0
                    || data.getGlovePhase() > 0 || data.getIceAgePhase() > 0 || data.isGlideActive();
            if (dirty || activeCast || player.tickCount % 5 == 0) {
                HieCapabilityEvents.syncToAll(player);
            }
        });
    }

    // Utilities
    private static void GuraSafeSync(ServerPlayer player) {
        HieCapabilityEvents.syncToAll(player);
    }

    private static void hitCone(ServerLevel sl, ServerPlayer caster, Vec3 origin, Vec3 dir,
                                double reach, double radius, float dmg, double kb, double upKb, boolean armorPierce) {
        Vec3 end = origin.add(dir.scale(reach));
        AABB box = new AABB(origin, end).inflate(radius);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> isEnemyTarget(caster, en))) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj < -0.5 || proj > reach + 0.5) continue;
            Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
            if (closest.distanceTo(e.position().add(0, e.getBbHeight() * 0.5, 0)) <= radius + e.getBbWidth() * 0.5) {
                hitWithShatterCheck(sl, caster, e, dmg, armorPierce);
                e.setDeltaMovement(dir.scale(kb).add(0, upKb, 0));
                e.hurtMarked = true;
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), 100));
            }
        }
    }

    public static Vec3 raycastPoint(ServerLevel sl, ServerPlayer player, double maxRange) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(maxRange));
        BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    public static BlockPos findGround(ServerLevel sl, BlockPos start) {
        BlockPos cur = start;
        for (int i = 0; i < 28; i++) {
            BlockState st = sl.getBlockState(cur);
            if ((st.blocksMotion() || st.getFluidState().is(FluidTags.WATER))
                    && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS)) {
                return cur;
            }
            cur = cur.below();
        }
        return start.below();
    }

    private static void setGlideStepHeight(ServerPlayer player, boolean active) {
        AttributeInstance attr = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (attr == null) return;
        attr.removeModifier(GLIDE_STEP_UUID);
        if (active) {
            attr.addTransientModifier(new AttributeModifier(GLIDE_STEP_UUID, "hie_glide_step", 0.65, AttributeModifier.Operation.ADDITION));
        }
    }
}
