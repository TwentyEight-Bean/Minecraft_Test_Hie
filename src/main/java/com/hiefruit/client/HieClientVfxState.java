package com.hiefruit.client;

import com.hiefruit.network.HieDamageNumberS2C;
import com.hiefruit.network.HieEffectS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Trang thai VFX phia Client cua Hie Hie no Mi:
 *  - 3-Tick Anime Impact Frame (tick 3 = dark contrast, ticks 2..1 = crisp bright flash!)
 *  - Blizzard Sky tint cho Ultimate [R] ICE AGE
 *  - Coalesced 3D Damage Popups (gop dame xuyen giap 1 tick -> 1 con so duy nhat!)
 */
public final class HieClientVfxState {
    public static float clientCameraShakeScale = 1.0F;
    public static float shakeIntensity = 0.0F;
    public static int shakeTicks = 0;
    public static int shakeMaxTicks = 1;

    public static int impactFrameTicks = 0; // 3 = Dark Contrast Frame, 2..1 = Bright Flash Frames!
    public static int blizzardSkyTicks = 0;
    public static int blizzardSkyMax = 1;

    public static float comboDamageTotal = 0.0F;
    public static int comboHitCount = 0;
    public static int comboResetTicks = 0;
    public static final int COMBO_MAX_TICKS = 90;

    public static final List<HieBurst> ACTIVE_BURSTS = new ArrayList<>();
    public static final List<DamagePopup> DAMAGE_POPUPS = new ArrayList<>();
    private static final Random POP_RAND = new Random();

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

    public static class DamagePopup {
        public double x, y, z, prevX, prevY, prevZ;
        public final double vx, vy, vz, originX, originY, originZ;
        public float amount;
        public int style, age = 0;
        public final int maxAge, attackerId;
        public String text;

        public DamagePopup(double x, double y, double z, float amount, int style, int attackerId) {
            this.originX = x; this.originY = y; this.originZ = z;
            this.attackerId = attackerId;
            double spread = (style == HieDamageNumberS2C.STYLE_SHATTER_CRIT) ? 0.55 : 0.40;
            this.x = x + (POP_RAND.nextDouble() - 0.5) * spread * 2.0;
            this.y = y + (POP_RAND.nextDouble() - 0.25) * 0.35;
            this.z = z + (POP_RAND.nextDouble() - 0.5) * spread * 2.0;
            this.prevX = this.x; this.prevY = this.y; this.prevZ = this.z;
            this.vx = (POP_RAND.nextDouble() - 0.5) * 0.08;
            this.vy = (style == HieDamageNumberS2C.STYLE_SHATTER_CRIT) ? 0.145 : 0.105;
            this.vz = (POP_RAND.nextDouble() - 0.5) * 0.08;
            this.amount = amount; this.style = style;
            this.maxAge = (style == HieDamageNumberS2C.STYLE_SHATTER_CRIT) ? 30 : 24;
            rebuildText();
        }

        public void rebuildText() {
            float rounded = Math.round(amount * 10.0F) / 10.0F;
            String s = (Math.abs(rounded - Math.round(rounded)) < 0.05F)
                    ? String.valueOf(Math.round(rounded))
                    : String.format("%.1f", rounded);
            this.text = (style == HieDamageNumberS2C.STYLE_SHATTER_CRIT) ? (s + "!") : s;
        }
    }

