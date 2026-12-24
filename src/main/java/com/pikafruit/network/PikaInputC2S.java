package com.pikafruit.network;

import com.pikafruit.skill.PikaSkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PikaInputC2S {
    public static final int ACTION_M1 = 0;
    public static final int ACTION_Z_PRESS = 1;
    public static final int ACTION_Z_RELEASE = 2;
    public static final int ACTION_X_PRESS = 3;
    public static final int ACTION_C_PRESS = 4;
    public static final int ACTION_G_PRESS = 5;
    public static final int ACTION_V_PRESS = 6;
    public static final int ACTION_R_PRESS = 7;
    public static final int ACTION_F_PRESS = 8;
    public static final int ACTION_B_PRESS = 9;
    public static final int ACTION_SUMMON_SWORD = 10;
    public static final int ACTION_MANUAL_LOCK = 11;
    public static final int ACTION_C_RELEASE = 12;

    private final int action;

    public PikaInputC2S(int action) { this.action = action; }
    public static void encode(PikaInputC2S m, FriendlyByteBuf buf) { buf.writeVarInt(m.action); }
    public static PikaInputC2S decode(FriendlyByteBuf buf) { return new PikaInputC2S(buf.readVarInt()); }

    public static void handle(PikaInputC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) PikaSkillManager.handleInput(sp, m.action);
        ctx.get().setPacketHandled(true);
    }
}
