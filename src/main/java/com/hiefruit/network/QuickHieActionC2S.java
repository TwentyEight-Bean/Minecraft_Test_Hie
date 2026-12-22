package com.hiefruit.network;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.item.HieFruitItem;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieSkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class QuickHieActionC2S {
    public static final int ACT_GIVE_HIE = 0;
    public static final int ACT_GIVE_SABER = 1;
    public static final int ACT_RESET_CD = 2;
    public static final int ACT_CLEAR = 3;
    public static final int ACT_FULL_ZERO = 4;

    private final int action;
    public QuickHieActionC2S(int action) { this.action = action; }
    public static void encode(QuickHieActionC2S m, FriendlyByteBuf b) { b.writeVarInt(m.action); }
    public static QuickHieActionC2S decode(FriendlyByteBuf b) { return new QuickHieActionC2S(b.readVarInt()); }

    public static void handle(QuickHieActionC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) {
            boolean canEdit = sp.hasPermissions(2)
                    || (sp.getServer() != null && sp.getServer().isSingleplayerOwner(sp.getGameProfile()));
            if (!canEdit) {
                sp.displayClientMessage(Component.literal("[Hie Control] Can quyen OP!").withStyle(ChatFormatting.RED), false);
            } else {
                switch (m.action) {
                    case ACT_GIVE_HIE -> {
                        sp.getInventory().add(new ItemStack(HieItems.HIE_HIE_NO_MI.get()));
                        sp.getInventory().add(new ItemStack(HieItems.ICE_SABER.get()));
                        HieFruitItem.activateHieOn(sp);
                    }
                    case ACT_GIVE_SABER -> {
                        sp.getInventory().add(new ItemStack(HieItems.ICE_SABER.get()));
                        sp.displayClientMessage(Component.literal("[Hie] Da trieu hoi Ice Saber!").withStyle(ChatFormatting.AQUA), false);
                    }
                    case ACT_RESET_CD -> {
                        sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                            d.resetAllCooldowns();
                            HieCapabilityEvents.syncToAll(sp);
                        });
                        sp.displayClientMessage(Component.literal("[Hie] Da reset toan bo hoi chieu!").withStyle(ChatFormatting.AQUA), false);
                    }
                    case ACT_FULL_ZERO -> {
                        sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                            d.setAbsoluteZero(100.0F);
                            d.setCombatIdleTicks(0);
                            HieCapabilityEvents.syncToAll(sp);
                        });
                        sp.displayClientMessage(Component.literal("[Hie] Absolute Zero = 100%! San sang ICE AGE [R]!").withStyle(ChatFormatting.AQUA), false);
                    }
                    case ACT_CLEAR -> clearHie(sp);
                    default -> {}
                }
            }
        }
        ctx.get().setPacketHandled(true);
    }

    public static void clearHie(ServerPlayer sp) {
        sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
            HieSkillManager.stopGlacialGlide(sp, d, false);
            d.setHasFruit(false);
            d.setAbsoluteZero(0.0F);
            d.resetAllCooldowns();
            d.resetTransientStates();
            HieCapabilityEvents.syncToAll(sp);
        });
        sp.displayClientMessage(Component.literal("[Hie Hie no Mi] Da go bo nang luc Trai Bang Gia.").withStyle(ChatFormatting.YELLOW), false);
    }
}
