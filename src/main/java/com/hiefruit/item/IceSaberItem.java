package com.hiefruit.item;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.skill.HieSkillManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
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
 * Ice Saber — Vu khi ngung tu tu nang luc Trai Hie Hie no Mi:
 *  - Chi co the trieu hoi bang phim [H] (hoac Shift + Chuot Phai tay khong).
 *  - Cam quang ra dat (quang la tan thanh tuyet ngay lap tuc!).
 *  - Tu tan bien khi chet hoac khi mat nang luc Trai Hie.
 *  - Chuot Phai [RMB]: Goi Day 5 Khoi Bang Pha Le + Hat Tung Block (CD 10s).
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
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        // Cam quang kiem nang luc ra dat -> tan ngay thanh suong tuyet!
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            item.setCount(0);
            HieSkillManager.restoreStashedMainHand(sp);
            ServerLevel sl = sp.serverLevel();
            sl.sendParticles(ParticleTypes.SNOWFLAKE, sp.getX(), sp.getY() + 1.1, sp.getZ(), 18, 0.4, 0.4, 0.4, 0.05);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9F, 1.38F);
            sp.displayClientMessage(Component.literal("[Hie] Ice Saber da tan bien — bam [H] de trieu hoi lai.").withStyle(ChatFormatting.GRAY), true);
        }
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp && sp.tickCount % 20 == 0) {
            boolean hasHie = sp.getCapability(HieDataProvider.HIE_DATA).map(d -> d.hasFruit()).orElse(false);
            if (!hasHie) {
                stack.setCount(0);
                HieSkillManager.restoreStashedMainHand(sp);
                sp.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, sp.getX(), sp.getY() + 1.1, sp.getZ(), 14, 0.35, 0.35, 0.35, 0.04);
            }
        }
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
        tip.add(Component.literal("Ice Saber — Vu Khi Nang Luc Trai Hie Hie no Mi").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Chuot Phai: Goi Day 5 Khoi Bang + Hat Tung Block (CD 10s)").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Chi trieu hoi bang [H] · Tu tan khi quang hoac khi chet.").withStyle(ChatFormatting.GRAY));
    }
}
