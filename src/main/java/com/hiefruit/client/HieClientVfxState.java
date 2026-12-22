package com.hiefruit.client;

import com.hiefruit.network.HieEffectS2C;
import com.magufruit.client.MaguClientVfxState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class HieClientVfxState {
    public static int blizzardSkyTicks = 0;
    public static int blizzardSkyMax = 1;
    public static final List<HieBurst> ACTIVE_BURSTS = new ArrayList<>();

    private HieClientVfxState() {}

    public static class HieBurst {
        public final int type;
        public final Vec3 pos;
        public final float scale;
        public final int maxAge;
        public final float yaw;
        public int age = 0;
        public final long seed;

        public HieBurst(int type, Vec3 pos, float scale, int maxAge, float yaw) {
            this.type = type; this.pos = pos; this.scale = scale;
            this.maxAge = Math.max(1, maxAge); this.yaw = yaw;
            this.seed = Double.doubleToLongBits(pos.x * 41.0 + pos.z * 67.0) ^ System.nanoTime();
        }
    }

    public static void handleEffect(HieEffectS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.effectType == HieEffectS2C.FX_PLAYER_VELOCITY) {
            if (mc.player != null) {
                mc.player.setDeltaMovement(m.x, m.y, m.z);
                mc.player.hasImpulse = true;
            }
            return;
        }
        Vec3 pos = new Vec3(m.x, m.y, m.z);
        double dist = mc.player != null ? mc.player.position().distanceTo(pos) : 0.0;
        float falloff = (float) Math.max(0.0, 1.0 - dist / 90.0);

        switch (m.effectType) {
            case HieEffectS2C.FX_CAMERA_SHAKE -> MaguClientVfxState.triggerShake(m.scale * falloff, m.durationTicks);
            case HieEffectS2C.FX_SHATTER_BURST -> {
                MaguClientVfxState.triggerShake(1.9F * falloff, 14);
                if (dist < 42.0) MaguClientVfxState.impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_HAKI_FROST_BURST -> {
                MaguClientVfxState.triggerShake(2.6F * falloff, 18);
                if (dist < 56.0) MaguClientVfxState.impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_ICE_AGE_CATACLYSM -> {
                MaguClientVfxState.triggerShake(3.6F * falloff, 28);
                if (dist < 96.0) {
                    // 0.2 giay (4 ticks) hieu ung MAU AM BANG (True Inverted Screen Color)!
                    MaguClientVfxState.triggerNegativeFrame(200L);
                }
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_ICE_AGE_WAVE -> {
                MaguClientVfxState.triggerShake(2.8F * falloff, 24);
                if (dist < 72.0) {
                    MaguClientVfxState.impactFrameTicks = 3;
                    blizzardSkyTicks = 90;
                    blizzardSkyMax = 90;
                }
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_LAYERED_EXPLOSION -> {
                MaguClientVfxState.triggerShake(Math.min(2.6F, m.scale * 0.16F) * falloff, 16);
                if (m.scale >= 9.0F && dist < 56.0) MaguClientVfxState.impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_ICE_SLASH_4X4,
                 HieEffectS2C.FX_EROSION_CLOUD,
                 HieEffectS2C.FX_GROUND_CRESCENT -> ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            default -> {}
        }
    }

    public static void clearAll() { blizzardSkyTicks = 0; ACTIVE_BURSTS.clear(); }

    public static void tick() {
        if (blizzardSkyTicks > 0) blizzardSkyTicks--;
        Iterator<HieBurst> bi = ACTIVE_BURSTS.iterator();
        while (bi.hasNext()) {
            HieBurst b = bi.next();
            b.age++;
            if (b.age >= b.maxAge) bi.remove();
        }
    }
}
