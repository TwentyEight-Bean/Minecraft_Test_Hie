package com.hiefruit.network;

import com.hiefruit.client.HieClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class OpenHieConfigGuiS2C {
    public final double dmgMult, cdMult;
    public final int destructionLevel, shakePct;
    public final boolean protectTile, showDmg, canEdit;

    public OpenHieConfigGuiS2C(double dmgMult, double cdMult, int destructionLevel,
                               boolean protectTile, int shakePct, boolean showDmg, boolean canEdit) {
        this.dmgMult = dmgMult; this.cdMult = cdMult; this.destructionLevel = destructionLevel;
        this.protectTile = protectTile; this.shakePct = shakePct; this.showDmg = showDmg; this.canEdit = canEdit;
    }

    public static void encode(OpenHieConfigGuiS2C m, FriendlyByteBuf b) {
        b.writeDouble(m.dmgMult); b.writeDouble(m.cdMult); b.writeVarInt(m.destructionLevel);
        b.writeBoolean(m.protectTile); b.writeVarInt(m.shakePct); b.writeBoolean(m.showDmg); b.writeBoolean(m.canEdit);
    }

    public static OpenHieConfigGuiS2C decode(FriendlyByteBuf b) {
        return new OpenHieConfigGuiS2C(b.readDouble(), b.readDouble(), b.readVarInt(),
                b.readBoolean(), b.readVarInt(), b.readBoolean(), b.readBoolean());
    }

    public static void handle(OpenHieConfigGuiS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HieClientPacketHandler.openConfigGui(m));
        ctx.get().setPacketHandled(true);
    }
}
