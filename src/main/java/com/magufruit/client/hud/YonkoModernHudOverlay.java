package com.magufruit.client.hud;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.skill.GuraSkillManager;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.client.HieClientVfxState;
import com.hiefruit.skill.HieSkillManager;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.MaguClientVfxState;
import com.magufruit.config.MaguConfig;
import com.magufruit.skill.MaguSkillManager;
import com.yonkofruits.core.IYonkoCoreData;
import com.yonkofruits.core.YonkoCombatCore;
import com.yonkofruits.core.YonkoCoreProvider;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * 2026 LIQUID GLASS MODERN COMBAT DOCK HUD (v5.0 BIG UPDATE):
 *  - [TAB]: Bat/Tat Che Do Chien Dau voi hieu ung lo xo nung ninh bong bong (Spring Pop-In / Pop-Out)!
 *  - 7 O vuong ky nang (1..7) xep doc gon sat mep Phai (hoac Trai — chinh trong [K]).
 *  - Thanh Noi Nang Tich No cho Ultimate nam sat mep vien ngoai thanh menu!
 *  - So Nang Luong / Mana hien ngay phia tren thanh doi (Hunger bar: x = w/2 + 10, y = h - 50).
 */
public final class YonkoModernHudOverlay {
    private static final int SLOT_SIZE = 24;
    private static final int SLOT_GAP = 4;
    private static final float[] SLOT_COSTS = {
            YonkoCombatCore.COST_SLOT_1_Z, YonkoCombatCore.COST_SLOT_2_X, YonkoCombatCore.COST_SLOT_3_C,
            YonkoCombatCore.COST_SLOT_4_G, YonkoCombatCore.COST_SLOT_5_V, YonkoCombatCore.COST_SLOT_6_R,
            YonkoCombatCore.COST_SLOT_7_F
    };

    private YonkoModernHudOverlay() {}

    public static final IGuiOverlay HUD_ATMOSPHERE = (gui, gg, pt, w, h) -> {
        if (MaguClientVfxState.volcanicSkyTicks > 0 && MaguClientVfxState.volcanicSkyStrength > 0.01F) {
            int a = (int) (Mth.clamp(MaguClientVfxState.volcanicSkyStrength, 0.0F, 1.0F) * 52.0F);
            gg.fill(0, 0, w, h, (a << 24) | 0xFF4500);
        }
        if (HieClientVfxState.blizzardSkyTicks > 0) {
            float f = HieClientVfxState.blizzardSkyTicks / (float) Math.max(1, HieClientVfxState.blizzardSkyMax);
            int a = (int) (f * 54.0F);
            gg.fill(0, 0, w, h, (a << 24) | 0x7CE6FF);
        }
    };

    public static final IGuiOverlay HUD_IMPACT_FRAME = (gui, gg, pt, w, h) -> {
        // 1) Hieu ung MAU AM BANG THAT (True Inverted Screen Color) dung 0.2s (200ms) — ve truc tiep bang Tesselator de RenderType.gui() KHONG ghi de blendFunc thanh trang xoa!
        if (MaguClientVfxState.isNegativeFrameActive()) {
            gg.flush();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            // RGB = 1.0 - DST_COLOR (dao mau am ban that), Alpha = DST_ALPHA (giu nguyen framebuffer alpha!)
            RenderSystem.blendFuncSeparate(
                    GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                    GlStateManager.DestFactor.ZERO,
                    GlStateManager.SourceFactor.ZERO,
                    GlStateManager.DestFactor.ONE
            );
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Matrix4f mat = gg.pose().last().pose();
            BufferBuilder buf = Tesselator.getInstance().getBuilder();
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            buf.vertex(mat, 0.0F, (float) h, 0.0F).color(235, 245, 255, 255).endVertex();
            buf.vertex(mat, (float) w, (float) h, 0.0F).color(235, 245, 255, 255).endVertex();
            buf.vertex(mat, (float) w, 0.0F, 0.0F).color(235, 245, 255, 255).endVertex();
            buf.vertex(mat, 0.0F, 0.0F, 0.0F).color(235, 245, 255, 255).endVertex();
            BufferUploader.drawWithShader(buf.end());
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            return;
        }
        // 2) 3-Tick Anime Impact Frame cho cac don no lon khac
        int t = MaguClientVfxState.impactFrameTicks;
        if (t <= 0) return;
        if (t >= 3) gg.fill(0, 0, w, h, 0xA8051324);
        else if (t == 2) gg.fill(0, 0, w, h, 0x90E8FCFF);
        else gg.fill(0, 0, w, h, 0x48CCF6FF);
    };

