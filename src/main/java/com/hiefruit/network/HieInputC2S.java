package com.hiefruit.network;

import com.hiefruit.skill.HieSkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HieInputC2S {
    public static final int ACTION_M1 = 0;
    public static final int ACTION_Z_PRESS = 1;
    public static final int ACTION_Z_RELEASE = 2;
    public static final int ACTION_X_PRESS = 3;
    public static final int ACTION_C_PRESS = 4;
    public static final int ACTION_G_PRESS = 5;
    public static final int ACTION_V_PRESS = 6;
    public static final int ACTION_R_PRESS = 7;
    public static final int ACTION_F_TOGGLE = 8;
    public static final int ACTION_F_SKATE_JUMP = 9;
    public static final int ACTION_SUMMON_SABER = 10; // Phim [H] hoac Shift+Chuot Phai tay khong: Trieu hoi / Thu hoi Ice Saber 2.0! // Bam Space khi dang luot [F] -> Tao doc bang phong cao!

    private final int action;
    public HieInputC2S(int action) { this.action = action; }
    public static void encode(HieInputC2S m, FriendlyByteBuf b) { b.writeVarInt(m.action); }
    public static HieInputC2S decode(FriendlyByteBuf b) { return new HieInputC2S(b.readVarInt()); }
    public static void handle(HieInputC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) HieSkillManager.handleInput(sp, m.action);
        ctx.get().setPacketHandled(true);
    }
}
