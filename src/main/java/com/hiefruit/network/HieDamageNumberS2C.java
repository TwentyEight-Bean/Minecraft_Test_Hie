package com.hiefruit.network;

import com.hiefruit.client.HieClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HieDamageNumberS2C {
    public static final int STYLE_NORMAL = 0;
    public static final int STYLE_FROST = 1;
    public static final int STYLE_SHATTER_CRIT = 2;

    public final double x, y, z;
    public final float amount;
    public final int style;
    public final int attackerId;

    public HieDamageNumberS2C(double x, double y, double z, float amount, int style, int attackerId) {
        this.x = x; this.y = y; this.z = z;
        this.amount = amount; this.style = style; this.attackerId = attackerId;
    }

    public static void encode(HieDamageNumberS2C m, FriendlyByteBuf b) {
        b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
        b.writeFloat(m.amount); b.writeVarInt(m.style); b.writeVarInt(m.attackerId);
    }

    public static HieDamageNumberS2C decode(FriendlyByteBuf b) {
        return new HieDamageNumberS2C(b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readVarInt(), b.readVarInt());
    }

    public static void handle(HieDamageNumberS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HieClientPacketHandler.handleDamageNumber(m));
        ctx.get().setPacketHandled(true);
    }
}
