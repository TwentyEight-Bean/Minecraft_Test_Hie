package com.pikafruit.network;

import com.pikafruit.client.PikaClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PikaEffectS2C {
    public static final int FX_VOLUMETRIC_LASER = 0;   // Tia Laser 3D da vo + dai xoan + sao lap lanh
    public static final int FX_STAR_DOME_BLAST  = 1;   // CHUAN ANH MAU: Chop '+' truoc -> Cau Vang -> Vo Pixel -> Dau '+' Khong Lo!
    public static final int FX_OCT_MIRROR       = 2;   // Guong 8 canh Yata no Kagami / Cong Gilgamesh
    public static final int FX_AFTERIMAGE       = 3;   // Bong hu anh vang + chop sao khi dich chuyen
    public static final int FX_SHOCKWAVE_RING   = 4;   // Vong xung kich vang choi
    public static final int FX_SWORD_ARC        = 5;   // Vet chem anh sang Ama no Murakumo
    public static final int FX_STUN_ICON        = 6;   // Icon choang 3D xoay tren dau muc tieu (extra = entityId!)
    public static final int FX_TENRAI_FINAL     = 7;   // Sieu Cot Thien Quang Trung Tam + 0.5s Sakuga + Dau '+' Khong Lo!
    public static final int FX_PLAYER_VELOCITY  = 8;   // Dong bo van toc cho Client
    public static final int FX_CAMERA_SHAKE     = 9;   // Rung camera cuc bo
    public static final int FX_SOLAR_SKY        = 10;  // Anh vang ruc ro cua Tenrai / Solar Flash
    public static final int FX_SAKUGA_SHORT     = 11;  // Chop Sakuga ngan (350ms) cho Stage 5 Laser / Continental Sweep!
    public static final int FX_DASHED_GUIDE     = 12;  // Duong net dut dinh huong Yata no Kagami Frame 1 (image_38109e.jpg!)
    public static final int FX_SKY_STAR_FLASH   = 13;  // Chop loa dau '+' tren bau troi khi Tenrai ban 1 tia laser!
    public static final int FX_CLONE_SLASH      = 14;  // Phan Than Kiếm Ánh Sáng chém lướt + vệt trăng khuyết 3D!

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
