package com.yonkofruits.core;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.entity.SpatialFractureEntity;
import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.skill.GuraSkillManager;
import com.hiefruit.entity.HiePrisonEntity;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieSkillManager;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.registry.PikaItems;
import com.pikafruit.skill.PikaSkillManager;
import com.magufruit.skill.MaguSkillManager;
import com.gurafruit.capability.IGuraData;
import com.hiefruit.capability.HieDataProvider;
import com.magufruit.MaguFruitMod;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Bo dieu phoi Chien Dau Trung Tam v5.0:
 *  - Mana / Energy (0..1000), hoi +37/s ngoai giao tranh & +18/s trong giao tranh.
 *  - Khoa doc quyen khi dang van/tu luc 1 ky nang (isAnySkillChanneling) -> cam xen ngang skill khac!
 *  - Global Cooldown 1.25s (25 ticks) sau moi lan bat dau & ket thuc chieu!
 */
public final class YonkoCombatCore {
    private static final ResourceLocation CAP_ID = new ResourceLocation(MaguFruitMod.MOD_ID, "yonko_core");
    private static final java.util.Map<java.util.UUID, Long> LAST_MELEE_PASSIVE_TICK = new java.util.concurrent.ConcurrentHashMap<>();
    private static final ThreadLocal<Integer> SKILL_DAMAGE_DEPTH = ThreadLocal.withInitial(() -> 0);

    public static boolean isInSkillDamage() {
        return SKILL_DAMAGE_DEPTH.get() > 0;
    }

    /**
     * Ham gay sat thuong ky nang trung tam (playerAttack):
     *  - Danh dau SKILL_DAMAGE_DEPTH trong try/finally de onPlayerMeleeHit KHONG BAO GIO nhan nham
     *    sat thuong ky nang/DoT/dan bay thanh don danh thuong can chien!
     */
    public static boolean dealSkillPlayerDamage(ServerLevel sl, ServerPlayer caster, LivingEntity target, float amount) {
        if (amount <= 0.0F || target == null || !target.isAlive()) return false;
        SKILL_DAMAGE_DEPTH.set(SKILL_DAMAGE_DEPTH.get() + 1);
        try {
            return target.hurt(sl.damageSources().playerAttack(caster), amount);
        } finally {
            int next = SKILL_DAMAGE_DEPTH.get() - 1;
            if (next <= 0) SKILL_DAMAGE_DEPTH.remove();
            else SKILL_DAMAGE_DEPTH.set(next);
        }
    }

    public static final float COST_SLOT_1_Z = 120.0F;
    public static final float COST_SLOT_2_X = 180.0F;
    public static final float COST_SLOT_3_C = 220.0F;
    public static final float COST_SLOT_4_G = 280.0F;
    public static final float COST_SLOT_5_V = 300.0F;
    public static final float COST_SLOT_6_R = 380.0F;
    public static final float COST_SLOT_7_F = 100.0F;

