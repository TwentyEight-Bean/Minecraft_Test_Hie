package com.yonkofruits.client.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

/**
 * Cau noi Soft-Compat voi Epic Fight 20.14.17 (0 hard imports -> 0% crash khi khong cai Epic Fight!).
 */
public final class EpicFightCompat {
    private static boolean initialized = false;
    private static boolean loaded = false;
    private static Class<?> playerPatchClass = null;
    private static Method getEntityPatchMethod = null;
    private static Method isBattleModeMethod = null;

    private EpicFightCompat() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        loaded = ModList.get().isLoaded("epicfight");
        if (!loaded) return;
        try {
            Class<?> capsClass = Class.forName("yesman.epicfight.world.capabilities.EpicFightCapabilities");
            getEntityPatchMethod = capsClass.getMethod("getEntityPatch", net.minecraft.world.entity.Entity.class, Class.class);
            playerPatchClass = Class.forName("yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch");
            isBattleModeMethod = playerPatchClass.getMethod("isBattleMode");
        } catch (Throwable ignored) {
            getEntityPatchMethod = null;
            isBattleModeMethod = null;
        }
    }

    public static boolean isEpicFightLoaded() {
        if (!initialized) init();
        return loaded;
    }

    public static boolean isInBattleMode(Player player) {
        if (!isEpicFightLoaded() || player == null || getEntityPatchMethod == null || isBattleModeMethod == null || playerPatchClass == null) {
            return false;
        }
        try {
            Object patch = getEntityPatchMethod.invoke(null, player, playerPatchClass);
            if (patch != null) {
                return Boolean.TRUE.equals(isBattleModeMethod.invoke(patch));
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static Vec3 resolveHandAnchor(Player player, float partialTick, boolean rightHand, double forwardOffset) {
        Vec3 pos = player.getPosition(partialTick);
        Vec3 look = player.getViewVector(partialTick).normalize();
        Vec3 rawRight = look.cross(new Vec3(0, 1, 0));
        Vec3 right = rawRight.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawRight.normalize();
        double side = rightHand ? 0.50 : -0.50;
        double yOff = isInBattleMode(player) ? (player.getEyeHeight() - 0.34) : (player.getEyeHeight() - 0.24);
        return pos.add(0, yOff, 0).add(right.scale(side)).add(look.scale(forwardOffset));
    }
}
