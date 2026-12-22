package com.hiefruit.skill;

import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quan ly cau bang tam thoi tren mat nuoc (v3.2):
 *  - Sua triet de loi dung yen 1 cho bi tan bang rot xuong nuoc:
 *     1) placeOrRefreshTempIce() luon gia han expireTick neu block da la bang tam.
 *     2) Bao ve kep trong onLevelTick: khong bao gio lam tan bang tam khi co nguoi so huu Hie Hie dung trong 3.4 block!
 */
public final class TemporaryIceManager {
    private static final Map<BlockPos, TempIceRecord> RECORDS = new ConcurrentHashMap<>();

    private record TempIceRecord(ServerLevel level, BlockState original, long expireTick) {}

    private TemporaryIceManager() {}

    public static void placeOrRefreshTempIce(ServerLevel sl, BlockPos pos, BlockState iceState, int durationTicks) {
        BlockPos imm = pos.immutable();
        long expire = sl.getGameTime() + durationTicks;
        TempIceRecord existing = RECORDS.get(imm);
        if (existing != null && existing.level() == sl) {
            RECORDS.put(imm, new TempIceRecord(sl, existing.original(), Math.max(existing.expireTick(), expire)));
            return;
        }
        BlockState orig = sl.getBlockState(imm);
        // CHI dong bang nuoc that (FluidTags.WATER) — KHONG BAO GIO tao cau bang tren can/khong khi!
        if (orig.getFluidState().is(FluidTags.WATER)) {
            RECORDS.put(imm, new TempIceRecord(sl, orig, expire));
            sl.setBlock(imm, iceState, 2);
        }
    }

    public static void placeTempIce(ServerLevel sl, BlockPos pos, BlockState iceState, int durationTicks) {
        placeOrRefreshTempIce(sl, pos, iceState, durationTicks);
    }

    private static boolean hasHiePlayerStandingNear(ServerLevel sl, BlockPos pos) {
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 1.0;
        double cz = pos.getZ() + 0.5;
        for (ServerPlayer sp : sl.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            if (Math.abs(sp.getY() - cy) > 2.6) continue;
            double dx = sp.getX() - cx, dz = sp.getZ() - cz;
            if (dx * dx + dz * dz <= 3.4 * 3.4) {
                boolean hasHie = sp.getCapability(HieDataProvider.HIE_DATA).map(IHieData::hasFruit).orElse(false);
                if (hasHie) return true;
            }
        }
        return false;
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
                // Bao ve kep: neu nguoi choi Hie Hie van dang dung ngay tren/canh tang bang -> gia han them 2 giay!
                if (hasHiePlayerStandingNear(sl, p)) {
                    entry.setValue(new TempIceRecord(sl, rec.original(), now + 40L));
                    continue;
                }
                BlockState cur = sl.getBlockState(p);
                if (cur.is(Blocks.PACKED_ICE) || cur.is(Blocks.BLUE_ICE) || cur.is(Blocks.ICE) || cur.is(Blocks.FROSTED_ICE)) {
                    sl.setBlock(p, rec.original(), 2);
                }
                it.remove();
            }
        }
    }
}
