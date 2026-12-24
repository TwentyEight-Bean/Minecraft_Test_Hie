package com.pikafruit.item;

import com.magufruit.network.QuickFruitActionC2S;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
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

public class PikaFruitItem extends Item {
    public PikaFruitItem() {
        super(new Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .fireResistant()
                .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.3F).alwaysEat().build()));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            activatePikaOn(sp);
        }
        return result;
    }

    public static void activatePikaOn(ServerPlayer player) {
        QuickFruitActionC2S.clearMagu(player);
        QuickFruitActionC2S.clearGura(player);
        QuickFruitActionC2S.clearHie(player);

        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(d -> {
            d.setHasFruit(true);
            d.resetAllCooldowns();
            d.resetTransientStates();
            PikaCapabilityEvents.syncToAll(player);
        });

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(), 42, 0.7, 0.9, 0.7, 0.16);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.8F, 1.45F);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 1.65F);
        player.displayClientMessage(Component.literal("[Pika Pika no Mi] Da thuc tinh Nang Luc Anh Sang — Do Doc Kizaru! Bam [TAB] mo Menu 8 Skill (gom [B] TENRAI & [Mouse 4] Lock), [H] trieu hoi Ama no Murakumo!")
                .withStyle(ChatFormatting.GOLD), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Logia Anh Sang — Pika Pika no Mi (Radiant Solar Edition)").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Laser Vang Choi Lap Lanh · Bat Chi Kinh · Mua Tia Anh Sang · Phao Quy Dao!").withStyle(ChatFormatting.YELLOW));
        tip.add(Component.literal("[TAB] Menu Skill | [H] Kiem Anh Sang Ama no Murakumo | [K] Bang Dieu Khien").withStyle(ChatFormatting.GRAY));
    }
}
