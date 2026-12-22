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
 * TIMER HUD 2.0 (2026 Minimal Liquid Glass Dual-Pill — BO SACH CHU DAI RONG!):
 *  1) CAST / WIND-UP BAR (Dem tien 0.0s -> max, tu tat khi van xong):
 *     - Thanh Liquid Glass sieu gon 104x5px, chay tu TRAI -> PHAI + tia sang dau thanh + chi hien so giay (VD: "0.4s").
 *  2) ACTIVE DURATION BAR (Dem nguoc max -> 0.0s cho ky nang co thoi luong hoat dong):
 *     - Kieu dang rieng biet: thanh 88x4px chia 4 khoang rut dan tu PHAI -> TRAI + cham tron phat sang + so dem nguoc (VD: "11.4s").
 */
public final class YonkoCastBarOverlay {
    private static final int CAST_W = 104;
    private static final int CAST_H = 5;
    private static final int DUR_W = 88;
    private static final int DUR_H = 4;

    private record CastBarData(float curTicks, float maxTicks, float thresholdFrac,
                               int colorA, int colorB, int textColor) {}

    private record DurationBarData(float remainTicks, float totalTicks, int accentColor) {}

    private YonkoCastBarOverlay() {}

    public static final IGuiOverlay HUD_CAST_BAR = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        CastBarData cast = resolveCastBar(mc, pt);
        DurationBarData dur = resolveDurationBar(mc, pt);
        if (cast == null && dur == null) return;

        int baseY = (int) (height * 0.745F);

        // =====================================================================
        // TRACK 1: CAST / WIND-UP / CHARGE (0.0s -> max, fills LEFT -> RIGHT!)
        // =====================================================================
        if (cast != null) {
            float prog = Mth.clamp(cast.curTicks() / Math.max(1.0F, cast.maxTicks()), 0.0F, 1.0F);
            int x = (width - CAST_W) / 2;
            int y = baseY;
            int fillW = Math.round(CAST_W * prog);

            // Minimal Liquid Glass rounded pill shell
            drawPill(gg, x - 3, y - 2, CAST_W + 6, CAST_H + 4, 0xB808111B, 0x38FFFFFF);
            gg.fill(x, y, x + CAST_W, y + CAST_H, 0xAA132233);

            if (fillW > 0) {
                gg.fillGradient(x, y, x + fillW, y + CAST_H, cast.colorA(), cast.colorB());
                // Crisp glowing leading spark
                gg.fill(Math.max(x, x + fillW - 2), y, x + fillW, y + CAST_H, 0xF0FFFFFF);
            }
            if (cast.thresholdFrac() > 0.01F && cast.thresholdFrac() < 0.99F) {
                int tx = x + Math.round(CAST_W * cast.thresholdFrac());
                gg.fill(tx, y - 1, tx + 1, y + CAST_H + 1, 0xDDFFFFFF);
            }

            // ONLY clean minimal numeric time (ZERO verbose text!)
            String num = String.format("%.1fs", Mth.clamp(cast.curTicks(), 0.0F, cast.maxTicks()) / 20.0F);
            gg.drawString(mc.font, num, x + CAST_W + 6, y - 2, cast.textColor(), true);
        }