    public static final IGuiOverlay HUD_MODERN_DOCK = (gui, gg, pt, w, h) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        IMaguData magu = mc.player.getCapability(MaguDataProvider.MAGU_DATA).resolve().orElse(null);
        IGuraData gura = mc.player.getCapability(GuraDataProvider.GURA_DATA).resolve().orElse(null);
        IHieData  hie  = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve().orElse(null);
        IYonkoCoreData core = mc.player.getCapability(YonkoCoreProvider.CORE_DATA).resolve().orElse(null);

        int fruitId = 0;
        if (magu != null && magu.hasFruit()) fruitId = 1;
        else if (gura != null && gura.hasFruit()) fruitId = 2;
        else if (hie != null && hie.hasFruit()) fruitId = 3;
        if (fruitId == 0) return;

        int accentColor = switch (fruitId) {
            case 1 -> 0xFFFF5A1F;
            case 2 -> 0xFFE6FAFF;
            default -> 0xFF56EEE6;
        };
        int accentDeep = switch (fruitId) {
            case 1 -> 0xFF8C1C08;
            case 2 -> 0xFF287FA8;
            default -> 0xFF1A4E8A;
        };

        float energy = core != null ? core.getEnergy() : IYonkoCoreData.MAX_ENERGY;
        int gcd = core != null ? core.getGlobalCooldown() : 0;

        // =====================================================================
        // 1. MANA NUMBER DIRECTLY ABOVE HUNGER BAR
        //    [NOTE FOR FUTURE CUSTOM UI: x = w/2 + 10, y = h - 50, width = 81px]
        // =====================================================================
        int manaX = w / 2 + 10;
        int manaY = h - 50;
        int manaCol = energy < 150.0F ? 0xFFFF5C5C : (energy < 350.0F ? 0xFFFFD166 : accentColor);
        String manaTxt = String.format("%d / %d", Math.round(energy), (int) IYonkoCoreData.MAX_ENERGY);
        int tw = mc.font.width(manaTxt);
        int pillX = manaX + (81 - tw) / 2 - 4;
        drawRoundedGlassBox(gg, pillX, manaY - 1, tw + 8, 11, 0xAA0A111A, 0x33FFFFFF, manaCol);
        gg.drawString(mc.font, manaTxt, pillX + 4, manaY + 1, manaCol, true);

        // =====================================================================
        // 2. 2026 LIQUID GLASS VERTICAL COMBAT DOCK (ELASTIC SPRING POP-IN/OUT!)
        // =====================================================================
        boolean leftSide = MaguClientVfxState.hudLeftSide;
        float anim = MaguClientVfxState.dockSpringPos;

        if (anim <= 0.02F && !MaguClientVfxState.combatMode) {
            String hint = "[TAB] Combat";
            int hw = mc.font.width(hint) + 10;
            int hx = leftSide ? 6 : (w - hw - 6);
            int hy = h / 2 - 7;
            drawRoundedGlassBox(gg, hx, hy, hw, 14, 0x8809111B, 0x28FFFFFF, accentColor);
            gg.drawString(mc.font, hint, hx + 5, hy + 3, 0xFFD2E2EE, true);
            return;
        }

