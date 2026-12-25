package com.magufruit.config;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * He thong can bang chi tiet TUNG KY NANG (29 skill tren ca 4 Trai: Magu, Gura, Hie, Pika):
 *  - Chinh truc tiep DAME CUNG (Flat Damage), Hoi Chieu (giay / ticks), va Mana!
 *  - Khi tinh sat thuong thuc te, he so = BASE_DMG[idx] / DEFAULT_BASE_DMG[idx] de scale dong deu moi hitbox!
 */
public final class SkillBalanceConfig {
    public static final int TOTAL_SKILLS = 29; // Magu(7: 0..6) + Gura(7: 7..13) + Hie(7: 14..20) + Pika(8: 21..28)

    public static final String[] SKILL_KEYS = {
            "[Z]", "[X]", "[C]", "[G]", "[V]", "[R]", "[F]",
            "[Z]", "[X]", "[C]", "[G]", "[V]", "[R]", "[F]",
            "[Z]", "[X]", "[C]", "[G]", "[V]", "[R]", "[F]",
            "[Z]", "[X]", "[C]", "[G]", "[V]", "[R]", "[F]", "[B]"
    };

    public static final String[] SKILL_NAMES = {
            "Dai Funka", "Volcanic Eruption", "Inugami Guren", "Meigo (Haki)", "Ryusei Kazan", "Punk Hazard", "Magma Surge",
            "Kaishin (5 Tang)", "Resonance Rupture", "Spatial Clamp", "Heaven Splitter", "Twin Tsunamis", "Shima Yurashi", "Sovereign's Leap",
            "Ice Partisan", "Pheasant Beak", "Ice Time Capsule", "Ice Glove (Haki)", "Glacial Meteor", "ICE AGE", "Glacial Glide",
            "Laser Finger / F+Z", "Light-Speed Kick", "Yata / A-B-C", "Solar Flash", "Yasakani Magatama", "Light Clones", "Light-Step (x5)", "TENRAI Ultimate"
    };

    public static final String[] SKILL_DESCS = {
            "Tap/Hold phong nam dam nham thach xuyen giap.",
            "Dam chan phun trao cot dung nham hat tung ke dich.",
            "Tap quet / Hold lao ngoam dau cho nham + Haki.",
            "Luot vuot dung nham toc do cao xuyen giap cuc manh.",
            "Mua thien thach dung nham doi xuong vung tam ngam.",
            "Ultimate 100% Core Heat: Lanh dia 23b (12s) + Recast.",
            "Luot bay nham thach tam thap + tao vung dung nham.",
            "Tu 5 tang (LV1->MAX): dam vo khong gian 17-61b.",
            "Dam chan xe dat + kich no phuc hoi Neo & Seo Den.",
            "Giu & bop khong gian 3 nhip keo dich vao tam.",
            "Chem chan dong dinh huong pha vo dia hinh.",
            "Trieu hoi 2 tuong song than ep vao tam va cham.",
            "Ultimate 100% No + 6-10 Seo + 520 MP: dap thien thach.",
            "Dam chan nhay cao -> lo lung -> lao cam Dive.",
            "Tap/Hold phong mua giao bang xuyen thau.",
            "Phong dai bang khong lo dong bang & day lui dich.",
            "Dam chan giam dich trong Dai Mo Bang Pha Le.",
            "Luot dam pha vo bang (Shatter Crit) + Haki.",
            "Tu luc nem Thien Thach Bang khong lo tu tren khong.",
            "Ultimate 100% Absolute Zero: Dong bang 36b + Recast.",
            "Luot truot tren mat bang / nuoc + Space nhay doc.",
            "Cho 0.35s -> 5 tang laser + Mark; F+Z = Quet 73b.",
            "Tele da toc do anh sang toi Mark + Haki Ba Vuong.",
            "Hold: 5 Guong no 2 dot | Tap: A->B->C + tu 1s.",
            "Vong chop 20b: choang that 2.5s (3 dich) + Mark.",
            "Tele len khong -> doi 1.0s -> xa 32 tia canh quat.",
            "6 Phan Than Hu Anh dich chuyen + Recast Omnislash.",
            "Dich chuyen anh sang 16b (5 stack, bo qua GCD).",
            "Ultimate 100% Radiance: 36 sao '+' -> 80 tia laser."
    };

    // Flat default base damage for each of the 29 skills (directly editable in [K] menu!)
    public static final float[] DEFAULT_BASE_DMG = {
            // Magu (0..6)
            22.0F, 22.0F, 26.0F, 32.0F, 14.0F, 28.0F, 8.0F,
            // Gura (7..13)
            24.0F, 18.0F, 22.0F, 28.0F, 24.0F, 34.0F, 22.0F,
            // Hie (14..20)
            14.0F, 22.0F, 20.0F, 26.0F, 30.0F, 28.0F, 8.0F,
            // Pika (21..28)
            20.0F, 22.0F, 18.0F, 18.0F, 9.0F, 16.0F, 0.0F, 32.0F
    };

    public static final int[] DEFAULT_CD_TICKS = {
            200, 300, 380, 440, 560, 800, 160,
            110, 120, 190, 240, 300, 440, 220,
            140, 180, 190, 240, 280, 460, 110,
            90, 150, 220, 240, 280, 680, 70, 1800
    };

    public static final float[] DEFAULT_MANA_COST = {
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 380.0F, 100.0F,
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 520.0F, 100.0F,
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 380.0F, 100.0F,
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 380.0F, 35.0F, 380.0F
    };

