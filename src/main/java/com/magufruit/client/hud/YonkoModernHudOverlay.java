package com.magufruit.client.hud;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.skill.GuraSkillManager;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.client.HieClientVfxState;
import com.hiefruit.skill.HieSkillManager;
import com.magufruit.MaguFruitMod;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.client.MaguClientVfxState;
import com.magufruit.config.MaguConfig;
import com.magufruit.skill.MaguSkillManager;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.client.PikaClientVfxState;
import com.pikafruit.skill.PikaSkillManager;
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
import net.minecraft.resources.ResourceLocation;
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

    private static ResourceLocation skillTex(String name) {
        return new ResourceLocation(MaguFruitMod.MOD_ID, "textures/gui/skills/" + name + ".png");
    }

    private static final ResourceLocation[] MAGU_ICONS = {
            skillTex("magu_z_dai_funka"), skillTex("magu_x_volcanic_eruption"), skillTex("magu_c_inugami_guren"),
            skillTex("magu_g_meigo"), skillTex("magu_v_ryusei_kazan"), skillTex("magu_r_punk_hazard"),
            skillTex("magu_f_surge")
    };
    private static final ResourceLocation[] GURA_ICONS = {
            skillTex("gura_z_kaishin"), skillTex("gura_x_resonance_rupture"), skillTex("gura_c_spatial_clamp"),
            skillTex("gura_g_heaven_splitter"), skillTex("gura_v_twin_tsunamis"), skillTex("gura_r_shima_yurashi"),
            skillTex("gura_f_leap")
    };
    private static final ResourceLocation[] HIE_ICONS = {
            skillTex("hie_z_ice_partisan"), skillTex("hie_x_pheasant_beak"), skillTex("hie_c_ice_time_capsule"),
            skillTex("hie_g_ice_glove"), skillTex("hie_v_glacial_meteor"), skillTex("hie_r_ice_age"),
            skillTex("hie_f_glide")
    };
    private static final ResourceLocation[] PIKA_ICONS = {
            skillTex("pika_z_laser_finger"), skillTex("pika_x_light_kick"), skillTex("pika_c_yata_no_kagami"),
            skillTex("pika_g_solar_flash"), skillTex("pika_v_yasakani"), skillTex("pika_r_light_clones"),
            skillTex("pika_f_step"), skillTex("pika_b_tenrai")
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
        if (PikaClientVfxState.solarSkyTicks > 0) {
            float f = PikaClientVfxState.solarSkyTicks / (float) Math.max(1, PikaClientVfxState.solarSkyMax);
            int a = (int) (f * 46.0F);
            gg.fill(0, 0, w, h, (a << 24) | 0xFFD60A);
        }
    };

    public static final IGuiOverlay HUD_IMPACT_FRAME = (gui, gg, pt, w, h) -> {
        // 1) 0.50-SECOND ANIME SAKUGA IMPACT FRAME STROBE (Am ban -> Xam muc -> Am ban -> Bac xam -> Am ban -> Tan!)
        //    Kem 32 tia toc do manga tu vien man hinh (Hard-capped wall-clock 500ms -> KHONG BAO GIO ket man hinh!)
        long sakugaMs = MaguClientVfxState.getSakugaElapsedMs();
        if (sakugaMs >= 0L) {
            gg.flush();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Matrix4f mat = gg.pose().last().pose();

            boolean doInvert = (sakugaMs < 75L) || (sakugaMs >= 155L && sakugaMs < 235L) || (sakugaMs >= 325L && sakugaMs < 405L);
            if (doInvert) {
                // True Framebuffer Color Inversion (RGB = 1 - DST_COLOR, giu nguyen Alpha!)
                RenderSystem.blendFuncSeparate(
                        GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                        GlStateManager.DestFactor.ZERO,
                        GlStateManager.SourceFactor.ZERO,
                        GlStateManager.DestFactor.ONE
                );
                drawFullscreenQuad(mat, w, h, 245, 250, 255, 255);
                RenderSystem.defaultBlendFunc();
                // Tia manga sac den / trang bao quanh vien man hinh!
                drawAnimeRadialSpeedLines(mat, w, h, (int) (sakugaMs / 40L), 10, 14, 24, 210);
            } else if (sakugaMs < 155L) {
                // Beat 2: Xam-den tuong phan kieu One Piece / JJK Impact Frame
                RenderSystem.defaultBlendFunc();
                drawFullscreenQuad(mat, w, h, 14, 18, 28, 196);
                drawAnimeRadialSpeedLines(mat, w, h, 17, 235, 248, 255, 220);
            } else if (sakugaMs < 325L) {
                // Beat 4: Xam bac lanh (Anime Explosion Silver-Gray Flash!)
                RenderSystem.defaultBlendFunc();
                drawFullscreenQuad(mat, w, h, 138, 152, 172, 165);
                drawAnimeRadialSpeedLines(mat, w, h, 29, 8, 12, 20, 215);
            } else {
                // Beat 6 (405..500ms): Tan dan muot ve mau binh thuong
                RenderSystem.defaultBlendFunc();
                float fade = Mth.clamp(1.0F - (sakugaMs - 405L) / 95.0F, 0.0F, 1.0F);
                drawFullscreenQuad(mat, w, h, 20, 28, 42, (int) (fade * 120.0F));
                drawAnimeRadialSpeedLines(mat, w, h, 41, 225, 245, 255, (int) (fade * 145.0F));
            }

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
        IPikaData pika = mc.player.getCapability(PikaDataProvider.PIKA_DATA).resolve().orElse(null);
        IYonkoCoreData core = mc.player.getCapability(YonkoCoreProvider.CORE_DATA).resolve().orElse(null);

        int fruitId = 0;
        if (magu != null && magu.hasFruit()) fruitId = 1;
        else if (gura != null && gura.hasFruit()) fruitId = 2;
        else if (hie != null && hie.hasFruit()) fruitId = 3;
        else if (pika != null && pika.hasFruit()) fruitId = 4;
        if (fruitId == 0) return;

        int accentColor = switch (fruitId) {
            case 1 -> 0xFFFF5A1F;
            case 2 -> 0xFFE6FAFF;
            case 4 -> 0xFFFFE033;
            default -> 0xFF56EEE6;
        };
        int accentDeep = switch (fruitId) {
            case 1 -> 0xFF8C1C08;
            case 2 -> 0xFF287FA8;
            case 4 -> 0xFFB87800;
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

        int slotCount = (fruitId == 4) ? 8 : 7;
        String[] names = getSkillNames(fruitId);
        int[] cds = getCooldowns(fruitId, magu, gura, hie, pika);
        int[] maxCds = getMaxCooldowns(fruitId);
        boolean[] recasts = getRecastFlags(fruitId, magu, gura, hie, pika);
        float ultPct = getUltimateGaugePercent(fruitId, magu, gura, hie, pika);
        boolean ultFull = ultPct >= 0.999F;

        int totalH = slotCount * SLOT_SIZE + (slotCount - 1) * SLOT_GAP;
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

        for (int i = 0; i < slotCount; i++) {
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
            float baseCost = (fruitId == 4 && i == 7) ? YonkoCombatCore.COST_SLOT_6_R : ((fruitId == 2 && i == 5) ? GuraSkillManager.COST_GURA_ULT : (i < SLOT_COSTS.length ? SLOT_COSTS[i] : YonkoCombatCore.COST_SLOT_6_R));
            if (fruitId == 4 && i == 6) baseCost = 35.0F;
            float reqEnergy = Math.round(baseCost * costMult);
            boolean enoughMana = isRecast || energy >= reqEnergy;
            boolean lockedUlt = (i == 5 && (fruitId == 1 || fruitId == 2 || fruitId == 3) && !ultFull && !isRecast && cd <= 0)
                    || (fruitId == 4 && i == 7 && !ultFull && cd <= 0);

            boolean pikaMarkedReady = (fruitId == 4 && (i == 1 || i == 2) && pika != null && pika.getMarkCount() > 0 && cd <= 0);
            boolean pikaHoverReady  = (fruitId == 4 && i == 0 && pika != null && pika.getFAirHoverTicks() > 0 && cd <= 0);
            int bgCol = isSel ? 0xDD142336 : 0xB409121E;
            int borderCol = (isRecast || pikaMarkedReady || pikaHoverReady) ? 0xFFFFFFFF : (isSel ? accentColor : 0x44FFFFFF);
            drawRoundedGlassBox(gg, sx, sy, sz, sz, bgCol, borderCol, isSel ? accentColor : 0x00000000);

            // Ve icon ky nang rieng ben trong o vuong Liquid Glass!
            ResourceLocation[] icons = getSkillIcons(fruitId);
            if (i < icons.length && sz >= 10) {
                int iconSz = sz - 4;
                boolean dim = !isRecast && (!enoughMana || lockedUlt || cd > 0);
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(dim ? 0.45F : 1.0F, dim ? 0.45F : 1.0F, dim ? 0.48F : 1.0F, 1.0F);
                gg.blit(icons[i], sx + 2, sy + 2, iconSz, iconSz, 0.0F, 0.0F, 64, 64, 64, 64);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }

            if (cd > 0 && !isRecast) {
                int cdH = Math.round((sz - 2) * Mth.clamp(cd / (float) maxCd, 0.0F, 1.0F));
                gg.fill(sx + 1, sy + sz - 1 - cdH, sx + sz - 1, sy + sz - 1, 0xAA050A12);
            } else if (gcd > 0 && !isRecast) {
                int gcdH = Math.round((sz - 2) * Mth.clamp(gcd / (float) IYonkoCoreData.GLOBAL_COOLDOWN_TICKS, 0.0F, 1.0F));
                gg.fill(sx + 1, sy + sz - 1 - gcdH, sx + sz - 1, sy + sz - 1, 0x66000000);
            }

            // So phim nho gon goc tren-trai (khong che hinh icon!)
            if (sz >= 16) {
                String num = String.valueOf(i + 1);
                int numCol = isRecast ? 0xFFFFFFFF : (!enoughMana || lockedUlt ? 0xFF90A4B8 : (isSel ? 0xFFFFFFFF : 0xFFEAF4FF));
                gg.pose().pushPose();
                gg.pose().translate(sx + 2.5F, sy + 2.0F, 0.0F);
                gg.pose().scale(0.65F, 0.65F, 1.0F);
                gg.drawString(mc.font, num, 0, 0, numCol, true);
                gg.pose().popPose();
            }

            if (cd > 0 && !isRecast) {
                gg.drawCenteredString(mc.font, String.format("%.0f", Math.ceil(cd / 20.0)), cx, cy - 4, 0xFFFF9B88);
            }

            if (isSel && anim > 0.65F) {
                String statusTxt;
                int stCol;
                if (isRecast) { statusTxt = (fruitId == 4 && i == 5) ? "[R] OMNISLASH!" : "[R] RECAST"; stCol = 0xFFFFFFFF; }
                else if (lockedUlt) { statusTxt = String.format("NO %.0f%%", ultPct * 100F); stCol = 0xFFFFD166; }
                else if (fruitId == 4 && i == 6 && pika != null && pika.getFStacks() <= 0) { statusTxt = String.format("STEP 0/5 (%.1fs)", pika.getFRechargeTicks() / 20.0F); stCol = 0xFFFF8F7A; }
                else if (cd > 0) { statusTxt = String.format("%.1fs", cd / 20.0F); stCol = 0xFFFF8F7A; }
                else if (gcd > 0 && !(fruitId == 4 && i == 6)) { statusTxt = String.format("GCD %.1fs", gcd / 20.0F); stCol = 0xFFB0C4D8; }
                else if (!enoughMana) { statusTxt = String.format("-%d MP", Math.round(reqEnergy)); stCol = 0xFFFF6B6B; }
                else if (pikaMarkedReady) { statusTxt = (i == 1 ? "[R] TELE KICK!" : "[R] TAP:A-B-C | DE:5G (" + pika.getMarkCount() + ")"); stCol = 0xFFFFF08A; }
                else if (pikaHoverReady) { statusTxt = "[R] GIU: SWEEP 73B!"; stCol = 0xFFFFF08A; }
                else if (fruitId == 4 && i == 6 && pika != null) { statusTxt = "[R] STEP " + pika.getFStacks() + "/5 (-35 MP)"; stCol = accentColor; }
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

        // Pika Status Chips (STEP X/5 + MARKS X/3) cleanly above the dock!
        if (fruitId == 4 && pika != null) {
            String chipTxt = "STEP " + pika.getFStacks() + "/5" + (pika.getMarkCount() > 0 ? (" · MARK " + pika.getMarkCount() + "/3") : "");
            int cw = mc.font.width(chipTxt) + 10;
            int cx = leftSide ? Math.max(6, baseSlotX) : Math.min(w - cw - 6, baseSlotX + SLOT_SIZE - cw);
            int cy = startY - 18;
            drawRoundedGlassBox(gg, cx, cy, cw, 13, 0xCC120E04, 0x77FFE033, 0xFFFFB703);
            gg.drawString(mc.font, chipTxt, cx + 5, cy + 3, 0xFFFFF08A, true);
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

    private static ResourceLocation[] getSkillIcons(int fruitId) {
        return switch (fruitId) {
            case 1 -> MAGU_ICONS;
            case 2 -> GURA_ICONS;
            case 4 -> PIKA_ICONS;
            default -> HIE_ICONS;
        };
    }

    private static String[] getSkillNames(int fruitId) {
        return switch (fruitId) {
            case 1 -> new String[]{"Dai Funka", "Volcanic Eruption", "Inugami Guren", "Meigo (Haki)", "Ryusei Kazan", "Punk Hazard", "Magma Surge"};
            case 2 -> new String[]{"Kaishin", "Seismic Faultline", "Spatial Clamp", "Heaven Splitter", "Twin Tsunamis", "Shima Yurashi", "Sovereign's Leap"};
            case 4 -> new String[]{"Laser / F+Z Sweep", "Light-Speed Kick", "Yata / A-B-C", "Solar Flash", "Yasakani Magatama", "Light Clones", "Light-Step (x5)", "TENRAI [B]"};
            default -> new String[]{"Ice Partisan", "Pheasant Beak", "Ice Time Capsule", "Ice Glove (Haki)", "Glacial Meteor", "ICE AGE", "Glacial Slipstream"};
        };
    }

    private static int[] getCooldowns(int fruitId, IMaguData m, IGuraData g, IHieData h, IPikaData p) {
        return switch (fruitId) {
            case 1 -> new int[]{m.getCdZ(), m.getCdX(), m.getCdC(), m.getCdG(), m.getCdV(), m.getCdR(), m.getCdF()};
            case 2 -> new int[]{g.getCdZ(), g.getCdX(), g.getCdC(), g.getCdG(), g.getCdV(), g.getCdR(), g.getCdF()};
            case 4 -> new int[]{p.getCdZ(), p.getCdX(), p.getCdC(), p.getCdG(), p.getCdV(), p.getCdR(), p.getFStacks() > 0 ? p.getCdF() : p.getFRechargeTicks(), p.getCdB()};
            default -> new int[]{h.getCdZ(), h.getCdX(), h.getCdC(), h.getCdG(), h.getCdV(), h.getCdR(), h.getCdF()};
        };
    }

    private static int[] getMaxCooldowns(int fruitId) {
        return switch (fruitId) {
            case 1 -> new int[]{MaguSkillManager.CD_Z, MaguSkillManager.CD_X, MaguSkillManager.CD_C, MaguSkillManager.CD_G, MaguSkillManager.CD_V, MaguSkillManager.CD_R, MaguSkillManager.CD_F};
            case 2 -> new int[]{GuraSkillManager.CD_Z, GuraSkillManager.CD_X, GuraSkillManager.CD_C, GuraSkillManager.CD_G, GuraSkillManager.CD_V, GuraSkillManager.CD_R, GuraSkillManager.CD_F};
            case 4 -> new int[]{PikaSkillManager.CD_Z, PikaSkillManager.CD_X, PikaSkillManager.CD_C, PikaSkillManager.CD_G, PikaSkillManager.CD_V, PikaSkillManager.CD_R, PikaSkillManager.F_STACK_RECHARGE, PikaSkillManager.CD_B};
            default -> new int[]{HieSkillManager.CD_Z, HieSkillManager.CD_X, HieSkillManager.CD_C, HieSkillManager.CD_G, HieSkillManager.CD_V, HieSkillManager.CD_R, HieSkillManager.CD_F};
        };
    }

    private static boolean[] getRecastFlags(int fruitId, IMaguData m, IGuraData g, IHieData h, IPikaData p) {
        boolean[] r = new boolean[8];
        if (fruitId == 1 && m != null) {
            r[5] = m.getDomainTicks() > 0 && m.getDomainPullTicks() == 0;
            r[6] = m.isSurgeActive();
        } else if (fruitId == 2 && g != null) {
            r[6] = g.getFState() == IGuraData.F_HOVER_AIM && g.getFStateTicks() >= GuraSkillManager.F_HOVER_MIN_LAUNCH;
        } else if (fruitId == 3 && h != null) {
            r[4] = h.getMeteorPhase() == 1 && h.getMeteorTicks() >= HieSkillManager.METEOR_MIN_THROW;
            r[5] = h.getIceAgeDomainTicks() > 0 && h.getIceAgeCollapseTicks() == 0;
            r[6] = h.isGlideActive();
        } else if (fruitId == 4 && p != null) {
            r[5] = p.getRTicks() > 0 && p.getRRecastTicks() == 0;
        }
        return r;
    }

    private static float getUltimateGaugePercent(int fruitId, IMaguData m, IGuraData g, IHieData h, IPikaData p) {
        return switch (fruitId) {
            case 1 -> m != null ? (m.getCoreHeat() / 100.0F) : 0.0F;
            case 2 -> g != null ? (g.getSeismicResonance() / 100.0F) : 0.0F;
            case 4 -> p != null ? (p.getSolarRadiance() / 100.0F) : 0.0F;
            default -> h != null ? (h.getAbsoluteZero() / 100.0F) : 0.0F;
        };
    }

    private static void drawFullscreenQuad(Matrix4f mat, int w, int h, int r, int g, int b, int a) {
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buf.vertex(mat, 0.0F, (float) h, 0.0F).color(r, g, b, a).endVertex();
        buf.vertex(mat, (float) w, (float) h, 0.0F).color(r, g, b, a).endVertex();
        buf.vertex(mat, (float) w, 0.0F, 0.0F).color(r, g, b, a).endVertex();
        buf.vertex(mat, 0.0F, 0.0F, 0.0F).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(buf.end());
    }

    /** Ve 28 tia tap trung manga (Anime Sakuga Radial Speed-Lines) chay tu vien vao giua man hinh! */
    private static void drawAnimeRadialSpeedLines(Matrix4f mat, int w, int h, int seed, int r, int g, int b, int a) {
        if (a <= 4) return;
        float cx = w * 0.5F, cy = h * 0.5F;
        float outerR = Mth.sqrt(cx * cx + cy * cy) * 1.08F;
        int count = 28;
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < count; i++) {
            float ang = (float) (2.0 * Math.PI * i / count) + (seed * 0.19F);
            float innerFrac = 0.44F + ((i * 37 + seed * 13) % 10) * 0.032F;
            float innerR = outerR * innerFrac;
            float halfW = (i % 3 == 0 ? 5.5F : 2.8F);
            float cos = Mth.cos(ang), sin = Mth.sin(ang);
            float px = -sin, py = cos;

            float ox0 = cx + cos * outerR - px * halfW;
            float oy0 = cy + sin * outerR - py * halfW;
            float ox1 = cx + cos * outerR + px * halfW;
            float oy1 = cy + sin * outerR + py * halfW;
            float ix0 = cx + cos * innerR + px * 0.4F;
            float iy0 = cy + sin * innerR + py * 0.4F;
            float ix1 = cx + cos * innerR - px * 0.4F;
            float iy1 = cy + sin * innerR - py * 0.4F;

            buf.vertex(mat, ox0, oy0, 0.0F).color(r, g, b, a).endVertex();
            buf.vertex(mat, ox1, oy1, 0.0F).color(r, g, b, a).endVertex();
            buf.vertex(mat, ix0, iy0, 0.0F).color(r, g, b, 0).endVertex();
            buf.vertex(mat, ix1, iy1, 0.0F).color(r, g, b, 0).endVertex();
        }
        BufferUploader.drawWithShader(buf.end());
    }
}