        String[] names = getSkillNames(fruitId);
        int[] cds = getCooldowns(fruitId, magu, gura, hie);
        int[] maxCds = getMaxCooldowns(fruitId);
        boolean[] recasts = getRecastFlags(fruitId, magu, gura, hie);
        float ultPct = getUltimateGaugePercent(fruitId, magu, gura, hie);
        boolean ultFull = ultPct >= 0.999F;

        int totalH = 7 * SLOT_SIZE + 6 * SLOT_GAP;
        int startY = (h - totalH) / 2;
        int dockWidth = SLOT_SIZE + 14;
        float slideOffset = (1.0F - anim) * (dockWidth + 24.0F);
        int baseSlotX = leftSide
                ? Math.round(14 - slideOffset)
                : Math.round(w - SLOT_SIZE - 14 + slideOffset);

        // --- THANH NOI NANG TICH NO ULTIMATE SAT MEP VIEN NGOAI THANH MENU! ---
        int gaugeW = 5;
        int gaugeX = leftSide ? (baseSlotX - gaugeW - 4) : (baseSlotX + SLOT_SIZE + 4);
        gg.fill(gaugeX - 1, startY - 1, gaugeX + gaugeW + 1, startY + totalH + 1, 0xBB070E17);
        gg.fill(gaugeX, startY, gaugeX + gaugeW, startY + totalH, 0x99162436);
        int fillH = Math.round(totalH * Mth.clamp(ultPct, 0.0F, 1.0F));
        if (fillH > 0) {
            boolean pulse = ultFull && ((mc.player.tickCount / 4) % 2 == 0);
            gg.fillGradient(gaugeX, startY + totalH - fillH, gaugeX + gaugeW, startY + totalH,
                    pulse ? 0xFFFFFFFF : accentColor, accentDeep);
        }
        gg.fill(gaugeX - 1, startY - 1, gaugeX + gaugeW + 1, startY, ultFull ? 0xFFFFFFFF : 0x55FFFFFF);

        // --- 7 O VUONG KY NANG (1..7) VOI BUBBLE SPRING STAGGER ---
        int sel = MaguClientVfxState.selectedSlot;
        float costMult = MaguConfig.ENERGY_COST_MULTIPLIER.get().floatValue();

