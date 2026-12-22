package com.yonkofruits.client.compat;

import com.magufruit.MaguFruitMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

/**
 * O cam cho du phong (Soft Hook Bridge) cho Photon + LDLib (0 hard imports -> 0% crash khi khong cai!).
 */
public final class PhotonVfxBridge {
    private static boolean initialized = false;
    private static boolean photonLoaded = false;

    private PhotonVfxBridge() {}

    public static boolean isPhotonLoaded() {
        if (!initialized) {
            initialized = true;
            photonLoaded = ModList.get().isLoaded("photon");
        }
        return photonLoaded;
    }

    public static boolean hasCustomPhotonFx(String skillId) {
        if (!isPhotonLoaded()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getResourceManager() == null) return false;
        return mc.getResourceManager().getResource(new ResourceLocation(MaguFruitMod.MOD_ID, "fx/" + skillId + ".fx")).isPresent();
    }

    public static boolean tryPlayOverride(String skillId, Vec3 worldPos) {
        if (!hasCustomPhotonFx(skillId)) return false;
        try {
            Class<?> fxHelper = Class.forName("com.lowdragmc.photon.client.fx.FXHelper");
            ResourceLocation loc = new ResourceLocation(MaguFruitMod.MOD_ID, "fx/" + skillId + ".fx");
            Object fx = fxHelper.getMethod("getFX", ResourceLocation.class).invoke(null, loc);
            if (fx != null && Minecraft.getInstance().level != null) {
                Class<?> blockEffectCls = Class.forName("com.lowdragmc.photon.client.fx.BlockEffect");
                Object effect = blockEffectCls.getConstructor(fx.getClass(), net.minecraft.world.level.Level.class, net.minecraft.core.BlockPos.class)
                        .newInstance(fx, Minecraft.getInstance().level, net.minecraft.core.BlockPos.containing(worldPos));
                effect.getClass().getMethod("start").invoke(effect);
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }
}
