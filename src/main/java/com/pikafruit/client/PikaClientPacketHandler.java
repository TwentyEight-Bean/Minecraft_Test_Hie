package com.pikafruit.client;

import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.network.SyncPikaDataS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class PikaClientPacketHandler {
    private PikaClientPacketHandler() {}

    public static void handleSync(SyncPikaDataS2C m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(m.entityId);
        if (e == null) return;
        e.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
            d.setHasFruit(m.hasFruit);
            d.setPhotonEnergy(m.photonEnergy);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV);
            d.setCdR(m.cdR); d.setCdF(m.cdF); d.setCdB(m.cdB);
            d.setCdSword(m.cdSword); d.setCdReflex(m.cdReflex);
            d.setReflexFlashTicks(m.reflexFlashTicks); d.setUltLockoutTicks(m.ultLockoutTicks);
            d.setM1Combo(m.m1Combo); d.setM1AnimTicks(m.m1AnimTicks);
            d.setZState(m.zState); d.setZChargeTicks(m.zChargeTicks);
            d.setXPhase(m.xPhase); d.setXTicks(m.xTicks);
            d.setCPhase(m.cPhase); d.setCTicks(m.cTicks);
            d.setCTargetCount(m.cTargetCount); d.setCStageIndex(m.cStageIndex);
            d.setVTicks(m.vTicks); d.setVSeed(m.vSeed);
            d.setRTicks(m.rTicks); d.setRRecastTicks(m.rRecastTicks); d.setRSeed(m.rSeed);
            d.setRCenter(m.rCenterX, m.rCenterY, m.rCenterZ);
            d.setGlideActive(m.glideActive); d.setGlideTicks(m.glideTicks);
            d.setBPhase(m.bPhase); d.setBTicks(m.bTicks);
            d.setBSeed(m.bSeed); d.setBGateCount(m.bGateCount);
            d.setBOrigin(m.bCenterX, m.bCenterY, m.bCenterZ, m.bApexY);
            d.setMarkCount(m.markCount);
            d.setMarkEntityIds(m.markEntityId0, m.markEntityId1, m.markEntityId2);
        });
    }

    public static void handleEffect(PikaEffectS2C m) {
        PikaClientVfxState.handleEffect(m);
    }
}
