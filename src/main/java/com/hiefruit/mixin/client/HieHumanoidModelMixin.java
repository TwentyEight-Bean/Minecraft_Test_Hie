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
            if (!d.hasFruit()) {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                return;
            }
            // Hoa Logia: an 2 chan duoi luc luot [F] Glacial Flash-Skate de thay bang Xoay Bao Tuyet + Luoi Truot Bang!
            boolean skating = d.isGlideActive();
            this.rightLeg.visible = !skating;
            this.leftLeg.visible = !skating;

            // [R] ICE AGE: Cast (Quy goi ap 2 ban tay xuong dat) & Collapse (Gio tay bop vo lanh dia!)
            if (d.getIceAgeCastTicks() > 0) {
                float p = Mth.clamp(d.getIceAgeCastTicks() / 16.0F, 0.0F, 1.0F);
                this.body.xRot = 0.56F * p;
                this.head.xRot = 0.36F * p;
                this.rightArm.xRot = -0.68F * p;
                this.leftArm.xRot = -0.68F * p;
                this.rightArm.zRot = 0.28F * p;
                this.leftArm.zRot = -0.28F * p;
                this.rightLeg.xRot = -0.35F * p;
                this.leftLeg.xRot = 0.35F * p;
                return;
            }
            if (d.getIceAgeCollapseTicks() > 0) {
                float tremor = Mth.sin(ageInTicks * 2.8F) * 0.08F;
                this.rightArm.xRot = -2.45F + tremor;
                this.leftArm.xRot = -2.45F - tremor;
                this.rightArm.zRot = 0.45F;
                this.leftArm.zRot = -0.45F;
                this.head.xRot = -0.30F;
                return;
            }

            // [G] Ice Glove
            if (d.getGlovePhase() == 1) {
                this.rightArm.xRot = 0.78F;
                this.rightArm.zRot = 0.34F;
                this.leftArm.xRot = -1.28F;
                this.body.yRot = 0.32F;
                return;
            } else if (d.getGlovePhase() == 2) {
                this.rightArm.xRot = -1.72F;
                this.body.yRot = -0.36F;
                return;
            }

            // [X] Pheasant Beak
            if (d.getPheasantTicks() > 0) {
                this.rightArm.xRot = -1.52F;
                this.leftArm.xRot = -1.52F;
                this.rightArm.yRot = 0.18F;
                this.leftArm.yRot = -0.18F;
                return;
            }

            // [Z] Ice Partisan (Charging & 3.2..4.0s Continuous Barrage!)
            if (d.isChargingZ() || d.getPartisanVolleyLeft() > 0) {
                float sway = Mth.sin(ageInTicks * 0.9F) * 0.14F;
                this.rightArm.xRot = -1.45F + sway;
                this.leftArm.xRot = -1.45F - sway;
                this.rightArm.zRot = 0.62F;
                this.leftArm.zRot = -0.62F;
                return;
            }

            // [F] Glacial Flash-Skate pose
            if (skating) {
                this.body.xRot = 0.28F;
                this.rightArm.xRot = 0.58F;
                this.rightArm.zRot = 0.32F;
                this.leftArm.xRot = -0.78F;
                this.leftArm.zRot = -0.25F;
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

            if (player.getMainHandItem().is(HieItems.ICE_SABER.get())) {
                float b = Mth.sin(ageInTicks * 0.08F) * 0.03F;
                this.rightArm.xRot = -0.42F + b;
                this.rightArm.zRot = 0.12F;
            }
        });
    }
}
