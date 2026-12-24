package com.pikafruit.capability;

import com.magufruit.MaguFruitMod;
import com.magufruit.network.MaguNetwork;
import com.pikafruit.combat.LightMarkManager;
import com.pikafruit.config.PikaConfig;
import com.pikafruit.network.SyncPikaDataS2C;
import com.pikafruit.skill.PikaCombatEvents;
import com.pikafruit.skill.PikaSkillManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class PikaCapabilityEvents {
    private static final ResourceLocation CAP_ID = new ResourceLocation(MaguFruitMod.MOD_ID, "pika_data");

    private PikaCapabilityEvents() {}

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(IPikaData.class);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player && !event.getObject().getCapability(PikaDataProvider.PIKA_DATA).isPresent()) {
            PikaDataProvider provider = new PikaDataProvider();
            event.addCapability(CAP_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(PikaDataProvider.PIKA_DATA).ifPresent(oldData ->
                event.getEntity().getCapability(PikaDataProvider.PIKA_DATA).ifPresent(newData -> {
                    newData.copyFrom(oldData);
                    if (event.isWasDeath()) {
                        // Configurable death retention (default 50% of current Photon Energy!)
                        int kept = (int) Math.floor(oldData.getPhotonEnergy() * PikaConfig.DEATH_ENERGY_RETENTION.get());
                        newData.setPhotonEnergy(kept);
                    }
                    newData.resetTransientStates();
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            LightMarkManager.clearMarksForOwner(sp.getUUID());
            sp.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                PikaSkillManager.stopPhotonGlide(sp, d, false);
                d.resetTransientStates();
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            LightMarkManager.clearMarksForOwner(sp.getUUID());
            sp.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                PikaSkillManager.stopPhotonGlide(sp, d, false);
                PikaCombatEvents.purgeAmaNoMurakumo(sp);
                PikaSkillManager.restoreStashedMainHand(sp);
                d.resetTransientStates();
                syncToAll(sp);
            });
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onChangedDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            LightMarkManager.clearMarksForOwner(sp.getUUID());
            sp.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                PikaSkillManager.stopPhotonGlide(sp, d, false);
                d.resetTransientStates();
            });
            syncToAll(sp);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            target.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data ->
                    MaguNetwork.sendToPlayer(new SyncPikaDataS2C(target.getId(), data), viewer));
        }
    }

    public static void syncToAll(ServerPlayer player) {
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data ->
                MaguNetwork.sendToTrackingAndSelf(new SyncPikaDataS2C(player.getId(), data), player));
    }
}
