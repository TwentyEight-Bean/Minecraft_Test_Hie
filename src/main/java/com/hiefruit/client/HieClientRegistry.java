package com.hiefruit.client;

import com.hiefruit.HieFruitMod;
import com.hiefruit.client.hud.HieHudOverlay;
import com.hiefruit.client.render.HieIceDebrisRenderer;
import com.hiefruit.client.render.HiePrisonRenderer;
import com.hiefruit.client.render.HieProjectileRenderer;
import com.hiefruit.client.render.HieSpireRenderer;
import com.hiefruit.registry.HieEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = HieFruitMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HieClientRegistry {
    public static final String CAT = "key.categories.hiefruit";

    public static final KeyMapping KEY_Z = new KeyMapping("key.hiefruit.hie_z", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CAT);
    public static final KeyMapping KEY_X = new KeyMapping("key.hiefruit.hie_x", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CAT);
    public static final KeyMapping KEY_C = new KeyMapping("key.hiefruit.hie_c", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CAT);
    public static final KeyMapping KEY_G = new KeyMapping("key.hiefruit.hie_g", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CAT);
    public static final KeyMapping KEY_V = new KeyMapping("key.hiefruit.hie_v", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CAT);
    public static final KeyMapping KEY_R = new KeyMapping("key.hiefruit.hie_r", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CAT);
    public static final KeyMapping KEY_F = new KeyMapping("key.hiefruit.hie_f", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CAT);
    public static final KeyMapping KEY_SABER = new KeyMapping("key.hiefruit.hie_saber", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CAT);
    public static final KeyMapping KEY_CONFIG = new KeyMapping("key.hiefruit.hie_config", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CAT);

    private HieClientRegistry() {}

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_Z); event.register(KEY_X); event.register(KEY_C);
        event.register(KEY_G); event.register(KEY_V); event.register(KEY_R);
        event.register(KEY_F); event.register(KEY_SABER); event.register(KEY_CONFIG);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HieEntities.HIE_PROJECTILE.get(), HieProjectileRenderer::new);
        event.registerEntityRenderer(HieEntities.HIE_PRISON.get(), HiePrisonRenderer::new);
        event.registerEntityRenderer(HieEntities.HIE_SPIRE.get(), HieSpireRenderer::new);
        event.registerEntityRenderer(HieEntities.HIE_DEBRIS.get(), HieIceDebrisRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("hie_blizzard_sky", HieHudOverlay.HUD_BLIZZARD_SKY);
        event.registerAboveAll("hie_main_hud", HieHudOverlay.HUD_HIE);
        event.registerAboveAll("hie_cast_bar", HieHudOverlay.HUD_CAST_BAR);
        event.registerAboveAll("hie_impact_frame", HieHudOverlay.HUD_IMPACT_FRAME);
    }
}