        for (int i = 0; i < 7; i++) {
            float waveLag = Mth.clamp(anim * 1.18F - i * 0.032F, 0.0F, 1.25F);
            float scale = Math.max(0.05F, waveLag) * MaguClientVfxState.slotScale[i];
            int sz = Math.max(6, Math.round(SLOT_SIZE * Math.min(1.18F, scale)));
            int cx = baseSlotX + SLOT_SIZE / 2;
            int cy = startY + i * (SLOT_SIZE + SLOT_GAP) + SLOT_SIZE / 2;
            int sx = cx - sz / 2;
            int sy = cy - sz / 2;

            boolean isSel = (i == sel);
            boolean isRecast = recasts[i];
            int cd = cds[i];
            int maxCd = Math.max(1, maxCds[i]);
            float reqEnergy = Math.round(SLOT_COSTS[i] * costMult);
            boolean enoughMana = isRecast || energy >= reqEnergy;
            boolean lockedUlt = (i == 5 && fruitId != 2 && !ultFull && !isRecast && cd <= 0);

            int bgCol = isSel ? 0xDD142336 : 0xB409121E;
            int borderCol = isRecast ? 0xFFFFFFFF : (isSel ? accentColor : 0x44FFFFFF);
            drawRoundedGlassBox(gg, sx, sy, sz, sz, bgCol, borderCol, isSel ? accentColor : 0x00000000);

            if (cd > 0 && !isRecast) {
                int cdH = Math.round((sz - 2) * Mth.clamp(cd / (float) maxCd, 0.0F, 1.0F));
                gg.fill(sx + 1, sy + sz - 1 - cdH, sx + sz - 1, sy + sz - 1, 0xAA050A12);
            } else if (gcd > 0 && !isRecast) {
                int gcdH = Math.round((sz - 2) * Mth.clamp(gcd / (float) IYonkoCoreData.GLOBAL_COOLDOWN_TICKS, 0.0F, 1.0F));
                gg.fill(sx + 1, sy + sz - 1 - gcdH, sx + sz - 1, sy + sz - 1, 0x66000000);
            }

            String num = String.valueOf(i + 1);
            int numCol = isRecast ? 0xFFFFFFFF : (!enoughMana || lockedUlt ? 0xFF7B8FA3 : (isSel ? 0xFFFFFFFF : 0xFFD5E6F5));
            gg.drawCenteredString(mc.font, num, cx, cy - 4, numCol);

            if (cd > 0 && !isRecast) {
                gg.drawCenteredString(mc.font, String.format("%.0f", Math.ceil(cd / 20.0)), cx, sy + sz - 8, 0xFFFF9B88);
            }

            if (isSel && anim > 0.65F) {
                String statusTxt;
                int stCol;
                if (isRecast) { statusTxt = "[R] RECAST"; stCol = 0xFFFFFFFF; }
                else if (lockedUlt) { statusTxt = String.format("NO %.0f%%", ultPct * 100F); stCol = 0xFFFFD166; }
                else if (cd > 0) { statusTxt = String.format("%.1fs", cd / 20.0F); stCol = 0xFFFF8F7A; }
                else if (gcd > 0) { statusTxt = String.format("GCD %.1fs", gcd / 20.0F); stCol = 0xFFB0C4D8; }
                else if (!enoughMana) { statusTxt = String.format("-%d MP", Math.round(reqEnergy)); stCol = 0xFFFF6B6B; }
                else { statusTxt = String.format("[R] -%d MP", Math.round(reqEnergy)); stCol = accentColor; }

                String label = (i + 1) + ". " + names[i];
                int pillW = Math.max(mc.font.width(label), mc.font.width(statusTxt)) + 12;
                int pillH = 22;
                int px = leftSide ? (baseSlotX + SLOT_SIZE + 8) : (baseSlotX - pillW - 8);
                int py = cy - pillH / 2;

                drawRoundedGlassBox(gg, px, py, pillW, pillH, 0xCC0A1320, 0x55FFFFFF, accentColor);
                gg.drawString(mc.font, label, px + 6, py + 3, 0xFFF5FAFF, true);
                gg.drawString(mc.font, statusTxt, px + 6, py + 12, stCol, true);
            }
        }

