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
 * TIMER HUD — KHOI PHUC THANH NGANG LIQUID GLASS GON DEP BAN DAU (104x5px, 1 thanh duy nhat):
 *  - Chay muot tu TRAI -> PHAI (0.0s -> max) voi gradient ruc ro + tia sang dau thanh + vach moc Hold.
 *  - Chi hien duy nhat con so giay gon o ben phai (VD: "0.4s"), tu tat ngay khi van xong!
 */
public final class YonkoCastBarOverlay {
    private static final int CAST_W = 104;
    private static final int CAST_H = 5;

    private record CastBarData(float curTicks, float maxTicks, float thresholdFrac,
                               int colorA, int colorB, int textColor) {}

    private YonkoCastBarOverlay() {}

    public static final IGuiOverlay HUD_CAST_BAR = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        CastBarData cast = resolveCastBar(mc, pt);
        if (cast == null) return;

        float prog = Mth.clamp(cast.curTicks() / Math.max(1.0F, cast.maxTicks()), 0.0F, 1.0F);
        int x = (width - CAST_W) / 2;
        int y = (int) (height * 0.745F);
        int fillW = Math.round(CAST_W * prog);

        drawPill(gg, x - 3, y - 2, CAST_W + 6, CAST_H + 4, 0xB808111B, 0x38FFFFFF);
        gg.fill(x, y, x + CAST_W, y + CAST_H, 0xAA132233);

        if (fillW > 0) {
            gg.fillGradient(x, y, x + fillW, y + CAST_H, cast.colorA(), cast.colorB());
            gg.fill(Math.max(x, x + fillW - 2), y, x + fillW, y + CAST_H, 0xF0FFFFFF);
        }
        if (cast.thresholdFrac() > 0.01F && cast.thresholdFrac() < 0.99F) {
            int tx = x + Math.round(CAST_W * cast.thresholdFrac());
            gg.fill(tx, y - 1, tx + 1, y + CAST_H + 1, 0xDDFFFFFF);
        }

        String num = String.format("%.1fs", Mth.clamp(cast.curTicks(), 0.0F, cast.maxTicks()) / 20.0F);
        gg.drawString(mc.font, num, x + CAST_W + 6, y - 2, cast.textColor(), true);
    };

    private static void drawPill(GuiGraphics gg, int x, int y, int w, int h, int bg, int border) {
        gg.fill(x + 1, y, x + w - 1, y + h, bg);
        gg.fill(x, y + 1, x + 1, y + h - 1, bg);
        gg.fill(x + w - 1, y + 1, x + w, y + h - 1, bg);
        gg.fill(x + 2, y, x + w - 2, y + 1, border);
    }

    private static CastBarData resolveCastBar(Minecraft mc, float pt) {
        var maguOpt = mc.player.getCapability(MaguDataProvider.MAGU_DATA).resolve();
        if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
            IMaguData m = maguOpt.get();
            if (m.getChargingSkill() == IMaguData.CHARGE_Z) {
                return new CastBarData(Math.min(MaguSkillManager.Z_MAX_CHARGE, m.getChargeTicks() + pt),
                        MaguSkillManager.Z_MAX_CHARGE, 8.0F / MaguSkillManager.Z_MAX_CHARGE, 0xFFFF7A1A, 0xFFFFD060, 0xFFFFD699);
            }
            if (m.getChargingSkill() == IMaguData.CHARGE_C) {
                return new CastBarData(Math.min(MaguSkillManager.C_MAX_CHARGE, m.getChargeTicks() + pt),
                        MaguSkillManager.C_MAX_CHARGE, MaguSkillManager.C_HOLD_THRESHOLD / (float) MaguSkillManager.C_MAX_CHARGE,
                        0xFFFF4500, 0xFFFFAA33, 0xFFFFC499);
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
                return new CastBarData(m.getMeigoTicks() + pt, MaguSkillManager.MEIGO_WINDUP_TICKS, 0.0F,
                        0xFFFF002B, 0xFFFF5533, 0xFFFFB8C4);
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
                        HieSkillManager.METEOR_FULL_THRESHOLD, 0xFF2878C0, 0xFF56EEE6, 0xFFD8FCFF);
            }
            if (h.getMeteorPhase() == 2) {
                boolean full = HieSkillManager.isMeteorFullCharge(h.getMeteorChargeRatio());
                int mt = h.getMeteorTicks();
                if (full && mt >= HieSkillManager.METEOR_HOVER_START && mt < HieSkillManager.METEOR_THROW_TICK) {
                    float cur = (mt - HieSkillManager.METEOR_HOVER_START) + pt;
                    float max = (float) (HieSkillManager.METEOR_THROW_TICK - HieSkillManager.METEOR_HOVER_START);
                    return new CastBarData(cur, max, 0.0F, 0xFF56EEE6, 0xFFFFFFFF, 0xFFFFFFFF);
                }
            }
            if (h.getIceAgeCastTicks() > 0 && h.getIceAgeCastTicks() <= 26) {
                return new CastBarData(h.getIceAgeCastTicks() + pt, 26.0F, 0.0F,
                        0xFF44AEF0, 0xFFFFFFFF, 0xFFE8FCFF);
            }
            if (h.getIceAgeCollapseTicks() > 0 && h.getIceAgeCollapseTicks() <= HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK) {
                return new CastBarData(h.getIceAgeCollapseTicks() + pt, HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK,
                        HieSkillManager.ICE_AGE_DRILL_RECOIL_END / (float) HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK,
                        0xFF6A68D6, 0xFF56EEE6, 0xFFE8FCFF);
            }
        }
        return null;
    }
}
