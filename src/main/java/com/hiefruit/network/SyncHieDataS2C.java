package com.hiefruit.network;

import com.hiefruit.capability.IHieData;
import com.hiefruit.client.HieClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncHieDataS2C {
    public final int entityId;
    public final boolean hasFruit;
    public final int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdReflex, reflexFlashTicks;
    public final int m1Combo, m1AnimTicks;
    public final boolean chargingZ;
    public final int zChargeTicks, pheasantTicks;
    public final int glovePhase, gloveTicks;
    public final int iceAgePhase, iceAgeTicks;
    public final boolean glideActive;
    public final int glideTicks;

    public SyncHieDataS2C(int entityId, IHieData d) {
        this.entityId = entityId;
        this.hasFruit = d.hasFruit();
        this.cdM1 = d.getCdM1(); this.cdZ = d.getCdZ(); this.cdX = d.getCdX();
        this.cdC = d.getCdC(); this.cdG = d.getCdG(); this.cdV = d.getCdV();
        this.cdR = d.getCdR(); this.cdF = d.getCdF();
        this.cdReflex = d.getCdReflex(); this.reflexFlashTicks = d.getReflexFlashTicks();
        this.m1Combo = d.getM1Combo(); this.m1AnimTicks = d.getM1AnimTicks();
        this.chargingZ = d.isChargingZ(); this.zChargeTicks = d.getZChargeTicks();
        this.pheasantTicks = d.getPheasantTicks();
        this.glovePhase = d.getGlovePhase(); this.gloveTicks = d.getGloveTicks();
        this.iceAgePhase = d.getIceAgePhase(); this.iceAgeTicks = d.getIceAgeTicks();
        this.glideActive = d.isGlideActive(); this.glideTicks = d.getGlideTicks();
    }

    private SyncHieDataS2C(FriendlyByteBuf b) {
        this.entityId = b.readVarInt();
        this.hasFruit = b.readBoolean();
        this.cdM1 = b.readVarInt(); this.cdZ = b.readVarInt(); this.cdX = b.readVarInt();
        this.cdC = b.readVarInt(); this.cdG = b.readVarInt(); this.cdV = b.readVarInt();
        this.cdR = b.readVarInt(); this.cdF = b.readVarInt();
        this.cdReflex = b.readVarInt(); this.reflexFlashTicks = b.readVarInt();
        this.m1Combo = b.readVarInt(); this.m1AnimTicks = b.readVarInt();
        this.chargingZ = b.readBoolean(); this.zChargeTicks = b.readVarInt();
        this.pheasantTicks = b.readVarInt();
        this.glovePhase = b.readVarInt(); this.gloveTicks = b.readVarInt();
        this.iceAgePhase = b.readVarInt(); this.iceAgeTicks = b.readVarInt();
        this.glideActive = b.readBoolean(); this.glideTicks = b.readVarInt();
    }

    public static void encode(SyncHieDataS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.entityId);
        b.writeBoolean(m.hasFruit);
        b.writeVarInt(m.cdM1); b.writeVarInt(m.cdZ); b.writeVarInt(m.cdX);
        b.writeVarInt(m.cdC); b.writeVarInt(m.cdG); b.writeVarInt(m.cdV);
        b.writeVarInt(m.cdR); b.writeVarInt(m.cdF);
        b.writeVarInt(m.cdReflex); b.writeVarInt(m.reflexFlashTicks);
        b.writeVarInt(m.m1Combo); b.writeVarInt(m.m1AnimTicks);
        b.writeBoolean(m.chargingZ); b.writeVarInt(m.zChargeTicks);
        b.writeVarInt(m.pheasantTicks);
        b.writeVarInt(m.glovePhase); b.writeVarInt(m.gloveTicks);
        b.writeVarInt(m.iceAgePhase); b.writeVarInt(m.iceAgeTicks);
        b.writeBoolean(m.glideActive); b.writeVarInt(m.glideTicks);
    }

    public static SyncHieDataS2C decode(FriendlyByteBuf b) { return new SyncHieDataS2C(b); }
    public static void handle(SyncHieDataS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HieClientPacketHandler.handleSync(m));
        ctx.get().setPacketHandled(true);
    }
}
