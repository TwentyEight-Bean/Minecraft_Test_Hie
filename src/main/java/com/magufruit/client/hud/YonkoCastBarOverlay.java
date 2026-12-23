package com.magufruit.client.hud;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.skill.GuraSkillManager;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.skill.HieSkillManager;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.skill.MaguSkillManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * TIMER HUD FINAL — 1 THANH DUY NHAT (Floating Dynamic Liquid Glass Capsule 56x15px):
 *  - Da bo hoan toan thanh dem nguoc thu 2 ben duoi.
 *  - Chi hien duy nhat vien thuoc Liquid Glass sieu gon luc van chieu / delay (0.0s -> max) roi tu tat muot!
 */
public final class YonkoCastBarOverlay {
    private static final int CAP_W = 56;
    private static final int CAP_H = 15;

    private static float castPop = 0.0F;
    private static long lastFrameNs = 0L;

    private record CastData(float curTicks, float maxTicks, float thresholdFrac,
                            int accentMain, int accentBright) {}

    private YonkoCastBarOverlay() {}

    public static final IGuiOverlay HUD_CAST_BAR = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        long now = System.nanoTime();
        float dt = lastFrameNs == 0L ? 0.016F : Mth.clamp((now - lastFrameNs) * 1e-9F, 0.001F, 0.05F);
        lastFrameNs = now;

        CastData cast = resolveCast(mc, pt);
        float lerpSpeed = Math.min(1.0F, dt * 18.0F);
        castPop += ((cast != null ? 1.0F : 0.0F) - castPop) * lerpSpeed;

        if (cast == null || castPop <= 0.05F) return;

        float prog = Mth.clamp(cast.curTicks() / Math.max(1.0F, cast.maxTicks()), 0.0F, 1.0F);
        boolean pastThresh = cast.thresholdFrac() > 0.01F && prog >= cast.thresholdFrac();
        int animW = Math.max(20, Math.round(CAP_W * Mth.clamp(castPop * 1.04F, 0.45F, 1.0F)));
        int x = (width - animW) / 2;
        int y = (int) (height * 0.755F);

        int rimCol = pastThresh ? 0xAAFFFFFF : 0x48FFFFFF;
        drawDynamicCapsule(gg, x, y, animW, CAP_H, 0xCC060C15, rimCol);

        int innerW = animW - 4;
        int fillW = Math.round(innerW * prog);
        if (fillW > 0) {
            int washCol = (0x46 << 24) | (cast.accentMain() & 0x00FFFFFF);
            gg.fill(x + 2, y + 2, x + 2 + fillW, y + CAP_H - 3, washCol);
            gg.fillGradient(x + 2, y + CAP_H - 3, x + 2 + fillW, y + CAP_H - 1, cast.accentMain(), cast.accentBright());
            gg.fill(Math.max(x + 2, x + 1 + fillW), y + CAP_H - 3, x + 2 + fillW, y + CAP_H - 1, 0xFFFFFFFF);
        }

        if (cast.thresholdFrac() > 0.01F && cast.thresholdFrac() < 0.99F) {
            int tx = x + 2 + Math.round(innerW * cast.thresholdFrac());
            gg.fill(tx, y + CAP_H - 4, tx + 1, y + CAP_H - 1, pastThresh ? 0xFFFFFFFF : 0x99FFFFFF);
        }

