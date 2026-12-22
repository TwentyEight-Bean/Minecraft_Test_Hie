package com.hiefruit.network;

import com.hiefruit.config.HieConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class RequestOpenHieConfigC2S {
    public RequestOpenHieConfigC2S() {}
    public static void encode(RequestOpenHieConfigC2S m, FriendlyByteBuf b) {}
    public static RequestOpenHieConfigC2S decode(FriendlyByteBuf b) { return new RequestOpenHieConfigC2S(); }
    public static void handle(RequestOpenHieConfigC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) sendOpenGuiTo(sp);
        ctx.get().setPacketHandled(true);
    }

    public static void sendOpenGuiTo(ServerPlayer sp) {
        boolean canEdit = sp.hasPermissions(2)
                || (sp.getServer() != null && sp.getServer().isSingleplayerOwner(sp.getGameProfile()));
        HieNetwork.sendToPlayer(new OpenHieConfigGuiS2C(
                HieConfig.DAMAGE_MULTIPLIER.get(),
                HieConfig.COOLDOWN_MULTIPLIER.get(),
                HieConfig.DESTRUCTION_LEVEL.get(),
                HieConfig.PROTECT_TILE_ENTITIES.get(),
                HieConfig.CAMERA_SHAKE_PERCENT.get(),
                HieConfig.SHOW_DAMAGE_NUMBERS.get(),
                canEdit
        ), sp);
    }
}
