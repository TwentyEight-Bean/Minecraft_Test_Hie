package com.pikafruit.combat;

import com.magufruit.skill.MaguSkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Bo do va cham Tia Laser chuan xac (Segment-to-AABB Slab Intersection):
 *  - Khong bao gio dung va cham hat particle.
 *  - Ho tro ro 4 che do BlockMode: BLOCK_OCCLUSION, VISUAL_PIERCE, DAMAGE_PIERCE (toi da 24b, 0 force-load chunk), BLOCK_DESTRUCTION.
 */
public final class PhotonBeamHitResolver {
    public static final int MODE_BLOCK_OCCLUSION = 0;
    public static final int MODE_VISUAL_PIERCE = 1;
    public static final int MODE_DAMAGE_PIERCE = 2;
    public static final int MODE_BLOCK_DESTRUCTION = 3;

    public static final class BeamResult {
        public final Vec3 endPoint;
        public final boolean hitBlock;
        public final BlockPos hitBlockPos;
        public final List<LivingEntity> hitEntities;

        public BeamResult(Vec3 endPoint, boolean hitBlock, BlockPos hitBlockPos, List<LivingEntity> hitEntities) {
            this.endPoint = endPoint;
            this.hitBlock = hitBlock;
            this.hitBlockPos = hitBlockPos;
            this.hitEntities = hitEntities;
        }
    }

    private record HitEntry(LivingEntity entity, double t) {}

    private PhotonBeamHitResolver() {}

    public static BeamResult resolveBeam(ServerLevel sl, ServerPlayer caster,
                                         Vec3 start, Vec3 rawEnd, float beamRadius,
                                         int maxPierceEntities, int blockMode, int maxBlockPierceDepth) {
        Vec3 delta = rawEnd.subtract(start);
        double totalLen = delta.length();
        if (totalLen < 0.05) {
            return new BeamResult(start, false, null, List.of());
        }
        Vec3 dir = delta.scale(1.0 / totalLen);

        // 1) Kiem tra WorldBorder & Chunk da load (KHONG force-load!)
        Vec3 clampedEnd = rawEnd;
        double safeLen = totalLen;
        int checkSteps = Math.max(1, (int) Math.ceil(totalLen / 4.0));
        for (int i = 1; i <= checkSteps; i++) {
            double d = (totalLen * i) / checkSteps;
            Vec3 p = start.add(dir.scale(d));
            BlockPos bp = BlockPos.containing(p.x, p.y, p.z);
            if (!sl.getWorldBorder().isWithinBounds(p.x, p.z) || !sl.hasChunkAt(bp)) {
                safeLen = Math.max(0.5, (totalLen * (i - 1)) / checkSteps);
                clampedEnd = start.add(dir.scale(safeLen));
                break;
            }
        }

        // 2) Ap dung BlockMode ro rang
        BlockHitResult bhr = sl.clip(new ClipContext(start, clampedEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        boolean hitBlock = (bhr.getType() == HitResult.Type.BLOCK);
        BlockPos hitBlockPos = hitBlock ? bhr.getBlockPos() : null;
        Vec3 damageEnd = clampedEnd;
        Vec3 visualEnd = clampedEnd;

        if (hitBlock) {
            Vec3 blockPt = bhr.getLocation();
            if (blockMode == MODE_BLOCK_OCCLUSION || blockMode == MODE_BLOCK_DESTRUCTION) {
                damageEnd = blockPt;
                visualEnd = blockPt;
            } else if (blockMode == MODE_VISUAL_PIERCE) {
                damageEnd = blockPt;
                visualEnd = clampedEnd;
            } else if (blockMode == MODE_DAMAGE_PIERCE) {
                double distToBlock = blockPt.distanceTo(start);
                double piercedMaxLen = Math.min(safeLen, distToBlock + Math.max(0, maxBlockPierceDepth));
                damageEnd = start.add(dir.scale(piercedMaxLen));
                visualEnd = damageEnd;
            }
        }

        // 3) Broad-phase AABB -> Segment-to-AABB slab intersection -> Sort theo t -> Ap dung maxPierceEntities
        AABB broad = new AABB(start, damageEnd).inflate(beamRadius + 1.5);
        List<LivingEntity> candidates = sl.getEntitiesOfClass(LivingEntity.class, broad,
                e -> MaguSkillManager.isEnemyTarget(caster, e));

        List<HitEntry> hits = new ArrayList<>();
        double segLen = Math.max(0.05, start.distanceTo(damageEnd));
        for (LivingEntity e : candidates) {
            AABB inflated = e.getBoundingBox().inflate(beamRadius);
            if (inflated.contains(start)) {
                hits.add(new HitEntry(e, 0.0));
                continue;
            }
            Optional<Vec3> clip = inflated.clip(start, damageEnd);
            if (clip.isPresent()) {
                double t = clip.get().distanceTo(start) / segLen;
                hits.add(new HitEntry(e, t));
            }
        }
        hits.sort(Comparator.comparingDouble(HitEntry::t));

        List<LivingEntity> ordered = new ArrayList<>();
        int cap = Math.max(1, maxPierceEntities);
        for (HitEntry h : hits) {
            if (ordered.size() >= cap) break;
            ordered.add(h.entity());
        }

        return new BeamResult(visualEnd, hitBlock, hitBlockPos, ordered);
    }
}
