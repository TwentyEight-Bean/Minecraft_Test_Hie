package com.pikafruit.item;

import com.magufruit.network.QuickFruitActionC2S;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.config.PikaConfig;
import com.pikafruit.skill.PikaAudio;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
            if (d.getPhotonEnergy() < 300) d.setPhotonEnergy(Math.min(PikaConfig.MAX_ENERGY.get(), 450));
            d.resetAllCooldowns();
            d.resetTransientStates();
            PikaCapabilityEvents.syncToAll(player);
        });

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(), 36, 0.7, 0.9, 0.7, 0.14);
        PikaAudio.playPortalOpen(sl, player.position());
        player.displayClientMessage(Component.literal("[Pika Pika no Mi] Da thuc tinh Nang Luc Anh Sang — Do Doc Kizaru! Bam [TAB] mo Menu 8 Skill, [H] goi Ama no Murakumo, [Mouse 4] khoa Light Mark.")
                .withStyle(ChatFormatting.GOLD), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Logia Anh Sang — Pika Pika no Mi (Admiral Kizaru)").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Loi choi: Sat Thu Toc Do Anh Sang · Laser 5 Cap · Light Mark · Tenrai").withStyle(ChatFormatting.YELLOW));
        tip.add(Component.literal("[TAB] Menu 8 Skill | [H] Ama no Murakumo | [B] Tenrai | [Mouse 4] Lock").withStyle(ChatFormatting.GRAY));
    }
}
