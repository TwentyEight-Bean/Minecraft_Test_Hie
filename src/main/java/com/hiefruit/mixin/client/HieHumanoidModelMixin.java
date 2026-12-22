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
            // Luon giu chan nhan vat hien ro dep mat (KHONG an chan vao pheu nhua!)
            this.rightLeg.visible = true;
            this.leftLeg.visible = true;

            // [R] ICE AGE: Cast & Collapse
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

            // [V] Glacial Meteor: Pha 1 gio cao 2 tay len troi tu qua cau bang -> Pha 2 nhay len & nem manh ve truoc!
            if (d.getMeteorPhase() == 1) {
                float tremor = Mth.sin(ageInTicks * 1.8F) * 0.05F;
                this.rightArm.xRot = -2.85F + tremor;
                this.leftArm.xRot = -2.85F - tremor;
                this.rightArm.zRot = 0.36F;
                this.leftArm.zRot = -0.36F;
                this.head.xRot = -0.32F;
                this.rightLeg.zRot = 0.16F;
                this.leftLeg.zRot = -0.16F;
                return;
            } else if (d.getMeteorPhase() == 2) {
                int mt = d.getMeteorTicks();
                if (mt < 29) {
                    // Nhay len & khung 1.0s tren khong trung, 2 tay nang cao rung nen qua cau bang lan cuoi!
                    float vib = mt >= 9 ? Mth.sin(ageInTicks * 2.6F) * 0.07F : 0.0F;
                    this.rightArm.xRot = -2.95F + vib;
                    this.leftArm.xRot = -2.95F - vib;
                    this.rightArm.zRot = 0.25F;
                    this.leftArm.zRot = -0.25F;
                    this.rightLeg.xRot = -0.42F;
                    this.leftLeg.xRot = 0.32F;
                    this.head.xRot = -0.25F;
                } else {
                    float p = Mth.clamp((mt - 28) / 5.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = Mth.lerp(p, -2.85F, -0.55F);
                    this.leftArm.xRot = Mth.lerp(p, -2.85F, -0.55F);
                    this.body.xRot = 0.38F * p;
                }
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

            // [Z] Ice Partisan Barrage
            if (d.isChargingZ() || d.getPartisanVolleyLeft() > 0) {
                float sway = Mth.sin(ageInTicks * 0.9F) * 0.12F;
                this.rightArm.xRot = -1.42F + sway;
                this.leftArm.xRot = -1.42F - sway;
                this.rightArm.zRot = 0.56F;
                this.leftArm.zRot = -0.56F;
                return;
            }

            // [F] Glacial Slipstream: Tu the truot bang / luot song nghieng nguoi cuc ngau (chan van hien ro!)
            if (d.isGlideActive()) {
                float glideSway = Mth.sin(ageInTicks * 0.35F) * 0.14F;
                this.body.xRot = 0.32F;
                this.body.yRot = 0.25F + glideSway * 0.4F;
                this.rightArm.xRot = 0.65F;
                this.rightArm.zRot = 0.48F;
                this.leftArm.xRot = -0.82F;
                this.leftArm.zRot = -0.35F;
                this.rightLeg.xRot = -0.45F + glideSway;
                this.leftLeg.xRot = 0.52F - glideSway;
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
