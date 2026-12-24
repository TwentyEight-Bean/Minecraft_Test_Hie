package com.pikafruit.combat;

import com.magufruit.skill.MaguSkillManager;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.config.PikaConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * He thong Light Mark rieng theo chu so huu (Owner-Isolated Optical Target Designation):
 *  - Toi da 3 muc tieu (configurable), thoi luong 8 giay (160 ticks).
 *  - Luu thu tu khoa (acquisitionOrder), nguon danh dau, va trang thai bonus +15% laser 1 lan.
 *  - Tu dong don muc tieu chet / despawn / khac chieu khong gian va dong bo entityId xuong Client HUD!
 */
public final class LightMarkManager {
    public static final int SRC_KICK = 1;
    public static final int SRC_SOLAR = 2;
    public static final int SRC_MANUAL = 3;

    public static final class MarkEntry {
        public final UUID ownerUuid;
        public final UUID targetUuid;
        public final long createdTick;
        public long expireTick;
        public final int order;
        public final int source;
        public boolean laserBonusUsed = false;

        public MarkEntry(UUID ownerUuid, UUID targetUuid, long createdTick, long expireTick, int order, int source) {
            this.ownerUuid = ownerUuid;
            this.targetUuid = targetUuid;
            this.createdTick = createdTick;
            this.expireTick = expireTick;
            this.order = order;
            this.source = source;
        }
    }

    private static final Map<UUID, List<MarkEntry>> OWNER_MARKS = new ConcurrentHashMap<>();
    private static int orderSeq = 1;

    private LightMarkManager() {}

    public static void clearMarksForOwner(UUID ownerUuid) {
        OWNER_MARKS.remove(ownerUuid);
    }

    public static boolean isMarkedBy(UUID ownerUuid, UUID targetUuid, long nowTick) {
        List<MarkEntry> list = OWNER_MARKS.get(ownerUuid);
        if (list == null) return false;
        for (MarkEntry e : list) {
            if (e.targetUuid.equals(targetUuid) && e.expireTick > nowTick) return true;
        }
        return false;
    }

    public static boolean consumeLaserBonusIfMarked(UUID ownerUuid, UUID targetUuid, long nowTick) {
        List<MarkEntry> list = OWNER_MARKS.get(ownerUuid);
        if (list == null) return false;
        for (MarkEntry e : list) {
            if (e.targetUuid.equals(targetUuid) && e.expireTick > nowTick && !e.laserBonusUsed) {
                e.laserBonusUsed = true;
                return true;
            }
        }
        return false;
    }

    public static boolean applyMark(ServerLevel sl, ServerPlayer owner, LivingEntity target, int source, IPikaData data) {
        if (!MaguSkillManager.isEnemyTarget(owner, target)) return false;
        long now = sl.getGameTime();
        long expire = now + PikaConfig.MARK_DURATION_TICKS.get();
        int maxMarks = Math.min(3, PikaConfig.MARK_MAX_TARGETS.get());

        List<MarkEntry> list = OWNER_MARKS.computeIfAbsent(owner.getUUID(), k -> new ArrayList<>());
        pruneInvalid(sl, owner, list, now);

        // Khong xep chong nhieu dau an tren cung 1 muc tieu — chi lam moi thoi gian!
        for (MarkEntry e : list) {
            if (e.targetUuid.equals(target.getUUID())) {
                e.expireTick = expire;
                syncToData(sl, list, data);
                return true;
            }
        }

        while (list.size() >= maxMarks) {
            list.remove(0);
        }
        list.add(new MarkEntry(owner.getUUID(), target.getUUID(), now, expire, orderSeq++, source));
        syncToData(sl, list, data);
        return true;
    }

    /** Khoa muc tieu thu cong bang Mouse 4 (tam 30b, goc 25 do, co Line of Sight, bao ve thu cung!). */
    public static LivingEntity tryManualLockUnderCrosshair(ServerLevel sl, ServerPlayer owner, IPikaData data) {
        double maxRange = PikaConfig.MARK_RANGE.get();
        double minCos = Math.cos(Math.toRadians(PikaConfig.MARK_FOV_DEGREES.get()));
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();

        AABB scan = owner.getBoundingBox().inflate(maxRange);
        List<LivingEntity> candidates = sl.getEntitiesOfClass(LivingEntity.class, scan,
                e -> MaguSkillManager.isEnemyTarget(owner, e));

        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : candidates) {
            Vec3 center = e.position().add(0, e.getBbHeight() * 0.5, 0);
            Vec3 toE = center.subtract(eye);
            double dist = toE.length();
            if (dist > maxRange || dist < 0.5) continue;
            double cos = toE.scale(1.0 / dist).dot(look);
            if (cos < minCos) continue;
            if (!hasLineOfSight(sl, owner, eye, center)) continue;
            double anglePenalty = (1.0 - cos) * 100.0;
            double score = anglePenalty + dist * 0.15;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }

        if (best != null) {
            applyMark(sl, owner, best, SRC_MANUAL, data);
        }
        return best;
    }

    public static boolean hasLineOfSight(ServerLevel sl, ServerPlayer viewer, Vec3 from, Vec3 to) {
        HitResult hr = sl.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        return hr.getType() == HitResult.Type.MISS || hr.getLocation().distanceToSqr(to) < 1.8;
    }

    /** Lay danh sach muc tieu hop le theo dung thu tu da khoa (cho [C] Photon Execution & [V] Yasakani). */
    public static List<LivingEntity> getValidMarkedTargets(ServerLevel sl, ServerPlayer owner, double maxRange, IPikaData data) {
        List<MarkEntry> list = OWNER_MARKS.get(owner.getUUID());
        List<LivingEntity> out = new ArrayList<>();
        if (list == null || list.isEmpty()) {
            if (data != null) syncToData(sl, out, data);
            return out;
        }
        long now = sl.getGameTime();
        pruneInvalid(sl, owner, list, now);
        list.sort(Comparator.comparingInt(e -> e.order));
        for (MarkEntry me : list) {
            Entity raw = sl.getEntity(me.targetUuid);
            if (raw instanceof LivingEntity le && le.isAlive() && le.distanceTo(owner) <= maxRange
                    && MaguSkillManager.isEnemyTarget(owner, le)) {
                out.add(le);
            }
        }
        if (data != null) syncToData(sl, list, data);
        return out;
    }

    public static List<LivingEntity> consumeMarksForExecution(ServerLevel sl, ServerPlayer owner, double maxRange, IPikaData data) {
        List<LivingEntity> targets = getValidMarkedTargets(sl, owner, maxRange, data);
        if (!targets.isEmpty()) {
            OWNER_MARKS.remove(owner.getUUID());
            if (data != null) {
                data.setMarkCount(0);
                data.setMarkEntityIds(-1, -1, -1);
            }
        }
        return targets;
    }

    public static boolean tickAndPrune(ServerLevel sl, ServerPlayer owner, IPikaData data) {
        List<MarkEntry> list = OWNER_MARKS.get(owner.getUUID());
        int prevCount = data.getMarkCount();
        int prev0 = data.getMarkEntityId0();
        if (list == null || list.isEmpty()) {
            if (prevCount != 0) {
                data.setMarkCount(0);
                data.setMarkEntityIds(-1, -1, -1);
                return true;
            }
            return false;
        }
        pruneInvalid(sl, owner, list, sl.getGameTime());
        syncToData(sl, list, data);
        return data.getMarkCount() != prevCount || data.getMarkEntityId0() != prev0;
    }

    public static void onEntityRemovedOrKilled(UUID victimUuid) {
        for (List<MarkEntry> list : OWNER_MARKS.values()) {
            list.removeIf(e -> e.targetUuid.equals(victimUuid));
        }
    }

    private static void pruneInvalid(ServerLevel sl, ServerPlayer owner, List<MarkEntry> list, long now) {
        double maxRange = PikaConfig.MARK_RANGE.get() + 14.0;
        Iterator<MarkEntry> it = list.iterator();
        while (it.hasNext()) {
            MarkEntry e = it.next();
            if (e.expireTick <= now) { it.remove(); continue; }
            Entity raw = sl.getEntity(e.targetUuid);
            if (!(raw instanceof LivingEntity le) || !le.isAlive() || le.level() != sl
                    || le.distanceTo(owner) > maxRange || !MaguSkillManager.isEnemyTarget(owner, le)) {
                it.remove();
            }
        }
    }

    private static void syncToData(ServerLevel sl, List<?> list, IPikaData data) {
        int[] ids = {-1, -1, -1};
        int count = 0;
        for (Object obj : list) {
            if (count >= 3) break;
            if (obj instanceof MarkEntry me) {
                Entity raw = sl.getEntity(me.targetUuid);
                if (raw instanceof LivingEntity le && le.isAlive()) {
                    ids[count++] = le.getId();
                }
            } else if (obj instanceof LivingEntity le && le.isAlive()) {
                ids[count++] = le.getId();
            }
        }
        data.setMarkCount(count);
        data.setMarkEntityIds(ids[0], ids[1], ids[2]);
    }
}
