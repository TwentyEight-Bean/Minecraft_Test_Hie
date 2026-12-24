package com.pikafruit.skill;

import com.magufruit.skill.MaguSkillManager;
import com.pikafruit.capability.IPikaData;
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
 * He thong Light Mark rieng theo chu so huu:
 *  - Khoa thu cong [Mouse 4] (tam ngam 48b), hoac tu dong danh dau khi trung [Z] Laser Finger / [X] / [G] / [R] Light Clones!
 *  - BAT KE KHOANG CACH trong cung chieu khong gian (mien entity con song & chunk da load):
 *    [X] va [C] se dich chuyen thang toi ke dich bi danh dau de combo!
 */
public final class PikaLightMarkManager {
    private static final int MARK_DURATION_TICKS = 240; // 12 seconds
    private static final double MANUAL_LOCK_RANGE = 48.0;

    private static final class Entry {
        final UUID targetUuid;
        long expireTick;
        final int order;
        Entry(UUID targetUuid, long expireTick, int order) {
            this.targetUuid = targetUuid; this.expireTick = expireTick; this.order = order;
        }
    }

    private static final Map<UUID, List<Entry>> MARKS = new ConcurrentHashMap<>();
    private static int seq = 1;

    private PikaLightMarkManager() {}

    public static void clearForOwner(UUID ownerUuid) { MARKS.remove(ownerUuid); }

    public static void onEntityRemoved(UUID victimUuid) {
        for (List<Entry> list : MARKS.values()) list.removeIf(e -> e.targetUuid.equals(victimUuid));
    }

    public static boolean applyMark(ServerLevel sl, ServerPlayer owner, LivingEntity target, IPikaData data) {
        if (!MaguSkillManager.isEnemyTarget(owner, target)) return false;
        long now = sl.getGameTime();
        List<Entry> list = MARKS.computeIfAbsent(owner.getUUID(), k -> new ArrayList<>());
        prune(sl, owner, list, now);
        for (Entry e : list) {
            if (e.targetUuid.equals(target.getUUID())) {
                e.expireTick = now + MARK_DURATION_TICKS;
                sync(sl, list, data);
                return true;
            }
        }
        while (list.size() >= 3) list.remove(0);
        list.add(new Entry(target.getUUID(), now + MARK_DURATION_TICKS, seq++));
        sync(sl, list, data);
        return true;
    }

