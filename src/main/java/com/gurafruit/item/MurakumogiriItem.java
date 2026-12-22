package com.gurafruit.item;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.skill.GuraSkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Dai Dao Thanh Long Yen Nguyet — Murakumogiri (Vu khi Tu Hoang Rau Trang):
 *  - Noi tai khi cam: Tang tam chem M1 (6.4b), xuyen 50% giap & +20% sat thuong cong huong gan Vet Nut!
 *  - Chuot Phai [RMB] (CD 10s): DAO CHAN PHA THIEN (Bisento Quake Cleave) —
 *    Bo luoi liem chan dong 180° + vo kinh 7x7 + ranh nut 14b + hat tung 12 block + kich no day chuyen moi Vet Nut phia truoc!
 */
public class MurakumogiriItem extends SwordItem {
    public MurakumogiriItem() {
        super(Tiers.NETHERITE, 5, -2.5F, new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .fireResistant());
    }

    @Override
    public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            var opt = sp.getCapability(GuraDataProvider.GURA_DATA).resolve();
            if (opt.isPresent() && opt.get().hasFruit()) {
                if (GuraSkillManager.triggerMurakumogiriCleave(sp, opt.get())) {
                    sp.getCooldowns().addCooldown(this, opt.get().getCdBisento());
                    GuraCapabilityEvents.syncToAll(sp);
                    return InteractionResultHolder.success(stack);
                }
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("1 trong 12 Cuc Pham Dai Bao Kiem — Vu khi Tu Hoang Rau Trang").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Chuot Phai: Dao Chan Pha Thien 180° + No Day Chuyen Vet Nut (CD 10s)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Noi tai: Xuyen 50% giap & +20% Sat Thuong Cong Huong gan Vet Nut.").withStyle(ChatFormatting.GRAY));
    }
}
