package com.hiefruit.skill;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguDamageNumberS2C;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.registry.HieItems;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import com.magufruit.network.MaguNetwork;
import com.magufruit.network.QuickFruitActionC2S;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HieCombatEvents {
    private static final Map<UUID, Boolean> NEXT_HIT_SHATTER = new ConcurrentHashMap<>();

    private HieCombatEvents() {}

    /** Xoa sach moi Ice Saber trong tui do (khi chet, doi trai, hoac uong Xo Sua). */
    public static void purgeIceSaberFromInventory(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(HieItems.ICE_SABER.get())) {
                player.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
        if (player.containerMenu.getCarried().is(HieItems.ICE_SABER.get())) {
            player.containerMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (event.getEntity().getItem().is(HieItems.ICE_SABER.get())) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer sp) {
                purgeIceSaberFromInventory(sp);
                HieSkillManager.restoreStashedMainHand(sp);
                ServerLevel sl = sp.serverLevel();
                sl.sendParticles(ParticleTypes.SNOWFLAKE, sp.getX(), sp.getY() + 1.1, sp.getZ(), 18, 0.4, 0.4, 0.4, 0.05);
                sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9F, 1.38F);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        // Khi nguoi choi chet: Ice Saber la nang luc skill nen tu tan bien, KHONG rot ra dat!
        event.getDrops().removeIf(itemEntity -> itemEntity.getItem().is(HieItems.ICE_SABER.get()));
    }

    public static void markNextHitShatter(UUID targetId, boolean isShatter) {
        if (isShatter) NEXT_HIT_SHATTER.put(targetId, true);
        else NEXT_HIT_SHATTER.remove(targetId);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableCast() || event.getSource().is(DamageTypeTags.IS_FREEZING)) {
                event.setCanceled(true);
                return;
            }
            // Logia Frost Reflex: Tu dong vo thanh suong bang tranh don can chien/dan thuong (6s CD) & lam lanh ke tan cong!
            if (data.getCdReflex() <= 0 && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                data.setCdReflex(HieSkillManager.CD_REFLEX);
                data.setReflexFlashTicks(12);
                HieSkillManager.addAbsoluteZero(player, 10.0F);
                event.setCanceled(true);
                ServerLevel sl = player.serverLevel();
                Vec3 p = player.position().add(0, 1.0, 0);
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, p.x, p.y, p.z, 3.0F, 16), sl, p, 64.0);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 22, 0.6, 0.8, 0.6, 0.08);
                sl.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 1.35F);
                if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player) {
                    attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2, false, true));
                    attacker.setTicksFrozen(140);
                }
                HieCapabilityEvents.syncToAll(player);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data -> {
            if (!data.hasFruit()) return;
            if (data.isInvulnerableCast()) {
                event.setAmount(0.0F);
                event.setCanceled(true);
            } else if (data.hasSuperArmor() && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setAmount(event.getAmount() * 0.70F);
            }
        });
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data -> {
            if (data.hasFruit() && (data.isGlideActive() || data.getFallImmuneTicks() > 0)) {
                event.setDamageMultiplier(0.0F);
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.05F) return;
        if (!MaguConfig.SHOW_DAMAGE_NUMBERS.get()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity target = event.getEntity();
        if (attacker == target || !(target.level() instanceof ServerLevel sl)) return;

        boolean hasHie = attacker.getCapability(HieDataProvider.HIE_DATA).map(IHieData::hasFruit).orElse(false);
        if (!hasHie) return;

        boolean shatter = Boolean.TRUE.equals(NEXT_HIT_SHATTER.remove(target.getUUID()));
        int style = (shatter || event.getAmount() >= 18.0F)
                ? MaguDamageNumberS2C.STYLE_CRITICAL_HAKI
                : (event.getAmount() >= 8.0F ? MaguDamageNumberS2C.STYLE_HEAVY : MaguDamageNumberS2C.STYLE_NORMAL);

        Vec3 popPos = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.85 + 0.15, target.getZ());
        MaguNetwork.sendNear(new MaguDamageNumberS2C(popPos.x, popPos.y, popPos.z, event.getAmount(), style, attacker.getId()), sl, popPos, 48.0);
    }
}