        // =====================================================================
        // TRACK 2: ACTIVE DURATION / DOMAIN (max -> 0.0s, drains FULL -> EMPTY!)
        // =====================================================================
        if (dur != null) {
            float remFrac = Mth.clamp(dur.remainTicks() / Math.max(1.0F, dur.totalTicks()), 0.0F, 1.0F);
            int x = (width - DUR_W) / 2;
            int y = (cast != null) ? (baseY + 13) : baseY;
            int fillW = Math.round(DUR_W * remFrac);

            boolean lowWarn = dur.remainTicks() <= 40.0F && ((mc.player.tickCount / 4) % 2 == 0);
            int activeCol = lowWarn ? 0xFFFF6B6B : dur.accentColor();

            // Distinct visual style: darker pill + pulsing status dot on left + 4-segment draining bar!
            drawPill(gg, x - 9, y - 2, DUR_W + 12, DUR_H + 4, 0xA8060D16, 0x2CFFFFFF);
            // Pulsing active indicator dot
            gg.fill(x - 6, y + 1, x - 4, y + 3, activeCol);

            gg.fill(x, y, x + DUR_W, y + DUR_H, 0x99101C2A);
            if (fillW > 0) {
                int softBot = (0xCC << 24) | (activeCol & 0x00FFFFFF);
                gg.fillGradient(x, y, x + fillW, y + DUR_H, activeCol, softBot);
            }
            // Subtle 4-segment notches so Duration Bar looks visually distinct from Cast Bar!
            for (int seg = 1; seg <= 3; seg++) {
                int sx = x + (DUR_W * seg) / 4;
                gg.fill(sx, y, sx + 1, y + DUR_H, 0x99060D16);
            }

            // ONLY clean countdown seconds (e.g. "11.4s")
            String remTxt = String.format("%.1fs", Math.max(0.0F, dur.remainTicks()) / 20.0F);
            gg.drawString(mc.font, remTxt, x + DUR_W + 6, y - 2, lowWarn ? 0xFFFF8888 : 0xFFE6F4FF, true);
        }
    };

    private static void drawPill(GuiGraphics gg, int x, int y, int w, int h, int bg, int border) {
        gg.fill(x + 1, y, x + w - 1, y + h, bg);
        gg.fill(x, y + 1, x + 1, y + h - 1, bg);
        gg.fill(x + w - 1, y + 1, x + w, y + h - 1, bg);
        gg.fill(x + 2, y, x + w - 2, y + 1, border);
    }

    /**
     * Resolve Mode A: WIND-UP / CHARGE / CAST DELAY (counts UP 0.0 -> max, vanishes on completion!)
     */
    private static CastBarData resolveCastBar(Minecraft mc, float pt) {
        var maguOpt = mc.player.getCapability(MaguDataProvider.MAGU_DATA).resolve();
        if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
            IMaguData m = maguOpt.get();
            if (m.getChargingSkill() == IMaguData.CHARGE_Z) {
                return new CastBarData(Math.min(MaguSkillManager.Z_MAX_CHARGE, m.getChargeTicks() + pt),
                        MaguSkillManager.Z_MAX_CHARGE, 8.0F / MaguSkillManager.Z_MAX_CHARGE, 0xFFFF7A1A, 0xFFFFD060, 0xFFFFD699);
            }
            if (m.getChargingSkill() == IMaguData.CHARGE_C) {
                return new CastBarData(Math.min(28.0F, m.getChargeTicks() + pt), 28.0F,
                        MaguSkillManager.C_HOLD_THRESHOLD / 28.0F, 0xFFFF4500, 0xFFFFAA33, 0xFFFFC499);
            }
            if (m.getEruptionTicks() > 0 && m.getEruptionTicks() < MaguSkillManager.ERUPTION_STOMP_TICK) {
                return new CastBarData(m.getEruptionTicks() + pt, MaguSkillManager.ERUPTION_STOMP_TICK, 0.0F,
                        0xFFFF5511, 0xFFFFB844, 0xFFFFD699);
            }
            if (m.getDomainCastTicks() > 0) {
                return new CastBarData(m.getDomainCastTicks() + pt, MaguSkillManager.DOMAIN_CAST_DURATION,
                        20.0F / MaguSkillManager.DOMAIN_CAST_DURATION, 0xFFFF2400, 0xFFFFB020, 0xFFFFE0A0);
            }
            if (m.getDomainPullTicks() > 0) {
                return new CastBarData(m.getDomainPullTicks() + pt, MaguSkillManager.DOMAIN_PULL_DURATION, 0.0F,
                        0xFFFF0033, 0xFFFF661A, 0xFFFFB0C0);
            }
            if (m.getMeigoPhase() == 1) {
                return new CastBarData(m.getMeigoTicks() + pt, 10.0F, 0.0F, 0xFFFF002B, 0xFFFF5533, 0xFFFFB8C4);
            }
        }

        var guraOpt = mc.player.getCapability(GuraDataProvider.GURA_DATA).resolve();
        if (guraOpt.isPresent() && guraOpt.get().hasFruit()) {
            IGuraData g = guraOpt.get();
            if (g.isChargingZ()) {
                return new CastBarData(Math.min(GuraSkillManager.Z_MAX_CHARGE, g.getZChargeTicks() + pt),
                        GuraSkillManager.Z_MAX_CHARGE, GuraSkillManager.Z_HOLD_THRESHOLD / (float) GuraSkillManager.Z_MAX_CHARGE,
                        0xFF38B6FF, 0xFFE8FCFF, 0xFFD2F7FF);
            }
            if (g.getZCrackTicks() > 0) {
                return new CastBarData(g.getZCrackTicks() + pt, Math.max(1, g.getZCrackMaxTicks()), 0.0F,
                        0xFF52D1FF, 0xFFFFFFFF, 0xFFFFFFFF);
            }
            if (g.getFaultlineTicks() > 0 && g.getFaultlineTicks() < GuraSkillManager.FAULTLINE_STOMP_TICK) {
                return new CastBarData(g.getFaultlineTicks() + pt, GuraSkillManager.FAULTLINE_STOMP_TICK, 0.0F,
                        0xFF42C8FF, 0xFFFFFFFF, 0xFFD8F7FF);
            }
            if (g.getClampPhase() > 0) {
                return new CastBarData(g.getClampTicks() + pt, GuraSkillManager.CLAMP_STAGE3_TICK,
                        GuraSkillManager.CLAMP_STAGE2_TICK / (float) GuraSkillManager.CLAMP_STAGE3_TICK,
                        0xFF2EA8DF, 0xFFE8FCFF, 0xFFD2F7FF);
            }
            if (g.getMeidoPhase() > 0) {
                return new CastBarData(g.getMeidoTicks() + pt, GuraSkillManager.MEIDO_SHATTER_TICK,
                        GuraSkillManager.MEIDO_STRIKE_GLASS_TICK / (float) GuraSkillManager.MEIDO_SHATTER_TICK,
                        0xFFB8001F, 0xFFFF4D66, 0xFFFFCCD5);
            }
            if (g.getTsunamiTicks() > 0 && g.getTsunamiTicks() <= GuraSkillManager.TSUNAMI_RELEASE_TICK) {
                return new CastBarData(g.getTsunamiTicks() + pt, GuraSkillManager.TSUNAMI_RELEASE_TICK,
                        GuraSkillManager.TSUNAMI_PUNCH_TICK / (float) GuraSkillManager.TSUNAMI_RELEASE_TICK,
                        0xFF0A5C85, 0xFF8EF0FF, 0xFFB8F2FF);
            }
            if (g.getShimaPhase() >= 1 && g.getShimaPhase() <= 3) {
                return new CastBarData(g.getShimaTicks() + pt, GuraSkillManager.SHIMA_SLAM_TICKS,
                        GuraSkillManager.SHIMA_CHARGE_TICKS / (float) GuraSkillManager.SHIMA_SLAM_TICKS,
                        0xFF42C8FF, 0xFFFF3355, 0xFFE8FCFF);
            }
            if (g.getFState() == IGuraData.F_STOMP_WINDUP) {
                return new CastBarData(g.getFStateTicks() + pt, GuraSkillManager.F_STOMP_TICKS, 0.0F,
                        0xFF38B6FF, 0xFFFFFFFF, 0xFFD8F7FF);
            }
        }

        var hieOpt = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (hieOpt.isPresent() && hieOpt.get().hasFruit()) {
            IHieData h = hieOpt.get();
            if (h.isChargingZ()) {
                return new CastBarData(Math.min(HieSkillManager.Z_MAX_CHARGE, h.getZChargeTicks() + pt),
                        HieSkillManager.Z_MAX_CHARGE, HieSkillManager.Z_HOLD_THRESHOLD / (float) HieSkillManager.Z_MAX_CHARGE,
                        0xFF1F78B8, 0xFF56EEE6, 0xFFD2FCFF);
            }
            if (h.getPheasantTicks() > 0) {
                return new CastBarData(h.getPheasantTicks() + pt, HieSkillManager.PHEASANT_WINDUP, 0.0F,
                        0xFF1E70B0, 0xFF8CF8F2, 0xFFD2FCFF);
            }
            if (h.getCapsuleAnimTicks() > 0 && h.getCapsuleAnimTicks() < HieSkillManager.CAPSULE_STOMP_TICK) {
                return new CastBarData(h.getCapsuleAnimTicks() + pt, HieSkillManager.CAPSULE_STOMP_TICK, 0.0F,
                        0xFF288CC8, 0xFF8CF8F2, 0xFFD2FCFF);
            }
            if (h.getGlovePhase() == 1) {
                return new CastBarData(h.getGloveTicks() + pt, HieSkillManager.GLOVE_WINDUP, 0.0F,
                        0xFF42C8FF, 0xFFFF2A55, 0xFFE8FCFF);
            }
            if (h.getMeteorPhase() == 1) {
                return new CastBarData(h.getMeteorTicks() + pt, HieSkillManager.METEOR_MAX_CHARGE,
                        HieSkillManager.METEOR_MIN_THROW / (float) HieSkillManager.METEOR_MAX_CHARGE,
                        0xFF2878C0, 0xFF56EEE6, 0xFFD8FCFF);
            }
            if (h.getMeteorPhase() == 2 && h.getMeteorTicks() >= HieSkillManager.METEOR_HOVER_START && h.getMeteorTicks() < HieSkillManager.METEOR_THROW_TICK) {
                float cur = (h.getMeteorTicks() - HieSkillManager.METEOR_HOVER_START) + pt;
                float max = (float) (HieSkillManager.METEOR_THROW_TICK - HieSkillManager.METEOR_HOVER_START);
                return new CastBarData(cur, max, 0.0F, 0xFF56EEE6, 0xFFFFFFFF, 0xFFFFFFFF);
            }
            if (h.getIceAgeCastTicks() > 0 && h.getIceAgeCastTicks() <= 26) {
                return new CastBarData(h.getIceAgeCastTicks() + pt, 26.0F, 0.0F, 0xFF44AEF0, 0xFFFFFFFF, 0xFFE8FCFF);
            }
            if (h.getIceAgeCollapseTicks() > 0 && h.getIceAgeCollapseTicks() <= HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK) {
                return new CastBarData(h.getIceAgeCollapseTicks() + pt, HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK,
                        HieSkillManager.ICE_AGE_DRILL_RECOIL_END / (float) HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK,
                        0xFF6A68D6, 0xFF56EEE6, 0xFFE8FCFF);
            }
        }
        return null;
    }

    /**
     * Resolve Mode B: ACTIVE SKILL DURATION (counts DOWN max -> 0.0s, distinct segmented visual!)
     */
    private static DurationBarData resolveDurationBar(Minecraft mc, float pt) {
        var maguOpt = mc.player.getCapability(MaguDataProvider.MAGU_DATA).resolve();
        if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
            IMaguData m = maguOpt.get();
            if (m.getDomainTicks() > 0 && m.getDomainPullTicks() == 0) {
                return new DurationBarData(MaguSkillManager.DOMAIN_DURATION - (m.getDomainTicks() + pt),
                        MaguSkillManager.DOMAIN_DURATION, 0xFFFF5A1F);
            }
            if (m.isSurgeActive()) {
                return new DurationBarData(MaguSkillManager.SURGE_MAX_TICKS - (m.getSurgeTicks() + pt),
                        MaguSkillManager.SURGE_MAX_TICKS, 0xFFFF8C2A);
            }
        }

        var guraOpt = mc.player.getCapability(GuraDataProvider.GURA_DATA).resolve();
        if (guraOpt.isPresent() && guraOpt.get().hasFruit()) {
            IGuraData g = guraOpt.get();
            if (g.getFState() == IGuraData.F_HOVER_AIM) {
                return new DurationBarData(GuraSkillManager.F_HOVER_MAX_TICKS - (g.getFStateTicks() + pt),
                        GuraSkillManager.F_HOVER_MAX_TICKS, 0xFF63E6FF);
            }
            if (g.getTsunamiTicks() > GuraSkillManager.TSUNAMI_RELEASE_TICK) {
                return new DurationBarData(GuraSkillManager.TSUNAMI_COLLIDE_TICK - (g.getTsunamiTicks() + pt),
                        GuraSkillManager.TSUNAMI_TRAVEL_TICKS, 0xFF26B9DE);
            }
        }

        var hieOpt = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (hieOpt.isPresent() && hieOpt.get().hasFruit()) {
            IHieData h = hieOpt.get();
            if (h.getIceAgeDomainTicks() > 0 && h.getIceAgeCollapseTicks() == 0) {
                return new DurationBarData(HieSkillManager.ICE_AGE_DOMAIN_DURATION - (h.getIceAgeDomainTicks() + pt),
                        HieSkillManager.ICE_AGE_DOMAIN_DURATION, 0xFF56EEE6);
            }
            if (h.getPartisanVolleyLeft() > 0) {
                int tp = h.isPartisanOvercharged() ? 3 : 4;
                return new DurationBarData(h.getPartisanVolleyLeft() * tp,
                        Math.max(1, h.getPartisanVolleyMax()) * tp, 0xFF7BE8FF);
            }
            if (h.isGlideActive()) {
                return new DurationBarData(HieSkillManager.GLIDE_MAX_TICKS - (h.getGlideTicks() + pt),
                        HieSkillManager.GLIDE_MAX_TICKS, 0xFF5CE1FF);
            }
        }
        return null;
    }
}