    public static void triggerShake(float intensity, int ticks) {
        if (intensity > shakeIntensity || shakeTicks <= 0) {
            shakeIntensity = intensity;
            shakeTicks = Math.max(1, ticks);
            shakeMaxTicks = shakeTicks;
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
            case HieEffectS2C.FX_CAMERA_SHAKE -> triggerShake(m.scale * falloff, m.durationTicks);
            case HieEffectS2C.FX_SHATTER_BURST -> {
                triggerShake(1.9F * falloff, 14);
                if (dist < 42.0) impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_HAKI_FROST_BURST -> {
                triggerShake(2.8F * falloff, 20);
                if (dist < 56.0) impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_ICE_AGE_CATACLYSM -> {
                triggerShake(3.2F * falloff, 28);
                if (dist < 80.0) impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_ICE_AGE_WAVE -> {
                triggerShake(3.0F * falloff, 26);
                if (dist < 72.0) {
                    impactFrameTicks = 3;
                    blizzardSkyTicks = 90;
                    blizzardSkyMax = 90;
                }
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_LAYERED_EXPLOSION -> {
                triggerShake(Math.min(2.6F, m.scale * 0.16F) * falloff, 16);
                if (m.scale >= 9.0F && dist < 56.0) impactFrameTicks = 3;
                ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            }
            case HieEffectS2C.FX_ICE_SLASH_4X4,
                 HieEffectS2C.FX_EROSION_CLOUD,
                 HieEffectS2C.FX_GROUND_CRESCENT -> ACTIVE_BURSTS.add(new HieBurst(m.effectType, pos, m.scale, m.durationTicks, m.yaw));
            default -> {}
        }
    }

    public static void addDamagePopup(HieDamageNumberS2C msg) {
        boolean merged = false;
        for (int i = DAMAGE_POPUPS.size() - 1; i >= 0; i--) {
            DamagePopup p = DAMAGE_POPUPS.get(i);
            if (p.age <= 1 && p.attackerId == msg.attackerId) {
                double dx = p.originX - msg.x, dy = p.originY - msg.y, dz = p.originZ - msg.z;
                if (dx * dx + dy * dy + dz * dz < 1.25) {
                    p.amount += msg.amount;
                    if (msg.style == HieDamageNumberS2C.STYLE_SHATTER_CRIT || p.amount >= 18.0F) {
                        p.style = HieDamageNumberS2C.STYLE_SHATTER_CRIT;
                    } else if (p.amount >= 8.0F) {
                        p.style = HieDamageNumberS2C.STYLE_FROST;
                    }
                    p.rebuildText();
                    merged = true;
                    break;
                }
            }
        }
        if (!merged) {
            if (DAMAGE_POPUPS.size() >= 64) DAMAGE_POPUPS.remove(0);
            DAMAGE_POPUPS.add(new DamagePopup(msg.x, msg.y, msg.z, msg.amount, msg.style, msg.attackerId));
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == msg.attackerId) {
            if (comboResetTicks <= 0) { comboDamageTotal = 0; comboHitCount = 0; }
            comboDamageTotal += msg.amount;
            if (!merged) comboHitCount++;
            comboResetTicks = COMBO_MAX_TICKS;
        }
    }

    public static void clearAll() {
        shakeIntensity = 0; shakeTicks = 0; impactFrameTicks = 0; blizzardSkyTicks = 0;
        comboDamageTotal = 0; comboHitCount = 0; comboResetTicks = 0;
        ACTIVE_BURSTS.clear(); DAMAGE_POPUPS.clear();
    }

    public static void tick() {
        if (shakeTicks > 0) { shakeTicks--; if (shakeTicks == 0) shakeIntensity = 0; }
        if (impactFrameTicks > 0) impactFrameTicks--;
        if (blizzardSkyTicks > 0) blizzardSkyTicks--;
        if (comboResetTicks > 0) { comboResetTicks--; if (comboResetTicks == 0) { comboDamageTotal = 0; comboHitCount = 0; } }

        Iterator<HieBurst> bi = ACTIVE_BURSTS.iterator();
        while (bi.hasNext()) {
            HieBurst b = bi.next();
            b.age++;
            if (b.age >= b.maxAge) bi.remove();
        }
        Iterator<DamagePopup> pi = DAMAGE_POPUPS.iterator();
        while (pi.hasNext()) {
            DamagePopup p = pi.next();
            p.prevX = p.x; p.prevY = p.y; p.prevZ = p.z;
            p.x += p.vx; p.y += p.vy - p.age * 0.004; p.z += p.vz;
            p.age++;
            if (p.age >= p.maxAge) pi.remove();
        }
    }
}