    private static final float[] BASE_DMG = new float[TOTAL_SKILLS];
    private static final int[] CD_TICKS = new int[TOTAL_SKILLS];
    private static final float[] MANA_COST = new float[TOTAL_SKILLS];

    private static final Map<UUID, Integer> ACTIVE_SKILL_IDX = new ConcurrentHashMap<>();

    static {
        resetAll();
    }

    private SkillBalanceConfig() {}

    public static int getFruitOffset(int fruitId) {
        return switch (fruitId) {
            case 1 -> 0;
            case 2 -> 7;
            case 3 -> 14;
            case 4 -> 21;
            default -> 0;
        };
    }

    public static int getFruitSkillCount(int fruitId) {
        return fruitId == 4 ? 8 : 7;
    }

    public static int toGlobalIndex(int fruitId, int slot) {
        int off = getFruitOffset(fruitId);
        int cnt = getFruitSkillCount(fruitId);
        return off + Mth.clamp(slot, 0, cnt - 1);
    }

    public static void resetAll() {
        for (int i = 0; i < TOTAL_SKILLS; i++) {
            BASE_DMG[i] = DEFAULT_BASE_DMG[i];
            CD_TICKS[i] = DEFAULT_CD_TICKS[i];
            MANA_COST[i] = DEFAULT_MANA_COST[i];
        }
    }

    public static void resetFruit(int fruitId) {
        int off = getFruitOffset(fruitId);
        int cnt = getFruitSkillCount(fruitId);
        for (int i = off; i < off + cnt; i++) {
            BASE_DMG[i] = DEFAULT_BASE_DMG[i];
            CD_TICKS[i] = DEFAULT_CD_TICKS[i];
            MANA_COST[i] = DEFAULT_MANA_COST[i];
        }
    }

    public static float getBaseDamageByIndex(int idx) {
        return (idx >= 0 && idx < TOTAL_SKILLS) ? BASE_DMG[idx] : 10.0F;
    }

    public static float getDamageMultByIndex(int idx) {
        if (idx < 0 || idx >= TOTAL_SKILLS) return 1.0F;
        float def = DEFAULT_BASE_DMG[idx];
        if (def <= 0.01F) return 1.0F;
        return Mth.clamp(BASE_DMG[idx] / def, 0.0F, 20.0F);
    }

    public static int getCooldownTicks(int fruitId, int slot) {
        return CD_TICKS[toGlobalIndex(fruitId, slot)];
    }

    public static int getCooldownTicksByIndex(int idx) {
        return (idx >= 0 && idx < TOTAL_SKILLS) ? CD_TICKS[idx] : 100;
    }

    public static float getManaCost(int fruitId, int slot) {
        return MANA_COST[toGlobalIndex(fruitId, slot)];
    }

    public static float getManaCostByIndex(int idx) {
        return (idx >= 0 && idx < TOTAL_SKILLS) ? MANA_COST[idx] : 100.0F;
    }

    public static void setSkillValues(int idx, float baseDmg, int cdTicks, float manaCost) {
        if (idx < 0 || idx >= TOTAL_SKILLS) return;
        BASE_DMG[idx] = Math.round(Mth.clamp(baseDmg, 0.0F, 500.0F) * 10.0F) / 10.0F;
        CD_TICKS[idx] = Mth.clamp(cdTicks, 5, 6000);
        MANA_COST[idx] = Math.round(Mth.clamp(manaCost, 0.0F, 1000.0F));
    }

    public static void setActiveSkill(ServerPlayer player, int fruitId, int slot) {
        if (player != null) ACTIVE_SKILL_IDX.put(player.getUUID(), toGlobalIndex(fruitId, slot));
    }

    public static void clearActiveSkill(ServerPlayer player) {
        if (player != null) ACTIVE_SKILL_IDX.remove(player.getUUID());
    }

    public static float getActiveDamageMult(ServerPlayer player) {
        if (player == null) return 1.0F;
        Integer idx = ACTIVE_SKILL_IDX.get(player.getUUID());
        return idx != null ? getDamageMultByIndex(idx) : 1.0F;
    }

    public static String serialize() {
        StringBuilder sb = new StringBuilder(384);
        sb.append("v2|");
        for (int i = 0; i < TOTAL_SKILLS; i++) {
            if (i > 0) sb.append(';');
            sb.append(BASE_DMG[i]).append(',').append(CD_TICKS[i]).append(',').append(Math.round(MANA_COST[i]));
        }
        return sb.toString();
    }

    public static void deserialize(String raw) {
        resetAll();
        if (raw == null || raw.isBlank()) return;
        boolean flatFormat = raw.startsWith("v2|");
        String body = flatFormat ? raw.substring(3) : raw;
        String[] parts = body.split(";");
        int lim = Math.min(TOTAL_SKILLS, parts.length);
        for (int i = 0; i < lim; i++) {
            String[] f = parts[i].split(",");
            if (f.length < 3) continue;
            try {
                float rawD = Float.parseFloat(f[0].trim());
                float dmg = flatFormat ? rawD : (rawD * DEFAULT_BASE_DMG[i]);
                int cd = Integer.parseInt(f[1].trim());
                float mp = Float.parseFloat(f[2].trim());
                setSkillValues(i, dmg, cd, mp);
            } catch (NumberFormatException ignored) {}
        }
    }

    public static void loadFromConfig() {
        try {
            deserialize(MaguConfig.SKILL_OVERRIDES.get());
        } catch (Throwable ignored) {
            resetAll();
        }
    }
}
