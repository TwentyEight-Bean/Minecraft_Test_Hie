package com.hiefruit.skill;

import com.magufruit.config.MaguConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * He thong dong bang dia hinh & don co/hoa cho Hie Hie no Mi:
 *  - Luon don sach 100% co, hoa, duong xi, tuyet mong de VFX bam mat dat sach dep.
 *  - Bao ve tuyet doi Bedrock, Portal, Command Block va TileEntities (ruong, lo nung) theo Config.
 */
public final class GlacialTerrainFreezer {
    private GlacialTerrainFreezer() {}

    public static boolean isSoftFoliage(BlockState st) {
        if (st.isAir()) return false;
        return st.is(BlockTags.FLOWERS)
                || st.is(BlockTags.SMALL_FLOWERS)
                || st.is(BlockTags.TALL_FLOWERS)
                || st.is(BlockTags.REPLACEABLE_BY_TREES)
                || st.is(BlockTags.SAPLINGS)
                || st.is(BlockTags.CROPS)
                || st.getBlock() instanceof TallGrassBlock
                || st.getBlock() instanceof DoublePlantBlock
                || st.is(Blocks.GRASS)
                || st.is(Blocks.TALL_GRASS)
                || st.is(Blocks.FERN)
                || st.is(Blocks.LARGE_FERN)
                || st.is(Blocks.DEAD_BUSH)
                || st.is(Blocks.VINE)
                || st.is(Blocks.GLOW_LICHEN)
                || st.is(Blocks.SNOW)
                || st.is(Blocks.FIRE);
    }

    public static boolean isProtectedBlock(ServerLevel sl, BlockPos pos, BlockState st) {
        if (st.is(Blocks.BEDROCK) || st.is(Blocks.BARRIER) || st.is(Blocks.END_PORTAL)
                || st.is(Blocks.END_PORTAL_FRAME) || st.is(Blocks.NETHER_PORTAL)
                || st.is(Blocks.COMMAND_BLOCK) || st.is(Blocks.CHAIN_COMMAND_BLOCK)
                || st.is(Blocks.REPEATING_COMMAND_BLOCK) || st.is(Blocks.REINFORCED_DEEPSLATE)) {
            return true;
        }
        return MaguConfig.PROTECT_TILE_ENTITIES.get() && sl.getBlockEntity(pos) != null;
    }

