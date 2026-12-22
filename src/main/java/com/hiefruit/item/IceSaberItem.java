package com.hiefruit.item;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.skill.HieSkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ice Saber 2.0 — Kiem Bang Vinh Cuu (Arctic Prism Edition):
 *  - Chuot Trai [M1]: Chuoi chem 3 nhip can bang, thanh thoat.
 *  - Chuot Phai [RMB]: Kich hoat Day Tru Bang 5 Cum + Hat Tung Block Bay Len Troi (Hoi chieu 10 giay!).
 *  - Bam phim [H] (hoac Shift + Chuot Phai tay khong) de trieu hoi / thu hoi kiem bat cu luc nao!
 */
public class IceSaberItem extends SwordItem {
    public IceSaberItem() {
        super(Tiers.DIAMOND, 4, -2.2F, new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            var opt = sp.getCapability(HieDataProvider.HIE_DATA).resolve();
            if (opt.isPresent() && opt.get().hasFruit()) {
                if (HieSkillManager.triggerIceSaberRidge(sp, opt.get())) {
                    int cd = opt.get().getCdSaber();
                    sp.getCooldowns().addCooldown(this, cd);
                    HieCapabilityEvents.syncToAll(sp);
                    return InteractionResultHolder.success(stack);
                }
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Ice Saber 2.0 — Arctic Prism Blade (Admiral Kuzan)").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Chuot Phai: Goi Day 5 Khoi Bang + Hat Tung Block (Hoi chieu 10s)").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Bam [H] hoac Shift+Chuot Phai tay khong de trieu hoi/cat kiem.").withStyle(ChatFormatting.GRAY));
    }
}
