package com.pikafruit.command;

import com.magufruit.network.QuickFruitActionC2S;
import com.magufruit.network.RequestOpenConfigC2S;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.config.PikaConfig;
import com.pikafruit.item.PikaFruitItem;
import com.pikafruit.registry.PikaItems;
import com.pikafruit.skill.PikaSkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Locale;

public final class PikaCommand {
    private PikaCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("pika")
                        .then(Commands.literal("gui").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("menu").executes(ctx -> {
                            RequestOpenConfigC2S.sendOpenGuiTo(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("give").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.getInventory().add(new ItemStack(PikaItems.PIKA_PIKA_NO_MI.get()));
                            PikaFruitItem.activatePikaOn(sp);
                            return 1;
                        }))
                        .then(Commands.literal("weapon").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            boolean hasPika = sp.getCapability(PikaDataProvider.PIKA_DATA).map(d -> d.hasFruit()).orElse(false);
                            if (hasPika) PikaSkillManager.toggleSummonAmaNoMurakumo(sp);
                            else ctx.getSource().sendFailure(Component.literal("[Pika] Can so huu Pika Pika no Mi de trieu hoi Ama no Murakumo (bam [H])!"));
                            return 1;
                        }))
                        .then(Commands.literal("energy").then(Commands.literal("1000").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                                d.setPhotonEnergy(PikaConfig.MAX_ENERGY.get());
                                PikaCapabilityEvents.syncToAll(sp);
                            });
                            ctx.getSource().sendSuccess(() -> Component.literal("[Pika Pika no Mi] Photon Energy = 1000/1000! San sang TENRAI [B]!").withStyle(ChatFormatting.GOLD), false);
                            return 1;
                        })))
                        .then(Commands.literal("clear").executes(ctx -> {
                            QuickFruitActionC2S.clearPika(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("cooldown").then(Commands.literal("reset").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
                                d.resetAllCooldowns();
                                PikaCapabilityEvents.syncToAll(sp);
                            });
                            ctx.getSource().sendSuccess(() -> Component.literal("[Pika Pika no Mi] Da reset toan bo hoi chieu & Ult Lockout!").withStyle(ChatFormatting.GOLD), false);
                            return 1;
                        })))
                        .then(Commands.literal("vfx").then(Commands.argument("quality", StringArgumentType.word()).executes(ctx -> {
                            String raw = StringArgumentType.getString(ctx, "quality").toLowerCase(Locale.ROOT);
                            int q = switch (raw) {
                                case "low", "0" -> PikaConfig.VFX_LOW;
                                case "medium", "med", "1" -> PikaConfig.VFX_MEDIUM;
                                default -> PikaConfig.VFX_HIGH;
                            };
                            PikaConfig.VFX_QUALITY.set(q);
                            PikaConfig.COMMON_SPEC.save();
                            ctx.getSource().sendSuccess(() -> Component.literal("[Pika VFX] Quality = " + PikaConfig.vfxQualityName(q)).withStyle(ChatFormatting.GOLD), false);
                            return 1;
                        })))
        );
    }
}
