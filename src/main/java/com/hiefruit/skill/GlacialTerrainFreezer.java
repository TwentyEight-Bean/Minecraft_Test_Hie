package com.hiefruit.skill;

import com.hiefruit.config.HieConfig;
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
        return HieConfig.PROTECT_TILE_ENTITIES.get() && sl.getBlockEntity(pos) != null;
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
        if (!HieConfig.isTerrainFreezeEnabled()) return;

        double effR = Mth.clamp(radius * HieConfig.getTerrainScale(), 3.0, 32.0);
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
