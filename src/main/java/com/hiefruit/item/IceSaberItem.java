package com.hiefruit.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class IceSaberItem extends SwordItem {
    public IceSaberItem() {
        super(Tiers.DIAMOND, 4, -2.2F, new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Kiem Bang Vinh Cuu — Kuzan's Ice Saber").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Tang tam chem M1 & gay Sat Thuong Vo Bang (+40% len muc tieu dong bang).").withStyle(ChatFormatting.GRAY));
    }
}
