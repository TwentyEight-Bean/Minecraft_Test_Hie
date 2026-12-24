package com.hiefruit.item;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class HieFruitItem extends Item {
    public HieFruitItem() {
        super(new Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .fireResistant()
                .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.4F).alwaysEat().build()));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) {
            activateHieOn(player);
        }
        return result;
    }

    public static void activateHieOn(ServerPlayer player) {
        com.magufruit.network.QuickFruitActionC2S.clearMagu(player);
        com.magufruit.network.QuickFruitActionC2S.clearGura(player);
        com.magufruit.network.QuickFruitActionC2S.clearPika(player);
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(data -> {
            data.setHasFruit(true);
            data.resetAllCooldowns();
            data.resetTransientStates();
            HieCapabilityEvents.syncToAll(player);
        });
        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 48, 0.9, 1.0, 0.9, 0.08);
        sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.4, player.getZ(), 24, 1.0, 0.3, 1.0, 0.06);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.8F, 0.82F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 1.15F);
        player.displayClientMessage(Component.literal("[Hie Hie no Mi] Da thuc tinh Trai Bang Gia — Do Doc Aokiji!")
                .withStyle(ChatFormatting.AQUA), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Logia — Trai Bang Gia (Stylized VFX Pilot)").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Z: Ice Partisan | X: Pheasant Beak | C: Ice Time Capsule").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("G: Ice Glove (Haki) | V: Ice Ball | R: ICE AGE | F: Glacial Glide").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Uong Xo Sua de go bo nang luc.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
