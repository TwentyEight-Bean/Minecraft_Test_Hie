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
import com.pikafruit.capability.IPikaData;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.skill.PikaSkillManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * TIMER HUD 3.0 — 2026 FLOATING DYNAMIC CAPSULE & MICRO-TELEMETRY CHIP:
 *  - Ngon ngu thiet ke moi hoan toan: KHONG thanh ngang dai kieu cu, KHONG chu roi ra ngoai!
 *  - Track 1 (Van chieu / Delay 0.0s -> max): Vien thuoc Liquid Glass sieu ngan (56x15px),
 *    co pop-in muot, nen kinh trong suot + dai nang luong chay ben trong + so giay nam gon chinh giua vien thuoc!
 *  - Track 2 (Thoi luong hoat dong max -> 0.0s): The Micro-Chip (50x13px) khac biet hoan toan voi
 *    cham kim cuong nhap nhay + so dem nguoc + 5 hat nang luong (5 micro-pips) tat dan tu phai sang trai!
 */
public final class YonkoCastBarOverlay {
    private static final int CAP_W = 56;
    private static final int CAP_H = 15;
    private static final int CHIP_W = 50;
    private static final int CHIP_H = 13;

    // Smooth elastic pop-in/out state
    private static float castPop = 0.0F;
    private static float durPop = 0.0F;
    private static long lastFrameNs = 0L;

    private record CastData(float curTicks, float maxTicks, float thresholdFrac,
                            int accentMain, int accentBright, int stagePips, int maxStagePips) {
        CastData(float curTicks, float maxTicks, float thresholdFrac, int accentMain, int accentBright) {
            this(curTicks, maxTicks, thresholdFrac, accentMain, accentBright, 0, 0);
        }
    }

    private record DurationData(float remainTicks, float totalTicks, int accentColor) {}

    private YonkoCastBarOverlay() {}

    public static final IGuiOverlay HUD_CAST_BAR = (gui, gg, pt, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        long now = System.nanoTime();
        float dt = lastFrameNs == 0L ? 0.016F : Mth.clamp((now - lastFrameNs) * 1e-9F, 0.001F, 0.05F);
        lastFrameNs = now;

        CastData cast = resolveCast(mc, pt);
        DurationData dur = resolveDuration(mc, pt);

        float lerpSpeed = Math.min(1.0F, dt * 18.0F);
        castPop += ((cast != null ? 1.0F : 0.0F) - castPop) * lerpSpeed;
        durPop  += ((dur  != null ? 1.0F : 0.0F) - durPop)  * lerpSpeed;

        if (cast == null && dur == null) return;

        int centerX = width / 2;
        int baseY = (int) (height * 0.755F);

        // =====================================================================
        // TRACK 1: DYNAMIC LIQUID GLASS CAST CAPSULE (0.0s -> max, 56x15px!)
        // =====================================================================
        if (cast != null && castPop > 0.05F) {
            if (cast.maxStagePips() > 0) {
                // PIKA [Z] 5-STAGE STEP-UP HUD (Kieu HUD 2 Micro-Chip: sang dan 1 -> 2 -> 3 -> 4 -> 5 MAX!)
                int st = cast.stagePips();
                int maxSt = cast.maxStagePips();
                boolean isMax = st >= maxSt;
                int pulseCol = (isMax && ((mc.player.tickCount / 3) % 2 == 0)) ? 0xFFFFFFFF : cast.accentMain();
                int animW = Math.max(24, Math.round(CAP_W * Mth.clamp(castPop * 1.04F, 0.50F, 1.0F)));
                int x = centerX - animW / 2;
                int y = baseY;

                drawDynamicCapsule(gg, x, y, animW, CAP_H, 0xCC070B14, isMax ? 0xBBFFFFFF : 0x55FFE04D);

                if (castPop > 0.55F) {
                    // Pulsing diamond orb on the left (giong HUD 2!)
                    int orbCol = isMax ? 0xFFFFFFFF : cast.accentBright();
                    gg.fill(x + 5, y + 4, x + 6, y + 7, orbCol);
                    gg.fill(x + 4, y + 5, x + 7, y + 6, orbCol);

                    String stStr = isMax ? "MAX" : (st <= 0 ? "..." : String.format("LV %d", st));
                    int tw = mc.font.width(stStr);
                    int tx = x + 9 + Math.max(0, (animW - 11 - tw) / 2);
                    gg.drawString(mc.font, stStr, tx, y + 2, isMax ? 0xFFFFFFFF : 0xFFFFF4B8, true);

                    // 5 discrete glowing micro-pips lighting up 1 -> 5 from LEFT to RIGHT (only once capsule is wide enough!)
                    if (animW >= 46) {
                    int pipW = 7;
                    int pipGap = 2;
                    int railW = maxSt * pipW + (maxSt - 1) * pipGap;
                    int rx = centerX - railW / 2;
                    int ry = y + CAP_H - 3;
                    for (int i = 0; i < maxSt; i++) {
                        int px = rx + i * (pipW + pipGap);
                        int pCol = (i < st) ? (isMax ? pulseCol : cast.accentMain()) : 0x4433485E;
                        gg.fill(px, ry, px + pipW, ry + 2, pCol);
                    }
                    }
                }
            } else {
                float prog = Mth.clamp(cast.curTicks() / Math.max(1.0F, cast.maxTicks()), 0.0F, 1.0F);
                boolean pastThresh = cast.thresholdFrac() > 0.01F && prog >= cast.thresholdFrac();
                int animW = Math.max(20, Math.round(CAP_W * Mth.clamp(castPop * 1.04F, 0.45F, 1.0F)));
                int x = centerX - animW / 2;
                int y = baseY;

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
                    gg.fill(x + 5, y + 5, x + 7, y + 7, dotCol);
                    String tStr = String.format("%.1fs", Mth.clamp(cast.curTicks(), 0.0F, cast.maxTicks()) / 20.0F);
                    int tw = mc.font.width(tStr);
                    int tx = x + 9 + Math.max(0, (animW - 12 - tw) / 2);
                    gg.drawString(mc.font, tStr, tx, y + 3, pastThresh ? 0xFFFFFFFF : 0xFFEAF6FF, true);
                }
            }
        }

