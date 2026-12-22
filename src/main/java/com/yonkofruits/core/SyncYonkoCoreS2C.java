package com.yonkofruits.core;

import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncYonkoCoreS2C {
    public final int entityId;
    public final float energy;
    public final int globalCooldown;

    public SyncYonkoCoreS2C(int entityId, IYonkoCoreData d) {
        this.entityId = entityId; this.energy = d.getEnergy(); this.globalCooldown = d.getGlobalCooldown();
    }
    private SyncYonkoCoreS2C(FriendlyByteBuf b) {
        this.entityId = b.readVarInt(); this.energy = b.readFloat(); this.globalCooldown = b.readVarInt();
    }
    public static void encode(SyncYonkoCoreS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.entityId); b.writeFloat(m.energy); b.writeVarInt(m.globalCooldown);
    }
    public static SyncYonkoCoreS2C decode(FriendlyByteBuf b) { return new SyncYonkoCoreS2C(b); }
    public static void handle(SyncYonkoCoreS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.handleCoreSync(m));
        ctx.get().setPacketHandled(true);
    }
}
