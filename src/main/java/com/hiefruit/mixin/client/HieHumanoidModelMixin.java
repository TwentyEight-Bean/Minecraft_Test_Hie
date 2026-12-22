package com.hiefruit.mixin.client;

import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.registry.HieItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HieHumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void hie_applyAnimations(T entity, float limbSwing, float limbSwingAmount,
                                     float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
            if (!d.hasFruit()) return;

            // [R] ICE AGE: Quy goi ap ca 2 ban tay xuong mat dat dong bang the gioi!
            if (d.getIceAgePhase() == 1) {
                float p = Mth.clamp(d.getIceAgeTicks() / 16.0F, 0.0F, 1.0F);
                this.body.xRot = 0.55F * p;
                this.head.xRot = 0.35F * p;
                this.rightArm.xRot = -0.65F * p;
                this.leftArm.xRot = -0.65F * p;
                this.rightArm.zRot = 0.25F * p;
                this.leftArm.zRot = -0.25F * p;
                this.rightLeg.xRot = -0.35F * p;
                this.leftLeg.xRot = 0.35F * p;
                return;
            }

            // [G] Ice Glove: Keo tay phai -> Dam thoc moc manh!
            if (d.getGlovePhase() == 1) {
                this.rightArm.xRot = 0.72F;
                this.rightArm.zRot = 0.32F;
                this.leftArm.xRot = -1.25F;
                this.body.yRot = 0.30F;
                return;
            } else if (d.getGlovePhase() == 2) {
                this.rightArm.xRot = -1.68F;
                this.body.yRot = -0.35F;
                return;
            }

            // [X] Pheasant Beak: Dua ca 2 canh tay thang ra phia truoc phong chim Tri Bang!
            if (d.getPheasantTicks() > 0) {
                this.rightArm.xRot = -1.52F;
                this.leftArm.xRot = -1.52F;
                this.rightArm.yRot = 0.18F;
                this.leftArm.yRot = -0.18F;
                return;
            }

            // [Z] Ice Partisan Hold: Giang 2 tay trieu hoi thuong bang xung quanh vai
            if (d.isChargingZ()) {
                this.rightArm.xRot = -1.35F;
                this.leftArm.xRot = -1.35F;
                this.rightArm.zRot = 0.65F;
                this.leftArm.zRot = -0.65F;
                return;
            }

            // [F] Glacial Glide: Tu the truot bang nghieng nguoi thanh thoat
            if (d.isGlideActive()) {
                this.body.xRot = 0.28F;
                this.rightArm.xRot = 0.55F;
                this.leftArm.xRot = -0.75F;
                this.rightLeg.xRot = -0.35F;
                this.leftLeg.xRot = 0.45F;
                return;
            }

            // [M1] Ice Saber 3-Hit Combo
            if (d.getM1AnimTicks() > 0) {
                float p = 1.0F - (d.getM1AnimTicks() / 9.0F);
                float sw = Mth.sin(p * (float) Math.PI);
                this.rightArm.xRot = -1.55F * sw;
                this.rightArm.yRot = (d.getM1Combo() % 2 == 0 ? 0.75F : -0.75F) * sw;
                return;
            }

            // Idle stance khi cam Ice Saber
            if (player.getMainHandItem().is(HieItems.ICE_SABER.get())) {
                float b = Mth.sin(ageInTicks * 0.08F) * 0.03F;
                this.rightArm.xRot = -0.42F + b;
                this.rightArm.zRot = 0.12F;
            }
        });
    }
}