    private YonkoCombatCore() {}

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) { event.register(IYonkoCoreData.class); }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player && !event.getObject().getCapability(YonkoCoreProvider.CORE_DATA).isPresent()) {
            YonkoCoreProvider prov = new YonkoCoreProvider();
            event.addCapability(CAP_ID, prov);
            event.addListener(prov::invalidate);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(oldD ->
                event.getEntity().getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(newD -> {
                    newD.copyFrom(oldD);
                    newD.resetCombatTimers();
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) syncToSelf(sp);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(d -> {
                d.setEnergy(IYonkoCoreData.MAX_ENERGY);
                d.resetCombatTimers();
            });
            syncToSelf(sp);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(IYonkoCoreData::resetCombatTimers);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.isSpectator() || !player.isAlive()) return;

        player.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(core -> {
            boolean dirty = false;
            boolean channeling = isAnySkillChanneling(player);

            if (core.getGlobalCooldown() > 0) {
                core.setGlobalCooldown(core.getGlobalCooldown() - 1);
                dirty = true;
            }
            if (channeling) {
                core.setEnergyIdleTicks(0);
            } else {
                core.setEnergyIdleTicks(core.getEnergyIdleTicks() + 1);
                if (core.getEnergy() < IYonkoCoreData.MAX_ENERGY) {
                    float regen = core.getEnergyIdleTicks() > 60 ? 1.85F : 0.90F;
                    core.setEnergy(core.getEnergy() + regen);
                    dirty = true;
                }
            }
            if (dirty && (player.tickCount % 2 == 0 || core.getGlobalCooldown() == 0)) {
                syncToSelf(player);
            }
        });
    }


    /**
     * NOI TAI DANH THUONG HOAT DONG DONG BO TRONG CA EPIC FIGHT BATTLE MODE LAN MINING MODE!
     *  - Kich hoat tren moi cu danh can chien truc tiep (player melee hit) ke ca khi Battle Mode dang chay combo cua Epic Fight.
     *  - Throttle 6 ticks/player de khong bao gio bi trung lap voi ky nang hoac danh da muc tieu.
     */
    @SubscribeEvent
    public static void onPlayerMeleeHit(LivingHurtEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.1F) return;
        if (isInSkillDamage()) return; // Tuyet doi KHONG kich hoat tren sat thuong ky nang/DoT/dan!
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity target = event.getEntity();
        if (attacker == target || !(target.level() instanceof ServerLevel sl)) return;
        if (!"player".equals(event.getSource().getMsgId())) return;
        if (attacker.distanceToSqr(target) > 56.25) return; // Chi kich hoat trong tam can chien <= 7.5 block!
        if (!MaguSkillManager.isEnemyTarget(attacker, target)) return; // Bao ve thu cung (tamed pets)!
        if (isAnySkillChanneling(attacker)) return;

        long now = sl.getGameTime();
        Long prev = LAST_MELEE_PASSIVE_TICK.get(attacker.getUUID());
        if (prev != null && (now - prev) < 6L) return;

        net.minecraft.world.item.ItemStack mainHand = attacker.getMainHandItem();
        boolean bareHand = mainHand.isEmpty();
        Vec3 hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);

        // 1) MAGU MELEE PASSIVE: CHI hoat dong khi TAY KHONG (cam bat ky vu khi nao -> TAT 100% hieu ung danh thuong!)
        //    Bo sach VFX chem nhua/gang tay — chi hien may tia lua nho tinh te de bao hieu noi tai!
        var maguOpt = attacker.getCapability(MaguDataProvider.MAGU_DATA).resolve();
        if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
            if (!bareHand) return;
            IMaguData m = maguOpt.get();
            if (m.getCdM1() >= 7) return;
            LAST_MELEE_PASSIVE_TICK.put(attacker.getUUID(), now);
            float boosted = MaguSkillManager.applyThermalIgnitionBonus(sl, target, event.getAmount());
            event.setAmount(boosted);
            target.setSecondsOnFire(3);
            MaguSkillManager.addCoreHeat(attacker, 4.0F);
            sl.sendParticles(ParticleTypes.SMALL_FLAME, hitPos.x, hitPos.y, hitPos.z, 7, 0.28, 0.28, 0.28, 0.04);
            sl.sendParticles(ParticleTypes.FLAME, hitPos.x, hitPos.y, hitPos.z, 3, 0.22, 0.22, 0.22, 0.03);
            sl.sendParticles(ParticleTypes.LAVA, hitPos.x, hitPos.y, hitPos.z, 2, 0.18, 0.18, 0.18, 0.05);
            return;
        }

        // 2) GURA MELEE PASSIVE: Cam vu khi thuong -> TAT 100% hieu ung danh thuong!
        //    Chi khi TAY KHONG moi tao Vet Nut mini; khi cam Murakumogiri chi giu +20% cong huong rieng cua Dai Dao!
        var guraOpt = attacker.getCapability(GuraDataProvider.GURA_DATA).resolve();
        if (guraOpt.isPresent() && guraOpt.get().hasFruit()) {
            if (!bareHand) {
                if (GuraSkillManager.isHoldingMurakumogiri(attacker)
                        && !sl.getEntitiesOfClass(SpatialFractureEntity.class, target.getBoundingBox().inflate(7.5)).isEmpty()) {
                    event.setAmount(event.getAmount() * 1.20F);
                }
                return;
            }
            IGuraData g = guraOpt.get();
            if (g.getM1AnimTicks() >= 8) return;
            LAST_MELEE_PASSIVE_TICK.put(attacker.getUUID(), now);
            SpatialFractureEntity.spawn(sl, attacker, hitPos, attacker.getLookAngle(), 2.2F, 14, false, false);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 1, false, false));
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_CAMERA_SHAKE, hitPos.x, hitPos.y, hitPos.z, 0.42F, 4), sl, hitPos, 32.0);
            return;
        }

        // 3) HIE MELEE PASSIVE: Cam vu khi thuong -> TAT 100% hieu ung danh thuong!
        //    Chi hoat dong khi TAY KHONG hoac khi cam chinh Ice Saber (vu khi nang luc cua Trai Hie)!
        var hieOpt = attacker.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (hieOpt.isPresent() && hieOpt.get().hasFruit()) {
            boolean holdingIceSaber = mainHand.is(HieItems.ICE_SABER.get());
            if (!bareHand && !holdingIceSaber) return;
            com.hiefruit.capability.IHieData h = hieOpt.get();
            if (h.getM1AnimTicks() >= 7) return;
            LAST_MELEE_PASSIVE_TICK.put(attacker.getUUID(), now);
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 130));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 0, false, false));
            HieSkillManager.addAbsoluteZero(attacker, 4.5F);
            Vec3 slashPos = attacker.getEyePosition().add(attacker.getLookAngle().scale(2.2)).add(0, -0.15, 0);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_ICE_SLASH_4X4, slashPos.x, slashPos.y, slashPos.z,
                    holdingIceSaber ? 4.0F : 3.2F, 10, attacker.getYRot() + ((attacker.tickCount % 2 == 0) ? -22F : 22F)), sl, slashPos, 56.0);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, hitPos.x, hitPos.y, hitPos.z, 10, 0.45, 0.45, 0.45, 0.04);
            for (HiePrisonEntity prison : sl.getEntitiesOfClass(HiePrisonEntity.class, target.getBoundingBox().inflate(2.2))) {
                if (target.getUUID().equals(prison.getVictimUuid()) && prison.isAlive()) {
                    prison.triggerComboShatter(sl, attacker, target, event.getAmount() * 0.45F);
                    break;
                }
            }
            return;
        }

        // 4) PIKA MELEE PASSIVE: Chi khi TAY KHONG hoac cam Ama no Murakumo (cam vu khi thuong -> TAT!)
        var pikaOpt = attacker.getCapability(PikaDataProvider.PIKA_DATA).resolve();
        if (pikaOpt.isPresent() && pikaOpt.get().hasFruit()) {
            boolean holdingLightSword = mainHand.is(PikaItems.AMA_NO_MURAKUMO.get());
            if (!bareHand && !holdingLightSword) return;
            com.pikafruit.capability.IPikaData pk = pikaOpt.get();
            if (pk.getM1AnimTicks() >= 7) return;
            LAST_MELEE_PASSIVE_TICK.put(attacker.getUUID(), now);
            PikaSkillManager.addSolarRadiance(attacker, 4.5F);
            if (holdingLightSword) {
                Vec3 sp = attacker.getEyePosition().add(attacker.getLookAngle().scale(2.2)).add(0, -0.15, 0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SWORD_ARC, sp.x, sp.y, sp.z, sp.x, sp.y, sp.z,
                        4.2F, 10, attacker.getYRot() + ((attacker.tickCount % 2 == 0) ? -22F : 22F), 0), sl, sp, 56.0);
            } else {
                sl.sendParticles(ParticleTypes.END_ROD, hitPos.x, hitPos.y, hitPos.z, 7, 0.26, 0.26, 0.26, 0.05);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitPos.x, hitPos.y, hitPos.z, 5, 0.22, 0.22, 0.22, 0.04);
            }
        }
    }

    public static boolean isAnySkillChanneling(Player player) {
        boolean maguBusy = player.getCapability(MaguDataProvider.MAGU_DATA).map(m ->
                m.hasFruit() && (m.getChargingSkill() != IMaguData.CHARGE_NONE
                        || (m.getEruptionTicks() > 0 && m.getEruptionTicks() <= 10)
                        || m.getHoundPhase() > 0
                        || m.getMeigoPhase() > 0
                        || m.getDomainCastTicks() > 0
                        || m.getDomainPullTicks() > 0
                        || (m.getStormTicks() > 0 && m.getStormTicks() <= 24))
        ).orElse(false);
        if (maguBusy) return true;

        boolean guraBusy = player.getCapability(GuraDataProvider.GURA_DATA).map(g ->
                g.hasFruit() && (g.isChargingZ()
                        || g.getKaishinTicks() > 0
                        || g.getZCrackTicks() > 0
                        || (g.getFaultlineTicks() > 0 && g.getFaultlineTicks() <= 10)
                        || g.getClampPhase() > 0
                        || g.getMeidoPhase() > 0
                        || (g.getTsunamiTicks() > 0 && g.getTsunamiTicks() <= 35)
                        || g.getShimaPhase() > 0
                        || g.getFState() != IGuraData.F_IDLE)
        ).orElse(false);
        if (guraBusy) return true;

        boolean hieBusy = player.getCapability(HieDataProvider.HIE_DATA).map(h ->
                h.hasFruit() && (h.isChargingZ()
                        || h.getPartisanVolleyLeft() > 0
                        || (h.getCapsuleAnimTicks() > 0 && h.getCapsuleAnimTicks() <= 10)
                        || h.getPheasantTicks() > 0
                        || h.getGlovePhase() > 0
                        || h.getMeteorPhase() > 0
                        || h.getIceAgeCastTicks() > 0
                        || h.getIceAgeCollapseTicks() > 0)
        ).orElse(false);
        if (hieBusy) return true;

        return player.getCapability(PikaDataProvider.PIKA_DATA).map(p ->
                p.hasFruit() && (p.isChargingZ() || p.isHoldingC()
                        || p.getSweepTicks() > 0
                        || p.getXPhase() > 0
                        || p.getCPhase() > 0
                        || p.getGPhase() > 0
                        || p.getVTicks() > 0
                        || p.getRRecastTicks() > 0
                        || p.getBPhase() > 0)
        ).orElse(false);
    }

    public static boolean tryStartSkill(ServerPlayer player, float baseEnergyCost) {
        if (isAnySkillChanneling(player)) {
            player.displayClientMessage(Component.literal("Dang van ky nang khac — cho van xong roi hay dung tiep!")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        var opt = player.getCapability(YonkoCoreProvider.CORE_DATA).resolve();
        if (opt.isEmpty()) return true;
        IYonkoCoreData core = opt.get();

        if (core.getGlobalCooldown() > 0) {
            player.displayClientMessage(Component.literal(String.format("Cho nhip hoi chung: %.2fs", core.getGlobalCooldown() / 20.0F))
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        float cost = Math.round(baseEnergyCost * MaguConfig.ENERGY_COST_MULTIPLIER.get().floatValue());
        if (core.getEnergy() < cost) {
            player.displayClientMessage(Component.literal(String.format("Khong du Nang Luong! (Can %.0f / Co %.0f)", cost, core.getEnergy()))
                    .withStyle(ChatFormatting.RED), true);
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 0.55F);
            return false;
        }

        core.setEnergy(core.getEnergy() - cost);
        core.setEnergyIdleTicks(0);
        core.setGlobalCooldown(IYonkoCoreData.GLOBAL_COOLDOWN_TICKS);
        syncToSelf(player);
        return true;
    }

    public static void applyPostCastGcd(ServerPlayer player) {
        player.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(core -> {
            core.setGlobalCooldown(Math.max(core.getGlobalCooldown(), IYonkoCoreData.GLOBAL_COOLDOWN_TICKS));
            core.setEnergyIdleTicks(0);
            syncToSelf(player);
        });
    }

    public static void refillEnergy(ServerPlayer player) {
        player.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(core -> {
            core.setEnergy(IYonkoCoreData.MAX_ENERGY);
            core.setGlobalCooldown(0);
            syncToSelf(player);
        });
    }

    public static void syncToSelf(ServerPlayer player) {
        player.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(core ->
                MaguNetwork.sendToPlayer(new SyncYonkoCoreS2C(player.getId(), core), player));
    }
}
