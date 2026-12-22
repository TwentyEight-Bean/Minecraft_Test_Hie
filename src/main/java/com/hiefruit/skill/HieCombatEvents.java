package com.hiefruit.skill;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.config.HieConfig;
import com.hiefruit.network.HieDamageNumberS2C;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieNetwork;
import com.hiefruit.network.QuickHieActionC2S;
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

    public static void markNextHitShatter(UUID targetId, boolean isShatter) {
        if (isShatter) NEXT_HIT_SHATTER.put(targetId, true);
        else NEXT_HIT_SHATTER.remove(targetId);
    }

    @SubscribeEvent
    public static void onFinishUseItem(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(Items.MILK_BUCKET)) {
            boolean has = player.getCapability(HieDataProvider.HIE_DATA).map(IHieData::hasFruit).orElse(false);
            if (has) QuickHieActionC2S.clearHie(player);
        }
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
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, p.x, p.y, p.z, 3.0F, 16), sl, p, 64.0);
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
        if (!HieConfig.SHOW_DAMAGE_NUMBERS.get()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity target = event.getEntity();
        if (attacker == target || !(target.level() instanceof ServerLevel sl)) return;

        boolean hasHie = attacker.getCapability(HieDataProvider.HIE_DATA).map(IHieData::hasFruit).orElse(false);
        if (!hasHie) return;

        boolean shatter = Boolean.TRUE.equals(NEXT_HIT_SHATTER.remove(target.getUUID()));
        int style = (shatter || event.getAmount() >= 18.0F)
                ? HieDamageNumberS2C.STYLE_SHATTER_CRIT
                : (event.getAmount() >= 8.0F ? HieDamageNumberS2C.STYLE_FROST : HieDamageNumberS2C.STYLE_NORMAL);

        Vec3 popPos = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.85 + 0.15, target.getZ());
        HieNetwork.sendNear(new HieDamageNumberS2C(popPos.x, popPos.y, popPos.z, event.getAmount(), style, attacker.getId()), sl, popPos, 48.0);
    }
}
