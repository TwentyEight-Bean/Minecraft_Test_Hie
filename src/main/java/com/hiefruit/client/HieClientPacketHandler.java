package com.hiefruit.client;

import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.client.gui.HieConfigScreen;
import com.hiefruit.network.HieDamageNumberS2C;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.OpenHieConfigGuiS2C;
import com.hiefruit.network.SyncHieClientConfigS2C;
import com.hiefruit.network.SyncHieDataS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class HieClientPacketHandler {
    private HieClientPacketHandler() {}

    public static void handleSync(SyncHieDataS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(m.entityId);
        if (e == null) return;
        e.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
            d.setHasFruit(m.hasFruit);
            d.setAbsoluteZero(m.absoluteZero);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV);
            d.setCdR(m.cdR); d.setCdF(m.cdF); d.setCdSaber(m.cdSaber);
            d.setCdReflex(m.cdReflex); d.setReflexFlashTicks(m.reflexFlashTicks);
            d.setM1Combo(m.m1Combo); d.setM1AnimTicks(m.m1AnimTicks);
            d.setChargingZ(m.chargingZ); d.setPartisanOvercharged(m.partisanOvercharged);
            d.setZChargeTicks(m.zChargeTicks);
            d.setPartisanVolleyLeft(m.partisanVolleyLeft);
            d.setPartisanVolleyMax(m.partisanVolleyMax);
            d.setPheasantTicks(m.pheasantTicks);
            d.setGlovePhase(m.glovePhase); d.setGloveTicks(m.gloveTicks);
            d.setMeteorPhase(m.meteorPhase); d.setMeteorTicks(m.meteorTicks);
            d.setMeteorChargeRatio(m.meteorChargeRatio);
            d.setIceAgeCastTicks(m.iceAgeCastTicks);
            d.setIceAgeDomainTicks(m.iceAgeDomainTicks);
            d.setIceAgeCollapseTicks(m.iceAgeCollapseTicks);
            d.setIceAgeCenter(m.iceAgeX, m.iceAgeY, m.iceAgeZ);
            d.setGlideActive(m.glideActive); d.setGlideTicks(m.glideTicks);
        });
    }

    public static void handleEffect(HieEffectS2C m) { HieClientVfxState.handleEffect(m); }
    public static void handleDamageNumber(HieDamageNumberS2C m) { HieClientVfxState.addDamagePopup(m); }
    public static void handleConfigSync(SyncHieClientConfigS2C m) {
        HieClientVfxState.clientCameraShakeScale = Math.max(0.0F, Math.min(1.0F, m.cameraShakePercent / 100.0F));
    }
    public static void openConfigGui(OpenHieConfigGuiS2C m) {
        Minecraft.getInstance().setScreen(new HieConfigScreen(m));
    }
}