        // =====================================================================
        // TRACK 2: ACTIVE DURATION MICRO-TELEMETRY CHIP (max -> 0.0s, 50x13px!)
        // =====================================================================
        if (dur != null && durPop > 0.05F) {
            float remFrac = Mth.clamp(dur.remainTicks() / Math.max(1.0F, dur.totalTicks()), 0.0F, 1.0F);
            boolean lowWarn = dur.remainTicks() <= 40.0F && ((mc.player.tickCount / 4) % 2 == 0);
            int accent = lowWarn ? 0xFFFF5C5C : dur.accentColor();

            int animW = Math.max(20, Math.round(CHIP_W * Mth.clamp(durPop * 1.04F, 0.5F, 1.0F)));
            int x = centerX - animW / 2;
            int y = (cast != null) ? (baseY + CAP_H + 4) : baseY;

            // Distinct darker chamfered chip with subtle colored bottom accent
            drawDynamicCapsule(gg, x, y, animW, CHIP_H, 0xB8050A12, lowWarn ? 0x77FF6B6B : 0x34FFFFFF);

            if (durPop > 0.55F) {
                // Pulsing micro diamond orb on the left (visually distinguishes Duration from Cast!)
                int pulseA = 165 + (int) (90 * Math.abs(Mth.sin((mc.player.tickCount + pt) * 0.22F)));
                int orbCol = (pulseA << 24) | (accent & 0x00FFFFFF);
                gg.fill(x + 5, y + 4, x + 6, y + 7, orbCol);
                gg.fill(x + 4, y + 5, x + 7, y + 6, orbCol);

                // Centered countdown seconds
                String remStr = String.format("%.1fs", Math.max(0.0F, dur.remainTicks()) / 20.0F);
                int tw = mc.font.width(remStr);
                int tx = x + 9 + Math.max(0, (animW - 11 - tw) / 2);
                gg.drawString(mc.font, remStr, tx, y + 2, lowWarn ? 0xFFFF9696 : 0xFFDCEEFB, true);

                // 5 discrete glowing micro-pips along bottom edge draining right -> left!
                int pips = 5;
                int pipW = 6;
                int pipGap = 2;
                int railW = pips * pipW + (pips - 1) * pipGap;
                int rx = centerX - railW / 2;
                int ry = y + CHIP_H - 2;
                int litPips = Mth.ceil(remFrac * pips);
                for (int i = 0; i < pips; i++) {
                    int px = rx + i * (pipW + pipGap);
                    int pCol = (i < litPips) ? accent : 0x4433485E;
                    gg.fill(px, ry, px + pipW, ry + 1, pCol);
                }
            }
        }
    };

    /** Rounded 2px-chamfered Liquid Glass capsule with crisp top specular sheen and subtle 4-sided frosted hairline! */
    private static void drawDynamicCapsule(GuiGraphics gg, int x, int y, int w, int h, int fillCol, int borderCol) {
        // Core body with 2px rounded corner cutouts
        gg.fill(x + 2, y, x + w - 2, y + h, fillCol);
        gg.fill(x + 1, y + 1, x + 2, y + h - 1, fillCol);
        gg.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, fillCol);
        gg.fill(x, y + 2, x + 1, y + h - 2, fillCol);
        gg.fill(x + w - 1, y + 2, x + w, y + h - 2, fillCol);

        // Top specular glass highlight
        gg.fill(x + 2, y, x + w - 2, y + 1, borderCol);
        // Bottom & side subtle frosted hairline
        int softRim = (0x24 << 24) | (borderCol & 0x00FFFFFF);
        gg.fill(x + 2, y + h - 1, x + w - 2, y + h, softRim);
        gg.fill(x, y + 2, x + 1, y + h - 2, softRim);
        gg.fill(x + w - 1, y + 2, x + w, y + h - 2, softRim);
        // Corner bevel pixels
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
                int st = GuraSkillManager.getKaishinStageForTicks(g.getZChargeTicks());
                return new CastData(Math.min(GuraSkillManager.Z_MAX_CHARGE, g.getZChargeTicks() + pt),
                        GuraSkillManager.Z_MAX_CHARGE, GuraSkillManager.Z_STAGE5_TICK / (float) GuraSkillManager.Z_MAX_CHARGE,
                        0xFF38B6FF, 0xFFE8FCFF, st, 5);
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

        var pikaOpt = mc.player.getCapability(PikaDataProvider.PIKA_DATA).resolve();
        if (pikaOpt.isPresent() && pikaOpt.get().hasFruit()) {
            IPikaData pk = pikaOpt.get();
            if (pk.isChargingZ()) {
                int st = PikaSkillManager.getLaserStageForTicks(pk.getZChargeTicks());
                return new CastData(Math.min(PikaSkillManager.Z_MAX_CHARGE, pk.getZChargeTicks() + pt),
                        PikaSkillManager.Z_MAX_CHARGE, PikaSkillManager.Z_STAGE5_TICK / (float) PikaSkillManager.Z_MAX_CHARGE,
                        0xFFFFE033, 0xFFFFFFFF, st, 5);
            }
            if (pk.getSweepTicks() > 0) {
                return new CastData(pk.getSweepTicks() + pt, PikaSkillManager.SWEEP_DURATION, 0.0F, 0xFFFF9800, 0xFFFFFFE0);
            }
            if (pk.getXPhase() == 1) {
                return new CastData(pk.getXTicks() + pt, PikaSkillManager.X_WINDUP_TICKS, 0.0F, 0xFFFFD000, 0xFFFFFFD6);
            }
            if (pk.getCMode() == 2 && pk.getCPhase() == 3 && pk.getCTicks() <= PikaSkillManager.C_AERIAL_CHARGE_TICKS) {
                return new CastData(pk.getCTicks() + pt, PikaSkillManager.C_AERIAL_CHARGE_TICKS, 0.0F, 0xFFFFD833, 0xFFFFFFFF);
            }
            if (pk.getGPhase() == 1) {
                return new CastData(pk.getGTicks() + pt, PikaSkillManager.G_WINDUP_TICKS, 0.0F, 0xFFFFB800, 0xFFFFFFCC);
            }
            if (pk.getVTicks() > 0 && pk.getVTicks() <= PikaSkillManager.V_CHARGE_TICKS) {
                return new CastData(pk.getVTicks() + pt, PikaSkillManager.V_CHARGE_TICKS, 0.0F, 0xFFFFE033, 0xFFFFFFFF);
            }
            if (pk.getRRecastTicks() > 0 && pk.getRRecastTicks() <= 20) {
                return new CastData(pk.getRRecastTicks() + pt, 20.0F, 0.55F, 0xFFFFD833, 0xFFFFFFFF);
            }
            if (pk.getBPhase() == 1 && pk.getBTicks() <= PikaSkillManager.B_CHARGE_TICKS) {
                return new CastData(pk.getBTicks() + pt, PikaSkillManager.B_CHARGE_TICKS, 0.80F, 0xFFFFAA00, 0xFFFFFFFF);
            }
        }
        return null;
    }

    private static DurationData resolveDuration(Minecraft mc, float pt) {
        var maguOpt = mc.player.getCapability(MaguDataProvider.MAGU_DATA).resolve();
        if (maguOpt.isPresent() && maguOpt.get().hasFruit()) {
            IMaguData m = maguOpt.get();
            if (m.getDomainTicks() > 0 && m.getDomainPullTicks() == 0) {
                return new DurationData(MaguSkillManager.DOMAIN_DURATION - (m.getDomainTicks() + pt),
                        MaguSkillManager.DOMAIN_DURATION, 0xFFFF5A1F);
            }
            if (m.isSurgeActive()) {
                return new DurationData(MaguSkillManager.SURGE_MAX_TICKS - (m.getSurgeTicks() + pt),
                        MaguSkillManager.SURGE_MAX_TICKS, 0xFFFF8C2A);
            }
        }

        var guraOpt = mc.player.getCapability(GuraDataProvider.GURA_DATA).resolve();
        if (guraOpt.isPresent() && guraOpt.get().hasFruit()) {
            IGuraData g = guraOpt.get();
            if (g.getFState() == IGuraData.F_HOVER_AIM) {
                return new DurationData(GuraSkillManager.F_HOVER_MAX_TICKS - (g.getFStateTicks() + pt),
                        GuraSkillManager.F_HOVER_MAX_TICKS, 0xFF63E6FF);
            }
            if (g.getTsunamiTicks() > GuraSkillManager.TSUNAMI_RELEASE_TICK) {
                return new DurationData(GuraSkillManager.TSUNAMI_COLLIDE_TICK - (g.getTsunamiTicks() + pt),
                        GuraSkillManager.TSUNAMI_TRAVEL_TICKS, 0xFF26B9DE);
            }
        }

        var hieOpt = mc.player.getCapability(HieDataProvider.HIE_DATA).resolve();
        if (hieOpt.isPresent() && hieOpt.get().hasFruit()) {
            IHieData h = hieOpt.get();
            if (h.getIceAgeDomainTicks() > 0 && h.getIceAgeCollapseTicks() == 0) {
                return new DurationData(HieSkillManager.ICE_AGE_DOMAIN_DURATION - (h.getIceAgeDomainTicks() + pt),
                        HieSkillManager.ICE_AGE_DOMAIN_DURATION, 0xFF56EEE6);
            }
            if (h.getPartisanVolleyLeft() > 0) {
                int tp = h.isPartisanOvercharged() ? 3 : 4;
                return new DurationData(h.getPartisanVolleyLeft() * tp,
                        Math.max(1, h.getPartisanVolleyMax()) * tp, 0xFF7BE8FF);
            }
            if (h.isGlideActive()) {
                return new DurationData(HieSkillManager.GLIDE_MAX_TICKS - (h.getGlideTicks() + pt),
                        HieSkillManager.GLIDE_MAX_TICKS, 0xFF5CE1FF);
            }
        }

        var pikaOpt = mc.player.getCapability(PikaDataProvider.PIKA_DATA).resolve();
        if (pikaOpt.isPresent() && pikaOpt.get().hasFruit()) {
            IPikaData pk = pikaOpt.get();
            if (pk.getRTicks() > 0 && pk.getRRecastTicks() == 0) {
                return new DurationData(PikaSkillManager.R_DURATION_TICKS - (pk.getRTicks() + pt),
                        PikaSkillManager.R_DURATION_TICKS, 0xFFFFE033);
            }
            if (pk.getFAirHoverTicks() > 0) {
                return new DurationData(pk.getFAirHoverTicks() - pt, PikaSkillManager.F_AIR_HOVER_DURATION, 0xFFFFD000);
            }
            if (pk.getVTicks() > PikaSkillManager.V_CHARGE_TICKS) {
                int fireDur = PikaSkillManager.V_END_TICKS - PikaSkillManager.V_CHARGE_TICKS;
                return new DurationData(PikaSkillManager.V_END_TICKS - (pk.getVTicks() + pt),
                        fireDur, 0xFFFFEC66);
            }
        }
        return null;
    }
}
