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
    public final String skillOverrides;

    public SyncClientConfigS2C(int cameraShakePercent, boolean hudLeftSide, boolean epicFightYieldM1) {
        this(cameraShakePercent, hudLeftSide, epicFightYieldM1, "");
    }

    public SyncClientConfigS2C(int cameraShakePercent, boolean hudLeftSide, boolean epicFightYieldM1, String skillOverrides) {
        this.cameraShakePercent = cameraShakePercent;
        this.hudLeftSide = hudLeftSide;
        this.epicFightYieldM1 = epicFightYieldM1;
        this.skillOverrides = skillOverrides != null ? skillOverrides : "";
    }

    public static void encode(SyncClientConfigS2C m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.cameraShakePercent); buf.writeBoolean(m.hudLeftSide);
        buf.writeBoolean(m.epicFightYieldM1); buf.writeUtf(m.skillOverrides, 4096);
    }
    public static SyncClientConfigS2C decode(FriendlyByteBuf buf) {
        return new SyncClientConfigS2C(buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readUtf(4096));
    }
    public static void handle(SyncClientConfigS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.handleClientConfigSync(m));
        ctx.get().setPacketHandled(true);
    }
}
