package com.hiefruit.command;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.magufruit.config.MaguConfig;
import com.hiefruit.item.HieFruitItem;
import com.magufruit.network.QuickFruitActionC2S;
import com.magufruit.network.RequestOpenConfigC2S;
import com.hiefruit.registry.HieItems;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Locale;

public final class HieCommand {
    private HieCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("hie")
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
                            sp.getInventory().add(new ItemStack(HieItems.HIE_HIE_NO_MI.get()));
                            HieFruitItem.activateHieOn(sp);
                            return 1;
                        }))
                        .then(Commands.literal("weapon").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            boolean hasHie = sp.getCapability(HieDataProvider.HIE_DATA).map(d -> d.hasFruit()).orElse(false);
                            if (hasHie) {
                                com.hiefruit.skill.HieSkillManager.toggleSummonIceSaber(sp);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("[Hie] Can so huu Hie Hie no Mi de trieu hoi Ice Saber (bam [H])!"));
                            }
                            return 1;
                        }))
                        .then(Commands.literal("freeze").then(Commands.literal("100").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                                d.setAbsoluteZero(100.0F);
                                d.setCombatIdleTicks(0);
                                HieCapabilityEvents.syncToAll(sp);
                            });
                            ctx.getSource().sendSuccess(() -> Component.literal("[Hie Hie no Mi] Absolute Zero = 100%! San sang ICE AGE [R]!").withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        })))
                        .then(Commands.literal("clear").executes(ctx -> {
                            QuickFruitActionC2S.clearHie(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("cooldown").then(Commands.literal("reset").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
                                d.resetAllCooldowns();
                                HieCapabilityEvents.syncToAll(sp);
                            });
                            ctx.getSource().sendSuccess(() -> Component.literal("[Hie Hie no Mi] Da reset toan bo hoi chieu!").withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        })))
                        .then(Commands.literal("config").requires(s -> s.hasPermission(2))
                                .then(Commands.literal("destruction").then(Commands.argument("level", StringArgumentType.word()).executes(ctx -> {
                                    String raw = StringArgumentType.getString(ctx, "level").toLowerCase(Locale.ROOT);
                                    int lvl = switch (raw) {
                                        case "off", "0" -> MaguConfig.DEST_OFF;
                                        case "light", "1" -> MaguConfig.DEST_LIGHT;
                                        case "brutal", "3" -> MaguConfig.DEST_BRUTAL;
                                        default -> MaguConfig.DEST_NORMAL;
                                    };
                                    MaguConfig.DESTRUCTION_LEVEL.set(lvl);
                                    MaguConfig.COMMON_SPEC.save();
                                    ctx.getSource().sendSuccess(() -> Component.literal("[Hie Config] Map Freeze = " + MaguConfig.destructionLevelName(lvl)).withStyle(ChatFormatting.AQUA), false);
                                    return 1;
                                }))))
        );
    }
}
