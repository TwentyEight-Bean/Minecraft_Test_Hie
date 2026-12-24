package com.pikafruit.item;

import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.skill.PikaSkillManager;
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
 * Ama no Murakumo — Kiem Anh Sang Ngung Tu (tai su dung 100% co che NBT Stash/Restore an toan tu Ice Saber 3.1):
 *  - Chi goi bang phim [H] (hoac Shift+Chuot Phai tay khong), cam quang ra dat, tu tan khi chet & tra lai item cu!
 *  - Chuot Phai [RMB]: Thien Quang Kiem Tram (180° Laser Wave + Tia Laser Xuyen Thang, CD 10s, 110 MP).
 */
public class AmaNoMurakumoItem extends SwordItem {
    public AmaNoMurakumoItem() {
        super(Tiers.DIAMOND, 4, -2.0F, new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            item.setCount(0);
            PikaSkillManager.restoreStashedMainHand(sp);
            ServerLevel sl = sp.serverLevel();
            sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.1, sp.getZ(), 18, 0.38, 0.38, 0.38, 0.06);
            sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.65F);
            sp.displayClientMessage(Component.literal("[Pika] Ama no Murakumo da tan bien — bam [H] de trieu hoi lai.").withStyle(ChatFormatting.GRAY), true);
        }
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp && sp.tickCount % 20 == 0) {
            boolean hasPika = sp.getCapability(PikaDataProvider.PIKA_DATA).map(d -> d.hasFruit()).orElse(false);
            if (!hasPika) {
                stack.setCount(0);
                PikaSkillManager.restoreStashedMainHand(sp);
                sp.serverLevel().sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.1, sp.getZ(), 14, 0.35, 0.35, 0.35, 0.04);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            var opt = sp.getCapability(PikaDataProvider.PIKA_DATA).resolve();
            if (opt.isPresent() && opt.get().hasFruit()) {
                if (PikaSkillManager.triggerMurakumoSolarSlash(sp, opt.get())) {
                    sp.getCooldowns().addCooldown(this, opt.get().getCdSword());
                    PikaCapabilityEvents.syncToAll(sp);
                    return InteractionResultHolder.success(stack);
                }
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Ama no Murakumo — Kiem Anh Sang (Do Doc Kizaru)").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Chuot Phai: Thien Quang Kiem Tram — Tia Laser Xuyen & Hat Block (CD 10s)").withStyle(ChatFormatting.YELLOW));
        tip.add(Component.literal("Chi trieu hoi bang [H] · Tu tan khi quang/chet va tra lai item cu.").withStyle(ChatFormatting.GRAY));
    }
}
