package com.hiefruit.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class HieConfig {
    public static final int DEST_OFF = 0;
    public static final int DEST_LIGHT = 1;
    public static final int DEST_NORMAL = 2;
    public static final int DEST_BRUTAL = 3;

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue COOLDOWN_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue DESTRUCTION_LEVEL;
    public static final ForgeConfigSpec.BooleanValue PROTECT_TILE_ENTITIES;
    public static final ForgeConfigSpec.IntValue CAMERA_SHAKE_PERCENT;
    public static final ForgeConfigSpec.BooleanValue SHOW_DAMAGE_NUMBERS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("combat");
        DAMAGE_MULTIPLIER = b.comment("Global damage multiplier (0.25x - 5.0x)")
                .defineInRange("damageMultiplier", 1.0, 0.25, 5.0);
        COOLDOWN_MULTIPLIER = b.comment("Global cooldown multiplier (0.10x - 3.0x)")
                .defineInRange("cooldownMultiplier", 1.0, 0.1, 3.0);
        SHOW_DAMAGE_NUMBERS = b.comment("Show 3D floating damage pop-ups")
                .define("showDamageNumbers", true);
        b.pop();

        b.push("terrain");
        DESTRUCTION_LEVEL = b.comment("0=OFF, 1=LIGHT, 2=NORMAL, 3=BRUTAL")
                .defineInRange("destructionLevel", DEST_NORMAL, DEST_OFF, DEST_BRUTAL);
        PROTECT_TILE_ENTITIES = b.comment("Protect chests, furnaces, spawners, and Bedrock")
                .define("protectTileEntities", true);
        b.pop();

        b.push("visuals");
        CAMERA_SHAKE_PERCENT = b.comment("Camera shake intensity percentage (0 - 100)")
                .defineInRange("cameraShakePercent", 100, 0, 100);
        b.pop();

        COMMON_SPEC = b.build();
    }

    private HieConfig() {}

    public static boolean isTerrainFreezeEnabled() {
        return DESTRUCTION_LEVEL.get() > DEST_OFF;
    }

    public static double getTerrainScale() {
        return switch (DESTRUCTION_LEVEL.get()) {
            case DEST_LIGHT -> 0.55;
            case DEST_BRUTAL -> 1.35;
            case DEST_OFF -> 0.0;
            default -> 1.0;
        };
    }

    public static String destructionLevelName(int lvl) {
        return switch (lvl) {
            case DEST_OFF -> "OFF";
            case DEST_LIGHT -> "LIGHT";
            case DEST_BRUTAL -> "BRUTAL";
            default -> "NORMAL";
        };
    }
}
