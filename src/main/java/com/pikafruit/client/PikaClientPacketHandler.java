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
            d.setSolarRadiance(m.solarRadiance);
            d.setCdM1(m.cdM1); d.setCdZ(m.cdZ); d.setCdX(m.cdX);
            d.setCdC(m.cdC); d.setCdG(m.cdG); d.setCdV(m.cdV);
            d.setCdR(m.cdR); d.setCdF(m.cdF); d.setCdB(m.cdB);
            d.setCdSword(m.cdSword); d.setCdReflex(m.cdReflex);
            d.setReflexFlashTicks(m.reflexFlashTicks);
            d.setM1Combo(m.m1Combo); d.setM1AnimTicks(m.m1AnimTicks);
            d.setChargingZ(m.chargingZ); d.setZChargeTicks(m.zChargeTicks);
            d.setZRecoilTicks(m.zRecoilTicks); d.setSweepTicks(m.sweepTicks);
            d.setXPhase(m.xPhase); d.setXTicks(m.xTicks);
            d.setHoldingC(m.holdingC); d.setCHoldTicks(m.cHoldTicks);
            d.setCPhase(m.cPhase); d.setCTicks(m.cTicks); d.setCMode(m.cMode);
            d.setGPhase(m.gPhase); d.setGTicks(m.gTicks);
            d.setVTicks(m.vTicks);
            d.setRTicks(m.rTicks); d.setRRecastTicks(m.rRecastTicks);
            d.setRCenter(m.rCenterX, m.rCenterY, m.rCenterZ);
            d.setFStacks(m.fStacks); d.setFRechargeTicks(m.fRechargeTicks); d.setFAirHoverTicks(m.fAirHoverTicks);
            d.setBPhase(m.bPhase); d.setBTicks(m.bTicks); d.setBSeed(m.bSeed); d.setBLookYaw(m.bLookYaw);
            d.setBOrigin(m.bCenterX, m.bCenterY, m.bCenterZ, m.bApexY);
            d.setMarkCount(m.markCount);
            d.setMarkEntityIds(m.markEntityId0, m.markEntityId1, m.markEntityId2);
        });
    }

    public static void handleEffect(PikaEffectS2C m) {
        PikaClientVfxState.handleEffect(m);
    }
}
