package com.magufruit.config;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * He thong can bang chi tiet TUNG KY NANG (29 skill tren ca 4 Trai: Magu, Gura, Hie, Pika):
 *  - Moi ky nang chinh duoc rieng: Sat Thuong (he so x), Hoi Chieu (giay / ticks), va Mana!
 *  - Luu gon vao MaguConfig.SKILL_OVERRIDES & dong bo tuc thi xuong Client HUD qua SyncClientConfigS2C.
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
            // Magu (0..6)
            "Dai Funka", "Volcanic Eruption", "Inugami Guren", "Meigo (Haki)", "Ryusei Kazan", "Punk Hazard", "Magma Surge",
            // Gura (7..13)
            "Kaishin (5 Tang)", "Resonance Rupture", "Spatial Clamp", "Heaven Splitter", "Twin Tsunamis", "Shima Yurashi", "Sovereign's Leap",
            // Hie (14..20)
            "Ice Partisan", "Pheasant Beak", "Ice Time Capsule", "Ice Glove (Haki)", "Glacial Meteor", "ICE AGE", "Glacial Glide",
            // Pika (21..28)
            "Laser Finger / F+Z", "Light-Speed Kick", "Yata / A-B-C", "Solar Flash", "Yasakani Magatama", "Light Clones", "Light-Step (x5)", "TENRAI Ultimate"
    };

    public static final String[] SKILL_DESCS = {
            // Magu
            "Tap/Hold phong nam dam nham thach xuyen giap (dame goc ~16-28).",
            "Dam chan phun trao cot dung nham hat tung ke dich len troi (dame ~22).",
            "Tap quet / Hold lao ngoam dau cho nham + Haki Ba Vuong (dame ~20-34).",
            "Luot vuot dung nham toc do cao xuyen giap cuc manh (dame ~32).",
            "Mua thien thach dung nham doi xuong vung tam ngam (nhieu dot ~14/qua).",
            "Ultimate 100% Core Heat: Lanh dia nham thach 23b trong 12s + Recast hut no.",
            "Luot bay nham thach tam thap + tao vung dung nham thieu dot.",
            // Gura
            "Tu 5 tang (LV1->MAX): dam vo khong gian phong song canh quat 17-61b (14.5-34 dame).",
            "Dam chan xe dat + kich no phuc hoi moi Neo & Vet Seo Den trong 36b.",
            "Giu & bop khong gian 3 nhip keo dich vao tam roi vo tung.",
            "Chem chan dong dinh huong cuc nang pha vo dia hinh phia truoc.",
            "Trieu hoi 2 buc tuong song than ep vao tam gay va cham khung khiep.",
            "Ultimate 100% No + 6-10 Seo + 520 MP: dap thien thach + no cong huong toan bo Seo.",
            "Dam chan nhay cao -> lo lung ngam -> lao cam Earthsplitter Dive.",
            // Hie
            "Tap/Hold phong mua giao bang xuyen thau (nhieu mui giao ~10-16).",
            "Phong dai bang khong lo dong bang & day lui dich phia truoc.",
            "Dam chan giam dich trong Dai Mo Bang Pha Le + song bang lan rong.",
            "Luot dam pha vo bang (Shatter Crit) ket hop Haki.",
            "Tu luc nem Thien Thach Bang khong lo tu tren khong xuong.",
            "Ultimate 100% Absolute Zero: Dong bang 36b trong 12s + Recast khoan bang.",
            "Luot truot tren mat bang / mat nuoc + bam Space nhay doc bang.",
            // Pika
            "Cho 0.35s -> 5 tang laser + tu gan An; [F] tren khong + de [Z] = Quet 73b!",
            "Tele da toc do anh sang toi dich dinh An (bat ke khoang cach) + Haki Ba Vuong.",
            "Hold: 5 Guong Mat Troi no 2 dot | Tap: Tele A->B->C + tu laser 1s ket lieu.",
            "Vong chop 20b: choang that 2.5s toi da 3 muc tieu (icon 3D) + gan Light Mark.",
            "Tele len khong -> doi 1.0s -> xa 32 tia laser manh canh quat sau lung.",
            "Tach 6 Phan Than Kiem 3D luot chem (10s) + Recast luc giac Omnislash!",
            "Dich chuyen anh sang 16b (5 stack, bo qua GCD, dung thang tren khong).",
            "Ultimate 100% Radiance: 36 sao '+' (5s) -> 80 tia mua laser (4s) -> Phao Mat Troi."
    };

    public static final int[] DEFAULT_CD_TICKS = {
            // Magu (0..6)
            200, 300, 380, 440, 560, 800, 160,
            // Gura (7..13)
            110, 120, 190, 240, 300, 440, 220,
            // Hie (14..20)
            140, 180, 190, 240, 280, 460, 110,
            // Pika (21..28)
            90, 150, 220, 240, 280, 680, 70, 1800
    };

    public static final float[] DEFAULT_MANA_COST = {
            // Magu
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 380.0F, 100.0F,
            // Gura (Ultimate = 520 MP!)
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 520.0F, 100.0F,
            // Hie
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 380.0F, 100.0F,
            // Pika (Light-Step = 35 MP, Tenrai = 380 MP)
            120.0F, 180.0F, 220.0F, 280.0F, 300.0F, 380.0F, 35.0F, 380.0F
    };

    private static final float[] DMG_MULT = new float[TOTAL_SKILLS];
    private static final int[] CD_TICKS = new int[TOTAL_SKILLS];
    private static final float[] MANA_COST = new float[TOTAL_SKILLS];

    // Tracks each player's last active skill index so delayed projectiles/ticks use that skill's damage multiplier!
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
            DMG_MULT[i] = 1.0F;
            CD_TICKS[i] = DEFAULT_CD_TICKS[i];
            MANA_COST[i] = DEFAULT_MANA_COST[i];
        }
    }

    public static void resetFruit(int fruitId) {
        int off = getFruitOffset(fruitId);
        int cnt = getFruitSkillCount(fruitId);
        for (int i = off; i < off + cnt; i++) {
            DMG_MULT[i] = 1.0F;
            CD_TICKS[i] = DEFAULT_CD_TICKS[i];
            MANA_COST[i] = DEFAULT_MANA_COST[i];
        }
    }

    public static float getDamageMult(int fruitId, int slot) {
        return DMG_MULT[toGlobalIndex(fruitId, slot)];
    }

    public static float getDamageMultByIndex(int idx) {
        return (idx >= 0 && idx < TOTAL_SKILLS) ? DMG_MULT[idx] : 1.0F;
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

    public static void setSkillValues(int idx, float dmgMult, int cdTicks, float manaCost) {
        if (idx < 0 || idx >= TOTAL_SKILLS) return;
        DMG_MULT[idx] = Math.round(Mth.clamp(dmgMult, 0.10F, 10.0F) * 100.0F) / 100.0F;
        CD_TICKS[idx] = Mth.clamp(cdTicks, 5, 6000);
        MANA_COST[idx] = Math.round(Mth.clamp(manaCost, 0.0F, 1000.0F));
    }

    public static void setActiveSkill(ServerPlayer player, int fruitId, int slot) {
        if (player != null) {
            ACTIVE_SKILL_IDX.put(player.getUUID(), toGlobalIndex(fruitId, slot));
        }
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
        for (int i = 0; i < TOTAL_SKILLS; i++) {
            if (i > 0) sb.append(';');
            sb.append(DMG_MULT[i]).append(',').append(CD_TICKS[i]).append(',').append(Math.round(MANA_COST[i]));
        }
        return sb.toString();
    }

    public static void deserialize(String raw) {
        resetAll();
        if (raw == null || raw.isBlank()) return;
        String[] parts = raw.split(";");
        int lim = Math.min(TOTAL_SKILLS, parts.length);
        for (int i = 0; i < lim; i++) {
            String[] f = parts[i].split(",");
            if (f.length < 3) continue;
            try {
                float d = Float.parseFloat(f[0].trim());
                int cd = Integer.parseInt(f[1].trim());
                float mp = Float.parseFloat(f[2].trim());
                setSkillValues(i, d, cd, mp);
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
