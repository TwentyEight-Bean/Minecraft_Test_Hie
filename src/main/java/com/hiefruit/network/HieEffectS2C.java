package com.hiefruit.network;

import com.hiefruit.client.HieClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HieEffectS2C {
    public static final int FX_ICE_SLASH_4X4 = 1;
    public static final int FX_EROSION_CLOUD = 2;
    public static final int FX_GROUND_CRESCENT = 3;
    public static final int FX_SHATTER_BURST = 4;
    public static final int FX_HAKI_FROST_BURST = 5;
    public static final int FX_ICE_AGE_WAVE = 6;
    public static final int FX_CAMERA_SHAKE = 7;
    public static final int FX_PLAYER_VELOCITY = 8;
    public static final int FX_GLACIER_PILLAR = 9;      // Cot bang dong cuc khong lo (28..36b) cho [G] & [R]!
    public static final int FX_SKATE_FIN_TRAIL = 10;
    public static final int FX_ICE_AGE_CATACLYSM = 11;  // Dai No Ky Bang Ha doc ban (Prismatic Cryo Shock-Lens + Cathedral Shatter!)    // Vay bang 3D nhap nho moc sau chan luc luot [F]!

    public final int effectType;
    public final double x, y, z;
    public final float scale;
    public final int durationTicks;
    public final float yaw;

    public HieEffectS2C(int effectType, double x, double y, double z, float scale, int durationTicks) {
        this(effectType, x, y, z, scale, durationTicks, 0.0F);
    }

    public HieEffectS2C(int effectType, double x, double y, double z, float scale, int durationTicks, float yaw) {
        this.effectType = effectType;
        this.x = x; this.y = y; this.z = z;
        this.scale = scale;
        this.durationTicks = durationTicks;
        this.yaw = yaw;
    }

    public static void encode(HieEffectS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.effectType);
        b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
        b.writeFloat(m.scale);
        b.writeVarInt(m.durationTicks);
        b.writeFloat(m.yaw);
    }

    public static HieEffectS2C decode(FriendlyByteBuf b) {
        return new HieEffectS2C(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readVarInt(), b.readFloat());
    }

    public static void handle(HieEffectS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HieClientPacketHandler.handleEffect(m));
        ctx.get().setPacketHandled(true);
    }
}
