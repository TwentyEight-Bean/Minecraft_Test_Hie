package com.magufruit.network;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.item.GuraFruitItem;
import com.gurafruit.registry.GuraItems;
import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.item.HieFruitItem;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieSkillManager;
import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.registry.MaguItems;
import com.magufruit.skill.MaguSkillManager;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.item.PikaFruitItem;
import com.pikafruit.registry.PikaItems;
import com.pikafruit.skill.PikaCombatEvents;
import com.pikafruit.skill.PikaLightMarkManager;
import com.pikafruit.skill.PikaSkillManager;
import com.yonkofruits.core.YonkoCombatCore;
import com.yonkofruits.core.YonkoCoreProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class QuickFruitActionC2S {
    public static final int ACT_GIVE_MAGU = 0;
    public static final int ACT_GIVE_GURA = 1;
    public static final int ACT_GIVE_HIE = 2;
    public static final int ACT_FULL_GAUGE_ENERGY = 3;
    public static final int ACT_RESET_ALL_CD = 4;
    public static final int ACT_CLEAR_ALL = 5;
    public static final int ACT_GIVE_PIKA = 6;
    public static final int ACT_SET_ENERGY = 7;

    private final int action;
    private final String targetName;
    private final int param;

    public QuickFruitActionC2S(int action) {
        this(action, "", 0);
    }

    public QuickFruitActionC2S(int action, String targetName, int param) {
        this.action = action;
        this.targetName = targetName != null ? targetName : "";
        this.param = param;
    }

    public static void encode(QuickFruitActionC2S m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action);
        buf.writeUtf(m.targetName, 64);
        buf.writeVarInt(m.param);
    }

    public static QuickFruitActionC2S decode(FriendlyByteBuf buf) {
        return new QuickFruitActionC2S(buf.readVarInt(), buf.readUtf(64), buf.readVarInt());
    }

    public static void handle(QuickFruitActionC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            boolean canEdit = sender.hasPermissions(2)
                    || (sender.getServer() != null && sender.getServer().isSingleplayerOwner(sender.getGameProfile()));
            if (!canEdit) {
                sender.displayClientMessage(Component.literal("[Yonko Control] Can quyen OP de dung nut test nhanh!").withStyle(ChatFormatting.RED), false);
            } else {
                ServerPlayer target = sender;
                if (!m.targetName.isBlank() && sender.getServer() != null) {
                    ServerPlayer found = sender.getServer().getPlayerList().getPlayerByName(m.targetName);
                    if (found != null) target = found;
                }
                final ServerPlayer player = target;
                switch (m.action) {
                    case ACT_GIVE_MAGU -> {
                        clearGura(player); clearHie(player); clearPika(player);
                        player.getInventory().add(new ItemStack(MaguItems.MAGU_MAGU_NO_MI.get()));
                        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
                            d.setHasFruit(true);
                            d.setCdM1(0); d.setCdZ(0); d.setCdX(0); d.setCdC(0);
                            d.setCdG(0); d.setCdV(0); d.setCdR(0); d.setCdF(0); d.setCdReflex(0);
                            d.resetTransientStates();
                            MaguCapabilityEvents.syncToAll(player);
                        });
                        YonkoCombatCore.refillEnergy(player);
                        player.displayClientMessage(Component.literal("[Magu Magu no Mi] Da kich hoat! Bam [TAB] mo Menu Skill.").withStyle(ChatFormatting.GOLD), false);
                    }
                    case ACT_GIVE_GURA -> {
                        clearMagu(player); clearHie(player); clearPika(player);
                        player.getInventory().add(new ItemStack(GuraItems.GURA_GURA_NO_MI.get()));
                        player.getInventory().add(new ItemStack(GuraItems.MURAKUMOGIRI.get()));
                        GuraFruitItem.activateGuraOn(player);
                        YonkoCombatCore.refillEnergy(player);
                    }
                    case ACT_GIVE_HIE -> {
                        clearMagu(player); clearGura(player); clearPika(player);
                        player.getInventory().add(new ItemStack(HieItems.HIE_HIE_NO_MI.get()));
                        HieFruitItem.activateHieOn(player);
                        YonkoCombatCore.refillEnergy(player);
                    }
                    case ACT_GIVE_PIKA -> {
                        clearMagu(player); clearGura(player); clearHie(player); clearPika(player);
                        player.getInventory().add(new ItemStack(PikaItems.PIKA_PIKA_NO_MI.get()));
                        PikaFruitItem.activatePikaOn(player);
                        YonkoCombatCore.refillEnergy(player);
                    }
                    case ACT_FULL_GAUGE_ENERGY -> {
                        YonkoCombatCore.refillEnergy(player);
                        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
                            if (d.hasFruit()) { d.setCoreHeat(100.0F); d.setCombatIdleTicks(0); MaguCapabilityEvents.syncToAll(player); }
                        });
                        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
                            if (d.hasFruit()) { d.setSeismicResonance(100.0F); d.setCombatIdleTicks(0); GuraCapabilityEvents.syncToAll(player); }
                        });
                        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                            if (d.hasFruit()) { d.setAbsoluteZero(100.0F); d.setCombatIdleTicks(0); HieCapabilityEvents.syncToAll(player); }
                        });
                        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                            if (d.hasFruit()) { d.setSolarRadiance(100.0F); d.setCombatIdleTicks(0); PikaCapabilityEvents.syncToAll(player); }
                        });
                        player.displayClientMessage(Component.literal("[Yonko] Da nap 100% Noi Nang Ultimate & 1000 Mana!").withStyle(ChatFormatting.AQUA), false);
                    }
                    case ACT_RESET_ALL_CD -> {
                        YonkoCombatCore.refillEnergy(player);
                        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
                            d.setCdM1(0); d.setCdZ(0); d.setCdX(0); d.setCdC(0); d.setCdG(0); d.setCdV(0); d.setCdR(0); d.setCdF(0); d.setCdReflex(0);
                            MaguCapabilityEvents.syncToAll(player);
                        });
                        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
                            d.resetAllCooldowns(); GuraCapabilityEvents.syncToAll(player);
                        });
                        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                            d.resetAllCooldowns(); HieCapabilityEvents.syncToAll(player);
                        });
                        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                            d.resetAllCooldowns(); PikaCapabilityEvents.syncToAll(player);
                        });
                        player.displayClientMessage(Component.literal("[Yonko] Da reset toan bo hoi chieu + day Mana!").withStyle(ChatFormatting.GREEN), false);
                    }
                    case ACT_CLEAR_ALL -> {
                        clearMagu(player); clearGura(player); clearHie(player); clearPika(player);
                        player.displayClientMessage(Component.literal("[Yonko Fruits] Da go bo toan bo nang luc Trai Ac Quy.").withStyle(ChatFormatting.YELLOW), false);
                    }
                    case ACT_SET_ENERGY -> {
                        float en = Mth.clamp(m.param, 0, 1000);
                        player.getCapability(YonkoCoreProvider.CORE_DATA).ifPresent(c -> {
                            c.setEnergy(en);
                            YonkoCombatCore.syncToSelf(player);
                        });
                    }
                    default -> {}
                }
            }
        }
        ctx.get().setPacketHandled(true);
    }

    public static void clearMagu(ServerPlayer player) {
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(d -> {
            MaguSkillManager.stopMagmaSurge(player, d, false);
            d.setHasFruit(false); d.setCoreHeat(0.0F); d.resetTransientStates();
            MaguCapabilityEvents.syncToAll(player);
        });
    }

    public static void clearGura(ServerPlayer player) {
        player.setNoGravity(false);
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(d -> {
            com.gurafruit.skill.GuraSkillManager.purgePlainSummonedMura(player);
            com.gurafruit.skill.GuraSkillManager.restoreStashedMainHand(player);
            d.setHasFruit(false); d.setSeismicResonance(0.0F); d.resetAllCooldowns(); d.resetTransientStates();
            GuraCapabilityEvents.syncToAll(player);
        });
    }

    public static void clearHie(ServerPlayer player) {
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
            HieSkillManager.stopGlacialGlide(player, d, false);
            com.hiefruit.skill.HieCombatEvents.purgeIceSaberFromInventory(player);
            HieSkillManager.restoreStashedMainHand(player);
            d.setHasFruit(false); d.setAbsoluteZero(0.0F); d.resetAllCooldowns(); d.resetTransientStates();
            HieCapabilityEvents.syncToAll(player);
        });
    }

    public static void clearPika(ServerPlayer player) {
        PikaLightMarkManager.clearForOwner(player.getUUID());
        PikaSkillManager.clearPlayerRuntime(player.getUUID());
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
            PikaCombatEvents.purgeAmaNoMurakumo(player);
            PikaSkillManager.restoreStashedMainHand(player);
            d.setHasFruit(false); d.setSolarRadiance(0.0F); d.resetAllCooldowns(); d.resetTransientStates();
            PikaCapabilityEvents.syncToAll(player);
        });
    }
}