        if (MaguClientVfxState.comboResetTicks > 0 && MaguClientVfxState.comboDamageTotal > 0.1F) {
            String dmgTxt = String.format("%.1f DMG (%d)", MaguClientVfxState.comboDamageTotal, MaguClientVfxState.comboHitCount);
            int dw = mc.font.width(dmgTxt) + 12;
            int dx = leftSide ? Math.max(6, baseSlotX) : Math.min(w - dw - 6, baseSlotX + SLOT_SIZE - dw);
            int dy = startY + totalH + 8;
            drawRoundedGlassBox(gg, dx, dy, dw, 14, 0xCC0A1320, 0x44FFFFFF, accentColor);
            gg.drawString(mc.font, dmgTxt, dx + 6, dy + 3, accentColor, true);
        }
    };

    private static void drawRoundedGlassBox(GuiGraphics gg, int x, int y, int w, int h,
                                            int fillCol, int borderCol, int glowAccent) {
        gg.fill(x + 1, y, x + w - 1, y + h, fillCol);
        gg.fill(x, y + 1, x + 1, y + h - 1, fillCol);
        gg.fill(x + w - 1, y + 1, x + w, y + h - 1, fillCol);

        gg.fill(x + 2, y, x + w - 2, y + 1, borderCol);
        gg.fill(x + 2, y + h - 1, x + w - 2, y + h, 0x33FFFFFF);
        gg.fill(x, y + 2, x + 1, y + h - 2, borderCol);
        gg.fill(x + w - 1, y + 2, x + w, y + h - 2, borderCol);

        if ((glowAccent >>> 24) > 0) {
            int soft = (0x44 << 24) | (glowAccent & 0x00FFFFFF);
            gg.fill(x + 1, y + 1, x + w - 1, y + 2, soft);
        }
    }

    private static String[] getSkillNames(int fruitId) {
        return switch (fruitId) {
            case 1 -> new String[]{"Dai Funka", "Volcanic Eruption", "Inugami Guren", "Meigo (Haki)", "Ryusei Kazan", "Punk Hazard", "Magma Surge"};
            case 2 -> new String[]{"Kaishin", "Resonance Rupture", "Spatial Clamp", "Heaven Splitter", "Twin Tsunamis", "Shima Yurashi", "Sovereign's Leap"};
            default -> new String[]{"Ice Partisan", "Pheasant Beak", "Ice Time Capsule", "Ice Glove (Haki)", "Glacial Meteor", "ICE AGE", "Glacial Slipstream"};
        };
    }

    private static int[] getCooldowns(int fruitId, IMaguData m, IGuraData g, IHieData h) {
        return switch (fruitId) {
            case 1 -> new int[]{m.getCdZ(), m.getCdX(), m.getCdC(), m.getCdG(), m.getCdV(), m.getCdR(), m.getCdF()};
            case 2 -> new int[]{g.getCdZ(), g.getCdX(), g.getCdC(), g.getCdG(), g.getCdV(), g.getCdR(), g.getCdF()};
            default -> new int[]{h.getCdZ(), h.getCdX(), h.getCdC(), h.getCdG(), h.getCdV(), h.getCdR(), h.getCdF()};
        };
    }

    private static int[] getMaxCooldowns(int fruitId) {
        return switch (fruitId) {
            case 1 -> new int[]{MaguSkillManager.CD_Z, MaguSkillManager.CD_X, MaguSkillManager.CD_C, MaguSkillManager.CD_G, MaguSkillManager.CD_V, MaguSkillManager.CD_R, MaguSkillManager.CD_F};
            case 2 -> new int[]{GuraSkillManager.CD_Z, GuraSkillManager.CD_X, GuraSkillManager.CD_C, GuraSkillManager.CD_G, GuraSkillManager.CD_V, GuraSkillManager.CD_R, GuraSkillManager.CD_F};
            default -> new int[]{HieSkillManager.CD_Z, HieSkillManager.CD_X, HieSkillManager.CD_C, HieSkillManager.CD_G, HieSkillManager.CD_V, HieSkillManager.CD_R, HieSkillManager.CD_F};
        };
    }

    private static boolean[] getRecastFlags(int fruitId, IMaguData m, IGuraData g, IHieData h) {
        boolean[] r = new boolean[7];
        if (fruitId == 1 && m != null) {
            r[5] = m.getDomainTicks() > 0 && m.getDomainPullTicks() == 0;
            r[6] = m.isSurgeActive();
        } else if (fruitId == 2 && g != null) {
            r[6] = g.getFState() == IGuraData.F_HOVER_AIM && g.getFStateTicks() >= GuraSkillManager.F_HOVER_MIN_LAUNCH;
        } else if (fruitId == 3 && h != null) {
            r[4] = h.getMeteorPhase() == 1 && h.getMeteorTicks() >= HieSkillManager.METEOR_MIN_THROW;
            r[5] = h.getIceAgeDomainTicks() > 0 && h.getIceAgeCollapseTicks() == 0;
            r[6] = h.isGlideActive();
        }
        return r;
    }

    private static float getUltimateGaugePercent(int fruitId, IMaguData m, IGuraData g, IHieData h) {
        return switch (fruitId) {
            case 1 -> m != null ? (m.getCoreHeat() / 100.0F) : 0.0F;
            case 2 -> g != null ? (g.getActiveFractureCount() / 5.0F) : 0.0F;
            default -> h != null ? (h.getAbsoluteZero() / 100.0F) : 0.0F;
        };
    }
}
