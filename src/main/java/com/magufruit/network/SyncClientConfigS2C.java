package com.magufruit.network;

import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncClientConfigS2C {
    public final int cameraShakePercent;
    public final boolean hudLeftSide;
    public final boolean epicFightYieldM1;

    public SyncClientConfigS2C(int cameraShakePercent, boolean hudLeftSide, boolean epicFightYieldM1) {
        this.cameraShakePercent = cameraShakePercent;
        this.hudLeftSide = hudLeftSide;
        this.epicFightYieldM1 = epicFightYieldM1;
    }

    public static void encode(SyncClientConfigS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.cameraShakePercent); buf.writeBoolean(m.hudLeftSide); buf.writeBoolean(m.epicFightYieldM1);
    }
    public static SyncClientConfigS2C decode(FriendlyByteBuf buf) {
        return new SyncClientConfigS2C(buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
    }
    public static void handle(SyncClientConfigS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.handleClientConfigSync(m));
        ctx.get().setPacketHandled(true);
    }
}
