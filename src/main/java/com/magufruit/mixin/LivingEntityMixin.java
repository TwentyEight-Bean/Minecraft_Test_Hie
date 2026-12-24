package com.magufruit.mixin;

import com.gurafruit.capability.GuraDataProvider;
import com.hiefruit.capability.HieDataProvider;
import com.magufruit.capability.MaguDataProvider;
import com.pikafruit.capability.PikaDataProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
    private void yonko_preventKnockback(double strength, double x, double z, CallbackInfo ci) {
        if ((Object) this instanceof Player player) {
            boolean maguSA = player.getCapability(MaguDataProvider.MAGU_DATA)
                    .map(d -> d.hasFruit() && d.isInvulnerableSkillState()).orElse(false);
            boolean guraSA = player.getCapability(GuraDataProvider.GURA_DATA)
                    .map(d -> d.hasFruit() && (d.hasSuperArmor() || d.isInvulnerableSkillState())).orElse(false);
            boolean hieSA = player.getCapability(HieDataProvider.HIE_DATA)
                    .map(d -> d.hasFruit() && (d.hasSuperArmor() || d.isInvulnerableCast())).orElse(false);
            boolean pikaSA = player.getCapability(PikaDataProvider.PIKA_DATA)
                    .map(d -> d.hasFruit() && (d.hasSuperArmor() || d.isInvulnerableCast())).orElse(false);
            if (maguSA || guraSA || hieSA || pikaSA) ci.cancel();
        }
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void yonko_boostLavaSwim(Vec3 travelVector, CallbackInfo ci) {
        if ((Object) this instanceof Player player && player.isInLava()) {
            boolean hasMagu = player.getCapability(MaguDataProvider.MAGU_DATA).map(d -> d.hasFruit()).orElse(false);
            if (hasMagu && travelVector.lengthSqr() > 1.0E-4) {
                Vec3 dm = player.getDeltaMovement();
                player.setDeltaMovement(dm.x * 1.35, Math.max(dm.y, 0.02), dm.z * 1.35);
            }
        }
    }
}
