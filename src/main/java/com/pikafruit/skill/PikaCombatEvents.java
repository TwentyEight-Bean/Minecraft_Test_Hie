package com.pikafruit.skill;

import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguNetwork;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.combat.LightMarkManager;
import com.pikafruit.energy.PhotonEnergyManager;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.registry.PikaItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class PikaCombatEvents {
    private PikaCombatEvents() {}

    public static void purgeAmaNoMurakumo(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(PikaItems.AMA_NO_MURAKUMO.get())) {
                player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
        if (player.containerMenu.getCarried().is(PikaItems.AMA_NO_MURAKUMO.get())) {
            player.containerMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (event.getEntity().getItem().is(PikaItems.AMA_NO_MURAKUMO.get())) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer sp) {
                purgeAmaNoMurakumo(sp);
                PikaSkillManager.restoreStashedMainHand(sp);
                ServerLevel sl = sp.serverLevel();
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.1, sp.getZ(), 16, 0.35, 0.35, 0.35, 0.05);
                PikaAudio.playTeleport(sl, sp.position());
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(ie -> ie.getItem().is(PikaItems.AMA_NO_MURAKUMO.get()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableCast()) {
                event.setCanceled(true);
                return;
            }
            // Logia Light Reflex (6s CD = 120 ticks -> +15 Photon Energy on genuine evasion!)
            if (data.getCdReflex() <= 0
                    && event.getSource().getEntity() != null
                    && event.getSource().getEntity() != player
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && !event.getSource().is(DamageTypeTags.IS_FALL)) {
                data.setCdReflex(PikaSkillManager.CD_REFLEX);
                data.setReflexFlashTicks(10);
                PhotonEnergyManager.rewardReflex(data);
                event.setCanceled(true);

                ServerLevel sl = player.serverLevel();
                Vec3 p = player.position().add(0, 1.0, 0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_AFTERIMAGE, player.getX(), player.getY(), player.getZ(),
                        player.getX(), player.getY(), player.getZ(), 1.0F, 8, player.getYRot(), 0), sl, p, 64.0);
                sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 18, 0.5, 0.7, 0.5, 0.12);
                PikaAudio.playTeleport(sl, p);
                PikaCapabilityEvents.syncToAll(player);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            PhotonEnergyManager.markInCombat(data);
            if (data.isInvulnerableCast()) {
                event.setAmount(0.0F);
                event.setCanceled(true);
            } else if (data.hasSuperArmor() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setAmount(event.getAmount() * 0.75F);
            }
        });
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(data -> {
            if (data.hasFruit() && (data.isGlideActive() || data.getBPhase() > 0 || data.getVTicks() > 0 || data.getFallImmuneTicks() > 0)) {
                event.setDamageMultiplier(0.0F);
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent
    public static void onAnyLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        if (event.getSource().getEntity() instanceof ServerPlayer killer && killer != victim) {
            killer.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                if (d.hasFruit() && LightMarkManager.isMarkedBy(killer.getUUID(), victim.getUUID(), sl.getGameTime())) {
                    PhotonEnergyManager.rewardMarkedKill(d);
                    PikaCapabilityEvents.syncToAll(killer);
                }
            });
        }
        LightMarkManager.onEntityRemovedOrKilled(victim.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.05F) return;
        if (!MaguConfig.SHOW_DAMAGE_NUMBERS.get()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity target = event.getEntity();
        if (attacker == target || !(target.level() instanceof ServerLevel sl)) return;

        boolean hasPika = attacker.getCapability(PikaDataProvider.PIKA_DATA).map(IPikaData::hasFruit).orElse(false);
        if (!hasPika) return;

        int style = (event.getAmount() >= 18.0F || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR))
                ? MaguDamageNumberS2C.STYLE_CRITICAL_HAKI
                : (event.getAmount() >= 8.0F ? MaguDamageNumberS2C.STYLE_HEAVY : MaguDamageNumberS2C.STYLE_NORMAL);
        Vec3 popPos = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.85 + 0.15, target.getZ());
        MaguNetwork.sendNear(new MaguDamageNumberS2C(popPos.x, popPos.y, popPos.z, event.getAmount(), style, attacker.getId()), sl, popPos, 48.0);
    }
}
