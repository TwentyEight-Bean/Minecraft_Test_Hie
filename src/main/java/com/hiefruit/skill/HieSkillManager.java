package com.hiefruit.skill;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.magufruit.config.MaguConfig;
import com.magufruit.config.SkillBalanceConfig;
import com.yonkofruits.core.YonkoCombatCore;
import com.hiefruit.entity.HieIceDebrisEntity;
import com.hiefruit.entity.HiePrisonEntity;
import com.hiefruit.entity.HieProjectileEntity;
import com.hiefruit.entity.HieSpireEntity;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieInputC2S;
import com.magufruit.network.MaguNetwork;
import com.hiefruit.registry.HieItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
 * Hie Hie no Mi v2.0 — Awakened Absolute Zero Edition (Sanh ngang uy luc voi Magu Magu & Gura Gura!):
 *  - Noi tai tich diem ABSOLUTE ZERO (0% -> 100%, bat buoc 100% moi dung duoc Lanh Dia [R] ICE AGE!)
 *  - [M1] Ice Saber / Sub-Zero Strikes: 4x4 Slash + Finisher day troi 5 cum tru bang!
 *  - [Z]  Ice Partisan — 3.2s..4.0s Endless Glacial Barrage (Tap 16 thuong / Hold 28 thuong + 4 Dai Thuong ket lieu!)
 *  - [X]  Pheasant Beak — Tri Bang 3D KHONG LO 3.8F bay 45 block, dong bang & moc gai doc duong bay!
 *  - [C]  Ice Time Capsule — Song bang rong 10b (tam 28b) nhot vao Lang Mo Bang 5 Lop day dac (4.5s) + Combo Vo Bang +45%!
 *  - [G]  Ice Glove (Conqueror's Frost) — Haki Ba Vuong 2-Pass (18b) + Cot Bang + Kich no day chuyen moi Lang Mo Bang!
 *  - [V]  Ice Ball — Cau Bang Supernova 6.2b ran nut 1.8s -> No 12 cum tru bang khong lo!
 *  - [R]  ICE AGE — Lanh Dia Ky Bang Ha 36 Block ton tai 12s (Khoa rao chan + DoT + Moc gai duoi chan + Recast R Vo Nat Toan Lanh Dia!)
 *  - [F]  Glacial Flash-Skate — Hoa Logia truot bang + Dong bang ke dich luot qua + Space phong doc bang len khong + F/M1 Drift No!
 */
public final class HieSkillManager {
    public static final int CD_M1 = 10;
    public static final int CD_Z = 140;   // 7.0s
    public static final int CD_X = 180;   // 9.0s
    public static final int CD_C = 190;   // 9.5s
    public static final int CD_G = 240;   // 12.0s
    public static final int CD_V = 280;   // 14.0s
    public static final int CD_R = 460;   // 23.0s
    public static final int CD_F = 110;   // 5.5s
    public static final int CD_SABER = 200; // 10.0s hoi chieu Chuot Phai Ice Saber!
    public static final int CD_REFLEX = 120;

    public static final int Z_HOLD_THRESHOLD = 8;    // 0.4s
    public static final int Z_MAX_CHARGE = 24;       // 1.2s
    public static final int PHEASANT_WINDUP = 14;    // 0.7s
    public static final int GLOVE_WINDUP = 15;       // 0.75s
    public static final int GLOVE_END = 24;          // 1.20s

    public static final int ICE_AGE_CAST_DURATION = 42;     // 2.1s bay len +6.5b -> thi trien tu tren cao -> ha xuong dat!
    public static final int ICE_AGE_DOMAIN_DURATION = 240;  // 12.0s Lanh Dia Ky Bang Ha 36 block!
    public static final int ICE_AGE_DRILL_CHARGE_TICKS = 36; // 1.8s tu max & xoay tang toc tren do cao +48b (xa x3!)
    public static final int ICE_AGE_DRILL_RECOIL_END   = 44; // +0.4s lui nhe len tren (+48b -> +56.5b) lay da!
    public static final int ICE_AGE_DRILL_IMPACT_TICK  = 56; // +0.6s ban thang toc do cao xuong tam kem song xung kich!
    public static final int ICE_AGE_COLLAPSE_DURATION  = 70; // 3.5s tong pha ket lieu!
    public static final double ICE_AGE_RADIUS = 36.0;

    public static final int GLIDE_MAX_TICKS = 320;   // 16.0s
    public static final int CAPSULE_STOMP_TICK = 10; // 0.50s do chan phai len -> dap manh xuong dat!
    public static final int METEOR_MAX_CHARGE = 90;       // 4.5s tu cau bang toi da
    public static final int METEOR_MIN_THROW = 12;        // 0.60s bam som -> Quick Leap & Nem Lien!
    public static final float METEOR_FULL_THRESHOLD = 0.72F; // >= 72% (~3.25s hoac max): Full-Formed Apex Power Throw!
    public static final int METEOR_QUICK_THROW_TICK = 6;  // Quick Mode: Nhay nhanh 0.25s -> tick 6 QUANG LIEN!
    public static final int METEOR_HOVER_START = 7;       // Full Mode : Nhay vot nhanh 0.35s -> len dinh!
    public static final int METEOR_THROW_TICK  = 18;      // Full Mode : Khung nen manh 0.55s (gon gat, KHONG cham!) -> tick 18 QUANG!

    public static boolean isMeteorFullCharge(float chargeRatio) {
        return chargeRatio >= METEOR_FULL_THRESHOLD;
    }

    public static int getMeteorThrowTick(float chargeRatio) {
        return isMeteorFullCharge(chargeRatio) ? METEOR_THROW_TICK : METEOR_QUICK_THROW_TICK;
    }

    private static final UUID GLIDE_STEP_UUID = UUID.fromString("92f6c114-50e4-43c1-a9e8-2381c041e777");

    private HieSkillManager() {}

    public static void handleInput(ServerPlayer player, int action) {
        if (player.isSpectator() || !player.isAlive()) return;
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableCast()) return;

            if (action == HieInputC2S.ACTION_F_SKATE_JUMP) {
                triggerSkateIceRampJump(player, data);
                HieCapabilityEvents.syncToAll(player);
                return;
            }
            if (action == HieInputC2S.ACTION_SUMMON_SABER) {
                toggleSummonIceSaber(player);
                return;
            }
            // Bam M1 luc dang luot [F] -> Glacial Drift Finish!
            if (action == HieInputC2S.ACTION_M1 && data.isGlideActive()) {
                stopGlacialGlide(player, data, true);
                HieCapabilityEvents.syncToAll(player);
                return;
            }

            switch (action) {
                case HieInputC2S.ACTION_M1 -> triggerM1(player, data);
                case HieInputC2S.ACTION_Z_PRESS -> startChargeZ(player, data);
                case HieInputC2S.ACTION_Z_RELEASE -> releaseChargeZ(player, data);
                case HieInputC2S.ACTION_X_PRESS -> startPheasantBeak(player, data);
                case HieInputC2S.ACTION_C_PRESS -> triggerIceTimeCapsule(player, data);
                case HieInputC2S.ACTION_G_PRESS -> startIceGlove(player, data);
                case HieInputC2S.ACTION_V_PRESS -> handleGlacialMeteorInput(player, data);
                case HieInputC2S.ACTION_R_PRESS -> triggerOrDetonateIceAge(player, data);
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

    public static void addAbsoluteZero(ServerPlayer player, float amount) {
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
            if (!d.hasFruit() || d.getIceAgeDomainTicks() > 0 || d.getIceAgeCollapseTicks() > 0) return;
            d.setAbsoluteZero(d.getAbsoluteZero() + amount);
            d.setCombatIdleTicks(0);
        });
    }

    public static boolean isInsideOwnDomain(ServerPlayer player, IHieData data) {
        if (data.getIceAgeDomainTicks() <= 0) return false;
        return Math.hypot(player.getX() - data.getIceAgeX(), player.getZ() - data.getIceAgeZ()) <= ICE_AGE_RADIUS;
    }

    private static int scaledCooldown(int base, boolean insideDomain) {
        float cdMult = MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue() * (insideDomain ? 0.70F : 1.0F);
        return Math.max(2, Math.round(base * cdMult));
    }

    public static void applyHieDamage(ServerLevel sl, ServerPlayer caster, LivingEntity target,
                                      float rawDamage, boolean armorPierce, boolean isShatterCrit) {
        float total = rawDamage * MaguConfig.DAMAGE_MULTIPLIER.get().floatValue() * SkillBalanceConfig.getActiveDamageMult(caster);
        HieCombatEvents.markNextHitShatter(target.getUUID(), isShatterCrit);
        if (armorPierce) {
            float pierce = total * 0.50F;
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

    public static void hitWithShatterCheck(ServerLevel sl, ServerPlayer caster, LivingEntity target,
                                           float baseDamage, boolean armorPierce) {
        AABB scan = target.getBoundingBox().inflate(2.2);
        HiePrisonEntity prison = null;
        for (HiePrisonEntity p : sl.getEntitiesOfClass(HiePrisonEntity.class, scan)) {
            if (target.getUUID().equals(p.getVictimUuid())) {
                prison = p;
                break;
            }
        }
        if (prison != null && prison.isAlive()) {
            applyHieDamage(sl, caster, target, baseDamage, armorPierce, true);
            prison.triggerComboShatter(sl, caster, target, baseDamage * 0.45F);
        } else if (armorPierce && target.getTicksFrozen() >= 100) {
            // Synergy [C]/[M1] Dong Lanh -> [X]/[G]/[V]/[R]: muc tieu dang te cong nhan +25% sat thuong Cryo-Crush!
            applyHieDamage(sl, caster, target, baseDamage * 1.25F, true, true);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 14, 0.5, 0.5, 0.5, 0.08);
        } else {
            applyHieDamage(sl, caster, target, baseDamage, armorPierce, false);
        }
    }

    /**
     * Hat tung cac khoi Block dia hinh & bang THAT bay vut len bau troi (hieu ung hien dai giong trai Mochi!).
     */
    public static void launchFlyingTerrainBlocks(ServerLevel sl, Vec3 center, double radius, int count, double minVy, double maxVy) {
        net.minecraft.util.RandomSource rand = sl.random;
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2.0 * i) / Math.max(1, count) + (rand.nextDouble() - 0.5) * 0.45;
            double r = 0.8 + rand.nextDouble() * radius;
            double wx = center.x + Math.cos(a) * r;
            double wz = center.z + Math.sin(a) * r;
            BlockPos g = findGround(sl, BlockPos.containing(wx, center.y + 3.0, wz));
            BlockState st = sl.getBlockState(g);
            if (!st.blocksMotion() || i % 3 == 0) {
                st = (i % 2 == 0) ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
            }
            double hSpd = 0.22 + rand.nextDouble() * 0.45;
            double vy = minVy + rand.nextDouble() * (maxVy - minVy);
            HieIceDebrisEntity.spawnBlock(sl, new Vec3(wx, g.getY() + 1.15, wz),
                    new Vec3(Math.cos(a) * hSpd, vy, Math.sin(a) * hSpd),
                    st, 0.68F + rand.nextFloat() * 0.42F, 48 + rand.nextInt(22));
        }
    }

    /**
     * Trieu hoi / Thu hoi Ice Saber 2.0 cua Aokiji (Bam phim [H] hoac Shift + Chuot Phai khi tay khong!).
     */
    private static void syncInventoryNow(ServerPlayer player) {
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) {
            player.containerMenu.broadcastChanges();
        }
    }

    /**
     * Khoi phuc an toan item da cat giu truoc khi trieu hoi Ice Saber (xoa stash truoc -> chong trung lap):
     *  1) Neu o cu (0..8) dang trong -> tra ve dung o cu!
     *  2) Neu o cu da co do khac -> dua vao kho do (inventory.add).
     *  3) Neu kho do day ca 36 o -> tha an toan ngay duoi chan nguoi choi (khong bao gio mat item!).
     */
    public static net.minecraft.world.item.ItemStack restoreStashedMainHand(ServerPlayer player) {
        var opt = player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (opt.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
        IHieData d = opt.get();
        net.minecraft.world.item.ItemStack stashed = d.getStashedMainHand();
        int slot = d.getStashedSlot();
        d.setStashedMainHand(net.minecraft.world.item.ItemStack.EMPTY);
        d.setStashedSlot(-1);
        if (stashed == null || stashed.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;

        net.minecraft.world.item.ItemStack restoredPreview = stashed.copy();
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        if (slot >= 0 && slot < 9 && inv.getItem(slot).isEmpty()) {
            inv.setItem(slot, stashed);
        } else {
            boolean fullyAdded = inv.add(stashed);
            if (!fullyAdded && !stashed.isEmpty()) {
                player.drop(stashed, false);
                player.displayClientMessage(
                        Component.literal("[Hie] Kho do day — da tha " + restoredPreview.getHoverName().getString() + " duoi chan!")
                                .withStyle(ChatFormatting.YELLOW), false);
            }
        }
        syncInventoryNow(player);
        return restoredPreview;
    }

    public static void toggleSummonIceSaber(ServerPlayer player) {
        ServerLevel sl = player.serverLevel();
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();

        // Kiem tra Ice Saber o bat ky dau (tay chinh, hotbar, tui do, offhand, cursor)
        boolean hasSaber = player.containerMenu.getCarried().is(HieItems.ICE_SABER.get());
        for (int i = 0; i < inv.getContainerSize() && !hasSaber; i++) {
            if (inv.getItem(i).is(HieItems.ICE_SABER.get())) hasSaber = true;
        }

        if (hasSaber) {
            // Thu hoi toan bo Ice Saber va khoi phuc ngay item cu ve dung o ban dau!
            HieCombatEvents.purgeIceSaberFromInventory(player);
            net.minecraft.world.item.ItemStack restored = restoreStashedMainHand(player);
            syncInventoryNow(player);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.2, player.getZ(), 18, 0.4, 0.4, 0.4, 0.05);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 1.35F);
            if (!restored.isEmpty()) {
                player.displayClientMessage(Component.literal("[Hie] Da thu hoi Ice Saber & khoi phuc " + restored.getHoverName().getString() + ".").withStyle(ChatFormatting.GRAY), true);
            } else {
                player.displayClientMessage(Component.literal("[Hie] Da thu hoi Ice Saber.").withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }

        // Neu vi ly do nao do con sot item cu trong stash (VD: cat kiem ra ruong) -> khoi phuc truoc de khong bao gio bi ghi de!
        restoreStashedMainHand(player);

        // Chuyen doi an toan: cat nguyen ven ItemStack dang cam (ke ca stackable hay tui do day 100%) vao Capability NBT!
        int curSlot = inv.selected;
        net.minecraft.world.item.ItemStack curMain = inv.getItem(curSlot);
        String stashedName = "";
        if (!curMain.isEmpty()) {
            stashedName = curMain.getHoverName().getString();
            final net.minecraft.world.item.ItemStack toStash = curMain.copy();
            final int savedSlot = curSlot;
            player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                d.setStashedMainHand(toStash);
                d.setStashedSlot(savedSlot);
            });
        }
        inv.setItem(curSlot, new net.minecraft.world.item.ItemStack(HieItems.ICE_SABER.get()));
        syncInventoryNow(player);

        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, player.getX(), player.getY() + 1.1, player.getZ(), 2.4F, 14), sl, player.position(), 56.0);
        sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.2, player.getZ(), 26, 0.5, 0.5, 0.5, 0.06);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.28F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2F, 1.10F);
        if (!stashedName.isEmpty()) {
            player.displayClientMessage(Component.literal("[Hie] Da trieu hoi Ice Saber! (Da cat giu " + stashedName + " — bam [H] de lay lai)").withStyle(ChatFormatting.AQUA), true);
        } else {
            player.displayClientMessage(Component.literal("[Hie] Da trieu hoi Ice Saber! Chuot Phai de goi Khoi Bang (CD 10s).").withStyle(ChatFormatting.AQUA), true);
        }
    }

    /**
     * CHUOT PHAI KHI CAM ICE SABER 2.0 — GOI DAY 5 KHOI BANG + HAT TUNG BLOCK (HOI CHIEU 10 GIAY!):
     */
    public static boolean triggerIceSaberRidge(ServerPlayer player, IHieData data) {
        if (data.getCdSaber() > 0 || !YonkoCombatCore.tryStartSkill(player, 110.0F)) return false;
        ServerLevel sl = player.serverLevel();
        boolean inDom = isInsideOwnDomain(player, data);
        data.setCdSaber(scaledCooldown(CD_SABER, inDom));
        data.setM1AnimTicks(10);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();
        Vec3 side = horiz.cross(new Vec3(0, 1, 0)).normalize();

        for (int k = 0; k < 5; k++) {
            double dist = 2.6 + k * 2.0;
            double lat = (k % 2 == 0 ? 1 : -1) * (k == 0 ? 0.0 : 0.90);
            Vec3 pt = player.position().add(horiz.scale(dist)).add(side.scale(lat));
            BlockPos g = findGround(sl, BlockPos.containing(pt.x, pt.y + 3.0, pt.z));
            Vec3 ground = new Vec3(pt.x, g.getY() + 1.0, pt.z);
            if (k == 2) GlacialTerrainFreezer.freezeArea(sl, ground, 4.5, false);
            float h = 4.0F + k * 0.85F;
            float outYaw = (float) Math.toDegrees(Math.atan2(horiz.x, horiz.z)) + (k - 2) * 14F;
            HieSpireEntity.spawn(sl, ground.add(0, -0.3, 0), h, 0.92F + k * 0.08F, outYaw, 20.0F + k * 3.0F, 52);
        }

        int hits = hitCone(sl, player, eye, look, 11.5, 3.2, 14.5F, 1.25, 0.65, true, inDom);
        if (hits > 0) addAbsoluteZero(player, 10.0F);
        Vec3 mid = player.position().add(horiz.scale(5.5));
        BlockPos mg = findGround(sl, BlockPos.containing(mid.x, mid.y + 2.0, mid.z));
        Vec3 groundMid = new Vec3(mid.x, mg.getY() + 1.0, mid.z);

        launchFlyingTerrainBlocks(sl, groundMid, 4.2, 10, 0.62, 1.05);
        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, groundMid.x, groundMid.y + 0.15, groundMid.z, 7.0F, 30), sl, groundMid, 96.0);
        sl.playSound(null, groundMid.x, groundMid.y, groundMid.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.2F, 0.70F);
        sl.playSound(null, groundMid.x, groundMid.y, groundMid.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 0.72F);
        return true;
    }

    // =========================================================================
    // 1. [M1] NORMAL COMBO 3 NHIP CAN BANG (Khong con tao 5 khoi bang qua ba o don danh thuong!)
    // =========================================================================
    private static void triggerM1(ServerPlayer player, IHieData data) {
        if (!player.getMainHandItem().isEmpty() && !player.getMainHandItem().is(HieItems.ICE_SABER.get())) return;
        if (data.getCdM1() > 0 || YonkoCombatCore.isAnySkillChanneling(player)) return;

        ServerLevel sl = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        boolean saber = player.getMainHandItem().is(HieItems.ICE_SABER.get());
        boolean inDom = isInsideOwnDomain(player, data);
        int step = data.getM1Combo();

        if (step == 0 || step == 1) {
            double reach = saber ? 5.6 : 4.4;
            float dmg = saber ? 8.5F : 6.2F;
            Vec3 slashPos = eye.add(look.scale(saber ? 2.7 : 2.1)).add(0, -0.15, 0);
            int hits = hitCone(sl, player, eye, look, reach, 2.4, dmg, 0.50, 0.18, saber, inDom);
            if (hits > 0) addAbsoluteZero(player, 5.0F);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_ICE_SLASH_4X4, slashPos.x, slashPos.y, slashPos.z,
                    saber ? 4.4F : 3.2F, 10, player.getYRot() + (step == 0 ? -22F : 22F)), sl, slashPos, 64.0);
            sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, step == 0 ? 1.15F : 1.32F);
            sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.9F, 1.28F);
            data.setM1Combo(step + 1);
            data.setCdM1(CD_M1);
        } else {
            // Nhip 3 can bang: Don chem bang ngang rong + suong lanh + day lui vua phai (khong goi khoi bang!)
            double reach = saber ? 6.4 : 5.0;
            float dmg = saber ? 11.5F : 9.0F;
            Vec3 slashPos = eye.add(look.scale(saber ? 3.1 : 2.4)).add(0, -0.10, 0);
            int hits = hitCone(sl, player, eye, look, reach, 2.8, dmg, 0.95, 0.36, true, inDom);
            if (hits > 0) addAbsoluteZero(player, 7.5F);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_ICE_SLASH_4X4, slashPos.x, slashPos.y, slashPos.z,
                    saber ? 5.6F : 4.2F, 12, player.getYRot()), sl, slashPos, 72.0);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, slashPos.x, slashPos.y, slashPos.z, 3.2F, 14), sl, slashPos, 64.0);
            sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 0.85F);
            sl.playSound(null, slashPos.x, slashPos.y, slashPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.1F, 1.15F);
            data.setM1Combo(0);
            data.setCdM1(CD_M1 + 6);
        }
        data.setM1AnimTicks(9);
        data.setM1ResetTicks(50);
    }

    // =========================================================================
    // 2. [Z] ICE PARTISAN — 3.2s..4.0s CONTINUOUS GLACIAL BARRAGE!
    //    Tap (<0.4s): 16 thuong trong 3.2s | Hold (0.4..1.2s): 28 thuong trong 4.0s + 4 Dai Thuong ket lieu!
    // =========================================================================
    private static void startChargeZ(ServerPlayer player, IHieData data) {
        if (data.getCdZ() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(3, 0))) return;
        SkillBalanceConfig.setActiveSkill(player, 3, 0);
        data.setChargingZ(true);
        data.setZChargeTicks(1);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.18F);
    }

    private static void releaseChargeZ(ServerPlayer player, IHieData data) {
        if (!data.isChargingZ()) return;
        int held = data.getZChargeTicks();
        data.setChargingZ(false);
        data.setZChargeTicks(0);
        data.setCdZ(scaledCooldown(SkillBalanceConfig.getCooldownTicks(3, 0), isInsideOwnDomain(player, data)));

        boolean over = held >= Z_HOLD_THRESHOLD;
        int total = over ? 28 : 16; // 28 thuong (4.0s!) hoac 16 thuong (3.2s!)
        data.setPartisanOvercharged(over);
        data.setPartisanVolleyMax(total);
        data.setPartisanVolleyLeft(total);
        data.setPartisanVolleyTimer(1);
    }

    private static void tickIcePartisan(ServerPlayer player, IHieData data) {
        ServerLevel sl = player.serverLevel();
        if (data.isChargingZ()) {
            int ct = data.getZChargeTicks() + 1;
            data.setZChargeTicks(ct);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.6, player.getZ(), 7, 1.1, 0.8, 1.1, 0.03);
            if (ct == Z_HOLD_THRESHOLD) {
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.4F, 1.35F);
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
            boolean over = data.isPartisanOvercharged();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 rawR = look.cross(new Vec3(0, 1, 0));
            Vec3 right = rawR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawR.normalize();
            Vec3 targetPt = raycastPoint(sl, player, 38.0);

            // Tap: 1 spear / 4t (16 x 4 = 64t = 3.2s) | Overcharge: 1 spear / 3t (28 x 3 = 84t = 4.2s!)
            int idx = data.getPartisanVolleyMax() - left;
            int slot = idx % 7; // 7 vi tri vong cung sau 2 ben vai!
            double angle = ((slot - 3) / 3.0) * 1.15;
            double sideOff = Math.sin(angle) * 2.15;
            double upOff = 0.35 + Math.cos(angle) * 1.15;
            Vec3 spawnPos = player.getEyePosition().add(right.scale(sideOff)).add(0, upOff, 0).subtract(look.scale(0.35));
            Vec3 aimDir = targetPt.subtract(spawnPos).normalize();

            // 4 thuong cuoi cung cua che do Overcharge la DAI THUONG BANG KET LIEU (TYPE_HEAVY_LANCE)!
            boolean isHeavyFinisher = over && left <= 4;
            int pType = isHeavyFinisher ? HieProjectileEntity.TYPE_HEAVY_LANCE : HieProjectileEntity.TYPE_PARTISAN;
            float sc = isHeavyFinisher ? 2.15F : 1.25F;
            float dmg = isHeavyFinisher ? 14.5F : 7.8F;
            double spd = isHeavyFinisher ? 2.15 : 2.35;

            HieProjectileEntity.launch(sl, player, pType, spawnPos, aimDir, spd, sc, dmg, 30);
            sl.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z,
                    isHeavyFinisher ? SoundEvents.AMETHYST_CLUSTER_BREAK : SoundEvents.GLASS_BREAK,
                    SoundSource.PLAYERS, isHeavyFinisher ? 1.6F : 1.0F, isHeavyFinisher ? 0.68F : (1.20F + (slot * 0.06F)));
            sl.sendParticles(ParticleTypes.SNOWFLAKE, spawnPos.x, spawnPos.y, spawnPos.z, 6, 0.3, 0.3, 0.3, 0.04);

            data.setPartisanVolleyLeft(left - 1);
            if (left - 1 <= 0) YonkoCombatCore.applyPostCastGcd(player);
            data.setPartisanVolleyTimer(over ? 3 : 4);
        } else {
            data.setPartisanVolleyTimer(timer);
        }
    }

    // =========================================================================
    // 3. [X] ICE BLOCK: PHEASANT BEAK — COLOSSAL 3.8F 3D ICE BIRD (45 BLOCKS!)
    // =========================================================================
    private static void startPheasantBeak(ServerPlayer player, IHieData data) {
        if (data.getCdX() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(3, 1))) return;
        SkillBalanceConfig.setActiveSkill(player, 3, 1);
        data.setCdX(scaledCooldown(SkillBalanceConfig.getCooldownTicks(3, 1), isInsideOwnDomain(player, data)));
        data.setPheasantTicks(1);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PHEASANT_WINDUP + 2, 3, false, false));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.8F, 0.62F);
    }

    private static void tickPheasantBeak(ServerPlayer player, IHieData data) {
        int t = data.getPheasantTicks();
        if (t <= 0) return;
        ServerLevel sl = player.serverLevel();
        t++;
        data.setPheasantTicks(t);

        if (t % 3 == 0) {
            Vec3 p = player.getEyePosition().add(player.getLookAngle().scale(1.8));
            sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 16, 1.1, 0.9, 1.1, 0.05);
        }

        if (t >= PHEASANT_WINDUP) {
            Vec3 look = player.getLookAngle().normalize();
            Vec3 start = player.getEyePosition().add(look.scale(2.8));
            // Colossal 3.8F scale, 32 ticks @ 1.45 b/t = ~46 blocks!
            HieProjectileEntity.launch(sl, player, HieProjectileEntity.TYPE_PHEASANT, start, look, 1.45, 3.8F, 22.0F, 32);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, player.getX(), player.getY() + 0.08, player.getZ(), 7.5F, 18, player.getYRot()), sl, player.position(), 96.0);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, start.x, start.y, start.z, 1.8F, 12), sl, start, 80.0);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.5F, 0.58F);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 2.2F, 0.65F);
            addAbsoluteZero(player, 14.0F);

            data.setPheasantTicks(0);
            YonkoCombatCore.applyPostCastGcd(player);
            HieCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 4. [C] ICE TIME CAPSULE — WIDE 10B FROST WAVE -> 5-LAYER GLACIAL TOMBS (4.5s)!
    // =========================================================================
    private static void triggerIceTimeCapsule(ServerPlayer player, IHieData data) {
        if (data.getCdC() > 0 || data.getCapsuleAnimTicks() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(3, 2))) return;
        SkillBalanceConfig.setActiveSkill(player, 3, 2);
        ServerLevel sl = player.serverLevel();
        data.setCdC(scaledCooldown(SkillBalanceConfig.getCooldownTicks(3, 2), isInsideOwnDomain(player, data)));
        data.setCapsuleAnimTicks(1); // Bat dau 0.50s (10 ticks) do chan phai len -> dap manh xuong dat!
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 3, false, false));
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 1.15F);
    }

    private static void tickIceTimeCapsuleStomp(ServerPlayer player, IHieData data) {
        int ct = data.getCapsuleAnimTicks();
        if (ct <= 0) return;
        ServerLevel sl = player.serverLevel();
        ct++;
        data.setCapsuleAnimTicks(ct);

        if (ct < CAPSULE_STOMP_TICK) {
            if (ct % 2 == 0) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 0.35, player.getZ(), 6, 0.4, 0.25, 0.4, 0.03);
            }
            return;
        }

        if (ct == CAPSULE_STOMP_TICK) {
            YonkoCombatCore.applyPostCastGcd(player);
            // TICK 10 (0.50s): DAM CHAN PHAI MANH XUONG DAT -> PHONG SONG BANG CHAY TOI MUC TIEU!
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
            horiz = horiz.normalize();

            BlockPos g = findGround(sl, player.blockPosition());
            Vec3 footPos = new Vec3(player.getX(), g.getY() + 1.0, player.getZ());
            Vec3 start = new Vec3(player.getX() + horiz.x * 1.8, g.getY() + 1.0, player.getZ() + horiz.z * 1.8);
            HieProjectileEntity.launch(sl, player, HieProjectileEntity.TYPE_FROST_WAVE, start, horiz, 1.45, 2.2F, 12.5F, 20);

            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, footPos.x, footPos.y + 0.08, footPos.z, 5.5F, 14, player.getYRot()), sl, footPos, 80.0);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, footPos.x, footPos.y, footPos.z, 1.25F, 9), sl, footPos, 64.0);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, footPos.x, footPos.y + 0.25, footPos.z, 26, 1.5, 0.25, 1.5, 0.08);

            addAbsoluteZero(player, 10.0F);
            sl.playSound(null, footPos.x, footPos.y, footPos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.6F, 0.56F);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.9F, 0.68F);
            sl.playSound(null, start.x, start.y, start.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6F, 0.85F);
            HieCapabilityEvents.syncToAll(player);
        }

        if (ct >= 15) {
            data.setCapsuleAnimTicks(0);
            HieCapabilityEvents.syncToAll(player);
        }
    }

    // =========================================================================
    // 5. [G] ICE GLOVE: CONQUEROR'S FROST (Haki 2-Pass 18b + Glacier Pillar + Chain Shatter!)
    // =========================================================================
    private static void startIceGlove(ServerPlayer player, IHieData data) {
        if (data.getCdG() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(3, 3))) return;
        SkillBalanceConfig.setActiveSkill(player, 3, 3);
        data.setCdG(scaledCooldown(SkillBalanceConfig.getCooldownTicks(3, 3), isInsideOwnDomain(player, data)));
        data.setGlovePhase(1);
        data.setGloveTicks(0);
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.3F, 0.56F);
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
                Vec3 vel = new Vec3(look.x * 2.05, Math.max(0.12, look.y * 0.95), look.z * 2.05);
                player.setDeltaMovement(vel);
                player.hurtMarked = true;
                MaguNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, vel.x, vel.y, vel.z, 1.0F, 1), player);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 2.0F, 0.60F);
                HieCapabilityEvents.syncToAll(player);
            }
            return;
        }

        if (phase == 2) {
            AABB scan = player.getBoundingBox().inflate(2.4);
            List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, scan, en -> isEnemyTarget(player, en));
            if (!hits.isEmpty() || t >= GLOVE_END) {
                Vec3 center = hits.isEmpty() ? player.getEyePosition().add(player.getLookAngle().scale(2.4)) : hits.get(0).position().add(0, 1.1, 0);
                BlockPos g = findGround(sl, BlockPos.containing(center.x, center.y + 2.0, center.z));
                Vec3 ground = new Vec3(center.x, g.getY() + 1.0, center.z);
                GlacialTerrainFreezer.freezeArea(sl, ground, 11.0, false);

                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_HAKI_FROST_BURST, center.x, center.y, center.z, 9.5F, 26), sl, center, 144.0);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, ground.x, ground.y + 0.18, ground.z, 9.5F, 34), sl, ground, 144.0);
                launchFlyingTerrainBlocks(sl, ground, 5.5, 14, 0.65, 1.15);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.8F, 0.48F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.6F, 0.56F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.8F, 0.46F);

                for (int i = 0; i < 8; i++) {
                    double a = (Math.PI * 2.0 * i) / 8.0 + sl.random.nextDouble() * 0.25;
                    HieSpireEntity.spawn(sl, ground.add(Math.cos(a) * 5.8, -0.3, Math.sin(a) * 5.8),
                            6.5F + sl.random.nextFloat() * 3.5F, 1.3F, (float) Math.toDegrees(a), 24F, 64);
                }

                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(12.0), en -> isEnemyTarget(player, en))) {
                    hitWithShatterCheck(sl, player, e, 28.0F, true);
                    Vec3 out = e.position().subtract(player.position());
                    if (out.lengthSqr() < 0.05) out = player.getLookAngle();
                    e.setDeltaMovement(out.normalize().scale(2.3).add(0, 1.15, 0));
                    e.hurtMarked = true;
                    e.setTicksFrozen(240);
                }
                addAbsoluteZero(player, 20.0F);

                data.setGlovePhase(0);
                data.setGloveTicks(0);
                YonkoCombatCore.applyPostCastGcd(player);
                HieCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 6. [V] GLACIAL METEOR — 2-PHASE SPIRIT ICE SPHERE (COMBO VOI [C] ICE TIME CAPSULE!)
    //    Bam V lan 1: Tu cau bang tu be -> cuc to tren troi (+9.5b), hut khoi bang & khi lanh tu mat dat!
    //    Bam V lan 2 (hoac max 4.5s): Nhay vot len khong trung & NEM THANG vao muc tieu!
    // =========================================================================
    private static void handleGlacialMeteorInput(ServerPlayer player, IHieData data) {
        if (data.getMeteorPhase() == 0) {
            if (data.getCdV() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(3, 4))) return;
        SkillBalanceConfig.setActiveSkill(player, 3, 4);
            data.setMeteorPhase(1);
            data.setMeteorTicks(0);
            data.setMeteorChargeRatio(0.0F);
            ServerLevel sl = player.serverLevel();
            sl.playSound(null, player.getX(), player.getY() + 4.0, player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.9F, 0.62F);
            sl.playSound(null, player.getX(), player.getY() + 4.0, player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.8F, 0.58F);
        } else if (data.getMeteorPhase() == 1 && data.getMeteorTicks() >= METEOR_MIN_THROW) {
            beginMeteorThrowLeap(player, data);
        }
    }

    private static void beginMeteorThrowLeap(ServerPlayer player, IHieData data) {
        ServerLevel sl = player.serverLevel();
        float ratio = Math.min(1.0F, data.getMeteorTicks() / (float) METEOR_MAX_CHARGE);
        data.setMeteorChargeRatio(ratio);
        data.setMeteorPhase(2);
        data.setMeteorTicks(0);
        data.setFallImmuneTicks(110);

        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        player.setOnGround(false);
        player.fallDistance = 0;

        boolean full = isMeteorFullCharge(ratio);
        Vec3 leapVel = new Vec3(0.0, full ? 1.65 : 1.35, 0.0);
        player.setDeltaMovement(leapVel);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, leapVel.x, leapVel.y, leapVel.z, 1.0F, 1), player);
        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, player.getX(), player.getY() + 0.08, player.getZ(), full ? 6.2F : 4.6F, 14, player.getYRot()), sl, player.position(), 80.0);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.9F, full ? 0.60F : 0.78F);
        HieCapabilityEvents.syncToAll(player);
    }

    private static void tickGlacialMeteor(ServerPlayer player, IHieData data) {
        int phase = data.getMeteorPhase();
        if (phase <= 0) return;

        ServerLevel sl = player.serverLevel();
        int t = data.getMeteorTicks() + 1;
        data.setMeteorTicks(t);

        if (phase == 1) {
            // Pha 1: Dung tai cho (di chuyen cham) tu cau bang tu 0.85 -> 5.4 block tren troi (+9.5b)!
            float ratio = Math.min(1.0F, t / (float) METEOR_MAX_CHARGE);
            data.setMeteorChargeRatio(ratio);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 3, false, false));

            Vec3 orbCenter = player.position().add(0, 12.0 + ratio * 4.5, 0);
            // Hat tuyet & khong khi hut nguoc tu mat dat bay len vao qua cau bang!
            if (t % 3 == 0) {
                for (int k = 0; k < 4; k++) {
                    double a = sl.random.nextDouble() * Math.PI * 2.0;
                    double rad = 4.0 + sl.random.nextDouble() * 9.0;
                    double sx = player.getX() + Math.cos(a) * rad;
                    double sz = player.getZ() + Math.sin(a) * rad;
                    double sy = player.getY() + 0.3 + sl.random.nextDouble() * 3.0;
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, sx, sy, sz, 2, 0.2, 0.2, 0.2, 0.02);
                    sl.sendParticles(ParticleTypes.CLOUD, orbCenter.x + (sl.random.nextDouble() - 0.5) * 4.0,
                            orbCenter.y + (sl.random.nextDouble() - 0.5) * 3.0,
                            orbCenter.z + (sl.random.nextDouble() - 0.5) * 4.0, 2, 0.3, 0.3, 0.3, 0.02);
                }
            }
            if (t % 10 == 0) {
                sl.playSound(null, orbCenter.x, orbCenter.y, orbCenter.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.5F, 0.62F + ratio * 0.65F);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, player.getX(), player.getY(), player.getZ(), 0.35F + ratio * 0.55F, 8), sl, player.position(), 48.0);
            }
            // Dat max charge (4.5s) -> tu dong nhay len nem!
            if (t >= METEOR_MAX_CHARGE) {
                beginMeteorThrowLeap(player, data);
            }
            return;
        }

        if (phase == 2) {
            // DUAL-MODE PHASE 2:
            //   - Quick Mode (ratio < 72%): Nhay gon (1..5) -> Tick 6 QUANG LIEN! -> Tick 11 ket thuc!
            //   - Full Mode (ratio >= 72%): Nhay cao (1..6) -> Khung nen nhanh 0.55s (7..17) -> Tick 18 QUANG CUC MANH! -> Tick 24 ket thuc!
            player.fallDistance = 0;
            data.setFallImmuneTicks(100);
            float ratio = data.getMeteorChargeRatio();
            boolean full = isMeteorFullCharge(ratio);
            int throwTick = getMeteorThrowTick(ratio);
            int endTick = throwTick + 5;

            if (full && t >= METEOR_HOVER_START && t < METEOR_THROW_TICK) {
                Vec3 vel = player.getDeltaMovement();
                double vx = vel.x * 0.30;
                double vy = 0.025;
                double vz = vel.z * 0.30;
                player.setDeltaMovement(vx, vy, vz);
                player.hurtMarked = true;
                MaguNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, vx, vy, vz, 1.0F, 1), player);

                if (t == 7 || t == 12 || t == 16) {
                    float f = (t - METEOR_HOVER_START) / (float) (METEOR_THROW_TICK - METEOR_HOVER_START);
                    double oy = player.getY() + 12.0 + ratio * 4.5;
                    sl.playSound(null, player.getX(), oy, player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 0.90F + f * 0.65F);
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), oy, player.getZ(), 20, 2.8, 2.2, 2.8, 0.06);
                }
            }

            if (t == throwTick) {
                float meteorRadius = 1.6F + ratio * 3.8F;
                float dmg = 20.0F + ratio * 22.0F;
                double launchYOff = full ? (12.0 + ratio * 4.5) : (9.0 + ratio * 3.5);
                Vec3 launchOrigin = player.position().add(0, launchYOff, 0);

                Vec3 aimTarget = raycastPoint(sl, player, 48.0);
                final Vec3 lookDir = player.getLookAngle().normalize();
                final Vec3 eyePos = player.getEyePosition();
                List<HiePrisonEntity> frozenTombs = sl.getEntitiesOfClass(HiePrisonEntity.class, player.getBoundingBox().inflate(46.0),
                        p -> p.isAlive() && p.position().subtract(eyePos).normalize().dot(lookDir) > 0.78);
                if (!frozenTombs.isEmpty()) {
                    aimTarget = frozenTombs.get(0).position().add(0, 1.2, 0);
                }
                Vec3 throwDir = aimTarget.subtract(launchOrigin).normalize();

                double throwSpeed = full ? 2.25 : 2.05;
                HieProjectileEntity.launch(sl, player, HieProjectileEntity.TYPE_GLACIAL_METEOR,
                        launchOrigin, throwDir, throwSpeed, meteorRadius, dmg, 45);

                Vec3 recoil = new Vec3(-throwDir.x * (full ? 0.55 : 0.30), full ? 0.28 : 0.16, -throwDir.z * (full ? 0.55 : 0.30));
                player.setDeltaMovement(recoil);
                player.hurtMarked = true;
                MaguNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, recoil.x, recoil.y, recoil.z, 1.0F, 1), player);

                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, launchOrigin.x, launchOrigin.y, launchOrigin.z, full ? 2.2F : 1.4F, 12), sl, launchOrigin, 112.0);
                sl.playSound(null, launchOrigin.x, launchOrigin.y, launchOrigin.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, full ? 2.5F : 1.8F, full ? 0.54F : 0.72F);
                sl.playSound(null, launchOrigin.x, launchOrigin.y, launchOrigin.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.4F, 0.56F);

                addAbsoluteZero(player, 16.0F + ratio * 10.0F);
                data.setCdV(scaledCooldown(SkillBalanceConfig.getCooldownTicks(3, 4), isInsideOwnDomain(player, data)));
            }
            if (t >= endTick) {
                data.setMeteorPhase(0);
                data.setMeteorTicks(0);
                YonkoCombatCore.applyPostCastGcd(player);
                HieCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 7. [R] ICE AGE — ETERNAL GLACIAL DOMAIN (BAT BUOC 100% ABSOLUTE ZERO!)
    //    Ban kinh 36 block, ton tai 12s (khoa rao chan + DoT + moc gai) + Recast R Vo Nat Toan Lanh Dia!
    // =========================================================================
    private static void triggerOrDetonateIceAge(ServerPlayer player, IHieData data) {
        // Recast [R] trong luc Lanh Dia dang ton tai -> Kich hoat ngay ABSOLUTE ZERO: ETERNAL SHATTER!
        if (data.getIceAgeDomainTicks() > 0 && data.getIceAgeCollapseTicks() == 0) {
            startIceAgeCollapse(player, data);
            return;
        }
        if (data.getIceAgeCastTicks() > 0 || data.getIceAgeCollapseTicks() > 0) return;
        if (data.getCdR() > 0) return;

        // Kiem tra noi tai ABSOLUTE ZERO 100% (giong Core Heat 100% cua Magu!)
        if (data.getAbsoluteZero() < 100.0F) {
            player.displayClientMessage(
                    Component.literal(String.format("[Hie Hie no Mi] Can 100%% Absolute Zero de mo Lanh Dia ICE AGE! (Hien tai: %.0f%%)", data.getAbsoluteZero()))
                            .withStyle(ChatFormatting.AQUA),
                    true
            );
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.0F, 0.65F);
            return;
        }

        if (!YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(3, 5))) return;
        SkillBalanceConfig.setActiveSkill(player, 3, 5);
        ServerLevel sl = player.serverLevel();
        BlockPos g = findGround(sl, player.blockPosition());
        data.setAbsoluteZero(0.0F);
        data.setIceAgeCastTicks(1);
        data.setIceAgeCenter(player.getX(), g.getY() + 1.0, player.getZ());

        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.8F, 0.45F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.6F, 0.48F);
    }

    private static void startIceAgeCollapse(ServerPlayer player, IHieData data) {
        data.setIceAgeDomainTicks(0);
        data.setIceAgeCollapseTicks(1);
        ServerLevel sl = player.serverLevel();
        Vec3 c = new Vec3(data.getIceAgeX(), data.getIceAgeY(), data.getIceAgeZ());
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 3.0F, 0.44F);
        sl.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.0F, 0.50F);
        HieCapabilityEvents.syncToAll(player);
    }

    private static void tickIceAge(ServerPlayer player, IHieData data) {
        ServerLevel sl = player.serverLevel();
        Vec3 center = new Vec3(data.getIceAgeX(), data.getIceAgeY(), data.getIceAgeZ());

        // --- PHA 1: BAY LEN CAO (+11.5b) -> THI TRIEN LANH DIA TU TREN CAO (tick 26) -> HA XUONG DAT (tick 42) ---
        int castT = data.getIceAgeCastTicks();
        if (castT > 0) {
            castT++;
            data.setIceAgeCastTicks(castT);
            player.fallDistance = 0;
            data.setFallImmuneTicks(90);

            double curLift;
            if (castT <= 16) {
                // Bay vot len cao +11.5 block muot ma
                double p = castT / 16.0;
                curLift = Math.sin(p * (Math.PI * 0.5)) * 11.5;
            } else if (castT <= 28) {
                // Lo lung uy nghiem tren cao (+11.5b) va phong song dong bang xuong toan dau truong!
                curLift = 11.5 + Math.sin((castT - 16) * 0.35) * 0.22;
            } else {
                // Ha xuong mat dat muot ma (+11.5b -> 0.0b)
                double p = Math.min(1.0, (castT - 28) / (double) (ICE_AGE_CAST_DURATION - 28));
                curLift = Math.max(0.0, (1.0 - p * p) * 11.5);
            }
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(center.x, center.y + curLift, center.z);

            if (castT % 5 == 0) {
                float f = Math.min(1.0F, castT / 26.0F);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 0.85F + f * 1.25F, 8), sl, center, 112.0);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + curLift + 0.8, center.z, 32, 3.5, 2.0, 3.5, 0.08);
            }

            // TAI TICK 26 (Tren dinh +6.5b): THI TRIEN TOAN BO LANH DIA KY BANG HA 36 BLOCK!
            if (castT == 26) {
                data.setIceAgeDomainTicks(1); // Bat dau 12 giay Lanh Dia Ky Bang Ha 36 block!

                GlacialTerrainFreezer.freezeArea(sl, center, ICE_AGE_RADIUS, true);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_ICE_AGE_WAVE, center.x, center.y + 0.15, center.z, (float) ICE_AGE_RADIUS, 52), sl, center, 192.0);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, center.x, center.y + 0.3, center.z, 28.0F, 44), sl, center, 192.0);

                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.6F, 0.40F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.8F, 0.36F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.6F, 0.38F);

                // 52 CUM TINH THE BANG MUI NHON QUAY HUONG RA NGOAI TU VONG TRUNG TAM (Chuan anh tham khao [54]/[55]!)
                // Ring 0 (Vong trung tam R=5.5..8.5): 14 gai nhon nghieng manh RA NGOAI (+40..52 do!)
                // Ring 1 (Vong giua      R=13..18.5): 16 khoi bang nghieng RA NGOAI (+28..38 do!)
                // Ring 2 (Vong ngoai     R=22.5..31): 22 dai tang bang khong lo nghieng RA NGOAI (+22..34 do!)
                int[] ringCounts = {14, 16, 22};
                double[] rMin    = { 5.5, 13.0, 22.5};
                double[] rMax    = { 8.5, 18.5, 31.0};
                float[] hMin     = { 3.2F,  6.2F, 11.5F};
                float[] hMax     = { 5.2F,  9.8F, 18.0F};
                float[] bRad     = { 0.72F, 1.25F,  2.10F};
                float[] pMin     = {40.0F, 28.0F, 22.0F};
                float[] pMax     = {52.0F, 38.0F, 34.0F};
                for (int ring = 0; ring < 3; ring++) {
                    int cnt = ringCounts[ring];
                    for (int i = 0; i < cnt; i++) {
                        double a = (Math.PI * 2.0 * i) / cnt + (sl.random.nextDouble() - 0.5) * 0.22 + ring * 0.24;
                        double dx = Math.cos(a), dz = Math.sin(a);
                        double rad = rMin[ring] + sl.random.nextDouble() * (rMax[ring] - rMin[ring]);
                        Vec3 p = center.add(dx * rad, 0, dz * rad);
                        BlockPos sg = findGround(sl, BlockPos.containing(p.x, p.y + 6.0, p.z));
                        float h = hMin[ring] + sl.random.nextFloat() * (hMax[ring] - hMin[ring]);
                        // pitch DUONG (+) + yaw = atan2(dx, dz) => 100% mui nhon nghieng HUONG RA NGOAI tu tam!
                        float outYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
                        float outPitch = pMin[ring] + sl.random.nextFloat() * (pMax[ring] - pMin[ring]);
                        HieSpireEntity.spawn(sl, new Vec3(p.x, sg.getY() + 0.35, p.z), h, bRad[ring],
                                outYaw, outPitch, ICE_AGE_DOMAIN_DURATION + 32);
                    }
                }

                // Dong bang lan dau toan bo ke dich trong 36 block!
                AABB aoe = new AABB(center, center).inflate(ICE_AGE_RADIUS, 20.0, ICE_AGE_RADIUS);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe, en -> isEnemyTarget(player, en))) {
                    if (Math.hypot(e.getX() - center.x, e.getZ() - center.z) > ICE_AGE_RADIUS) continue;
                    applyHieDamage(sl, player, e, 16.0F, true, false);
                    HiePrisonEntity.encase(sl, player, e, 65);
                }
                HieCapabilityEvents.syncToAll(player);
            }
            if (castT >= ICE_AGE_CAST_DURATION) {
                // Ha canh em xuong mat dat trung tam!
                player.setDeltaMovement(Vec3.ZERO);
                player.teleportTo(center.x, center.y, center.z);
                data.setIceAgeCastTicks(0);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, center.x, center.y + 0.08, center.z, 6.5F, 14, player.getYRot()), sl, center, 80.0);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.4F, 0.85F);
                HieCapabilityEvents.syncToAll(player);
            }
            return;
        }

        // --- PHA 2: LANH DIA KY BANG HA 36 BLOCK DANG HOAT DONG (12.0s / 240 ticks) ---
        int domT = data.getIceAgeDomainTicks();
        if (domT > 0) {
            domT++;
            data.setIceAgeDomainTicks(domT);

            // Bao tuyet lien tuc ben trong lanh dia
            if (domT % 3 == 0) {
                for (int k = 0; k < 5; k++) {
                    double a = sl.random.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(sl.random.nextDouble()) * ICE_AGE_RADIUS;
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, center.x + Math.cos(a) * r, center.y + 2.0 + sl.random.nextDouble() * 8.0,
                            center.z + Math.sin(a) * r, 3, 1.2, 1.0, 1.2, 0.05);
                }
            }

            // Khoa & De Doa toan bo ke dich ben trong 36 block!
            AABB domBox = new AABB(center, center).inflate(ICE_AGE_RADIUS + 2.0, 22.0, ICE_AGE_RADIUS + 2.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, domBox, en -> isEnemyTarget(player, en))) {
                double dx = e.getX() - center.x, dz = e.getZ() - center.z;
                double dist = Math.hypot(dx, dz);
                if (dist > ICE_AGE_RADIUS + 1.5) continue;

                // 1) Rao chan bang: ke dich co chay thoat qua mep 33b bi day nguoc vao trong!
                if (dist > ICE_AGE_RADIUS - 3.0) {
                    Vec3 inward = new Vec3(-dx, 0, -dz).normalize().scale(0.85);
                    e.setDeltaMovement(inward.x, 0.28, inward.z);
                    e.hurtMarked = true;
                }

                // 2) Ap che Sub-Zero: Slowness IV + Mining Fatigue III + Frostbite DoT moi 15 tick!
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), 180));
                if (domT % 15 == 0) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 3, false, true));
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 24, 2, false, true));
                    applyHieDamage(sl, player, e, 3.2F, false, false);
                }

                // 3) Moi 32 tick (1.6s): Tru Bang dot ngot troi len ngay duoi chan ke dich!
                if (domT % 32 == 0) {
                    BlockPos eg = findGround(sl, e.blockPosition());
                    HieSpireEntity.spawn(sl, new Vec3(e.getX(), eg.getY() + 0.5, e.getZ()), 5.8F, 1.15F, sl.random.nextFloat() * 360F, 14F, 36);
                    applyHieDamage(sl, player, e, 6.5F, true, false);
                    e.setDeltaMovement(e.getDeltaMovement().x * 0.3, 0.62, e.getDeltaMovement().z * 0.3);
                    e.hurtMarked = true;
                }
            }

            if (domT >= ICE_AGE_DOMAIN_DURATION) {
                startIceAgeCollapse(player, data);
            }
            return;
        }

        // --- PHA 3: GLACIAL DRILL FINISHER (1..44t Tu & Xoay Mui Khoan + VFX Duoi Dat -> 45..52t Lao Nhanh Xuong Tam -> 52t Ho Non Mui Khoan + 42 Block Bay!) ---
        int colT = data.getIceAgeCollapseTicks();
        if (colT > 0) {
            colT++;
            data.setIceAgeCollapseTicks(colT);

            AABB pullBox = new AABB(center, center).inflate(ICE_AGE_RADIUS, 24.0, ICE_AGE_RADIUS);
            if (colT <= ICE_AGE_DRILL_CHARGE_TICKS) {
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, pullBox, en -> isEnemyTarget(player, en))) {
                    if (Math.hypot(e.getX() - center.x, e.getZ() - center.z) > ICE_AGE_RADIUS) continue;
                    Vec3 pull = center.add(0, 1.0, 0).subtract(e.position()).scale(0.11);
                    e.setDeltaMovement(pull.x, Math.max(0.02, pull.y), pull.z);
                    e.hurtMarked = true;
                    if (colT == 12) HiePrisonEntity.encase(sl, player, e, 54);
                }
                if (colT % 6 == 0) {
                    float f = colT / (float) ICE_AGE_DRILL_CHARGE_TICKS;
                    MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 0.7F + f * 1.4F, 8), sl, center, 192.0);
                    sl.playSound(null, center.x, center.y + 12.0, center.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 2.4F, 0.55F + f * 0.85F);
                    sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 2.0F, 0.60F + f * 0.75F);
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 8.0, center.z, 28, 5.0, 6.0, 5.0, 0.08);
                }
            } else if (colT <= ICE_AGE_DRILL_RECOIL_END) {
                // Pha lui nhe len tren (+48b -> +56.5b) tao nhip nen truoc khi phong thang!
                if (colT == ICE_AGE_DRILL_CHARGE_TICKS + 1) {
                    sl.playSound(null, center.x, center.y + 20.0, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 3.0F, 1.45F);
                    sl.playSound(null, center.x, center.y + 10.0, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 3.0F, 0.65F);
                }
                if (colT == ICE_AGE_DRILL_RECOIL_END) {
                    // Bat dau ban thang toc do sieu thanh tu do cao 56.5 block xuong tam!
                    sl.playSound(null, center.x, center.y + 16.0, center.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 3.2F, 0.40F);
                    sl.playSound(null, center.x, center.y + 16.0, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.8F, 0.54F);
                }
            } else if (colT < ICE_AGE_DRILL_IMPACT_TICK) {
                // Tren duong bay xuong: lien tiep tao song xung kich nhe tren khong trung!
                if (colT == 47 || colT == 50 || colT == 53) {
                    float dp = (colT - ICE_AGE_DRILL_RECOIL_END) / (float) (ICE_AGE_DRILL_IMPACT_TICK - ICE_AGE_DRILL_RECOIL_END);
                    double ry = center.y + (1.0 - dp * dp) * 56.5;
                    MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, center.x, ry, center.z, 11.5F, 14, colT * 45.0F), sl, center, 192.0);
                }
            } else if (colT == ICE_AGE_DRILL_IMPACT_TICK) {
                // --- MUI KHOAN BANG TIEP DAT & NO LON! ---
                // 1) Dao HO BANG HINH NON LOM XUONG (R=18, sau 14b) + HAT TUNG 42 BLOCK BAY LEN TROI!
                GlacialTerrainFreezer.carveDrillCrater(sl, center, 18.0, 14.0);

                // 2) Dai No 6 Lop + HIEU UNG MAU AM BANG MAN HINH 0.2s (4 TICKS)!
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_ICE_AGE_CATACLYSM, center.x, center.y + 0.35, center.z, 34.0F, 52), sl, center, 192.0);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, center.x, center.y, center.z, 3.6F, 28), sl, center, 192.0);

                sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.8F, 0.36F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.8F, 0.40F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.8F, 0.34F);
                sl.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.4F, 0.46F);

                // 3) Hat tung manh tat ca ke dich con song trong pham vi!
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, pullBox, en -> isEnemyTarget(player, en))) {
                    if (Math.hypot(e.getX() - center.x, e.getZ() - center.z) > ICE_AGE_RADIUS) continue;
                    hitWithShatterCheck(sl, player, e, 42.0F, true);
                    if (e.isAlive()) {
                        Vec3 out = e.position().subtract(center);
                        if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
                        e.setDeltaMovement(out.normalize().scale(2.65).add(0, 2.15, 0));
                        e.hurtMarked = true;
                    }
                }

                // 4) Neu CHINH NHAN VAT (Caster) dang dung trong pham vi no (<= 36b) cung bi HAT TUNG BAY LEN TROI (mien sat thuong + fall immune)!
                double casterDist = Math.hypot(player.getX() - center.x, player.getZ() - center.z);
                if (casterDist <= ICE_AGE_RADIUS) {
                    Vec3 cOut = player.position().subtract(center);
                    Vec3 horizOut = new Vec3(cOut.x, 0, cOut.z);
                    if (horizOut.lengthSqr() < 0.05) {
                        Vec3 l = player.getLookAngle();
                        horizOut = new Vec3(-l.x, 0, -l.z);
                        if (horizOut.lengthSqr() < 0.05) horizOut = new Vec3(1, 0, 0);
                    }
                    Vec3 launch = horizOut.normalize().scale(1.35).add(0, 1.82, 0);
                    data.setFallImmuneTicks(140);
                    player.setOnGround(false);
                    player.fallDistance = 0;
                    player.setDeltaMovement(launch);
                    player.hurtMarked = true;
                    MaguNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, launch.x, launch.y, launch.z, 1.0F, 1), player);
                }
            } else if (colT >= ICE_AGE_COLLAPSE_DURATION) {
                data.setIceAgeCollapseTicks(0);
                data.setCdR(scaledCooldown(SkillBalanceConfig.getCooldownTicks(3, 5), false));
                YonkoCombatCore.applyPostCastGcd(player);
                HieCapabilityEvents.syncToAll(player);
            }
        }
    }

    // =========================================================================
    // 8. [F] GLACIAL FLASH-SKATE (Complete Rework — ZERO setNoGravity!)
    //    Logia Cryo Vortex + 5b Ice Highway + Freeze-on-Skate + Spacebar Ice Ramp Jump + Drift Burst Finish!
    // =========================================================================
    private static void toggleGlacialGlide(ServerPlayer player, IHieData data) {
        if (data.isGlideActive()) {
            stopGlacialGlide(player, data, true);
            return;
        }
        if (data.getCdF() > 0 || !YonkoCombatCore.tryStartSkill(player, SkillBalanceConfig.getManaCost(3, 6))) return;
        SkillBalanceConfig.setActiveSkill(player, 3, 6);
        data.setGlideActive(true);
        data.setGlideTicks(0);
        data.setGlideJumpCd(0);
        data.setFallImmuneTicks(80);
        setGlideStepHeight(player, true);

        ServerLevel sl = player.serverLevel();
        Vec3 pos = player.position();
        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, pos.x, pos.y + 0.08, pos.z, 5.0F, 14, player.getYRot()), sl, pos, 72.0);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.6F, 1.05F);
    }

    /**
     * Bam Space khi dang luot [F]: Dựng Doc Bang 3D duoi chan & phong cao vuot nui/vuc!
     */
    private static void triggerSkateIceRampJump(ServerPlayer player, IHieData data) {
        if (!data.isGlideActive() || data.getGlideJumpCd() > 0) return;
        data.setGlideJumpCd(22); // 1.1s cooldown giua moi lan nhay doc bang
        data.setFallImmuneTicks(90);
        player.fallDistance = 0;

        ServerLevel sl = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        // Dung 1 Tru Doc Bang 3D nghieng phia sau got chan!
        Vec3 rampPos = player.position().subtract(horiz.scale(1.0));
        HieSpireEntity.spawn(sl, rampPos.add(0, -0.5, 0), 4.2F, 1.1F, player.getYRot(), 38.0F, 30);
        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, rampPos.x, rampPos.y + 0.4, rampPos.z, 3.4F, 14), sl, rampPos, 64.0);
        sl.playSound(null, rampPos.x, rampPos.y, rampPos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 1.15F);
        sl.playSound(null, rampPos.x, rampPos.y, rampPos.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.4F, 0.95F);

        Vec3 boost = new Vec3(horiz.x * 1.15, 0.95, horiz.z * 1.15);
        player.setOnGround(false);
        player.setDeltaMovement(boost);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, boost.x, boost.y, boost.z, 1.0F, 1), player);
    }

    public static void stopGlacialGlide(ServerPlayer player, IHieData data, boolean applyDriftFinish) {
        if (!data.isGlideActive()) return;
        data.setGlideActive(false);
        data.setGlideTicks(0);
        setGlideStepHeight(player, false);

        if (applyDriftFinish) {
            data.setCdF(scaledCooldown(SkillBalanceConfig.getCooldownTicks(3, 6), isInsideOwnDomain(player, data)));
            ServerLevel sl = player.serverLevel();
            Vec3 pos = player.position();
            BlockPos g = findGround(sl, player.blockPosition());
            Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);

            // GLACIAL DRIFT FINISH: No 10b luoi liem bang + 5 gai bang nghieng + dong bang ke dich!
            GlacialTerrainFreezer.freezeArea(sl, ground, 6.5, false);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, ground.x, ground.y + 0.15, ground.z, 8.5F, 30), sl, ground, 112.0);
            launchFlyingTerrainBlocks(sl, ground, 4.2, 8, 0.55, 0.95);
            sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.2F, 0.72F);
            sl.playSound(null, ground.x, ground.y, ground.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.68F);

            for (int i = 0; i < 5; i++) {
                double a = (Math.PI * 2.0 * i) / 5.0 + sl.random.nextDouble() * 0.4;
                HieSpireEntity.spawn(sl, ground.add(Math.cos(a) * 3.2, -0.3, Math.sin(a) * 3.2), 4.5F + sl.random.nextFloat() * 2.0F, 0.95F, (float) Math.toDegrees(a), 26F, 48);
            }

            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(ground, ground).inflate(8.5, 4.5, 8.5), en -> isEnemyTarget(player, en))) {
                hitWithShatterCheck(sl, player, e, 13.0F, false);
                e.setTicksFrozen(180);
                if (e.isAlive() && Math.hypot(e.getX() - ground.x, e.getZ() - ground.z) <= 5.2) {
                    HiePrisonEntity.encase(sl, player, e, 55);
                }
            }
            addAbsoluteZero(player, 10.0F);
        }
    }

    private static void tickGlacialGlideAndWalker(ServerPlayer player, IHieData data) {
        ServerLevel sl = player.serverLevel();
        BlockPos feet = player.blockPosition();
        int bridgeR = data.isGlideActive() ? 3 : 2;
        for (int dx = -bridgeR; dx <= bridgeR; dx++) {
            for (int dz = -bridgeR; dz <= bridgeR; dz++) {
                if (dx * dx + dz * dz > bridgeR * bridgeR + 1) continue;
                BlockPos below = feet.offset(dx, -1, dz);
                BlockState ice = (dx == 0 && dz == 0) ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                // Goi luon placeOrRefreshTempIce de GIA HAN thoi gian bang tam duoi chan khi dung yen 1 cho!
                TemporaryIceManager.placeOrRefreshTempIce(sl, below, ice, data.isGlideActive() ? 100 : 70);
            }
        }

        if (!data.isGlideActive()) return;
        int gt = data.getGlideTicks() + 1;
        data.setGlideTicks(gt);
        data.setFallImmuneTicks(50);
        player.fallDistance = 0;

        if (gt >= GLIDE_MAX_TICKS) {
            stopGlacialGlide(player, data, true);
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
        horiz = horiz.normalize();

        double speed = 0.78;
        double curY = player.getDeltaMovement().y;
        // Giữ trọng lực vanilla hoạt động bình thường (ZERO setNoGravity!), chỉ hãm nhẹ tốc độ rơi khi đang lướt trên không!
        double vy = player.onGround() ? 0.0 : Math.max(curY, -0.16);
        player.setDeltaMovement(horiz.x * speed, vy, horiz.z * speed);
        player.hurtMarked = true;
        MaguNetwork.sendToPlayer(new HieEffectS2C(HieEffectS2C.FX_PLAYER_VELOCITY, horiz.x * speed, vy, horiz.z * speed, 1.0F, 1), player);

        // Vay bang 3D + Suong lanh + Dong bang & gay sat thuong cho ke dich luot qua!
        if (gt % 3 == 0) {
            GlacialTerrainFreezer.clearFoliageInRadius(sl, player.position(), 2.8);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 0.12, player.getZ(), 5, 0.45, 0.08, 0.45, 0.02);
        }
        if (gt % 5 == 0) {
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, player.getX(), player.getY() + 0.35, player.getZ(), 2.4F, 15), sl, player.position(), 56.0);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.4), en -> isEnemyTarget(player, en))) {
                applyHieDamage(sl, player, e, 5.5F, false, false);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, false, true));
                e.setTicksFrozen(140);
                e.setDeltaMovement(horiz.scale(0.85).add(0, 0.38, 0));
                e.hurtMarked = true;
                addAbsoluteZero(player, 3.0F);
            }
        }
        sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 0.4, player.getZ(), 6, 0.6, 0.3, 0.6, 0.04);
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
            player.setTicksFrozen(0);

            boolean dirty = false;
            if (data.getCdM1() > 0) { data.setCdM1(data.getCdM1() - 1); dirty = true; }
            if (data.getCdZ() > 0) { data.setCdZ(data.getCdZ() - 1); dirty = true; }
            if (data.getCdX() > 0) { data.setCdX(data.getCdX() - 1); dirty = true; }
            if (data.getCdC() > 0) { data.setCdC(data.getCdC() - 1); dirty = true; }
            if (data.getCdG() > 0) { data.setCdG(data.getCdG() - 1); dirty = true; }
            if (data.getCdV() > 0) { data.setCdV(data.getCdV() - 1); dirty = true; }
            if (data.getCdR() > 0) { data.setCdR(data.getCdR() - 1); dirty = true; }
            if (data.getCdF() > 0) { data.setCdF(data.getCdF() - 1); dirty = true; }
            if (data.getCdSaber() > 0) { data.setCdSaber(data.getCdSaber() - 1); dirty = true; }
            if (data.getCdReflex() > 0) { data.setCdReflex(data.getCdReflex() - 1); dirty = true; }
            if (data.getReflexFlashTicks() > 0) { data.setReflexFlashTicks(data.getReflexFlashTicks() - 1); dirty = true; }
            if (data.getGlideJumpCd() > 0) { data.setGlideJumpCd(data.getGlideJumpCd() - 1); }
            if (data.getFallImmuneTicks() > 0) { data.setFallImmuneTicks(data.getFallImmuneTicks() - 1); }
            if (data.getM1AnimTicks() > 0) { data.setM1AnimTicks(data.getM1AnimTicks() - 1); dirty = true; }
            if (data.getM1ResetTicks() > 0) {
                data.setM1ResetTicks(data.getM1ResetTicks() - 1);
                if (data.getM1ResetTicks() == 0) { data.setM1Combo(0); dirty = true; }
            }

            // Absolute Zero nguoi dan sau 8 giay khong giao tranh (khong bao gio giam khi dung trong Lanh Dia ICE AGE!)
            if (isInsideOwnDomain(player, data)) {
                data.setCombatIdleTicks(0);
            } else {
                data.setCombatIdleTicks(data.getCombatIdleTicks() + 1);
                if (data.getCombatIdleTicks() > 160 && data.getAbsoluteZero() > 0.0F) {
                    data.setAbsoluteZero(data.getAbsoluteZero() - 0.10F);
                    dirty = true;
                }
            }

            tickIcePartisan(player, data);
            tickPheasantBeak(player, data);
            tickIceTimeCapsuleStomp(player, data);
            tickIceGlove(player, data);
            tickGlacialMeteor(player, data);
            tickIceAge(player, data);
            tickGlacialGlideAndWalker(player, data);

            boolean activeCast = data.isChargingZ() || data.getPartisanVolleyLeft() > 0
                    || data.getPheasantTicks() > 0 || data.getGlovePhase() > 0 || data.getMeteorPhase() > 0
                    || data.getIceAgeCastTicks() > 0 || data.getIceAgeDomainTicks() > 0
                    || data.getIceAgeCollapseTicks() > 0 || data.isGlideActive();
            if (dirty || activeCast || player.tickCount % 5 == 0) {
                HieCapabilityEvents.syncToAll(player);
            }
        });
    }

    private static int hitCone(ServerLevel sl, ServerPlayer caster, Vec3 origin, Vec3 dir,
                               double reach, double radius, float dmg, double kb, double upKb,
                               boolean armorPierce, boolean autoFreezeInDomain) {
        Vec3 end = origin.add(dir.scale(reach));
        AABB box = new AABB(origin, end).inflate(radius);
        int count = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> isEnemyTarget(caster, en))) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            double proj = rel.dot(dir);
            if (proj < -0.5 || proj > reach + 0.5) continue;
            Vec3 closest = origin.add(dir.scale(Math.max(0.0, proj)));
            if (closest.distanceTo(e.position().add(0, e.getBbHeight() * 0.5, 0)) <= radius + e.getBbWidth() * 0.5) {
                hitWithShatterCheck(sl, caster, e, dmg, armorPierce);
                if (autoFreezeInDomain && e.isAlive()) {
                    HiePrisonEntity.encase(sl, caster, e, 50);
                }
                e.setDeltaMovement(dir.scale(kb).add(0, upKb, 0));
                e.hurtMarked = true;
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), 110));
                count++;
            }
        }
        return count;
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
