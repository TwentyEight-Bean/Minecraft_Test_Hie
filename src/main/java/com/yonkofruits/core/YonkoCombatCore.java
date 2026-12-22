package com.yonkofruits.core;

import com.gurafruit.capability.GuraDataProvider;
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
import net.minecraftforge.event.entity.living.LivingDeathEvent;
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

        return player.getCapability(HieDataProvider.HIE_DATA).map(h ->
                h.hasFruit() && (h.isChargingZ()
                        || h.getPartisanVolleyLeft() > 0
                        || (h.getCapsuleAnimTicks() > 0 && h.getCapsuleAnimTicks() <= 10)
                        || h.getPheasantTicks() > 0
                        || h.getGlovePhase() > 0
                        || h.getMeteorPhase() > 0
                        || h.getIceAgeCastTicks() > 0
                        || h.getIceAgeCollapseTicks() > 0)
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
