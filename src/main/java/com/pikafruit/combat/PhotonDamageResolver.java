package com.pikafruit.combat;

import com.magufruit.config.MaguConfig;
import com.magufruit.skill.MaguSkillManager;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.config.PikaConfig;
import com.pikafruit.energy.PhotonEnergyManager;
import com.yonkofruits.core.YonkoCombatCore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bo tinh sat thuong & So Cai Nhat Ky Cast (Cast-Specific Hit Ledger) chuan can bang cua Pika:
 *  - Do truc tiep tu 3 trai hien co trong v6.2.3:
 *      D_SINGLE   = 18.0F (median Magu Z/X/C, Gura X, Hie X/C)
 *      D_HEAVY    = 26.0F (median Magu G, Gura G/V, Hie G/V)
 *      D_ULTIMATE = 44.0F (median Magu R, Gura R, Hie R)
 *  - Tach he so PvP (0.65x) & PvE (1.00x) + bao dam KHONG BAO GIO vuot tran sat thuong/muc tieu tren moi cast!
 */
public final class PhotonDamageResolver {
    public static final float D_SINGLE = 18.0F;
    public static final float D_HEAVY = 26.0F;
    public static final float D_ULTIMATE = 44.0F;

    private static final AtomicInteger NEXT_CAST_ID = new AtomicInteger(1000);

    private static final class HitRecord {
        float accumulatedDamage = 0.0F;
        int impactCount = 0;
        long lastHitTick = -1L;
    }

    // castId -> (entityUUID -> HitRecord)
    private static final Map<Integer, Map<UUID, HitRecord>> CAST_LEDGER = new ConcurrentHashMap<>();

    private PhotonDamageResolver() {}

    public static int allocateCastId() {
        if (CAST_LEDGER.size() > 160) {
            CAST_LEDGER.clear();
        }
        return NEXT_CAST_ID.incrementAndGet();
    }

    public static void clearCast(int castId) {
        if (castId > 0) CAST_LEDGER.remove(castId);
    }

    /**
     * Gay sat thuong co kiem soat ngan sach tung cast & so lan trung toi da tren tung muc tieu!
     * Tra ve so sat thuong thuc te da ap dung (0 neu bi tran/khong hop le).
     */
    public static float applyCappedSkillDamage(ServerLevel sl, ServerPlayer caster, IPikaData data,
                                               LivingEntity target, int castId,
                                               float rawBaseDamage, float maxDamageBudgetPerEntity,
                                               int maxImpactsPerEntity, boolean armorPierce,
                                               boolean consumeMarkLaserBonus) {
        if (caster == null || target == null || !target.isAlive()) return 0.0F;
        if (!MaguSkillManager.isEnemyTarget(caster, target)) return 0.0F;

        float modeMult = (target instanceof Player)
                ? PikaConfig.PVP_DAMAGE_MULTIPLIER.get().floatValue()
                : PikaConfig.PVE_DAMAGE_MULTIPLIER.get().floatValue();
        float globalMult = MaguConfig.DAMAGE_MULTIPLIER.get().floatValue();

        float effectiveRaw = rawBaseDamage * modeMult * globalMult;
        float effectiveBudget = maxDamageBudgetPerEntity * modeMult * globalMult;

        if (consumeMarkLaserBonus && LightMarkManager.consumeLaserBonusIfMarked(caster.getUUID(), target.getUUID(), sl.getGameTime())) {
            effectiveRaw *= (1.0F + PikaConfig.LASER_MARK_BONUS.get().floatValue());
        }

        Map<UUID, HitRecord> perEntity = CAST_LEDGER.computeIfAbsent(castId, k -> new ConcurrentHashMap<>());
        HitRecord rec = perEntity.computeIfAbsent(target.getUUID(), k -> new HitRecord());
        boolean firstHitThisCast = (rec.impactCount == 0);

        if (rec.impactCount >= maxImpactsPerEntity) return 0.0F;
        float remaining = effectiveBudget - rec.accumulatedDamage;
        if (remaining <= 0.05F) return 0.0F;

        float finalDmg = Math.min(effectiveRaw, remaining);
        rec.accumulatedDamage += finalDmg;
        rec.impactCount++;
        rec.lastHitTick = sl.getGameTime();

        if (armorPierce) {
            float pierce = finalDmg * 0.40F;
            float normal = finalDmg - pierce;
            target.invulnerableTime = 0;
            YonkoCombatCore.dealSkillPlayerDamage(sl, caster, target, normal);
            if (target.isAlive() && pierce > 0.1F) {
                target.invulnerableTime = 0;
                target.hurt(sl.damageSources().indirectMagic(caster, caster), pierce);
            }
        } else {
            target.invulnerableTime = 0;
            YonkoCombatCore.dealSkillPlayerDamage(sl, caster, target, finalDmg);
        }

        if (data != null && firstHitThisCast) {
            PhotonEnergyManager.rewardSkillUniqueHit(data, castId);
        }
        return finalDmg;
    }
}
