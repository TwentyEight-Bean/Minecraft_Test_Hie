package com.hiefruit.skill;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quan ly cau bang tam thoi tren mat nuoc (Ice Age Walker & Glacial Glide) — tu dong tan ve nuoc goc, khong gay hong bien!
 */
public final class TemporaryIceManager {
    private static final Map<BlockPos, TempIceRecord> RECORDS = new ConcurrentHashMap<>();

    private record TempIceRecord(ServerLevel level, BlockState original, long expireTick) {}

    private TemporaryIceManager() {}

    public static void placeTempIce(ServerLevel sl, BlockPos pos, BlockState iceState, int durationTicks) {
        BlockPos imm = pos.immutable();
        TempIceRecord existing = RECORDS.get(imm);
        long expire = sl.getGameTime() + durationTicks;
        if (existing != null) {
            RECORDS.put(imm, new TempIceRecord(sl, existing.original(), Math.max(existing.expireTick(), expire)));
            return;
        }
        BlockState orig = sl.getBlockState(imm);
        if (orig.is(Blocks.WATER) || orig.isAir()) {
            RECORDS.put(imm, new TempIceRecord(sl, orig, expire));
            sl.setBlock(imm, iceState, 2);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel sl)) return;
        if (sl.getGameTime() % 10 != 0 || RECORDS.isEmpty()) return;

        long now = sl.getGameTime();
        Iterator<Map.Entry<BlockPos, TempIceRecord>> it = RECORDS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, TempIceRecord> entry = it.next();
            TempIceRecord rec = entry.getValue();
            if (rec.level() == sl && now >= rec.expireTick()) {
                BlockPos p = entry.getKey();
                BlockState cur = sl.getBlockState(p);
                if (cur.is(Blocks.PACKED_ICE) || cur.is(Blocks.BLUE_ICE) || cur.is(Blocks.ICE) || cur.is(Blocks.FROSTED_ICE)) {
                    sl.setBlock(p, rec.original(), 2);
                }
                it.remove();
            }
        }
    }
}