    public static LivingEntity tryManualLock(ServerLevel sl, ServerPlayer owner, IPikaData data) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        double minCos = Math.cos(Math.toRadians(28.0));
        AABB box = owner.getBoundingBox().inflate(MANUAL_LOCK_RANGE);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> MaguSkillManager.isEnemyTarget(owner, en))) {
            Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
            Vec3 d = c.subtract(eye);
            double dist = d.length();
            if (dist < 0.5 || dist > MANUAL_LOCK_RANGE) continue;
            double cos = d.scale(1.0 / dist).dot(look);
            if (cos < minCos) continue;
            HitResult hr = sl.clip(new ClipContext(eye, c, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (hr.getType() != HitResult.Type.MISS && hr.getLocation().distanceToSqr(c) > 2.2) continue;
            double score = (1.0 - cos) * 100.0 + dist * 0.12;
            if (score < bestScore) { bestScore = score; best = e; }
        }
        if (best != null) applyMark(sl, owner, best, data);
        return best;
    }

    /** Lay muc tieu bi danh dau gan nhat (BAT KE KHOANG CACH trong cung chieu khong gian) cho Chieu 2 [X]! */
    public static LivingEntity getLatestMarkedTarget(ServerLevel sl, ServerPlayer owner, IPikaData data) {
        List<Entry> list = MARKS.get(owner.getUUID());
        if (list == null || list.isEmpty()) return null;
        prune(sl, owner, list, sl.getGameTime());
        sync(sl, list, data);
        if (list.isEmpty()) return null;
        Entry latest = list.stream().max(Comparator.comparingInt(e -> e.order)).orElse(null);
        if (latest == null) return null;
        Entity raw = sl.getEntity(latest.targetUuid);
        return (raw instanceof LivingEntity le && le.isAlive() && MaguSkillManager.isEnemyTarget(owner, le)) ? le : null;
    }

    /** Lay danh sach 1..3 muc tieu dang bi danh dau trong pham vi (KHONG xoa An — cho [C] De Hold 5 Guong!). */
    public static List<LivingEntity> getOrderedMarksInRange(ServerLevel sl, ServerPlayer owner, double maxRange, IPikaData data) {
        List<Entry> list = MARKS.get(owner.getUUID());
        List<LivingEntity> out = new ArrayList<>();
        if (list == null || list.isEmpty()) return out;
        prune(sl, owner, list, sl.getGameTime());
        sync(sl, list, data);
        list.sort(Comparator.comparingInt(e -> e.order));
        for (Entry e : list) {
            Entity raw = sl.getEntity(e.targetUuid);
            if (raw instanceof LivingEntity le && le.isAlive() && le.level() == sl
                    && le.distanceTo(owner) <= maxRange && MaguSkillManager.isEnemyTarget(owner, le)) {
                out.add(le);
            }
        }
        return out;
    }

    /** Tieu thu danh sach 1..3 muc tieu da danh dau (BAT KE KHOANG CACH) cho Chieu 3 [C]! */
    public static List<LivingEntity> consumeOrderedMarks(ServerLevel sl, ServerPlayer owner, IPikaData data) {
        List<Entry> list = MARKS.get(owner.getUUID());
        List<LivingEntity> out = new ArrayList<>();
        if (list == null || list.isEmpty()) return out;
        prune(sl, owner, list, sl.getGameTime());
        list.sort(Comparator.comparingInt(e -> e.order));
        for (Entry e : list) {
            Entity raw = sl.getEntity(e.targetUuid);
            if (raw instanceof LivingEntity le && le.isAlive() && le.level() == sl
                    && MaguSkillManager.isEnemyTarget(owner, le)) {
                out.add(le);
            }
        }
        if (!out.isEmpty()) {
            MARKS.remove(owner.getUUID());
            data.setMarkCount(0);
            data.setMarkEntityIds(-1, -1, -1);
        }
        return out;
    }

    public static boolean tickAndPrune(ServerLevel sl, ServerPlayer owner, IPikaData data) {
        List<Entry> list = MARKS.get(owner.getUUID());
        int prevC = data.getMarkCount();
        int prev0 = data.getMarkEntityId0();
        if (list == null || list.isEmpty()) {
            if (prevC != 0) { data.setMarkCount(0); data.setMarkEntityIds(-1, -1, -1); return true; }
            return false;
        }
        prune(sl, owner, list, sl.getGameTime());
        sync(sl, list, data);
        return data.getMarkCount() != prevC || data.getMarkEntityId0() != prev0;
    }

    private static void prune(ServerLevel sl, ServerPlayer owner, List<Entry> list, long now) {
        Iterator<Entry> it = list.iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (e.expireTick <= now) { it.remove(); continue; }
            Entity raw = sl.getEntity(e.targetUuid);
            // KHONG gioi han khoang cach -> hoat dong bat ke khoang cach trong cung chieu khong gian!
            if (!(raw instanceof LivingEntity le) || !le.isAlive() || le.level() != sl
                    || !MaguSkillManager.isEnemyTarget(owner, le)) {
                it.remove();
            }
        }
    }

    private static void sync(ServerLevel sl, List<Entry> list, IPikaData data) {
        int[] ids = {-1, -1, -1};
        int c = 0;
        for (Entry e : list) {
            if (c >= 3) break;
            Entity raw = sl.getEntity(e.targetUuid);
            if (raw instanceof LivingEntity le && le.isAlive()) ids[c++] = le.getId();
        }
        data.setMarkCount(c);
        data.setMarkEntityIds(ids[0], ids[1], ids[2]);
    }
}
