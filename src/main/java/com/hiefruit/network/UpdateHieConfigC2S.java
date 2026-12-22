package com.hiefruit.network;

import com.hiefruit.config.HieConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class UpdateHieConfigC2S {
    private final double dmgMult, cdMult;
    private final int destructionLevel, shakePct;
    private final boolean protectTile, showDmg;

    public UpdateHieConfigC2S(double dmgMult, double cdMult, int destructionLevel,
                              boolean protectTile, int shakePct, boolean showDmg) {
        this.dmgMult = dmgMult; this.cdMult = cdMult; this.destructionLevel = destructionLevel;
        this.protectTile = protectTile; this.shakePct = shakePct; this.showDmg = showDmg;
    }

    public static void encode(UpdateHieConfigC2S m, FriendlyByteBuf b) {
        b.writeDouble(m.dmgMult); b.writeDouble(m.cdMult); b.writeVarInt(m.destructionLevel);
        b.writeBoolean(m.protectTile); b.writeVarInt(m.shakePct); b.writeBoolean(m.showDmg);
    }

    public static UpdateHieConfigC2S decode(FriendlyByteBuf b) {
        return new UpdateHieConfigC2S(b.readDouble(), b.readDouble(), b.readVarInt(),
                b.readBoolean(), b.readVarInt(), b.readBoolean());
    }

    public static void handle(UpdateHieConfigC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) {
            boolean canEdit = sp.hasPermissions(2)
                    || (sp.getServer() != null && sp.getServer().isSingleplayerOwner(sp.getGameProfile()));
            if (!canEdit) {
                sp.displayClientMessage(Component.literal("[Hie Config] Can quyen OP de luu!").withStyle(ChatFormatting.RED), false);
            } else {
                HieConfig.DAMAGE_MULTIPLIER.set(Math.max(0.25, Math.min(5.0, m.dmgMult)));
                HieConfig.COOLDOWN_MULTIPLIER.set(Math.max(0.10, Math.min(3.0, m.cdMult)));
                HieConfig.DESTRUCTION_LEVEL.set(Math.max(0, Math.min(3, m.destructionLevel)));
                HieConfig.PROTECT_TILE_ENTITIES.set(m.protectTile);
                int sh = Math.max(0, Math.min(100, m.shakePct));
                HieConfig.CAMERA_SHAKE_PERCENT.set(sh);
                HieConfig.SHOW_DAMAGE_NUMBERS.set(m.showDmg);
                HieConfig.COMMON_SPEC.save();
                HieNetwork.sendToAll(new SyncHieClientConfigS2C(sh));
                sp.displayClientMessage(Component.literal("[Hie Hie Config] Da luu cai dat!").withStyle(ChatFormatting.AQUA), false);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
