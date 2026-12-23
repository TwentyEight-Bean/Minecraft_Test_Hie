package com.yonkofruits.client.anim;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Thu vien hoat anh tai su dung dung chung cho ca 3 Trai (Magu · Gura · Hie):
 *  - Nen gon cac pose dung chung (dam chan 0.5s, dam lien hoan len troi, dap 2 tay ngang, nem tren khong, bay thi trien).
 */
public final class YonkoPosePresets {
    private YonkoPosePresets() {}

    /** Pose Dam Chan 0.50s (1..6t do cao chan phai -> 7..10t dap manh xuong dat -> 11..15t thu chan). */
    public static void applyHalfSecondStomp(ModelPart head, ModelPart body,
                                            ModelPart rightArm, ModelPart leftArm,
                                            ModelPart rightLeg, ModelPart leftLeg,
                                            int tick, boolean armsRaised) {
        float armLift = armsRaised ? -1.45F : -0.65F;
        if (tick <= 6) {
            float f = tick / 6.0F;
            float e = f * f * (3.0F - 2.0F * f);
            rightLeg.xRot = -1.35F * e;
            leftLeg.xRot  = 0.22F * e;
            rightArm.xRot = armLift * e; rightArm.zRot = 0.60F * e;
            leftArm.xRot  = armLift * e; leftArm.zRot  = -0.60F * e;
            body.xRot = -0.14F * e;
        } else if (tick <= 10) {
            float s = (tick - 6) / 4.0F;
            float ease = s * s;
            rightLeg.xRot = Mth.lerp(ease, -1.35F, 0.36F);
            leftLeg.xRot  = -0.25F * ease;
            body.xRot = Mth.lerp(ease, -0.14F, 0.35F);
            head.xRot = 0.22F * ease;
            rightArm.xRot = Mth.lerp(ease, armLift, 0.44F); rightArm.zRot = 0.48F;
            leftArm.xRot  = Mth.lerp(ease, armLift, 0.44F); leftArm.zRot  = -0.48F;
        } else {
            float rec = Mth.clamp((tick - 10) / 5.0F, 0.0F, 1.0F);
            rightLeg.xRot = Mth.lerp(rec, 0.36F, 0.0F);
            body.xRot = Mth.lerp(rec, 0.35F, 0.0F);
            rightArm.xRot = Mth.lerp(rec, 0.44F, 0.0F);
            leftArm.xRot  = Mth.lerp(rec, 0.44F, 0.0F);
        }
    }

    /** Pose Dam Lien Hoan 2 Tay Thang Len Troi (Magu [V] Ryusei Kazan). */
    public static void applySkywardPunchBarrage(ModelPart head, ModelPart body,
                                                ModelPart rightArm, ModelPart leftArm,
                                                ModelPart rightLeg, ModelPart leftLeg,
                                                float ageInTicks) {
        float cycle = Mth.sin(ageInTicks * 1.85F);
        float rPunch = Math.max(0.0F, cycle);
        float lPunch = Math.max(0.0F, -cycle);
        rightArm.xRot = Mth.lerp(rPunch, -1.45F, -3.12F);
        leftArm.xRot  = Mth.lerp(lPunch, -1.45F, -3.12F);
        rightArm.zRot = 0.28F - rPunch * 0.18F;
        leftArm.zRot  = -0.28F + lPunch * 0.18F;
        body.yRot = cycle * 0.34F;
        body.xRot = -0.22F;
        head.xRot = -0.50F;
        rightLeg.zRot = 0.24F;
        leftLeg.zRot  = -0.24F;
    }

