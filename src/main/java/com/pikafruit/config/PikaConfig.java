package com.pikafruit.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Cau hinh rieng cho Trai Pika Pika no Mi (Kizaru) — luu tai yonkofruits-pika-common.toml.
 */
public final class PikaConfig {
    public static final int VFX_LOW = 0;
    public static final int VFX_MEDIUM = 1;
    public static final int VFX_HIGH = 2;

    public static final ForgeConfigSpec COMMON_SPEC;

    // Photon Energy (Integer 0..1000)
    public static final ForgeConfigSpec.IntValue MAX_ENERGY;
    public static final ForgeConfigSpec.DoubleValue PASSIVE_REGEN_PER_SEC;
    public static final ForgeConfigSpec.DoubleValue COMBAT_REGEN_PER_SEC;
    public static final ForgeConfigSpec.IntValue M1_ENERGY_GAIN;
    public static final ForgeConfigSpec.IntValue M1_GAIN_CAP_2S;
    public static final ForgeConfigSpec.IntValue SKILL_HIT_ENERGY_GAIN;
    public static final ForgeConfigSpec.IntValue SKILL_CAST_ENERGY_CAP;
    public static final ForgeConfigSpec.DoubleValue DEATH_ENERGY_RETENTION;

    // Damage & PvP/PvE Balance
    public static final ForgeConfigSpec.DoubleValue PVP_DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue PVE_DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue LASER_MARK_BONUS;

    // Light Mark
    public static final ForgeConfigSpec.IntValue MARK_DURATION_TICKS;
    public static final ForgeConfigSpec.IntValue MARK_MAX_TARGETS;
    public static final ForgeConfigSpec.DoubleValue MARK_RANGE;
    public static final ForgeConfigSpec.DoubleValue MARK_FOV_DEGREES;

    // Solar Flash PvP status duration
    public static final ForgeConfigSpec.IntValue SOLAR_BLIND_PVP_TICKS;
    public static final ForgeConfigSpec.IntValue SOLAR_BLIND_PVE_TICKS;

    // Photon Glide
    public static final ForgeConfigSpec.DoubleValue GLIDE_BLINK_DIST;
    public static final ForgeConfigSpec.IntValue GLIDE_BLINK_INTERVAL;
    public static final ForgeConfigSpec.IntValue GLIDE_MAX_DURATION_TICKS;
    public static final ForgeConfigSpec.IntValue GLIDE_MAX_BLINKS;

    // Tenrai – Thousand Light Spears
    public static final ForgeConfigSpec.IntValue TENRAI_GATE_COUNT;
    public static final ForgeConfigSpec.DoubleValue TENRAI_RADIUS;
    public static final ForgeConfigSpec.BooleanValue TENRAI_BLOCK_PIERCE_ENABLED;
    public static final ForgeConfigSpec.BooleanValue TENRAI_BLOCK_DESTRUCTION_ENABLED;
    public static final ForgeConfigSpec.IntValue TENRAI_MAX_PIERCE_DEPTH;
    public static final ForgeConfigSpec.IntValue TENRAI_MAX_HITS_PER_ENTITY;

    // VFX Quality & Sakuga toggle
    public static final ForgeConfigSpec.IntValue VFX_QUALITY;
    public static final ForgeConfigSpec.BooleanValue ENABLE_AMBER_SAKUGA;
    public static final ForgeConfigSpec.BooleanValue LASER_STAGE5_BLOCK_BREAK;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("photon_energy");
        MAX_ENERGY = b.defineInRange("maxEnergy", 1000, 200, 2000);
        PASSIVE_REGEN_PER_SEC = b.defineInRange("passiveRegenPerSec", 2.5, 0.5, 50.0);
        COMBAT_REGEN_PER_SEC = b.defineInRange("combatRegenPerSec", 1.5, 0.0, 30.0);
        M1_ENERGY_GAIN = b.defineInRange("m1EnergyGain", 8, 0, 50);
        M1_GAIN_CAP_2S = b.defineInRange("m1GainCapPer2Sec", 16, 0, 100);
        SKILL_HIT_ENERGY_GAIN = b.defineInRange("skillUniqueHitGain", 4, 0, 30);
        SKILL_CAST_ENERGY_CAP = b.defineInRange("skillMaxGainPerCast", 20, 0, 100);
        DEATH_ENERGY_RETENTION = b.defineInRange("deathEnergyRetention", 0.50, 0.0, 1.0);
        b.pop();

