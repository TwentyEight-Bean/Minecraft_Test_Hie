package com.pikafruit.client;

import com.magufruit.client.MaguClientVfxState;
import com.pikafruit.network.PikaEffectS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class PikaClientVfxState {
    public static int solarSkyTicks = 0;
    public static int solarSkyMax = 1;
    public static final List<PikaBurst> ACTIVE_BURSTS = new ArrayList<>();
    private static final int MAX_BURSTS = 160;

    private PikaClientVfxState() {}

    public static class PikaBurst {
        public final int type;
        public final Vec3 start;
        public final Vec3 end;
        public final float scale;
        public final int maxAge;
        public final float yaw;
        public final int extra;
        public int age = 0;

        public PikaBurst(int type, Vec3 start, Vec3 end, float scale, int maxAge, float yaw, int extra) {
            this.type = type;
            this.start = start;
            this.end = end;
            this.scale = scale;
            this.maxAge = Math.max(1, maxAge);
            this.yaw = yaw;
            this.extra = extra;
        }
    }

    public static void handleEffect(PikaEffectS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (m.effectType == PikaEffectS2C.FX_PLAYER_VELOCITY) {
            if (mc.player != null) {
                mc.player.setDeltaMovement(m.x, m.y, m.z);
                mc.player.hasImpulse = true;
            }
            return;
        }

        Vec3 s = new Vec3(m.x, m.y, m.z);
        Vec3 e = new Vec3(m.tx, m.ty, m.tz);
        double dist = mc.player != null ? mc.player.position().distanceTo(s) : 0.0;
        float falloff = (float) Math.max(0.0, 1.0 - dist / 112.0);

        if (m.effectType == PikaEffectS2C.FX_CAMERA_SHAKE) {
            MaguClientVfxState.triggerShake(m.scale * falloff, m.durationTicks);
            return;
        }
        if (m.effectType == PikaEffectS2C.FX_SOLAR_SKY) {
            solarSkyTicks = Math.max(solarSkyTicks, m.durationTicks);
            solarSkyMax = Math.max(1, m.durationTicks);
            return;
        }
        if (m.effectType == PikaEffectS2C.FX_SAKUGA_SHORT && dist < 96.0) {
            MaguClientVfxState.triggerSakugaImpact(350L);
            return;
        }
        if (m.effectType == PikaEffectS2C.FX_TENRAI_FINAL && dist < 128.0) {
            MaguClientVfxState.triggerSakugaImpact(500L);
        }

        if (ACTIVE_BURSTS.size() >= MAX_BURSTS) ACTIVE_BURSTS.remove(0);
        ACTIVE_BURSTS.add(new PikaBurst(m.effectType, s, e, m.scale, m.durationTicks, m.yaw, m.extra));
    }

    public static void clearAll() {
        solarSkyTicks = 0;
        ACTIVE_BURSTS.clear();
    }

    public static void tick() {
        if (solarSkyTicks > 0) solarSkyTicks--;
        Iterator<PikaBurst> it = ACTIVE_BURSTS.iterator();
        while (it.hasNext()) {
            PikaBurst b = it.next();
            b.age++;
            if (b.age >= b.maxAge) it.remove();
        }
    }
}
