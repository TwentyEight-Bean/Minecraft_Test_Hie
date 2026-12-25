package com.magufruit.mixin.client;

import com.gurafruit.capability.GuraDataProvider;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.registry.HieItems;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.registry.PikaItems;
import com.yonkofruits.client.anim.YonkoPosePresets;
import com.yonkofruits.client.compat.EpicFightCompat;
import com.gurafruit.registry.GuraItems;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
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

/**
 * BIG UPDATE v3.0 — He thong Hoat Anh Nhan Vat Muot Ma cho ca Magu Magu & Gura Gura:
 *  - Tu the cam Dai Dao Murakumogiri uy dung khi di chuyen/dung yen.
 *  - [M1] 3 nhip danh nang tay & chem dai dao muot ma.
 *  - [Z] Kaishin: keo tay phai -> dam bung ve truoc follow-through.
 *  - [R] Shima Yurashi 4 pha: Nhay cao len troi -> Lo lung tum bau troi -> Be nghieng -> Vo troi!
 *  - [F] Tectonic Vault: Tu the bay luot phong khong trung + Lao cam sao bang Earthsplitter Dive!
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void yonko_applyFruitAnimations(T entity, float limbSwing, float limbSwingAmount,
                                            float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;
        if (EpicFightCompat.isInBattleMode(player)) return;

        // 1) MAGU MAGU ANIMATIONS (Day du hoat anh cho ca 6 chieu: M1, Z, X, C, G, V, R, F!)
        player.getCapability(MaguDataProvider.MAGU_DATA).ifPresent(data -> {
            if (!data.hasFruit()) {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                return;
            }
            boolean flying = data.isSurgeActive();
            this.rightLeg.visible = !flying;
            this.leftLeg.visible = !flying;

            // [R] Punk Hazard: Bay cao +13.5b (1..20) -> Lo lung dinh (21..26) -> Lao dam 2 tay (27..36) | Recast Pull!
            int castT = data.getDomainCastTicks();
            if (castT > 0) {
                float tremor = Mth.sin(ageInTicks * 2.4F) * 0.08F;
                if (castT <= 20) {
                    float p = Mth.clamp(castT / 20.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = Mth.lerp(p, -1.4F, -2.65F) + tremor;
                    this.leftArm.xRot  = Mth.lerp(p, -1.4F, -2.65F) - tremor;
                    this.rightArm.zRot = 0.55F + p * 0.35F;
                    this.leftArm.zRot  = -0.55F - p * 0.35F;
                    this.head.xRot = -0.35F * p;
                    this.body.xRot = -0.14F * p;
                    this.rightLeg.xRot = 0.32F * p;
                    this.leftLeg.xRot  = -0.18F * p;
                } else if (castT <= 26) {
                    this.rightArm.xRot = -2.85F + tremor;
                    this.leftArm.xRot  = -2.85F - tremor;
                    this.rightArm.zRot = 0.42F;
                    this.leftArm.zRot  = -0.42F;
                    this.head.xRot = 0.28F;
                } else {
                    float slamP = Mth.clamp((castT - 26) / 10.0F, 0.0F, 1.0F);
                    float ease = slamP * slamP;
                    this.rightArm.xRot = Mth.lerp(ease, -2.85F, -0.55F);
                    this.leftArm.xRot  = Mth.lerp(ease, -2.85F, -0.55F);
                    this.rightArm.zRot = Mth.lerp(ease, 0.42F, -0.20F);
                    this.leftArm.zRot  = Mth.lerp(ease, -0.42F, 0.20F);
                    this.body.xRot = Mth.lerp(ease, -0.10F, 0.52F);
                    this.head.xRot = Mth.lerp(ease, 0.20F, 0.42F);
                }
                return;
            }
            if (data.getDomainPullTicks() > 0) {
                float p = Mth.clamp(data.getDomainPullTicks() / 28.0F, 0.0F, 1.0F);
                float tr = Mth.sin(ageInTicks * 3.0F) * 0.07F;
                this.rightArm.xRot = -1.55F + tr;
                this.leftArm.xRot  = -1.55F - tr;
                this.rightArm.yRot = Mth.lerp(p, -0.55F, 0.52F);
                this.leftArm.yRot  = Mth.lerp(p, 0.55F, -0.52F);
                this.rightArm.zRot = Mth.lerp(p, 0.85F, 0.12F);
                this.leftArm.zRot  = Mth.lerp(p, -0.85F, -0.12F);
                this.body.xRot = -0.10F;
                return;
            }

            int erT = data.getEruptionTicks();
            if (erT > 0 && erT <= 15) {
                YonkoPosePresets.applyHalfSecondStomp(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, erT, false);
                return;
            }

            // [C] Inugami Guren (Skill 3): Gong tai cho -> Tap Thoc Manh (14t) hoac Hold 3 Pha Lao Ngoam!
            if (data.getChargingSkill() == IMaguData.CHARGE_C) {
                float tr = Mth.sin(ageInTicks * 2.8F) * 0.08F;
                this.body.xRot = 0.22F; this.body.yRot = 0.46F;
                this.rightArm.xRot = 0.58F + tr; this.rightArm.zRot = 0.52F;
                this.leftArm.xRot  = -1.45F;     this.leftArm.yRot  = 0.40F;
                this.rightLeg.xRot = 0.30F;      this.leftLeg.xRot  = -0.28F;
                return;
            }
            if (data.getHoundTapAnimTicks() > 0) {
                int ht = data.getHoundTapAnimTicks();
                float thrust = ht >= 10 ? Mth.clamp((14 - ht) / 4.0F, 0.0F, 1.0F) : (ht > 4 ? 1.0F : ht / 4.0F);
                YonkoPosePresets.applyPowerThrust(this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, thrust);
                return;
            }
            if (data.getHoundPhase() > 0) {
                int hp = data.getHoundPhase();
                float tr = Mth.sin(ageInTicks * 2.6F) * 0.08F;
                this.body.xRot = hp == 3 ? 0.42F : 0.32F;
                this.body.yRot = hp == 2 ? (-0.42F + tr) : -0.48F;
                this.rightArm.xRot = (hp == 3 ? -2.05F : -1.72F) + tr;
                this.rightArm.yRot = -0.18F;
                this.leftArm.xRot  = 0.58F;
                this.leftArm.zRot  = -0.42F;
                this.rightLeg.xRot = -0.45F;
                this.leftLeg.xRot  = 0.48F;
                return;
            }

            // [G] Meigo (Skill 4)
            if (data.getMeigoPhase() == 1) {
                this.body.yRot = 0.42F;
                this.rightArm.xRot = 0.68F;  this.rightArm.zRot = 0.42F;
                this.leftArm.xRot  = -1.35F; this.leftArm.yRot  = 0.25F;
                return;
            } else if (data.getMeigoPhase() == 2) {
                this.body.xRot = 0.34F; this.body.yRot = -0.45F;
                this.rightArm.xRot = -1.78F; this.rightArm.yRot = -0.18F;
                this.leftArm.xRot  = 0.55F;
                return;
            } else if (data.getMeigoPhase() == 3) {
                this.body.yRot = -0.25F;
                this.rightArm.xRot = -2.45F; this.rightArm.zRot = 0.32F;
                this.leftArm.xRot  = -0.65F;
                return;
            }

            if (data.getStormTicks() > 0 && data.getStormTicks() <= 28) {
                YonkoPosePresets.applySkywardPunchBarrage(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, ageInTicks);
                return;
            }

            // [Z] Dai Funka Charge
            if (data.getChargingSkill() == IMaguData.CHARGE_Z) {
                float tr = Mth.sin(ageInTicks * 2.2F) * 0.06F;
                this.body.yRot = 0.32F;
                this.rightArm.xRot = -1.48F + tr;
                this.rightArm.yRot = -0.15F;
                this.leftArm.xRot  = -0.85F;
            }
        });

        // 2) GURA GURA BIG UPDATE ANIMATIONS
        player.getCapability(GuraDataProvider.GURA_DATA).ifPresent(g -> {
            if (!g.hasFruit()) return;
            this.rightLeg.visible = true;
            this.leftLeg.visible = true;

            // [R] Shima Yurashi 4 Pha: Nhay +16b -> Gong 2 tay dinh troi -> Lao cam thien thach -> Dam dat!
            int sp = g.getShimaPhase();
            if (sp > 0) {
                float tremor = Mth.sin(ageInTicks * 2.8F) * 0.08F;
                if (sp == 1) {
                    int st = g.getShimaTicks();
                    if (st <= 8) {
                        // 0.4s ha trong tam rung dat lay da nhay Ultimate
                        float p = st / 8.0F;
                        this.body.xRot = 0.32F * p;
                        this.rightArm.xRot = 0.55F * p;
                        this.leftArm.xRot = 0.55F * p;
                        this.rightLeg.zRot = 0.26F * p;
                        this.leftLeg.zRot = -0.26F * p;
                    } else {
                        float p = Mth.clamp((st - 8) / 16.0F, 0.0F, 1.0F);
                        this.rightArm.xRot = Mth.lerp(p, 0.5F, -2.55F);
                        this.leftArm.xRot = Mth.lerp(p, 0.5F, -2.55F);
                        this.rightArm.zRot = 0.55F * p;
                        this.leftArm.zRot = -0.55F * p;
                        this.rightLeg.xRot = -0.58F * p;
                        this.leftLeg.xRot = 0.36F * p;
                        this.head.xRot = -0.28F * p;
                    }
                } else if (sp == 2) {
                    // Pha 2: Lo lung tren dinh +16b, gong 2 nam dam chan dong + Haki Ba Vuong!
                    float p = Mth.clamp((g.getShimaTicks() - 16) / 14.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = -2.65F + tremor;
                    this.leftArm.xRot = -2.65F - tremor;
                    this.rightArm.zRot = Mth.lerp(p, 0.55F, 0.92F);
                    this.leftArm.zRot = Mth.lerp(p, -0.55F, -0.92F);
                    this.head.xRot = 0.35F * p; // Nhin thang xuong vung no ben duoi!
                    this.rightLeg.zRot = 0.25F;
                    this.leftLeg.zRot = -0.25F;
                } else if (sp == 3) {
                    // Pha 3: Meteor Slam — Gop 2 nam dam lao cam thang dung xuong dat!
                    this.rightArm.xRot = -2.95F;
                    this.leftArm.xRot = -2.95F;
                    this.rightArm.zRot = -0.20F;
                    this.leftArm.zRot = 0.20F;
                    this.body.xRot = 0.42F;
                    this.head.xRot = 0.45F;
                } else {
                    // Pha 4: Tu the dap 2 tay xuong day ho thien thach!
                    this.body.xRot = 0.52F;
                    this.rightArm.xRot = -0.65F;
                    this.leftArm.xRot = -0.65F;
                    this.rightArm.zRot = 0.35F;
                    this.leftArm.zRot = -0.35F;
                    this.rightLeg.xRot = -0.35F;
                    this.leftLeg.xRot = 0.35F;
                }
                return;
            }

            // [F] Sovereign's Leap — Nhip 1 Stomp Windup / Nhip 2 Hover Aim / Nhip 3 Slam Dive!
            int fState = g.getFState();
            if (fState == com.gurafruit.capability.IGuraData.F_STOMP_WINDUP) {
                // Nhac cao chan phai (hoac nhac duoi dai dao Murakumogiri) chuan bi giam no!
                float p = Mth.clamp(g.getFStateTicks() / 14.0F, 0.0F, 1.0F);
                float tremor = Mth.sin(ageInTicks * 2.8F) * 0.06F;
                this.rightLeg.xRot = Mth.lerp(p, 0.0F, -1.25F) + tremor;
                this.leftLeg.xRot = 0.15F * p;
                this.rightArm.xRot = Mth.lerp(p, -0.4F, -2.35F);
                this.leftArm.xRot = -0.85F * p;
                this.body.xRot = -0.14F * p;
                return;
            } else if (fState == com.gurafruit.capability.IGuraData.F_HOVER_AIM) {
                // Lo lung roi nhe nhu cong long: giang nhe 2 tay & chan giu thang bang ngam 30 block!
                float sway = Mth.sin(ageInTicks * 0.25F) * 0.05F;
                this.rightArm.xRot = -1.10F + sway;
                this.rightArm.zRot = 0.65F;
                this.leftArm.xRot = -0.95F - sway;
                this.leftArm.zRot = -0.65F;
                this.rightLeg.xRot = -0.35F;
                this.leftLeg.xRot = 0.22F;
                return;
            } else if (fState == com.gurafruit.capability.IGuraData.F_SLAM_DIVE) {
                // Lao dap vo khong gian: gio nam dam / dai dao bo thang xuong muc tieu!
                this.rightArm.xRot = -2.95F;
                this.leftArm.xRot = -2.75F;
                this.rightArm.zRot = -0.18F;
                this.leftArm.zRot = 0.18F;
                this.body.xRot = 0.42F;
                this.rightLeg.xRot = 0.28F;
                this.leftLeg.xRot = -0.22F;
                return;
            }

            // [C] Spatial Clamp: Giang rong 2 tay -> Vo manh truoc nguc
            if (g.getClampPhase() == 1) {
                float p = Mth.clamp(g.getClampTicks() / 8.0F, 0.0F, 1.0F);
                this.rightArm.xRot = -1.42F;
                this.leftArm.xRot = -1.42F;
                this.rightArm.zRot = 1.18F * p;
                this.leftArm.zRot = -1.18F * p;
                this.rightLeg.zRot = 0.20F;
                this.leftLeg.zRot = -0.20F;
                return;
            } else if (g.getClampPhase() == 2) {
                float p = Mth.clamp((g.getClampTicks() - 13) / 6.0F, 0.0F, 1.0F);
                this.rightArm.xRot = -1.52F;
                this.leftArm.xRot = -1.52F;
                this.rightArm.yRot = 0.76F * p;
                this.leftArm.yRot = -0.76F * p;
                return;
            }

            int ts = g.getTsunamiTicks();
            if (ts > 0 && ts <= 38) {
                YonkoPosePresets.applyDualSideStrike(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, ts, ageInTicks);
                return;
            }

            // [G] Heaven-Splitting Clash: Gio cao Dai Dao sau vai -> Quet 180 do!
            if (g.getMeidoPhase() == 1) {
                float p = Mth.clamp(g.getMeidoTicks() / 10.0F, 0.0F, 1.0F);
                this.rightArm.xRot = Mth.lerp(p, -1.2F, -2.90F);
                this.rightArm.zRot = 0.35F * p;
                this.leftArm.xRot = -1.55F * p;
                return;
            } else if (g.getMeidoPhase() == 2) {
                this.rightArm.xRot = -0.62F;
                this.rightArm.yRot = 1.05F;
                this.body.yRot = -0.40F;
                return;
            }

            // [Z] Kaishin Tap / Hold: Gong keo tay phai ra sau (rung tang dan) -> Dam thoc xoay than bung luc!
            if (g.isChargingZ()) {
                float p = Mth.clamp(g.getZChargeTicks() / 16.0F, 0.0F, 1.0F);
                float vib = Mth.sin(ageInTicks * 3.2F) * 0.05F * p;
                this.rightArm.xRot = Mth.lerp(p, -0.35F, 0.88F) + vib;
                this.rightArm.zRot = 0.36F * p;
                this.leftArm.xRot = -1.38F * p;
                this.body.yRot = 0.34F * p;
                return;
            }
            int kt = g.getKaishinTicks();
            if (kt > 0) {
                float p = Mth.clamp((kt - 7) / 5.0F, 0.0F, 1.0F);
                this.rightArm.xRot = Mth.lerp(p, -1.78F, -1.48F);
                this.rightArm.yRot = -0.18F;
                this.leftArm.xRot = 0.55F;
                this.body.yRot = -0.36F;
                return;
            }

            int flT = g.getFaultlineTicks();
            if (flT > 0 && flT <= 15) {
                YonkoPosePresets.applyHalfSecondStomp(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, flT, true);
                return;
            }
            if (g.getRuptureAnimTicks() > 0) {
                if (g.getRuptureAnimMode() == 1) {
                    this.rightArm.xRot = -2.25F;
                    this.rightArm.yRot = 0.25F;
                } else {
                    this.rightLeg.xRot = -0.88F;
                }
                return;
            }

            // [M1] Heavy Quake Strikes / Murakumogiri Swings (smooth swing arc!)
            int m1t = g.getM1AnimTicks();
            if (m1t > 0) {
                float p = 1.0F - (m1t / 9.0F);
                float swing = Mth.sin(p * (float) Math.PI);
                int prevStep = (g.getM1Combo() + 2) % 3; // nhip vua danh
                if (prevStep == 0) {
                    this.rightArm.xRot = -1.55F * swing;
                    this.rightArm.yRot = 0.72F * swing;
                    this.body.yRot = -0.26F * swing;
                } else if (prevStep == 1) {
                    this.leftArm.xRot = -1.55F * swing;
                    this.leftArm.yRot = -0.72F * swing;
                    this.body.yRot = 0.26F * swing;
                } else {
                    // Nhip 3 Finisher: Dam thang uy luc
                    this.rightArm.xRot = -1.72F * swing;
                    this.leftArm.xRot = 0.45F * swing;
                    this.body.xRot = 0.16F * swing;
                }
                return;
            }

            // Tu the cam Dai Dao Murakumogiri uy dung (Idle / Walk ready stance)
            if (player.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get())) {
                float breathe = Mth.sin(ageInTicks * 0.08F) * 0.03F;
                this.rightArm.xRot = -0.52F + breathe;
                this.rightArm.zRot = 0.14F;
                this.leftArm.xRot = -0.22F - breathe;
                this.leftArm.zRot = -0.10F;
            }
        });

        // --- HIE HIE NO MI ANIMATIONS ---
        player.getCapability(HieDataProvider.HIE_DATA).ifPresent(h -> {
            if (!h.hasFruit()) return;
            this.rightLeg.visible = true;
            this.leftLeg.visible = true;

            // [R] ICE AGE: Bay len +6.5b giang 2 tay thi trien tu tren cao -> ha xuong dat!
            if (h.getIceAgeCastTicks() > 0) {
                int ct = h.getIceAgeCastTicks();
                if (ct <= 16) {
                    float p = ct / 16.0F;
                    this.rightArm.xRot = -2.15F * p; this.leftArm.xRot = -2.15F * p;
                    this.rightArm.zRot = 0.65F * p;  this.leftArm.zRot = -0.65F * p;
                    this.head.xRot = -0.28F * p;
                    this.rightLeg.xRot = 0.35F * p;  this.leftLeg.xRot = -0.22F * p;
                } else if (ct <= 28) {
                    // Tren dinh: giang rong 2 tay ap dat Ky Bang Ha xuong ben duoi!
                    float p = Mth.clamp((ct - 16) / 10.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = Mth.lerp(p, -2.15F, -1.25F);
                    this.leftArm.xRot  = Mth.lerp(p, -2.15F, -1.25F);
                    this.rightArm.zRot = Mth.lerp(p, 0.65F, 1.15F);
                    this.leftArm.zRot  = Mth.lerp(p, -0.65F, -1.15F);
                    this.head.xRot = 0.18F * p;
                    this.rightLeg.xRot = 0.28F; this.leftLeg.xRot = -0.18F;
                } else {
                    // Ha canh xuong mat dat
                    float p = Mth.clamp((ct - 28) / 14.0F, 0.0F, 1.0F);
                    this.rightArm.xRot = Mth.lerp(p, -1.25F, -0.20F);
                    this.leftArm.xRot  = Mth.lerp(p, -1.25F, -0.20F);
                    this.rightArm.zRot = Mth.lerp(p, 1.15F, 0.12F);
                    this.leftArm.zRot  = Mth.lerp(p, -1.15F, -0.12F);
                    this.body.xRot = 0.22F * (1.0F - p);
                }
                return;
            }
            if (h.getCapsuleAnimTicks() > 0) {
                YonkoPosePresets.applyHalfSecondStomp(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, h.getCapsuleAnimTicks(), false);
                return;
            }
            if (h.getIceAgeCollapseTicks() > 0) {
                float tr = Mth.sin(ageInTicks * 2.8F) * 0.08F;
                this.rightArm.xRot = -2.45F + tr; this.leftArm.xRot = -2.45F - tr;
                this.rightArm.zRot = 0.45F; this.leftArm.zRot = -0.45F;
                this.head.xRot = -0.30F;
                return;
            }
            if (h.getMeteorPhase() == 1) {
                float tr = Mth.sin(ageInTicks * 1.8F) * 0.05F;
                this.rightArm.xRot = -2.85F + tr; this.leftArm.xRot = -2.85F - tr;
                this.rightArm.zRot = 0.36F; this.leftArm.zRot = -0.36F;
                this.head.xRot = -0.32F;
                return;
            } else if (h.getMeteorPhase() == 2) {
                int mt = h.getMeteorTicks();
                float cr = h.getMeteorChargeRatio();
                boolean full = com.hiefruit.skill.HieSkillManager.isMeteorFullCharge(cr);
                int throwTick = com.hiefruit.skill.HieSkillManager.getMeteorThrowTick(cr);
                boolean hovering = full && mt >= com.hiefruit.skill.HieSkillManager.METEOR_HOVER_START;
                YonkoPosePresets.applyOverheadMeteorThrow(this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, mt, throwTick, hovering, ageInTicks);
                return;
            }
            if (h.getGlovePhase() == 1) {
                this.rightArm.xRot = 0.78F; this.rightArm.zRot = 0.34F; this.leftArm.xRot = -1.28F; this.body.yRot = 0.32F;
                return;
            } else if (h.getGlovePhase() == 2) {
                this.rightArm.xRot = -1.72F; this.body.yRot = -0.36F;
                return;
            }
            if (h.getPheasantTicks() > 0) {
                this.rightArm.xRot = -1.52F; this.leftArm.xRot = -1.52F; this.rightArm.yRot = 0.18F; this.leftArm.yRot = -0.18F;
                return;
            }
            if (h.isChargingZ() || h.getPartisanVolleyLeft() > 0) {
                float sway = Mth.sin(ageInTicks * 0.9F) * 0.12F;
                this.rightArm.xRot = -1.42F + sway; this.leftArm.xRot = -1.42F - sway;
                this.rightArm.zRot = 0.56F; this.leftArm.zRot = -0.56F;
                return;
            }
            if (h.isGlideActive()) {
                float gs = Mth.sin(ageInTicks * 0.35F) * 0.14F;
                this.body.xRot = 0.32F; this.body.yRot = 0.25F + gs * 0.4F;
                this.rightArm.xRot = 0.65F; this.rightArm.zRot = 0.48F;
                this.leftArm.xRot = -0.82F; this.leftArm.zRot = -0.35F;
                this.rightLeg.xRot = -0.45F + gs; this.leftLeg.xRot = 0.52F - gs;
                return;
            }
            if (h.getM1AnimTicks() > 0) {
                float p = 1.0F - (h.getM1AnimTicks() / 9.0F);
                float sw = Mth.sin(p * (float) Math.PI);
                this.rightArm.xRot = -1.55F * sw;
                this.rightArm.yRot = (h.getM1Combo() % 2 == 0 ? 0.75F : -0.75F) * sw;
                return;
            }
            if (player.getMainHandItem().is(HieItems.ICE_SABER.get())) {
                this.rightArm.xRot = -0.42F + Mth.sin(ageInTicks * 0.08F) * 0.03F;
                this.rightArm.zRot = 0.12F;
            }
        });

        // --- PIKA PIKA NO MI (RADIANT SOLAR v7.2) ANIMATIONS ---
        player.getCapability(PikaDataProvider.PIKA_DATA).ifPresent(pk -> {
            if (!pk.hasFruit()) return;
            this.rightLeg.visible = true;
            this.leftLeg.visible = true;

            // [B] TENRAI: Gilgamesh Sky Ascension (arms spread wide, looking down at battlefield)
            if (pk.getBPhase() > 0) {
                float tr = Mth.sin(ageInTicks * 2.4F) * 0.06F;
                this.rightArm.xRot = -2.10F + tr; this.leftArm.xRot = -2.10F - tr;
                this.rightArm.zRot = 0.88F; this.leftArm.zRot = -0.88F;
                this.head.xRot = 0.24F;
                this.rightLeg.xRot = 0.26F; this.leftLeg.xRot = -0.18F;
                return;
            }
            // [F+Z] Continental Sweep Laser: Sweeping blazing right arm smoothly LEFT -> RIGHT across 36 blocks!
            if (pk.getSweepTicks() > 0) {
                float sp = Mth.clamp(pk.getSweepTicks() / 20.0F, 0.0F, 1.0F);
                this.rightArm.xRot = -1.25F;
                this.rightArm.yRot = Mth.lerp(sp, 0.85F, -0.85F);
                this.leftArm.xRot  = -1.15F;
                this.leftArm.yRot  = 0.45F;
                this.body.yRot     = Mth.lerp(sp, 0.35F, -0.35F);
                this.head.xRot     = 0.32F;
                return;
            }
            // [V] Yasakani no Magatama: Signature crossed glowing wrists aiming down!
            if (pk.getVTicks() > 0) {
                float tr = Mth.sin(ageInTicks * 3.2F) * 0.05F;
                this.rightArm.xRot = -1.24F + tr; this.leftArm.xRot = -1.24F - tr;
                this.rightArm.yRot = 0.56F; this.leftArm.yRot = -0.56F;
                this.rightArm.zRot = -0.18F; this.leftArm.zRot = 0.18F;
                this.head.xRot = 0.22F;
                return;
            }
            // [Z] 5-Stage Overcharge Laser Finger: KHOA CUNG tay phai gio thang ra truoc mat theo huong nhin!
            if (pk.isChargingZ() || pk.getZRecoilTicks() > 0) {
                int st = pk.isChargingZ() ? com.pikafruit.skill.PikaSkillManager.getLaserStageForTicks(pk.getZChargeTicks()) : 2;
                float vib = (pk.isChargingZ() && st > 0) ? Mth.sin(ageInTicks * (2.0F + st * 0.8F)) * (0.012F * st) : 0.0F;
                this.body.yRot = 0.12F;
                this.body.xRot = 0.0F;
                this.rightArm.xRot = -1.5708F + this.head.xRot + vib;
                this.rightArm.yRot = this.head.yRot - 0.05F;
                this.rightArm.zRot = 0.0F;
                this.leftArm.xRot = st >= 4 ? (-1.46F + this.head.xRot * 0.85F) : 0.16F;
                this.leftArm.yRot = st >= 4 ? (this.head.yRot + 0.45F) : 0.0F;
                this.leftArm.zRot = st >= 4 ? 0.0F : -0.10F;
                this.rightLeg.xRot = 0.0F; this.leftLeg.xRot = 0.0F;
                return;
            }
            // [R] Light Clones: Light-Split crossed-arm flash (1..10t) & Omnislash Recast command pose!
            if (pk.getRRecastTicks() > 0 && pk.getRRecastTicks() <= 20) {
                this.body.yRot = 0.22F;
                this.rightArm.xRot = -1.65F; this.rightArm.yRot = -0.10F; this.rightArm.zRot = 0.08F;
                this.leftArm.xRot = 0.25F;   this.leftArm.zRot = -0.22F;
                return;
            }
            if (pk.getRTicks() > 0 && pk.getRTicks() <= 10) {
                float sp = Mth.clamp(pk.getRTicks() / 10.0F, 0.0F, 1.0F);
                this.rightArm.xRot = -1.35F; this.leftArm.xRot = -1.35F;
                this.rightArm.yRot = Mth.lerp(sp, 0.65F, -0.45F);
                this.leftArm.yRot  = Mth.lerp(sp, -0.65F, 0.45F);
                this.rightArm.zRot = Mth.lerp(sp, 0.0F, 0.65F);
                this.leftArm.zRot  = Mth.lerp(sp, 0.0F, -0.65F);
                return;
            }
            // [G] Solar Flash
            if (pk.getGPhase() == 1) {
                this.rightArm.xRot = -1.35F; this.leftArm.xRot = -1.35F;
                this.rightArm.yRot = 0.65F;  this.leftArm.yRot = -0.65F;
                return;
            } else if (pk.getGPhase() == 2) {
                this.rightArm.xRot = -1.48F; this.leftArm.xRot = -1.48F;
                this.rightArm.zRot = 1.25F;  this.leftArm.zRot = -1.25F;
                this.body.xRot = -0.16F;
                return;
            }
            // [X] Light-Speed Kick
            if (pk.getXPhase() == 1) {
                this.body.xRot = -0.18F; this.rightLeg.xRot = 0.92F;
                this.rightArm.zRot = 0.58F; this.leftArm.zRot = -0.58F;
                return;
            } else if (pk.getXPhase() == 2) {
                this.body.xRot = -0.26F; this.rightLeg.xRot = -1.62F; this.leftLeg.xRot = 0.45F;
                this.rightArm.xRot = 0.65F; this.leftArm.xRot = -0.85F;
                return;
            }
            // [C] Yata no Kagami / A-B-C Execution (Phase 3: Aerial 1.0s aiming-down laser charge!)
            if (pk.getCMode() == 2 && pk.getCPhase() == 3) {
                float vib = Mth.sin(ageInTicks * 3.0F) * 0.045F;
                this.body.yRot = 0.25F;
                this.rightArm.xRot = -1.18F + vib; this.rightArm.yRot = -0.10F;
                this.leftArm.xRot = -1.08F; this.leftArm.yRot = 0.45F;
                this.head.xRot = 0.35F;
                return;
            }
            if (pk.getCPhase() > 0) {
                this.body.xRot = 0.34F; this.rightLeg.xRot = -1.45F;
                this.rightArm.xRot = -1.55F; this.leftArm.xRot = 0.45F;
                return;
            }
            // [M1] Light Combat / Ama no Murakumo
            if (pk.getM1AnimTicks() > 0) {
                float p = 1.0F - (pk.getM1AnimTicks() / 9.0F);
                float sw = Mth.sin(p * (float) Math.PI);
                this.rightArm.xRot = -1.58F * sw;
                this.rightArm.yRot = (pk.getM1Combo() % 2 == 0 ? 0.78F : -0.78F) * sw;
                return;
            }
            // [F] Light-Step phi than / lo lung sau khi bam skill 7: khoa tu the DUNG THANG (het bi dang roi!)
            if (pk.getFAirHoverTicks() > 0) {
                this.body.xRot = 0.0F;
                this.body.yRot = 0.0F;
                this.body.zRot = 0.0F;
                this.rightLeg.xRot = 0.0F; this.rightLeg.zRot = 0.02F;
                this.leftLeg.xRot  = 0.0F; this.leftLeg.zRot  = -0.02F;
                this.rightArm.xRot = -0.18F; this.rightArm.zRot = 0.16F;
                this.leftArm.xRot  = -0.18F; this.leftArm.zRot  = -0.16F;
                return;
            }
            if (player.getMainHandItem().is(PikaItems.AMA_NO_MURAKUMO.get())) {
                this.rightArm.xRot = -0.42F + Mth.sin(ageInTicks * 0.08F) * 0.03F;
                this.rightArm.zRot = 0.10F;
            }
        });

        // Dong bo lop ao ngoai (Sleeve/Jacket/Pants) cua PlayerModel de tay ao luon di theo khung xuong!
        if ((Object) this instanceof PlayerModel<?> pm) {
            pm.rightSleeve.copyFrom(this.rightArm);
            pm.leftSleeve.copyFrom(this.leftArm);
            pm.jacket.copyFrom(this.body);
            pm.rightPants.copyFrom(this.rightLeg);
            pm.leftPants.copyFrom(this.leftLeg);
        }
    }
}
