package com.pikafruit.movement;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dich vu dich chuyen & luot an toan dung chung cho moi chieu cua Pika:
 *  - Kiem tra WorldBorder, chunk da load (KHONG force-load), full player AABB noCollision & khoang cach hop le.
 *  - Quet theo buoc <= 0.25 block cho Photon Glide & Light Speed Kick (khong xuyen tuong!).
 */
public final class SafeTeleportService {
    private SafeTeleportService() {}

    public static boolean isPositionSafe(ServerLevel sl, ServerPlayer player, Vec3 feetPos, boolean allowLava) {
        if (!sl.getWorldBorder().isWithinBounds(feetPos.x, feetPos.z)) return false;
        BlockPos bp = BlockPos.containing(feetPos.x, feetPos.y, feetPos.z);
        if (bp.getY() < sl.getMinBuildHeight() + 1 || bp.getY() > sl.getMaxBuildHeight() - 3) return false;
        if (!sl.hasChunkAt(bp)) return false;

        AABB box = player.getDimensions(player.getPose()).makeBoundingBox(feetPos.x, feetPos.y, feetPos.z).deflate(0.04);
        if (!sl.noCollision(player, box)) return false;
        if (!allowLava && sl.containsAnyLiquid(box) && sl.getFluidState(bp).is(net.minecraft.tags.FluidTags.LAVA)) {
            return false;
        }
        return true;
    }

    /** Quet doan thang tu start -> target theo buoc 0.25 block, tra ve diem an toan xa nhat (hoac null neu bi chan ngay). */
    public static Vec3 findFurthestSafeAlongSegment(ServerLevel sl, ServerPlayer player, Vec3 start, Vec3 target, double maxDist) {
        Vec3 delta = target.subtract(start);
        double dist = delta.length();
        if (dist < 0.05) return null;
        double clamped = Math.min(dist, maxDist);
        Vec3 dir = delta.scale(1.0 / dist);

        int steps = Math.max(1, (int) Math.ceil(clamped / 0.25));
        Vec3 best = null;
        for (int i = 1; i <= steps; i++) {
            double d = (clamped * i) / steps;
            Vec3 cand = start.add(dir.scale(d));
            if (isPositionSafe(sl, player, cand, false)) {
                best = cand;
            } else {
                // Thu nhich len 0.65b de vuot bac thang / co / tuyet thap
                Vec3 stepUp = cand.add(0, 0.65, 0);
                if (isPositionSafe(sl, player, stepUp, false)) {
                    best = stepUp;
                } else {
                    break;
                }
            }
        }
        return best;
    }

    /** Tim diem dung an toan sat canh muc tieu (cho Light Speed Kick & Photon Execution — khong tele vao trong hitbox!). */
    public static Vec3 findSafeStrikePosNear(ServerLevel sl, ServerPlayer player, LivingEntity target, double desiredDist) {
        Vec3 tPos = target.position();
        Vec3 fromDir = player.position().subtract(tPos);
        Vec3 horiz = new Vec3(fromDir.x, 0, fromDir.z);
        if (horiz.lengthSqr() < 1e-4) {
            Vec3 l = player.getLookAngle();
            horiz = new Vec3(-l.x, 0, -l.z);
            if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(1, 0, 0);
        }
        horiz = horiz.normalize();

        double[] angles = {0.0, Math.PI, Math.PI * 0.5, -Math.PI * 0.5, Math.PI * 0.25, -Math.PI * 0.25, Math.PI * 0.75, -Math.PI * 0.75};
        double[] yOffsets = {0.0, 0.5, 1.0, -0.5};
        for (double a : angles) {
            double cos = Math.cos(a), sin = Math.sin(a);
            double rx = horiz.x * cos - horiz.z * sin;
            double rz = horiz.x * sin + horiz.z * cos;
            for (double dy : yOffsets) {
                Vec3 cand = new Vec3(tPos.x + rx * desiredDist, tPos.y + dy, tPos.z + rz * desiredDist);
                if (isPositionSafe(sl, player, cand, false)) return cand;
            }
        }
        return null;
    }

    /** Tim diem lo lung tren khong an toan phia tren 1 toa do (cho Tenrai Ascension & Photon Execution Finisher!). */
    public static Vec3 findSafeAerialPosAbove(ServerLevel sl, ServerPlayer player, Vec3 center, double minHeight, double preferredHeight) {
        for (double h = preferredHeight; h >= minHeight; h -= 1.0) {
            Vec3 cand = new Vec3(center.x, center.y + h, center.z);
            if (isPositionSafe(sl, player, cand, true)) return cand;
        }
        for (double h = minHeight - 1.0; h >= 3.0; h -= 1.0) {
            Vec3 cand = new Vec3(center.x, center.y + h, center.z);
            if (isPositionSafe(sl, player, cand, true)) return cand;
        }
        return null;
    }

    public static boolean teleportSafely(ServerLevel sl, ServerPlayer player, Vec3 dest, boolean allowLava) {
        if (dest == null || !isPositionSafe(sl, player, dest, allowLava)) return false;
        player.fallDistance = 0.0F;
        player.teleportTo(sl, dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        return true;
    }
}
