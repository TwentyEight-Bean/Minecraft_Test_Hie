package com.hiefruit.capability;

import com.magufruit.MaguFruitMod;
import com.magufruit.network.MaguNetwork;
import com.hiefruit.network.SyncHieDataS2C;
import com.hiefruit.skill.HieSkillManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class HieCapabilityEvents {
    private static final ResourceLocation CAP_ID = new ResourceLocation(MaguFruitMod.MOD_ID, "hie_data");

    private HieCapabilityEvents() {}

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(IHieData.class);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(HieDataProvider.HIE_DATA).isPresent()) {
                HieDataProvider provider = new HieDataProvider();
                event.addCapability(CAP_ID, provider);
                event.addListener(provider::invalidate);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(HieDataProvider.HIE_DATA).ifPresent(oldData ->
                event.getEntity().getCapability(HieDataProvider.HIE_DATA).ifPresent(newData -> {
                    newData.copyFrom(oldData);
                    newData.resetTransientStates();
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                HieSkillManager.stopGlacialGlide(sp, d, false);
                d.resetTransientStates();
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                HieSkillManager.stopGlacialGlide(sp, d, false);
                com.hiefruit.skill.HieCombatEvents.purgeIceSaberFromInventory(sp);
                HieSkillManager.restoreStashedMainHand(sp);
                d.resetTransientStates();
                syncToAll(sp);
            });
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) syncToAll(sp);
    }

    @SubscribeEvent
    public static void onChangedDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                HieSkillManager.stopGlacialGlide(sp, d, false);
                d.resetTransientStates();
            });
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            target.getCapability(HieDataProvider.HIE_DATA).ifPresent(data ->
                    MaguNetwork.sendToPlayer(new SyncHieDataS2C(target.getId(), data), viewer));
        }
    }

    public static void syncToAll(ServerPlayer player) {
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data ->
                MaguNetwork.sendToTrackingAndSelf(new SyncHieDataS2C(player.getId(), data), player));
    }
}