        b.push("combat_balance");
        PVP_DAMAGE_MULTIPLIER = b.defineInRange("pvpDamageMultiplier", 0.65, 0.1, 2.0);
        PVE_DAMAGE_MULTIPLIER = b.defineInRange("pveDamageMultiplier", 1.00, 0.25, 3.0);
        LASER_MARK_BONUS = b.defineInRange("markedNextLaserBonus", 0.15, 0.0, 0.75);
        b.pop();

        b.push("light_mark");
        MARK_DURATION_TICKS = b.defineInRange("markDurationTicks", 160, 40, 400);
        MARK_MAX_TARGETS = b.defineInRange("maxMarkedTargets", 3, 1, 5);
        MARK_RANGE = b.defineInRange("markRange", 30.0, 10.0, 48.0);
        MARK_FOV_DEGREES = b.defineInRange("markFovDegrees", 25.0, 10.0, 60.0);
        b.pop();

        b.push("solar_flash");
        SOLAR_BLIND_PVP_TICKS = b.defineInRange("pvpBlindnessTicks", 20, 0, 60);
        SOLAR_BLIND_PVE_TICKS = b.defineInRange("pveBlindnessTicks", 24, 0, 80);
        b.pop();

        b.push("photon_glide");
        GLIDE_BLINK_DIST = b.defineInRange("blinkDistance", 5.5, 2.5, 10.0);
        GLIDE_BLINK_INTERVAL = b.defineInRange("blinkIntervalTicks", 8, 4, 20);
        GLIDE_MAX_DURATION_TICKS = b.defineInRange("maxDurationTicks", 120, 40, 240);
        GLIDE_MAX_BLINKS = b.defineInRange("maxBlinks", 12, 3, 24);
        b.pop();

        b.push("tenrai_ultimate");
        TENRAI_GATE_COUNT = b.defineInRange("gateCount", 30, 12, 36);
        TENRAI_RADIUS = b.defineInRange("bombardmentRadius", 16.0, 12.0, 20.0);
        TENRAI_BLOCK_PIERCE_ENABLED = b.define("blockPierceEnabled", true);
        TENRAI_BLOCK_DESTRUCTION_ENABLED = b.define("blockDestructionEnabled", false);
        TENRAI_MAX_PIERCE_DEPTH = b.defineInRange("maxBlockPierceDepth", 24, 4, 48);
        TENRAI_MAX_HITS_PER_ENTITY = b.defineInRange("maxDamagingHitsPerEntity", 4, 1, 8);
        b.pop();

        b.push("vfx_and_world");
        VFX_QUALITY = b.defineInRange("vfxQuality", VFX_HIGH, VFX_LOW, VFX_HIGH);
        ENABLE_AMBER_SAKUGA = b.define("enableAmberSakugaOverlay", true);
        LASER_STAGE5_BLOCK_BREAK = b.define("laserStage5BlockDestruction", false);
        b.pop();

        COMMON_SPEC = b.build();
    }

    private PikaConfig() {}

    public static int getParticleBudget() {
        return switch (VFX_QUALITY.get()) {
            case VFX_LOW -> 120;
            case VFX_MEDIUM -> 280;
            default -> 480;
        };
    }

    public static String vfxQualityName(int q) {
        return switch (q) {
            case VFX_LOW -> "LOW";
            case VFX_MEDIUM -> "MEDIUM";
            default -> "HIGH";
        };
    }
}
