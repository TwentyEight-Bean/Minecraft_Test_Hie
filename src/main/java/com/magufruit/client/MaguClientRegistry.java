package com.magufruit.client;

import com.gurafruit.client.render.GuraShockwaveRenderer;
import com.gurafruit.client.render.GuraVfxRenderer;
import com.gurafruit.client.render.SpatialFractureRenderer;
import com.gurafruit.client.render.TectonicSlabRenderer;
import com.gurafruit.registry.GuraEntities;
import com.hiefruit.client.render.HieIceDebrisRenderer;
import com.hiefruit.client.render.HiePrisonRenderer;
import com.hiefruit.client.render.HieProjectileRenderer;
import com.hiefruit.client.render.HieSpireRenderer;
import com.hiefruit.registry.HieEntities;
import com.magufruit.MaguFruitMod;
import com.magufruit.client.hud.YonkoCastBarOverlay;
import com.magufruit.client.hud.YonkoModernHudOverlay;
import com.magufruit.client.render.MaguFakeDebrisRenderer;
import com.magufruit.client.render.MaguProjectileRenderer;
import com.magufruit.client.render.MaguPuddleRenderer;
import com.magufruit.client.render.MaguVfxRenderer;
import com.magufruit.registry.MaguEntities;
import com.pikafruit.client.render.PikaProjectileRenderer;
import com.pikafruit.registry.PikaEntities;
import com.mojang.blaze3d.platform.InputConstants;
import com.yonkofruits.client.compat.EpicFightCompat;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = MaguFruitMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MaguClientRegistry {
    public static final String KEY_CAT = "key.categories.yonkofruits";

    public static final KeyMapping KEY_COMBAT_MODE   = new KeyMapping("key.yonkofruits.combat_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_TAB, KEY_CAT);
    public static final KeyMapping KEY_CAST_SKILL    = new KeyMapping("key.yonkofruits.cast_skill", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, KEY_CAT);
    public static final KeyMapping KEY_SUMMON_WEAPON = new KeyMapping("key.yonkofruits.summon_weapon", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KEY_CAT);
    public static final KeyMapping KEY_CONFIG        = new KeyMapping("key.yonkofruits.control_panel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KEY_CAT);
    public static final KeyMapping KEY_TENRAI        = new KeyMapping("key.yonkofruits.pika_tenrai", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, KEY_CAT);
    public static final KeyMapping KEY_TARGET_LOCK   = new KeyMapping("key.yonkofruits.target_lock", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_4, KEY_CAT);

    private MaguClientRegistry() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(EpicFightCompat::init);
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KEY_COMBAT_MODE);
        event.register(KEY_CAST_SKILL);
        event.register(KEY_SUMMON_WEAPON);
        event.register(KEY_CONFIG);
        event.register(KEY_TENRAI);
        event.register(KEY_TARGET_LOCK);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MaguEntities.FAKE_DEBRIS.get(), MaguFakeDebrisRenderer::new);
        event.registerEntityRenderer(MaguEntities.PROJECTILE.get(), MaguProjectileRenderer::new);
        event.registerEntityRenderer(MaguEntities.PUDDLE.get(), MaguPuddleRenderer::new);
        event.registerEntityRenderer(MaguEntities.VFX.get(), MaguVfxRenderer::new);

        event.registerEntityRenderer(GuraEntities.SPATIAL_FRACTURE.get(), SpatialFractureRenderer::new);
        event.registerEntityRenderer(GuraEntities.TECTONIC_SLAB.get(), TectonicSlabRenderer::new);
        event.registerEntityRenderer(GuraEntities.GURA_VFX.get(), GuraVfxRenderer::new);
        event.registerEntityRenderer(GuraEntities.GURA_SHOCKWAVE.get(), GuraShockwaveRenderer::new);

        event.registerEntityRenderer(HieEntities.HIE_PROJECTILE.get(), HieProjectileRenderer::new);
        event.registerEntityRenderer(HieEntities.HIE_PRISON.get(), HiePrisonRenderer::new);
        event.registerEntityRenderer(HieEntities.HIE_SPIRE.get(), HieSpireRenderer::new);
        event.registerEntityRenderer(HieEntities.HIE_DEBRIS.get(), HieIceDebrisRenderer::new);

        event.registerEntityRenderer(PikaEntities.PIKA_PROJECTILE.get(), PikaProjectileRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("yonko_atmosphere", YonkoModernHudOverlay.HUD_ATMOSPHERE);
        event.registerAboveAll("yonko_modern_dock", YonkoModernHudOverlay.HUD_MODERN_DOCK);
        event.registerAboveAll("yonko_cast_bar", YonkoCastBarOverlay.HUD_CAST_BAR);
        event.registerAboveAll("yonko_impact_frame", YonkoModernHudOverlay.HUD_IMPACT_FRAME);
    }
}
