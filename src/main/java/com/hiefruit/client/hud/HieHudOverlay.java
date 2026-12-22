package com.hiefruit.client.hud;

import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.client.HieClientVfxState;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieSkillManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class HieHudOverlay {
    private static final int BAR_W = 152;
    private static final int BAR_H = 6;

    private HieHudOverlay() {}

    public static final IGuiOverlay HUD_BLIZZARD_SKY = (gui, gg, pt, w, h) -> {
        if (HieClientVfxState.blizzardSkyTicks <= 0) return;
        float frac = HieClientVfxState.blizzardSkyTicks / (float) Math.max(1, HieClientVfxState.blizzardSkyMax);
        int alpha = (int) (frac * 62.0F);
        gg.fill(0, 0, w, h, (alpha << 24) | 0x8CE8FF);
    };

    public static final IGuiOverlay HUD_IMPACT_FRAME = (gui, gg, pt, w, h) -> {
        int t = HieClientVfxState.impactFrameTicks;
        if (t <= 0) return;
        if (t >= 3) gg.fill(0, 0, w, h, 0xA8051324);
        else if (t == 2) gg.fill(0, 0, w, h, 0x99E6FCFF);
        else gg.fill(0, 0, w, h, 0x55CCF6FF);
    };

    public static final IGuiOverlay HUD_CAST_BAR = (gui, gg, pt, w, h) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        var opt = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (opt.isEmpty() || !opt.get().hasFruit()) return;
        IHieData d = opt.get();

        String label = null;
        float cur = 0, max = 1, thresh = 0;
        int accent = 0xFF5CE1FF;

        if (d.isChargingZ()) {
            cur = Math.min(HieSkillManager.Z_MAX_CHARGE, d.getZChargeTicks() + pt);
            max = HieSkillManager.Z_MAX_CHARGE;
            thresh = HieSkillManager.Z_HOLD_THRESHOLD / max;
            label = cur >= HieSkillManager.Z_HOLD_THRESHOLD ? "[Z] 28 SPEARS (4.0s!)" : "[Z] Ice Partisan...";
        } else if (d.getPartisanVolleyLeft() > 0) {
            int maxS = Math.max(1, d.getPartisanVolleyMax());
            int fired = maxS - d.getPartisanVolleyLeft();
            int tickPerSpear = d.isPartisanOvercharged() ? 3 : 4;
            cur = fired * tickPerSpear;
            max = maxS * tickPerSpear;
            label = d.isPartisanOvercharged() ? "[Z] Absolute Barrage (" + d.getPartisanVolleyLeft() + ")" : "[Z] Partisan Barrage (" + d.getPartisanVolleyLeft() + ")";
            accent = 0xFF8EF2FF;
        } else if (d.getPheasantTicks() > 0) {
            cur = d.getPheasantTicks() + pt;
            max = HieSkillManager.PHEASANT_WINDUP;
            label = "[X] Pheasant Beak...";
        } else if (d.getMeteorPhase() == 1) {
            cur = d.getMeteorTicks() + pt;
            max = HieSkillManager.METEOR_MAX_CHARGE;
            thresh = HieSkillManager.METEOR_MIN_THROW / max;
            label = cur >= HieSkillManager.METEOR_MIN_THROW ? "[V] BAM LAN 2 DE NEM!" : "[V] Dang Tu Cau Bang...";
            accent = 0xFF56EEE6;
        } else if (d.getMeteorPhase() == 2 && d.getMeteorTicks() < 29) {
            cur = Math.max(0.0F, (d.getMeteorTicks() - 8) + pt);
            max = 20.0F;
            label = "[V] Tu Luc Cuoi -> NEM!";
            accent = 0xFFFFFFFF;
        } else if (d.getGlovePhase() > 0) {
            cur = d.getGloveTicks() + pt;
            max = HieSkillManager.GLOVE_END;
            thresh = HieSkillManager.GLOVE_WINDUP / max;
            label = d.getGlovePhase() == 1 ? "[G] Ice Glove (Haki)" : "[G] Conqueror's Lunge!";
            accent = 0xFFFF2A55;
        } else if (d.getIceAgeCastTicks() > 0) {
            cur = d.getIceAgeCastTicks() + pt;
            max = HieSkillManager.ICE_AGE_CAST_DURATION;
            label = "[R] ICE AGE — Freezing World!";
            accent = 0xFFFFFFFF;
        } else if (d.getIceAgeCollapseTicks() > 0 && d.getIceAgeCollapseTicks() <= HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK) {
            cur = d.getIceAgeCollapseTicks() + pt;
            max = HieSkillManager.ICE_AGE_DRILL_IMPACT_TICK;
            thresh = HieSkillManager.ICE_AGE_DRILL_CHARGE_TICKS / max;
            label = cur >= HieSkillManager.ICE_AGE_DRILL_CHARGE_TICKS ? "[R] GLACIAL DRILL SLAM!" : "[R] Tu Mui Khoan Bang...";
            accent = 0xFF56EEE6;
        }

        if (label == null) return;
        int x = (w - BAR_W) / 2;
        int y = (int) (h * 0.75F);
        float prog = Mth.clamp(cur / Math.max(1.0F, max), 0.0F, 1.0F);
        int fillW = Math.round(BAR_W * prog);

        gg.fill(x - 4, y - 13, x + BAR_W + 4, y + BAR_H + 4, 0xBC081422);
        gg.fill(x - 4, y - 13, x + BAR_W + 4, y - 12, 0x33FFFFFF);
        gg.fill(x - 4, y - 13, x - 2, y + BAR_H + 4, accent);
        gg.fill(x, y, x + BAR_W, y + BAR_H, 0xCC13263A);
        if (fillW > 0) {
            gg.fillGradient(x, y, x + fillW, y + BAR_H, 0xFF2FA8DF, 0xFFE8FCFF);
            gg.fill(x + fillW - 1, y, x + fillW, y + BAR_H, 0xEEFFFFFF);
        }
        if (thresh > 0.01F && thresh < 0.99F) {
            int tx = x + Math.round(BAR_W * thresh);
            gg.fill(tx, y - 1, tx + 1, y + BAR_H + 1, 0xEEFFFFFF);
        }
        String tTxt = String.format("%.1fs / %.1fs", Mth.clamp(cur, 0, max) / 20.0F, max / 20.0F);
        gg.drawString(mc.font, label, x, y - 10, 0xFFF4FDFF, true);
        gg.drawString(mc.font, tTxt, x + BAR_W - mc.font.width(tTxt), y - 10, 0xFFA8F2FF, true);
    };

    public static final IGuiOverlay HUD_HIE = (gui, gg, pt, w, h) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        mc.player.getCapability(HieDataProvider.HIE_DATA).ifPresent(d -> {
            if (!d.hasFruit()) return;
            int pw = 168, rh = 18;
            int sx = w - pw - 10;
            int sy = h / 2 - 72;
            boolean saber = mc.player.getMainHandItem().is(HieItems.ICE_SABER.get());

            // Header
            gg.fill(sx, sy - 38, sx + pw, sy - 23, 0xCC071828);
            gg.fill(sx, sy - 38, sx + 3, sy - 23, 0xFF5CE1FF);
            gg.drawString(mc.font, saber ? "HIE HIE + ICE SABER" : "HIE HIE NO MI", sx + 8, sy - 34, 0xFFE8FCFF, true);

            // ABSOLUTE ZERO 0%..100% Passive Gauge (Giong Core Heat cua Magu!)
            int azY = sy - 21;
            float az = d.getAbsoluteZero();
            boolean azFull = az >= 100.0F;
            boolean pulse = azFull && ((mc.player.tickCount / 4) % 2 == 0);
            gg.fill(sx, azY, sx + pw, azY + 17, 0xCC06121F);
            gg.fill(sx + 2, azY + 10, sx + pw - 2, azY + 15, 0xFF13283D);
            int azFill = (int) ((pw - 4) * (az / 100.0F));
            if (azFill > 0) {
                gg.fillGradient(sx + 2, azY + 10, sx + 2 + azFill, azY + 15,
                        azFull ? 0xFFFFFFFF : 0xFF1D8AC8, azFull ? 0xFF7BE8FF : 0xFF8CF2FF);
            }
            String azTxt = azFull ? "ABSOLUTE ZERO: 100% [R READY!]" : String.format("Absolute Zero: %.0f%%", az);
            gg.drawString(mc.font, azTxt, sx + 5, azY + 1, pulse ? 0xFFFFFFFF : (azFull ? 0xFF8CF2FF : 0xFF9AC5DC), true);

            float zProg = d.isChargingZ() ? Math.min(1F, d.getZChargeTicks() / (float) HieSkillManager.Z_MAX_CHARGE)
                    : (d.getPartisanVolleyLeft() > 0 ? d.getPartisanVolleyLeft() / (float) Math.max(1, d.getPartisanVolleyMax()) : 0F);
            drawRow(gg, mc, sx, sy, pw, rh, "Z", d.getPartisanVolleyLeft() > 0 ? "Barrage (" + d.getPartisanVolleyLeft() + ")" : "Ice Partisan",
                    d.getCdZ(), HieSkillManager.CD_Z, zProg, false, null);

            drawRow(gg, mc, sx, sy + 20, pw, rh, "X", "Pheasant Beak", d.getCdX(), HieSkillManager.CD_X,
                    d.getPheasantTicks() > 0 ? d.getPheasantTicks() / (float) HieSkillManager.PHEASANT_WINDUP : 0F, false, null);

            drawRow(gg, mc, sx, sy + 40, pw, rh, "C", "Ice Time Capsule", d.getCdC(), HieSkillManager.CD_C, 0F, false, null);

            drawRow(gg, mc, sx, sy + 60, pw, rh, "G", "Ice Glove (Haki)", d.getCdG(), HieSkillManager.CD_G,
                    d.getGlovePhase() > 0 ? d.getGloveTicks() / (float) HieSkillManager.GLOVE_END : 0F, false, null);

            boolean vCharging = d.getMeteorPhase() == 1;
            boolean vReadyThrow = vCharging && d.getMeteorTicks() >= HieSkillManager.METEOR_MIN_THROW;
            String vName = vReadyThrow ? "THROW METEOR! [V]" : (vCharging ? "Gathering Ice..." : "Glacial Meteor");
            drawRow(gg, mc, sx, sy + 80, pw, rh, "V", vName, d.getCdV(), HieSkillManager.CD_V,
                    vCharging ? d.getMeteorChargeRatio() : 0F, vReadyThrow, vReadyThrow ? "THROW!" : null);

            boolean domActive = d.getIceAgeDomainTicks() > 0;
            String rName = d.getIceAgeCollapseTicks() > 0 ? "ETERNAL SHATTER!"
                    : (domActive ? "RECAST -> SHATTER!" : (d.getIceAgeCastTicks() > 0 ? "FREEZING..." : "Ice Age Domain"));
            float rProg = domActive ? (1.0F - d.getIceAgeDomainTicks() / (float) HieSkillManager.ICE_AGE_DOMAIN_DURATION)
                    : (d.getIceAgeCastTicks() > 0 ? d.getIceAgeCastTicks() / (float) HieSkillManager.ICE_AGE_CAST_DURATION : 0F);
            String rOverride = domActive ? String.format("%.1fs", (HieSkillManager.ICE_AGE_DOMAIN_DURATION - d.getIceAgeDomainTicks()) / 20.0F)
                    : (!azFull && d.getCdR() <= 0 ? "NEED 100%" : null);
            drawRow(gg, mc, sx, sy + 100, pw, rh, "R", rName, d.getCdR(), HieSkillManager.CD_R, rProg, domActive || azFull, rOverride);

            drawRow(gg, mc, sx, sy + 120, pw, rh, "F", d.isGlideActive() ? "SKATING [Space=Ramp]" : "Glacial Flash-Skate",
                    d.getCdF(), HieSkillManager.CD_F,
                    d.isGlideActive() ? (1.0F - d.getGlideTicks() / (float) HieSkillManager.GLIDE_MAX_TICKS) : 0F, d.isGlideActive(), null);

            String sabName = saber ? "Saber Spire [RMB]" : "Summon Saber [H]";
            drawRow(gg, mc, sx, sy + 140, pw, rh, "H", sabName, d.getCdSaber(), HieSkillManager.CD_SABER, 0F, saber && d.getCdSaber() <= 0, null);
            int refY = sy + 162;
            boolean refReady = d.getCdReflex() <= 0;
            gg.fill(sx, refY, sx + pw, refY + 11, refReady ? 0xCC124D70 : 0xAA081724);
            gg.drawString(mc.font, refReady ? "Logia Frost Reflex: READY" : String.format("Frost Reflex: %.1fs", d.getCdReflex() / 20.0F),
                    sx + 6, refY + 2, refReady ? 0xFFE8FCFF : 0xFF8AA8BE, true);

            if (HieClientVfxState.comboResetTicks > 0 && HieClientVfxState.comboDamageTotal > 0.1F) {
                int dy = refY + 15, dh = 22;
                gg.fill(sx, dy, sx + pw, dy + dh, 0xCC071828);
                gg.fill(sx, dy, sx + 3, dy + dh, 0xFF5CE1FF);
                float frac = HieClientVfxState.comboResetTicks / (float) HieClientVfxState.COMBO_MAX_TICKS;
                gg.fill(sx + 3, dy + dh - 2, sx + 3 + (int) ((pw - 3) * frac), dy + dh, 0xFF8CF2FF);
                String dStr = String.format("%.1f DMG", HieClientVfxState.comboDamageTotal);
                String hStr = HieClientVfxState.comboHitCount + (HieClientVfxState.comboHitCount > 1 ? " hits" : " hit");
                gg.drawString(mc.font, dStr, sx + 8, dy + 4, 0xFFE8FCFF, true);
                gg.drawString(mc.font, hStr, sx + pw - mc.font.width(hStr) - 6, dy + 4, 0xFF7CE8FF, true);
                gg.drawString(mc.font, "COMBO TOTAL", sx + 8, dy + 13, 0xFF6B98B5, false);
            }
        });
    };

    private static void drawRow(GuiGraphics gg, Minecraft mc, int x, int y, int w, int h,
                                String key, String name, int cd, int maxCd, float activeProg,
                                boolean highlightBorder, String overrideStatus) {
        boolean ready = cd <= 0 && overrideStatus == null;
        if (highlightBorder) {
            boolean bright = (mc.player != null && (mc.player.tickCount / 4) % 2 == 0);
            gg.fill(x - 1, y - 1, x + w + 1, y + h + 1, bright ? 0xFFFFFFFF : 0xCC5CE1FF);
        }
        gg.fill(x, y, x + w, y + h, 0xB8071522);
        if (activeProg > 0.01F) {
            gg.fill(x, y, x + (int) (w * Math.min(1F, activeProg)), y + h, 0xAA29A8DE);
        } else if (cd > 0) {
            gg.fill(x, y, x + (int) (w * Math.min(1F, cd / (float) Math.max(1, maxCd))), y + h, 0x99193044);
        }
        gg.fill(x + 2, y + 2, x + 16, y + h - 2, (ready || highlightBorder) ? 0xFF8CEEFF : 0xFF283E52);
        gg.drawCenteredString(mc.font, key, x + 9, y + 5, (ready || highlightBorder) ? 0xFF061626 : 0xFFBBBBBB);
        gg.drawString(mc.font, name, x + 21, y + 5, (ready || highlightBorder) ? 0xFFFFFFFF : 0xFF8AA3B5, true);
        String st = overrideStatus != null ? overrideStatus : (cd <= 0 ? "RDY" : String.format("%.1fs", cd / 20.0F));
        int col = overrideStatus != null ? (highlightBorder ? 0xFFFFFFFF : 0xFF78A5BF) : (cd <= 0 ? 0xFFA8F4FF : 0xFFFF9A88);
        gg.drawString(mc.font, st, x + w - mc.font.width(st) - 4, y + 5, col, true);
    }
}
