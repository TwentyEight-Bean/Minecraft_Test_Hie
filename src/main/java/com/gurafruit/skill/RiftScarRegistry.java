package com.gurafruit.skill;

import com.gurafruit.network.GuraEffectS2C;
import com.magufruit.network.MaguNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vet Seo Khong Gian Den (Persistent Rift Scars) cho Trai Gura Gura:
 *  - Khi SpatialFractureEntity het han tu nhien (sau 3-4s) ma chua bi [X] kich no, no de lai 1 vet seo den nho
 *    tai dung toa do do trong 45 giay (900 ticks) de bao hieu khong gian da bi ran vo.
 *  - Khi [X] Resonance Rupture kich no: no tat ca vet seo den trong pham vi 36 block, gay dame + phuc hoi khong gian!
 *  - Khi [R] Shima Yurashi kich hoat: yeu cau >= 3 vet seo den (hoac neo dang song) trong 48 block,
 *    kich no toan bo vet seo den de tang cuong chan dong.
 */
public final class RiftScarRegistry {
    public static final int SCAR_LIFETIME_TICKS = 900; // 45 seconds
    public static final int MAX_SCARS_PER_OWNER = 12;
    public static final int ULTIMATE_REQUIRED_SCARS = 3;

    public static final class RiftScar {
        public final int id;
        public final UUID ownerUuid;
        public final ServerLevel level;
        public final Vec3 pos;
        public final float size;
        public final long expireTick;

        public RiftScar(int id, UUID ownerUuid, ServerLevel level, Vec3 pos, float size, long expireTick) {
            this.id = id;
            this.ownerUuid = ownerUuid;
            this.level = level;
            this.pos = pos;
            this.size = size;
            this.expireTick = expireTick;
        }
    }

    private static final Map<UUID, List<RiftScar>> SCARS_BY_OWNER = new ConcurrentHashMap<>();
    private static int nextId = 5000;

    private RiftScarRegistry() {}

    public static void recordScar(ServerPlayer owner, ServerLevel sl, Vec3 pos, float size) {
        if (owner == null || sl == null || pos == null) return;
        long now = sl.getGameTime();
        List<RiftScar> list = SCARS_BY_OWNER.computeIfAbsent(owner.getUUID(), k -> new ArrayList<>());
        pruneExpired(list, now);
        while (list.size() >= MAX_SCARS_PER_OWNER) {
            list.remove(0);
        }
        int id = nextId++;
        float s = Math.max(0.9F, Math.min(2.6F, size * 0.42F));
        RiftScar scar = new RiftScar(id, owner.getUUID(), sl, pos, s, now + SCAR_LIFETIME_TICKS);
        list.add(scar);

        MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_RESONANCE_LINK,
                pos.x, pos.y, pos.z, pos.x, pos.y, pos.z, s, SCAR_LIFETIME_TICKS, (float) id), sl, pos, 112.0);
    }

    public static int countScarsNear(ServerLevel sl, UUID ownerUuid, Vec3 center, double radius) {
        List<RiftScar> list = SCARS_BY_OWNER.get(ownerUuid);
        if (list == null || list.isEmpty()) return 0;
        pruneExpired(list, sl.getGameTime());
        double r2 = radius * radius;
        int n = 0;
        for (RiftScar s : list) {
            if (s.level == sl && s.pos.distanceToSqr(center) <= r2) n++;
        }
        return n;
    }

    public static int detonateScarsNear(ServerLevel sl, ServerPlayer caster, Vec3 center, double radius,
                                         float dmgPerScar, boolean restoreSpace) {
        List<RiftScar> list = SCARS_BY_OWNER.get(caster.getUUID());
        if (list == null || list.isEmpty()) return 0;
        long now = sl.getGameTime();
        pruneExpired(list, now);

        double r2 = radius * radius;
        List<RiftScar> triggered = new ArrayList<>();
        Iterator<RiftScar> it = list.iterator();
        while (it.hasNext()) {
            RiftScar s = it.next();
            if (s.level == sl && s.pos.distanceToSqr(center) <= r2) {
                triggered.add(s);
                it.remove();
            }
        }
        if (triggered.isEmpty()) return 0;

        for (RiftScar s : triggered) {
            Vec3 p = s.pos;
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_RESONANCE_LINK,
                    p.x, p.y, p.z, center.x, center.y, center.z, s.size, -1, (float) s.id), sl, p, 128.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_VORONOI_SHATTER,
                    p.x, p.y, p.z, s.size * 2.1F, 22), sl, p, 128.0);
            MaguNetwork.sendNear(new GuraEffectS2C(GuraEffectS2C.FX_QUAKE_RING,
                    p.x, p.y, p.z, s.size * 2.8F, 14), sl, p, 96.0);

            AABB box = new AABB(p, p).inflate(4.5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> GuraSkillManager.isEnemyTarget(caster, en))) {
                GuraSkillManager.applyGuraDamage(sl, caster, e, dmgPerScar, true, false);
                Vec3 push = e.position().subtract(p);
                if (push.lengthSqr() < 0.04) push = new Vec3(0.3, 0, 0.3);
                e.setDeltaMovement(push.normalize().scale(1.15).add(0, 0.55, 0));
                e.hurtMarked = true;
            }
            if (restoreSpace) {
                sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 10, 0.6, 0.6, 0.6, 0.06);
            }
        }
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8F, 0.65F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.9F, 0.55F);
        return triggered.size();
    }

    public static void clearOwner(UUID ownerUuid) {
        SCARS_BY_OWNER.remove(ownerUuid);
    }

    private static void pruneExpired(List<RiftScar> list, long now) {
        Iterator<RiftScar> it = list.iterator();
        while (it.hasNext()) {
            RiftScar s = it.next();
            if (s.level == null || s.level.getGameTime() >= s.expireTick) {
                it.remove();
            }
        }
    }
}
