package com.pikafruit.network;

import com.pikafruit.client.PikaClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Goi tin VFX Pika gon nhe & xac dinh (Deterministic seed + compact endpoints -> 0 spam tung hat!).
 */
public class PikaEffectS2C {
    public static final int FX_BEAM = 0;            // Tia laser 4 lop tu (x,y,z) -> (tx,ty,tz), scale=width, extra=stage
    public static final int FX_MIRROR_PORTAL = 1;   // Guong luc giac Yata no Kagami
    public static final int FX_AFTERIMAGE = 2;      // Bong anh sang vang tai (x,y,z), yaw=playerYaw
    public static final int FX_SHOCKWAVE = 3;       // Vong xung kich vang tai (x,y,z), scale=radius
    public static final int FX_SOLAR_FLASH = 4;     // [G] Solar Flash quanh (x,y,z)
    public static final int FX_YASAKANI_STREAK = 5; // Tia mua anh sang tu (x,y,z) -> (tx,ty,tz)
    public static final int FX_TENRAI_WAVE = 6;     // Dot 10 tia Tenrai (deterministic seed = extra, scale = radius)
    public static final int FX_TENRAI_FINAL = 7;    // Cu no trung tam ket lieu Tenrai + optional amber Sakuga
    public static final int FX_PLAYER_VELOCITY = 8; // Dong bo van toc cho client
    public static final int FX_CAMERA_SHAKE = 9;    // Rung camera cuc bo
    public static final int FX_SWORD_ARC = 10;      // Vet chem kiem Ama no Murakumo

    public final int effectType;
    public final double x, y, z;
    public final double tx, ty, tz;
    public final float scale;
    public final int durationTicks;
    public final float yaw;
    public final int extra;

    public PikaEffectS2C(int effectType, double x, double y, double z, float scale, int durationTicks) {
        this(effectType, x, y, z, x, y, z, scale, durationTicks, 0.0F, 0);
    }

    public PikaEffectS2C(int effectType, double x, double y, double z,
                         double tx, double ty, double tz,
                         float scale, int durationTicks, float yaw, int extra) {
        this.effectType = effectType;
        this.x = x; this.y = y; this.z = z;
        this.tx = tx; this.ty = ty; this.tz = tz;
        this.scale = scale;
        this.durationTicks = durationTicks;
        this.yaw = yaw;
        this.extra = extra;
    }

    private PikaEffectS2C(FriendlyByteBuf b) {
        this.effectType = b.readVarInt();
        this.x = b.readDouble(); this.y = b.readDouble(); this.z = b.readDouble();
        this.tx = b.readDouble(); this.ty = b.readDouble(); this.tz = b.readDouble();
        this.scale = b.readFloat();
        this.durationTicks = b.readVarInt();
        this.yaw = b.readFloat();
        this.extra = b.readInt();
    }

    public static void encode(PikaEffectS2C m, FriendlyByteBuf b) {
        b.writeVarInt(m.effectType);
        b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
        b.writeDouble(m.tx); b.writeDouble(m.ty); b.writeDouble(m.tz);
        b.writeFloat(m.scale);
        b.writeVarInt(m.durationTicks);
        b.writeFloat(m.yaw);
        b.writeInt(m.extra);
    }

    public static PikaEffectS2C decode(FriendlyByteBuf b) { return new PikaEffectS2C(b); }

    public static void handle(PikaEffectS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PikaClientPacketHandler.handleEffect(m));
        ctx.get().setPacketHandled(true);
    }
}