    /** Pose 2 Tay Bat Cheo -> Dap Bung Sang Ngang +-90° (Gura [V] Twin Tsunamis, chuan Euler Z*Y*X!). */
    public static void applyDualSideStrike(ModelPart head, ModelPart body,
                                           ModelPart rightArm, ModelPart leftArm,
                                           ModelPart rightLeg, ModelPart leftLeg,
                                           int ts, float ageInTicks) {
        float tremor = Mth.sin(ageInTicks * 3.0F) * 0.07F;
        if (ts < 18) {
            float p = Math.min(1.0F, ts / 16.0F);
            float e = p * p * (3.0F - 2.0F * p);
            rightArm.xRot = Mth.lerp(e, -0.30F, -1.28F);
            leftArm.xRot  = Mth.lerp(e, -0.30F, -1.28F);
            rightArm.yRot = Mth.lerp(e, 0.0F, 0.78F);
            leftArm.yRot  = Mth.lerp(e, 0.0F, -0.78F);
            rightArm.zRot = Mth.lerp(e, 0.0F, -0.22F);
            leftArm.zRot  = Mth.lerp(e, 0.0F, 0.22F);
            body.xRot     = 0.18F * e;
            rightLeg.zRot = 0.20F * e;
            leftLeg.zRot  = -0.20F * e;
        } else if (ts <= 23) {
            float p = (ts - 17) / 6.0F;
            float snap = 1.0F - (1.0F - p) * (1.0F - p) * (1.0F - p);
            rightArm.xRot = Mth.lerp(snap, -1.28F, 0.0F);
            leftArm.xRot  = Mth.lerp(snap, -1.28F, 0.0F);
            rightArm.yRot = Mth.lerp(snap, 0.78F, 0.0F);
            leftArm.yRot  = Mth.lerp(snap, -0.78F, 0.0F);
            rightArm.zRot = Mth.lerp(snap, -0.22F, 1.62F);
            leftArm.zRot  = Mth.lerp(snap, 0.22F, -1.62F);
            body.xRot     = Mth.lerp(snap, 0.18F, -0.14F);
            head.xRot     = -0.18F * snap;
            rightLeg.zRot = 0.26F;
            leftLeg.zRot  = -0.26F;
        } else if (ts <= 33) {
            rightArm.xRot = tremor * 0.6F;
            leftArm.xRot  = -tremor * 0.6F;
            rightArm.yRot = 0.0F; leftArm.yRot = 0.0F;
            rightArm.zRot = 1.62F + tremor * 0.5F;
            leftArm.zRot  = -1.62F - tremor * 0.5F;
            body.xRot     = -0.12F; head.xRot = -0.14F;
            rightLeg.zRot = 0.26F; leftLeg.zRot = -0.26F;
        } else {
            float p = Mth.clamp((ts - 33) / 5.0F, 0.0F, 1.0F);
            rightArm.xRot = Mth.lerp(p, 0.0F, -0.25F);
            leftArm.xRot  = Mth.lerp(p, 0.0F, -0.25F);
            rightArm.zRot = Mth.lerp(p, 1.62F, 0.08F);
            leftArm.zRot  = Mth.lerp(p, -1.62F, -0.08F);
            body.xRot     = Mth.lerp(p, -0.12F, 0.0F);
        }
    }

    /** Pose Dam Thoc Xoay Vai Manh (Magu [C] Tap & Hold / [G] Meigo Strike). */
    public static void applyPowerThrust(ModelPart body, ModelPart rightArm, ModelPart leftArm,
                                        ModelPart rightLeg, ModelPart leftLeg, float thrust) {
        body.xRot = 0.34F * thrust;
        body.yRot = -0.52F * thrust;
        rightArm.xRot = Mth.lerp(thrust, 0.45F, -1.72F);
        rightArm.yRot = -0.20F * thrust;
        leftArm.xRot  = 0.65F * thrust;
        leftArm.zRot  = -0.45F * thrust;
        rightLeg.xRot = -0.45F * thrust;
        leftLeg.xRot  = 0.45F * thrust;
    }

    /** Pose Nem Vat The Khong Lo Tren Khong (Hie [V] Dual-Mode Quick & Apex Throw). */
    public static void applyOverheadMeteorThrow(ModelPart head, ModelPart body,
                                                ModelPart rightArm, ModelPart leftArm,
                                                ModelPart rightLeg, ModelPart leftLeg,
                                                int mt, int throwTick, boolean hovering, float ageInTicks) {
        if (mt < throwTick) {
            float vib = hovering ? Mth.sin(ageInTicks * 3.4F) * 0.09F : 0.0F;
            rightArm.xRot = -2.95F + vib; leftArm.xRot = -2.95F - vib;
            rightArm.zRot = hovering ? 0.14F : 0.34F;
            leftArm.zRot  = hovering ? -0.14F : -0.34F;
            rightLeg.xRot = -0.45F; leftLeg.xRot = 0.35F;
            head.xRot = hovering ? 0.18F : -0.25F;
        } else {
            float p = Mth.clamp((mt - throwTick + 1) / 3.5F, 0.0F, 1.0F);
            float snap = 1.0F - (1.0F - p) * (1.0F - p);
            rightArm.xRot = Mth.lerp(snap, -2.95F, -0.45F);
            leftArm.xRot  = Mth.lerp(snap, -2.95F, -0.45F);
            body.xRot = 0.44F * snap;
            head.xRot = 0.25F * snap;
        }
    }
}
