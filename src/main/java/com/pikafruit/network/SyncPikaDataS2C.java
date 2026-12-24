package com.pikafruit.network;

import com.pikafruit.capability.IPikaData;
import com.pikafruit.client.PikaClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPikaDataS2C {
    public final int entityId;
    public final boolean hasFruit;
    public final int photonEnergy;
    public final int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdB, cdSword, cdReflex, reflexFlashTicks, ultLockoutTicks;
    public final int m1Combo, m1AnimTicks;
    public final int zState, zChargeTicks;
    public final int xPhase, xTicks;
    public final int cPhase, cTicks, cTargetCount, cStageIndex;
    public final int vTicks, vSeed;
    public final int rTicks, rRecastTicks, rSeed;
    public final double rCenterX, rCenterY, rCenterZ;
    public final boolean glideActive;
    public final int glideTicks;
    public final int bPhase, bTicks, bSeed, bGateCount;
    public final double bCenterX, bCenterY, bCenterZ, bApexY;
    public final int markCount, markEntityId0, markEntityId1, markEntityId2;

    public SyncPikaDataS2C(int entityId, IPikaData d) {
        this.entityId = entityId;
        this.hasFruit = d.hasFruit();
        this.photonEnergy = d.getPhotonEnergy();
        this.cdM1 = d.getCdM1(); this.cdZ = d.getCdZ(); this.cdX = d.getCdX();
        this.cdC = d.getCdC(); this.cdG = d.getCdG(); this.cdV = d.getCdV();
        this.cdR = d.getCdR(); this.cdF = d.getCdF(); this.cdB = d.getCdB();
        this.cdSword = d.getCdSword(); this.cdReflex = d.getCdReflex();
        this.reflexFlashTicks = d.getReflexFlashTicks(); this.ultLockoutTicks = d.getUltLockoutTicks();
        this.m1Combo = d.getM1Combo(); this.m1AnimTicks = d.getM1AnimTicks();
        this.zState = d.getZState(); this.zChargeTicks = d.getZChargeTicks();
        this.xPhase = d.getXPhase(); this.xTicks = d.getXTicks();
        this.cPhase = d.getCPhase(); this.cTicks = d.getCTicks();
        this.cTargetCount = d.getCTargetCount(); this.cStageIndex = d.getCStageIndex();
        this.vTicks = d.getVTicks(); this.vSeed = d.getVSeed();
        this.rTicks = d.getRTicks(); this.rRecastTicks = d.getRRecastTicks(); this.rSeed = d.getRSeed();
        this.rCenterX = d.getRCenterX(); this.rCenterY = d.getRCenterY(); this.rCenterZ = d.getRCenterZ();
        this.glideActive = d.isGlideActive(); this.glideTicks = d.getGlideTicks();
        this.bPhase = d.getBPhase(); this.bTicks = d.getBTicks();
        this.bSeed = d.getBSeed(); this.bGateCount = d.getBGateCount();
        this.bCenterX = d.getBCenterX(); this.bCenterY = d.getBCenterY(); this.bCenterZ = d.getBCenterZ();
        this.bApexY = d.getBApexY();
        this.markCount = d.getMarkCount();
        this.markEntityId0 = d.getMarkEntityId0(); this.markEntityId1 = d.getMarkEntityId1(); this.markEntityId2 = d.getMarkEntityId2();
    }

    private SyncPikaDataS2C(FriendlyByteBuf b) {
        this.entityId = b.readVarInt();
        this.hasFruit = b.readBoolean();
        this.photonEnergy = b.readVarInt();
        this.cdM1 = b.readVarInt(); this.cdZ = b.readVarInt(); this.cdX = b.readVarInt();
        this.cdC = b.readVarInt(); this.cdG = b.readVarInt(); this.cdV = b.readVarInt();
        this.cdR = b.readVarInt(); this.cdF = b.readVarInt(); this.cdB = b.readVarInt();
        this.cdSword = b.readVarInt(); this.cdReflex = b.readVarInt();
        this.reflexFlashTicks = b.readVarInt(); this.ultLockoutTicks = b.readVarInt();
        this.m1Combo = b.readVarInt(); this.m1AnimTicks = b.readVarInt();
        this.zState = b.readVarInt(); this.zChargeTicks = b.readVarInt();
        this.xPhase = b.readVarInt(); this.xTicks = b.readVarInt();
        this.cPhase = b.readVarInt(); this.cTicks = b.readVarInt();
        this.cTargetCount = b.readVarInt(); this.cStageIndex = b.readVarInt();
        this.vTicks = b.readVarInt(); this.vSeed = b.readInt();
        this.rTicks = b.readVarInt(); this.rRecastTicks = b.readVarInt(); this.rSeed = b.readInt();
        this.rCenterX = b.readDouble(); this.rCenterY = b.readDouble(); this.rCenterZ = b.readDouble();
        this.glideActive = b.readBoolean(); this.glideTicks = b.readVarInt();
        this.bPhase = b.readVarInt(); this.bTicks = b.readVarInt();
        this.bSeed = b.readInt(); this.bGateCount = b.readVarInt();
        this.bCenterX = b.readDouble(); this.bCenterY = b.readDouble(); this.bCenterZ = b.readDouble();
        this.bApexY = b.readDouble();
        this.markCount = b.readVarInt();
        this.markEntityId0 = b.readInt(); this.markEntityId1 = b.readInt(); this.markEntityId2 = b.readInt();
    }

    public static void encode(SyncPikaDataS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.entityId);
        b.writeBoolean(m.hasFruit);
        b.writeVarInt(m.photonEnergy);
        b.writeVarInt(m.cdM1); b.writeVarInt(m.cdZ); b.writeVarInt(m.cdX);
        b.writeVarInt(m.cdC); b.writeVarInt(m.cdG); b.writeVarInt(m.cdV);
        b.writeVarInt(m.cdR); b.writeVarInt(m.cdF); b.writeVarInt(m.cdB);
        b.writeVarInt(m.cdSword); b.writeVarInt(m.cdReflex);
        b.writeVarInt(m.reflexFlashTicks); b.writeVarInt(m.ultLockoutTicks);
        b.writeVarInt(m.m1Combo); b.writeVarInt(m.m1AnimTicks);
        b.writeVarInt(m.zState); b.writeVarInt(m.zChargeTicks);
        b.writeVarInt(m.xPhase); b.writeVarInt(m.xTicks);
        b.writeVarInt(m.cPhase); b.writeVarInt(m.cTicks);
        b.writeVarInt(m.cTargetCount); b.writeVarInt(m.cStageIndex);
        b.writeVarInt(m.vTicks); b.writeInt(m.vSeed);
        b.writeVarInt(m.rTicks); b.writeVarInt(m.rRecastTicks); b.writeInt(m.rSeed);
        b.writeDouble(m.rCenterX); b.writeDouble(m.rCenterY); b.writeDouble(m.rCenterZ);
        b.writeBoolean(m.glideActive); b.writeVarInt(m.glideTicks);
        b.writeVarInt(m.bPhase); b.writeVarInt(m.bTicks);
        b.writeInt(m.bSeed); b.writeVarInt(m.bGateCount);
        b.writeDouble(m.bCenterX); b.writeDouble(m.bCenterY); b.writeDouble(m.bCenterZ);
        b.writeDouble(m.bApexY);
        b.writeVarInt(m.markCount);
        b.writeInt(m.markEntityId0); b.writeInt(m.markEntityId1); b.writeInt(m.markEntityId2);
    }

    public static SyncPikaDataS2C decode(FriendlyByteBuf b) { return new SyncPikaDataS2C(b); }

    public static void handle(SyncPikaDataS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PikaClientPacketHandler.handleSync(m));
        ctx.get().setPacketHandled(true);
    }
}