        if (castPop > 0.55F) {
            int dotCol = pastThresh ? 0xFFFFFFFF : cast.accentBright();
            // Can giua quang hoc voi chu so "0.2s" ben trong vien thuoc
            gg.fill(x + 6, y + 6, x + 8, y + 8, dotCol);
            String tStr = String.format("%.1fs", Mth.clamp(cast.curTicks(), 0.0F, cast.maxTicks()) / 20.0F);
            int tw = mc.font.width(tStr);
            int tx = x + 10 + Math.max(0, (animW - 14 - tw) / 2);
            gg.drawString(mc.font, tStr, tx, y + 3, pastThresh ? 0xFFFFFFFF : 0xFFEAF6FF, true);
        }
    };

    private static void drawDynamicCapsule(GuiGraphics gg, int x, int y, int w, int h, int fillCol, int borderCol) {
        gg.fill(x + 2, y, x + w - 2, y + h, fillCol);
        gg.fill(x + 1, y + 1, x + 2, y + h - 1, fillCol);
        gg.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, fillCol);
        gg.fill(x, y + 2, x + 1, y + h - 2, fillCol);
        gg.fill(x + w - 1, y + 2, x + w, y + h - 2, fillCol);

        gg.fill(x + 2, y, x + w - 2, y + 1, borderCol);
        int softRim = (0x24 << 24) | (borderCol & 0x00FFFFFF);
        gg.fill(x + 2, y + h - 1, x + w - 2, y + h, softRim);
        gg.fill(x, y + 2, x + 1, y + h - 2, softRim);
        gg.fill(x + w - 1, y + 2, x + w, y + h - 2, softRim);
        gg.fill(x + 1, y + 1, x + 2, y + 2, borderCol);
        gg.fill(x + w - 2, y + 1, x + w - 1, y + 2, borderCol);
    }

    private static CastData resolveCast(Minecraft mc, float pt) {
        var maguOpt = mc.player.getCapability(MaguDataProvider.MAGU_DATA).resolve();
        if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
            IMaguData m = maguOpt.get();
            if (m.getChargingSkill() == IMaguData.CHARGE_Z) {
                return new CastData(Math.min(MaguSkillManager.Z_MAX_CHARGE, m.getChargeTicks() + pt),
                        MaguSkillManager.Z_MAX_CHARGE, 8.0F / MaguSkillManager.Z_MAX_CHARGE, 0xFFFF6A1A, 0xFFFFD866);
            }
            if (m.getChargingSkill() == IMaguData.CHARGE_C) {
                return new CastData(Math.min(MaguSkillManager.C_MAX_CHARGE, m.getChargeTicks() + pt),
                        MaguSkillManager.C_MAX_CHARGE,
                        MaguSkillManager.C_HOLD_THRESHOLD / (float) MaguSkillManager.C_MAX_CHARGE, 0xFFFF4500, 0xFFFFB84D);
            }
            if (m.getEruptionTicks() > 0 && m.getEruptionTicks() < MaguSkillManager.ERUPTION_STOMP_TICK) {
                return new CastData(m.getEruptionTicks() + pt, MaguSkillManager.ERUPTION_STOMP_TICK, 0.0F, 0xFFFF5511, 0xFFFFC055);
            }
            if (m.getDomainCastTicks() > 0) {
                return new CastData(m.getDomainCastTicks() + pt, MaguSkillManager.DOMAIN_CAST_DURATION,
                        20.0F / MaguSkillManager.DOMAIN_CAST_DURATION, 0xFFFF2400, 0xFFFFBE33);
            }
            if (m.getDomainPullTicks() > 0) {
                return new CastData(m.getDomainPullTicks() + pt, MaguSkillManager.DOMAIN_PULL_DURATION, 0.0F, 0xFFFF0033, 0xFFFF6622);
            }
            if (m.getMeigoPhase() == 1) {
                return new CastData(m.getMeigoTicks() + pt, MaguSkillManager.MEIGO_WINDUP_TICKS, 0.0F, 0xFFFF002B, 0xFFFF6644);
            }
        }

        var guraOpt = mc.player.getCapability(GuraDataProvider.GURA_DATA).resolve();
        if (guraOpt.isPresent() && guraOpt.get().hasFruit()) {
            IGuraData g = guraOpt.get();
            if (g.isChargingZ()) {
                return new CastData(Math.min(GuraSkillManager.Z_MAX_CHARGE, g.getZChargeTicks() + pt),
                        GuraSkillManager.Z_MAX_CHARGE, GuraSkillManager.Z_HOLD_THRESHOLD / (float) GuraSkillManager.Z_MAX_CHARGE,
                        0xFF38B6FF, 0xFFE8FCFF);
            }
            if (g.getZCrackTicks() > 0) {
                return new CastData(g.getZCrackTicks() + pt, Math.max(1, g.getZCrackMaxTicks()), 0.0F, 0xFF52D1FF, 0xFFFFFFFF);
            }
            if (g.getFaultlineTicks() > 0 && g.getFaultlineTicks() < GuraSkillManager.FAULTLINE_STOMP_TICK) {
                return new CastData(g.getFaultlineTicks() + pt, GuraSkillManager.FAULTLINE_STOMP_TICK, 0.0F, 0xFF42C8FF, 0xFFFFFFFF);
            }
            if (g.getClampPhase() > 0) {
                return new CastData(g.getClampTicks() + pt, GuraSkillManager.CLAMP_STAGE3_TICK,
                        GuraSkillManager.CLAMP_STAGE2_TICK / (float) GuraSkillManager.CLAMP_STAGE3_TICK, 0xFF2EA8DF, 0xFFE8FCFF);
            }
            if (g.getMeidoPhase() > 0) {
                return new CastData(g.getMeidoTicks() + pt, GuraSkillManager.MEIDO_SHATTER_TICK,
                        GuraSkillManager.MEIDO_STRIKE_GLASS_TICK / (float) GuraSkillManager.MEIDO_SHATTER_TICK, 0xFFD00028, 0xFFFF6680);
            }
            if (g.getTsunamiTicks() > 0 && g.getTsunamiTicks() <= GuraSkillManager.TSUNAMI_RELEASE_TICK) {
                return new CastData(g.getTsunamiTicks() + pt, GuraSkillManager.TSUNAMI_RELEASE_TICK,
                        GuraSkillManager.TSUNAMI_PUNCH_TICK / (float) GuraSkillManager.TSUNAMI_RELEASE_TICK, 0xFF1482B8, 0xFF9AF4FF);
            }
            if (g.getShimaPhase() >= 1 && g.getShimaPhase() <= 3) {
                return new CastData(g.getShimaTicks() + pt, GuraSkillManager.SHIMA_SLAM_TICKS,
                        GuraSkillManager.SHIMA_CHARGE_TICKS / (float) GuraSkillManager.SHIMA_SLAM_TICKS, 0xFF42C8FF, 0xFFFF4D66);
            }
            if (g.getFState() == IGuraData.F_STOMP_WINDUP) {
                return new CastData(g.getFStateTicks() + pt, GuraSkillManager.F_STOMP_TICKS, 0.0F, 0xFF38B6FF, 0xFFFFFFFF);
            }
        }

        var hieOpt = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (hieOpt.isPresent() && hieOpt.get().hasFruit()) {
            IHieData h = hieOpt.get();
            if (h.isChargingZ()) {
                return new CastData(Math.min(HieSkillManager.Z_MAX_CHARGE, h.getZChargeTicks() + pt),
                        HieSkillManager.Z_MAX_CHARGE, HieSkillManager.Z_HOLD_THRESHOLD / (float) HieSkillManager.Z_MAX_CHARGE,
                        0xFF2694D4, 0xFF7CF8F0);
            }
            if (h.getPheasantTicks() > 0) {
                return new CastData(h.getPheasantTicks() + pt, HieSkillManager.PHEASANT_WINDUP, 0.0F, 0xFF2288CC, 0xFF8CF8F2);
            }
            if (h.getCapsuleAnimTicks() > 0 && h.getCapsuleAnimTicks() < HieSkillManager.CAPSULE_STOMP_TICK) {
                return new CastData(h.getCapsuleAnimTicks() + pt, HieSkillManager.CAPSULE_STOMP_TICK, 0.0F, 0xFF2896D4, 0xFF90FAF5);
            }
            if (h.getGlovePhase() == 1) {
                return new CastData(h.getGloveTicks() + pt, HieSkillManager.GLOVE_WINDUP, 0.0F, 0xFF42C8FF, 0xFFFF335E);
            }
            if (h.getMeteorPhase() == 1) {
                return new CastData(h.getMeteorTicks() + pt, HieSkillManager.METEOR_MAX_CHARGE,
                        HieSkillManager.METEOR_FULL_THRESHOLD, 0xFF2A88D0, 0xFF66F4EC);
            }
            if (h.getMeteorPhase() == 2) {
                boolean full = HieSkillManager.isMeteorFullCharge(h.getMeteorChargeRatio());
                int mt = h.getMeteorTicks();
                if (full && mt >= HieSkillManager.METEOR_HOVER_START && mt < HieSkillManager.METEOR_THROW_TICK) {
                    float cur = (mt - HieSkillManager.METEOR_HOVER_START) + pt;
                    float max = (float) (HieSkillManager.METEOR_THROW_TICK - HieSkillManager.METEOR_HOVER_START);
                    return new CastData(cur, max, 0.0F, 0xFF56EEE6, 0xFFFFFFFF);
                }
            }
            if (h.getIceAgeCastTicks() > 0 && h.getIceAgeCastTicks() <= 26) {
                return new CastData(h.getIceAgeCastTicks() + pt, 26.0F, 0.0F, 0xFF44AEF0, 0xFFFFFFFF);
            }
            if (h.getIceAgeCollapseTicks() > 0 && h.getIceAgeCollapseTicks() <= HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK) {
                return new CastData(h.getIceAgeCollapseTicks() + pt, HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK,
                        HieSkillManager.ICE_AGE_DRILL_RECOIL_END / (float) HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK,
                        0xFF6A68D6, 0xFF66F4EC);
            }
        }
        return null;
    }
}
