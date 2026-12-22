package com.hiefruit.mixin;

import com.hiefruit.capability.HieDataProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class HieLivingEntityMixin {
    @Inject(method = "knockback(DDD)V", at = @At("HEAD"), cancellable = true)
    private void hie_cancelKnockbackWithSuperArmor(double strength, double x, double z, CallbackInfo ci) {
        if ((Object) this instanceof Player player) {
            boolean superArmor = player.getCapability(HieDataProvider.HIE_DATA)
                    .map(d -> d.hasFruit() && (d.hasSuperArmor() || d.isInvulnerableCast()))
                    .orElse(false);
            if (superArmor) ci.cancel();
        }
    }
}
