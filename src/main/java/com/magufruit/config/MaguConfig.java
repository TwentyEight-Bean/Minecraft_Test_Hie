package com.magufruit.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class MaguConfig {
    public static final int DEST_OFF = 0;
    public static final int DEST_LIGHT = 1;
    public static final int DEST_NORMAL = 2;
    public static final int DEST_BRUTAL = 3;

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue COOLDOWN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue HEAT_GAIN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue ENERGY_COST_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue DESTRUCTION_LEVEL;
    public static final ForgeConfigSpec.DoubleValue DESTRUCTION_SCALE;
    public static final ForgeConfigSpec.BooleanValue PROTECT_TILE_ENTITIES;
    public static final ForgeConfigSpec.IntValue CAMERA_SHAKE_PERCENT;
    public static final ForgeConfigSpec.BooleanValue REAL_FIRE;
    public static final ForgeConfigSpec.BooleanValue SHOW_DAMAGE_NUMBERS;
    public static final ForgeConfigSpec.BooleanValue HUD_LEFT_SIDE;
    public static final ForgeConfigSpec.BooleanValue EPIC_FIGHT_YIELD_M1;
    public static final ForgeConfigSpec.ConfigValue<String> SKILL_OVERRIDES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("yonko_fruits_gameplay");
        DAMAGE_MULTIPLIER = b.defineInRange("damageMultiplier", 1.0, 0.25, 5.0);
        COOLDOWN_MULTIPLIER = b.defineInRange("cooldownMultiplier", 1.0, 0.1, 3.0);
        HEAT_GAIN_MULTIPLIER = b.defineInRange("heatGainMultiplier", 1.0, 0.5, 4.0);
        ENERGY_COST_MULTIPLIER = b.defineInRange("energyCostMultiplier", 1.0, 0.0, 2.5);
        DESTRUCTION_LEVEL = b.defineInRange("destructionLevel", DEST_NORMAL, DEST_OFF, DEST_BRUTAL);
        DESTRUCTION_SCALE = b.defineInRange("destructionScale", 1.0, 0.25, 2.0);
        PROTECT_TILE_ENTITIES = b.define("protectTileEntities", true);
        CAMERA_SHAKE_PERCENT = b.defineInRange("cameraShakePercent", 100, 0, 100);
        REAL_FIRE = b.define("realFire", true);
        SHOW_DAMAGE_NUMBERS = b.define("showDamageNumbers", true);
        HUD_LEFT_SIDE = b.define("hudLeftSide", false);
        EPIC_FIGHT_YIELD_M1 = b.define("epicFightYieldM1", true);
        SKILL_OVERRIDES = b.define("skillOverrides", "");
        b.pop();
        COMMON_SPEC = b.build();
    }

    public static boolean isMapDestructionEnabled() { return DESTRUCTION_LEVEL.get() > DEST_OFF; }
    public static double getEffectiveDestructionMultiplier() {
        double lf = switch (DESTRUCTION_LEVEL.get()) {
            case DEST_OFF -> 0.0;
            case DEST_LIGHT -> 0.62;
            case DEST_BRUTAL -> 1.42;
            default -> 1.0;
        };
        return lf * DESTRUCTION_SCALE.get();
    }
    public static float getCameraShakeScale() { return CAMERA_SHAKE_PERCENT.get() / 100.0F; }
    public static String destructionLevelName(int lvl) {
        return switch (lvl) {
            case DEST_OFF -> "OFF";
            case DEST_LIGHT -> "LIGHT";
            case DEST_BRUTAL -> "BRUTAL";
            default -> "NORMAL";
        };
    }
    private MaguConfig() {}
}