    public static void clearFoliageInRadius(ServerLevel sl, Vec3 center, double radius) {
        int r = Mth.ceil(radius);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int dy = -2; dy <= 4; dy++) {
                    mp.set(cx + dx, cy + dy, cz + dz);
                    BlockState st = sl.getBlockState(mp);
                    if (isSoftFoliage(st) && !isProtectedBlock(sl, mp, st)) {
                        sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /**
     * Dong bang mat dat / nuoc thanh vung bang gia (Blue Ice, Packed Ice, Snow Block) trong ban kinh radius.
     */
    public static void freezeArea(ServerLevel sl, Vec3 center, double radius, boolean permanentIceAge) {
        clearFoliageInRadius(sl, center, radius + 2.5);
        if (!MaguConfig.isMapDestructionEnabled()) return;

        double effR = Mth.clamp(radius * MaguConfig.getEffectiveDestructionMultiplier(), 3.0, 32.0);
        int rInt = Mth.ceil(effR + 1.0);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);
        RandomSource rand = sl.random;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double ang = Math.atan2(dz, dx);
                // Ria bat doi xung nhu tinh the bang lan tu nhien (KHONG hinh tron deu!)
                double jagged = 1.0 + 0.14 * Math.sin(ang * 5.0 + cx * 0.15) + 0.08 * Math.cos(ang * 9.0);
                double norm = dist / (effR * jagged);
                if (norm > 1.0) continue;

                BlockPos top = findSurfaceForFreeze(sl, cx + dx, cy, cz + dz);
                if (top == null) continue;

                // Don la & co phia tren
                for (int up = 1; up <= 4; up++) {
                    mp.set(top.getX(), top.getY() + up, top.getZ());
                    BlockState ast = sl.getBlockState(mp);
                    if (isSoftFoliage(ast)) {
                        sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
                    }
                }

                BlockState st = sl.getBlockState(top);
                if (isProtectedBlock(sl, top, st)) continue;

                if (st.getFluidState().is(FluidTags.WATER)) {
                    BlockState ice = (norm < 0.45 && rand.nextFloat() < 0.65F)
                            ? Blocks.BLUE_ICE.defaultBlockState()
                            : Blocks.PACKED_ICE.defaultBlockState();
                    if (permanentIceAge) {
                        sl.setBlock(top, ice, 2);
                    } else {
                        TemporaryIceManager.placeTempIce(sl, top, ice, 140);
                    }
                } else if (st.blocksMotion()) {
                    float roll = rand.nextFloat();
                    BlockState mat;
                    if (norm < 0.35) {
                        mat = roll < 0.55F ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                    } else if (norm < 0.72) {
                        mat = roll < 0.50F ? Blocks.PACKED_ICE.defaultBlockState()
                                : (roll < 0.80F ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.BLUE_ICE.defaultBlockState());
                    } else {
                        if (roll > 0.68F) continue;
                        mat = roll < 0.40F ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                    }
                    sl.setBlock(top, mat, 2);
                }
            }
        }
    }


    /**
     * DAO HO BANG HINH NON LOM XUONG NHU MUI KHOAN CHO ULTIMATE [R] ICE AGE DRILL FINISHER:
     *  - Phuong trinh hinh non xoan oc: d(r) = maxDepth * (1 - r/R)^1.22 + ranh xoan mui khoan!
     *  - Lat long ho bang BLUE_ICE (mui sau nhat), PACKED_ICE (vach giua), ICE / SNOW_BLOCK (mieng ho) + vanh mieng ho +1..2b!
     *  - Thu thap cac BlockState dia hinh that bi dao len & HAT TUNG 42 KHOI BLOCK BAY VUT LEN TROI (giong trai Mochi)!
     */
    public static void carveDrillCrater(ServerLevel sl, Vec3 center, double radius, double maxDepth) {
        clearFoliageInRadius(sl, center, radius + 4.5);

        // Luon hat tung khoi block bang & dia hinh len troi de giu do man nhan ngay ca khi tat pha map!
        java.util.List<BlockState> sampledBlocks = new java.util.ArrayList<>();
        RandomSource rand = sl.random;
        int cx = Mth.floor(center.x);
        int baseY = Mth.floor(center.y) - 1;
        int cz = Mth.floor(center.z);

        if (MaguConfig.isMapDestructionEnabled()) {
            double scale = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.45, 1.45);
            double effR = Mth.clamp(radius * scale, 9.0, 24.0);
            double effD = Mth.clamp(maxDepth * scale, 6.0, 17.0);
            int outerInt = Mth.ceil(effR * 1.14) + 1;
            int minWorldY = sl.getMinBuildHeight() + 5;
            BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

            for (int dx = -outerInt; dx <= outerInt; dx++) {
                for (int dz = -outerInt; dz <= outerInt; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    double ang = Math.atan2(dz, dx);
                    double rLocal = effR * (1.0 + 0.06 * Math.sin(ang * 6.0 + cx * 0.1));
                    double norm = dist / rLocal;
                    if (norm > 1.14) continue;

                    int wx = cx + dx, wz = cz + dz;

                    if (norm <= 1.0) {
                        // Do sau hinh non mui khoan (sau nhon o tam, thoai len mep + ranh xoan 4 khia!)
                        double cone = Math.pow(Math.max(0.0, 1.0 - norm), 1.18);
                        double spiralFlute = 0.65 * Math.sin(ang * 4.0 + dist * 0.62);
                        int depth = Math.max(1, (int) Math.round(effD * cone + spiralFlute));
                        int floorY = Math.max(minWorldY, baseY - depth);

                        // Don block phia tren & luu mau BlockState de nem bay len troi
                        for (int y = baseY + 14; y > floorY; y--) {
                            mp.set(wx, y, wz);
                            BlockState st = sl.getBlockState(mp);
                            if (!st.isAir() && !isProtectedBlock(sl, mp, st)) {
                                if (y == baseY && st.blocksMotion() && sampledBlocks.size() < 48 && rand.nextFloat() < 0.25F) {
                                    sampledBlocks.add(st);
                                }
                                sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
                            }
                        }

                        // Lat vach & mui long ho bang bang pha le (Blue Ice o tam -> Packed Ice -> Snow/Ice o vanh)
                        for (int layer = 0; layer <= 1; layer++) {
                            int y = floorY - layer;
                            if (y < minWorldY) break;
                            mp.set(wx, y, wz);
                            BlockState st = sl.getBlockState(mp);
                            if (!isProtectedBlock(sl, mp, st)) {
                                BlockState mat;
                                if (norm < 0.34) {
                                    mat = Blocks.BLUE_ICE.defaultBlockState();
                                } else if (norm < 0.72) {
                                    mat = rand.nextFloat() < 0.65F ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.BLUE_ICE.defaultBlockState();
                                } else {
                                    mat = rand.nextFloat() < 0.45F ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
                                }
                                sl.setBlock(mp, mat, 2);
                            }
                        }
                    } else {
                        // Vanh mieng ho nang nhe +1..2 block bang lom chom
                        BlockPos top = findSurfaceForFreeze(sl, wx, baseY + 3, wz);
                        if (top == null) continue;
                        double rimF = 1.0 - ((norm - 1.0) / 0.14);
                        int rimH = (rimF > 0.42 && rand.nextFloat() < 0.72F) ? (rimF > 0.75 ? 2 : 1) : 0;
                        for (int h = 1; h <= rimH; h++) {
                            mp.set(wx, top.getY() + h, wz);
                            BlockState cur = sl.getBlockState(mp);
                            if (!isProtectedBlock(sl, mp, cur)) {
                                BlockState rm = rand.nextFloat() < 0.55F ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.BLUE_ICE.defaultBlockState();
                                sl.setBlock(mp, rm, 2);
                            }
                        }
                    }
                }
            }
        }

        // HAT TUNG 42 KHOI BLOCK THAT (DAT, DA, BLUE ICE, PACKED ICE) BAY VUT LEN TROI NHU TRAI MOCHI!
        int totalBlocks = 42;
        for (int i = 0; i < totalBlocks; i++) {
            double a = (Math.PI * 2.0 * i) / totalBlocks + (rand.nextDouble() - 0.5) * 0.25;
            double r = 1.8 + rand.nextDouble() * (radius * 0.78);
            double hSpd = 0.28 + rand.nextDouble() * 0.62;
            double vy = 0.92 + rand.nextDouble() * 0.88; // Bay cuc cao len bau troi!
            BlockState chosen;
            if (i % 3 == 0) chosen = Blocks.BLUE_ICE.defaultBlockState();
            else if (i % 3 == 1) chosen = Blocks.PACKED_ICE.defaultBlockState();
            else if (!sampledBlocks.isEmpty()) chosen = sampledBlocks.get(i % sampledBlocks.size());
            else chosen = Blocks.SNOW_BLOCK.defaultBlockState();

            Vec3 sp = new Vec3(center.x + Math.cos(a) * r, center.y + 0.6, center.z + Math.sin(a) * r);
            Vec3 vel = new Vec3(Math.cos(a) * hSpd, vy, Math.sin(a) * hSpd);
            com.hiefruit.entity.HieIceDebrisEntity.spawnBlock(sl, sp, vel, chosen, 0.78F + rand.nextFloat() * 0.48F, 62 + rand.nextInt(24));
        }
    }

    public static BlockPos findSurfaceForFreeze(ServerLevel sl, int x, int approxY, int z) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int y = approxY + 6; y >= approxY - 8; y--) {
            mp.set(x, y, z);
            BlockState st = sl.getBlockState(mp);
            if ((st.blocksMotion() || st.getFluidState().is(FluidTags.WATER))
                    && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS)) {
                BlockState ab = sl.getBlockState(mp.above());
                if (!ab.blocksMotion() || ab.is(BlockTags.LEAVES)) {
                    return mp.immutable();
                }
            }
        }
        return null;
    }
}
