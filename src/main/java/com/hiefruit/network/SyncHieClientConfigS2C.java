package com.hiefruit.network;

import com.hiefruit.client.HieClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncHieClientConfigS2C {
    public final int cameraShakePercent;
    public SyncHieClientConfigS2C(int pct) { this.cameraShakePercent = pct; }
    public static void encode(SyncHieClientConfigS2C m, FriendlyByteBuf b) { b.writeVarInt(m.cameraShakePercent); }
    public static SyncHieClientConfigS2C decode(FriendlyByteBuf b) { return new SyncHieClientConfigS2C(b.readVarInt()); }
    public static void handle(SyncHieClientConfigS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HieClientPacketHandler.handleConfigSync(m));
        ctx.get().setPacketHandled(true);
    }
}
