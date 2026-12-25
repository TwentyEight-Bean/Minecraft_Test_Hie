package com.magufruit.client;

import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.gui.MaguConfigScreen;
import com.magufruit.config.SkillBalanceConfig;
import com.magufruit.network.MaguDamageNumberS2C;
import com.magufruit.network.MaguEffectS2C;
import com.magufruit.network.OpenConfigGuiS2C;
import com.magufruit.network.SyncClientConfigS2C;
import com.magufruit.network.SyncMaguDataS2C;
import com.yonkofruits.core.SyncYonkoCoreS2C;
import com.yonkofruits.core.YonkoCoreProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class MaguClientPacketHandler {
    private MaguClientPacketHandler() {}

    public static void handleSync(SyncMaguDataS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(m.entityId);
        if (e == null) return;
        e.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
            d.setHasFruit(m.hasFruit);
            d.setCoreHeat(m.coreHeat);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV);
            d.setCdR(m.cdR); d.setCdF(m.cdF); d.setCdReflex(m.cdReflex);
            d.setM1Combo(m.m1Combo);
            d.setChargingSkill(m.chargingSkill);
            d.setChargeTicks(m.chargeTicks);
            d.setHoundPhase(m.houndPhase);
            d.setHoundTicks(m.houndTicks);
            d.setHoundTargetId(m.houndTargetId);
            d.setHoundTapAnimTicks(m.houndTapAnimTicks);
            d.setMeigoPhase(m.meigoPhase);
            d.setMeigoTicks(m.meigoTicks);
            d.setMeigoTargetId(m.meigoTargetId);
            d.setEruptionTicks(m.eruptionTicks);
            d.setStormTicks(m.stormTicks);
            d.setDomainCastTicks(m.domainCastTicks);
            d.setDomainPullTicks(m.domainPullTicks);
            d.setDomainTicks(m.domainTicks);
            d.setDomainCenter(m.domainX, m.domainY, m.domainZ);
            d.setSurgeActive(m.surgeActive);
            d.setSurgeTicks(m.surgeTicks);
            d.setReflexFlashTicks(m.reflexFlashTicks);
        });
    }

    public static void handleCoreSync(SyncYonkoCoreS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(m.entityId);
        if (e == null) return;
        e.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(d -> {
            d.setEnergy(m.energy);
            d.setGlobalCooldown(m.globalCooldown);
        });
    }

    public static void handleEffect(MaguEffectS2C m) {
        MaguClientVfxState.handleEffect(m.effectType, m.x, m.y, m.z, m.intensity, m.durationTicks, m.yaw);
    }

    public static void handleDamageNumber(MaguDamageNumberS2C m) {
        MaguClientVfxState.addDamagePopup(m);
    }

    public static void handleClientConfigSync(SyncClientConfigS2C m) {
        MaguClientVfxState.clientCameraShakeScale = Math.max(0.0F, Math.min(1.0F, m.cameraShakePercent / 100.0F));
        MaguClientVfxState.hudLeftSide = m.hudLeftSide;
        MaguClientVfxState.epicFightYieldM1 = m.epicFightYieldM1;
    }

    public static void openConfigGui(OpenConfigGuiS2C m) {
        SkillBalanceConfig.deserialize(m.skillOverrides);
        Minecraft.getInstance().setScreen(new MaguConfigScreen(m));
    }
}
