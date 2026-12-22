package com.hiefruit.network;

import com.hiefruit.client.HieClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HieEffectS2C {
    public static final int FX_ICE_SLASH_4X4 = 1;       // Flipbook 4x4 chem Ice Saber
    public static final int FX_EROSION_CLOUD = 2;       // Khoi lanh & suong bang tan mem (Layer 6)
    public static final int FX_GROUND_CRESCENT = 3;     // Vong song luoi liem bam mat dat
    public static final int FX_SHATTER_BURST = 4;       // Vo tinh the 3D nhanh
    public static final int FX_HAKI_FROST_BURST = 5;    // Haki Ba Vuong 2-Pass gon sac (radius ~9.5b)
    public static final int FX_ICE_AGE_WAVE = 6;        // Lan toa Ky Bang Ha + Blizzard Sky
    public static final int FX_CAMERA_SHAKE = 7;
    public static final int FX_PLAYER_VELOCITY = 8;
    public static final int FX_LAYERED_EXPLOSION = 9;   // HE THONG NO BANG 6 LOP CHUAN REFERENCE (Core -> Inner Ring -> Shards -> Radial Blocks -> Outer Ring -> Frost Mist & Snowflakes!)
    public static final int FX_ICE_AGE_CATACLYSM = 10;  // Dai No 6 Lop Cap Do Lanh Dia [R]!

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
