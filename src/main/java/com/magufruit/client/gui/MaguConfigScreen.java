package com.magufruit.client.gui;

import com.magufruit.MaguFruitMod;
import com.magufruit.config.MaguConfig;
import com.magufruit.config.SkillBalanceConfig;
import com.magufruit.network.MaguNetwork;
import com.magufruit.network.OpenConfigGuiS2C;
import com.magufruit.network.QuickFruitActionC2S;
import com.magufruit.network.UpdateMaguConfigC2S;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * YONKO DEVIL FRUITS v7.5 — CUSTOM DARK CONFIGURATION GUI ([K]):
 *  - 4 Tab ro rang: Fruits (chinh Dmg / CD / Mana tung skill) · Players · Combat · World.
 *  - Giao dien nen obsidian-den vien do/vang, icon trai & icon skill that, thanh cuon muot,
 *    hop thong tin chi tiet khi di chuot qua tung skill.
 */
public class MaguConfigScreen extends Screen {
    private static final int TAB_FRUITS  = 0;
    private static final int TAB_PLAYERS = 1;
    private static final int TAB_COMBAT  = 2;
    private static final int TAB_WORLD   = 3;

    private static final String[] TAB_LABELS = {"Fruits", "Players", "Combat", "World"};
    private static final String[] FRUIT_NAMES = {"Magu", "Gura", "Hie", "Pika"};
    private static final int[] FRUIT_ACCENTS = {0xFFE84A27, 0xFF4CC9F0, 0xFF5EEAD4, 0xFFFFD166};

    private static final ResourceLocation[] FRUIT_ITEM_TEX = {
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/item/magu_magu_no_mi.png"),
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/item/gura_gura_no_mi.png"),
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/item/hie_hie_no_mi.png"),
            new ResourceLocation(MaguFruitMod.MOD_ID, "textures/item/pika_pika_no_mi.png")
    };

    private static final String[] SKILL_ICON_NAMES = {
            // Magu (0..6)
            "magu_z_dai_funka", "magu_x_volcanic_eruption", "magu_c_inugami_guren",
            "magu_g_meigo", "magu_v_ryusei_kazan", "magu_r_punk_hazard", "magu_f_surge",
            // Gura (7..13)
            "gura_z_kaishin", "gura_x_resonance_rupture", "gura_c_spatial_clamp",
            "gura_g_heaven_splitter", "gura_v_twin_tsunamis", "gura_r_shima_yurashi", "gura_f_leap",
            // Hie (14..20)
            "hie_z_ice_partisan", "hie_x_pheasant_beak", "hie_c_ice_time_capsule",
            "hie_g_ice_glove", "hie_v_glacial_meteor", "hie_r_ice_age", "hie_f_glide",
            // Pika (21..28)
            "pika_z_laser_finger", "pika_x_light_kick", "pika_c_yata_no_kagami",
            "pika_g_solar_flash", "pika_v_yasakani", "pika_r_light_clones", "pika_f_step", "pika_b_tenrai"
    };

    private static ResourceLocation skillTex(int globalIdx) {
        int safe = Mth.clamp(globalIdx, 0, SKILL_ICON_NAMES.length - 1);
        return new ResourceLocation(MaguFruitMod.MOD_ID, "textures/gui/skills/" + SKILL_ICON_NAMES[safe] + ".png");
    }

    // Initial snapshot for Revert
    private final OpenConfigGuiS2C initialSnapshot;
    private final boolean canEdit;

    // Working Global Config values
    private float dmgMult, cdMult, heatMult, energyMult, destScale;
    private int destLevel, shakePct;
    private boolean protectTile, realFire, showDmg, hudLeft, efYieldM1;

    // Working Per-Skill values (29 skills)
    private final float[] editDmg = new float[SkillBalanceConfig.TOTAL_SKILLS];
    private final int[] editCdTicks = new int[SkillBalanceConfig.TOTAL_SKILLS];
    private final float[] editMana = new float[SkillBalanceConfig.TOTAL_SKILLS];

    // Online players snapshot
    private final List<OpenConfigGuiS2C.PlayerEntry> players = new ArrayList<>();
    private int selectedPlayerIdx = 0;

    // UI State
    private int activeTab = TAB_FRUITS;
    private int selectedFruit = 1; // 1=Magu, 2=Gura, 3=Hie, 4=Pika
    private int scrollOffset = 0;
    private int visibleRows = 4;
    private int hoveredSkillGlobalIdx = -1;

    // Active row EditBoxes (only for visible rows in Fruits tab)
    private final List<EditBox> dmgBoxes = new ArrayList<>();
    private final List<EditBox> cdBoxes = new ArrayList<>();
    private final List<EditBox> manaBoxes = new ArrayList<>();

    // Cached layout metrics
    private int pw, ph, left, top;
    private int listX, listY, listW, listH;
    private final int rowH = 26;

    public MaguConfigScreen(OpenConfigGuiS2C init) {
        super(Component.literal("Yonko Devil Fruits v7.5 — Configuration"));
        this.initialSnapshot = init;
        this.canEdit = init.canEdit;
        this.players.addAll(init.players);
        loadFromSnapshot(init);
    }

    private void loadFromSnapshot(OpenConfigGuiS2C s) {
        this.dmgMult = s.damageMultiplier;
        this.cdMult = s.cooldownMultiplier;
        this.heatMult = s.heatGainMultiplier;
        this.energyMult = s.energyCostMultiplier;
        this.destLevel = s.destructionLevel;
        this.destScale = s.destructionScale;
        this.protectTile = s.protectTileEntities;
        this.shakePct = s.cameraShakePercent;
        this.realFire = s.realFire;
        this.showDmg = s.showDamageNumbers;
        this.hudLeft = s.hudLeftSide;
        this.efYieldM1 = s.epicFightYieldM1;

        SkillBalanceConfig.deserialize(s.skillOverrides);
        for (int i = 0; i < SkillBalanceConfig.TOTAL_SKILLS; i++) {
            editDmg[i] = SkillBalanceConfig.getBaseDamageByIndex(i);
            editCdTicks[i] = SkillBalanceConfig.getCooldownTicksByIndex(i);
            editMana[i] = SkillBalanceConfig.getManaCostByIndex(i);
        }
    }

    private String serializeWorkingSkills() {
        StringBuilder sb = new StringBuilder(384);
        sb.append("v2|");
        for (int i = 0; i < SkillBalanceConfig.TOTAL_SKILLS; i++) {
            if (i > 0) sb.append(';');
            sb.append(editDmg[i]).append(',').append(editCdTicks[i]).append(',').append(Math.round(editMana[i]));
        }
        return sb.toString();
    }

    @Override
    protected void init() {
        this.clearWidgets();
        dmgBoxes.clear();
        cdBoxes.clear();
        manaBoxes.clear();

        pw = Math.min(440, this.width - 16);
        ph = Math.min(266, this.height - 16);
        left = (this.width - pw) / 2;
        top = (this.height - ph) / 2;

        // Top Tabs (4 tabs)
        int tabW = 78;
        int tabGap = 6;
        int totalTabW = TAB_LABELS.length * tabW + (TAB_LABELS.length - 1) * tabGap;
        int tabStartX = left + (pw - totalTabW) / 2;
        int tabY = top + 20;
        for (int t = 0; t < TAB_LABELS.length; t++) {
            final int tabIdx = t;
            int tx = tabStartX + t * (tabW + tabGap);
            int accent = (t == TAB_FRUITS) ? FRUIT_ACCENTS[selectedFruit - 1] : (t == TAB_PLAYERS ? 0xFFE5A93C : 0xFF56EEE6);
            addRenderableWidget(new DarkButton(tx, tabY, tabW, 18, TAB_LABELS[t], activeTab == t, accent, b -> {
                if (activeTab != tabIdx) {
                    activeTab = tabIdx;
                    scrollOffset = 0;
                    init();
                }
            }));
        }

        // Bottom Action Bar
        int botY = top + ph - 26;
        if (activeTab == TAB_FRUITS || activeTab == TAB_COMBAT || activeTab == TAB_WORLD) {
            DarkButton saveBtn = new DarkButton(left + 14, botY, 64, 18, "Save", false, 0xFF4ADE80, b -> {
                String ser = serializeWorkingSkills();
                SkillBalanceConfig.deserialize(ser);
                MaguNetwork.sendToServer(new UpdateMaguConfigC2S(
                        dmgMult, cdMult, heatMult, energyMult, destLevel, destScale,
                        protectTile, shakePct, realFire, showDmg, hudLeft, efYieldM1, ser));
                onClose();
            });
            saveBtn.active = canEdit;
            addRenderableWidget(saveBtn);

            DarkButton revBtn = new DarkButton(left + 84, botY, 64, 18, "Revert", false, 0xFF94A3B8, b -> {
                loadFromSnapshot(initialSnapshot);
                init();
            });
            revBtn.active = canEdit;
            addRenderableWidget(revBtn);

            if (activeTab == TAB_FRUITS) {
                DarkButton resetBtn = new DarkButton(left + 154, botY, 84, 18, "Reset " + FRUIT_NAMES[selectedFruit - 1], false, 0xFFF87171, b -> {
                    int off = SkillBalanceConfig.getFruitOffset(selectedFruit);
                    int cnt = SkillBalanceConfig.getFruitSkillCount(selectedFruit);
                    for (int k = off; k < off + cnt; k++) {
                        editDmg[k] = SkillBalanceConfig.DEFAULT_BASE_DMG[k];
                        editCdTicks[k] = SkillBalanceConfig.DEFAULT_CD_TICKS[k];
                        editMana[k] = SkillBalanceConfig.DEFAULT_MANA_COST[k];
                    }
                    init();
                });
                resetBtn.active = canEdit;
                addRenderableWidget(resetBtn);
            }
        }

        addRenderableWidget(new DarkButton(left + pw - 74, botY, 60, 18, "Close", false, 0xFFCBD5E1, b -> onClose()));

        // Tab-specific widgets
        if (activeTab == TAB_FRUITS) {
            initFruitsTab();
        } else if (activeTab == TAB_PLAYERS) {
            initPlayersTab();
        } else if (activeTab == TAB_COMBAT) {
            initCombatTab();
        } else if (activeTab == TAB_WORLD) {
            initWorldTab();
        }
    }

    private void initFruitsTab() {
        // Left 2x2 Fruit Icon Grid
        int gridX = left + 14;
        int gridY = top + 50;
        for (int f = 0; f < 4; f++) {
            final int fruitId = f + 1;
            int fx = gridX + (f % 2) * 32;
            int fy = gridY + (f / 2) * 32;
            addRenderableWidget(new FruitIconButton(fx, fy, 28, 28, FRUIT_ITEM_TEX[f], selectedFruit == fruitId, FRUIT_ACCENTS[f], b -> {
                if (selectedFruit != fruitId) {
                    selectedFruit = fruitId;
                    scrollOffset = 0;
                    init();
                }
            }));
        }

        // Right Ability Table bounds
        listX = left + 86;
        listY = top + 60;
        listW = pw - 106;
        int availH = (top + ph - 32) - listY;
        visibleRows = Math.max(4, Math.min(7, availH / rowH));
        listH = visibleRows * rowH;

        int off = SkillBalanceConfig.getFruitOffset(selectedFruit);
        int cnt = SkillBalanceConfig.getFruitSkillCount(selectedFruit);
        int maxScroll = Math.max(0, cnt - visibleRows);
        scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);

        int manaColX = listX + listW - 44;
        int cdColX   = manaColX - 66;
        int dmgColX  = cdColX - 44;

        for (int r = 0; r < visibleRows; r++) {
            int slotIdx = scrollOffset + r;
            if (slotIdx >= cnt) break;
            final int gIdx = off + slotIdx;
            int ry = listY + r * rowH + 4;

            // Flat Base Damage EditBox (e.g. 22, 18, 32)
            float dv = editDmg[gIdx];
            String dStr = (Math.abs(dv - Math.round(dv)) < 0.05F)
                    ? String.valueOf(Math.round(dv))
                    : String.format(Locale.ROOT, "%.1f", dv);
            EditBox dBox = createNumBox(dmgColX, ry, 36, 16, dStr);
            dBox.setResponder(s -> {
                try {
                    float v = Float.parseFloat(s.trim().replace(',', '.'));
                    if (Float.isFinite(v)) editDmg[gIdx] = Math.round(Mth.clamp(v, 0.0F, 500.0F) * 10.0F) / 10.0F;
                } catch (NumberFormatException ignored) {}
            });
            dmgBoxes.add(dBox);
            addRenderableWidget(dBox);

            // Cooldown (seconds) EditBox
            float cdSec = editCdTicks[gIdx] / 20.0F;
            String cdStr = (Math.abs(cdSec - Math.round(cdSec)) < 0.01F)
                    ? String.valueOf(Math.round(cdSec))
                    : String.format(Locale.ROOT, "%.1f", cdSec);
            EditBox cBox = createNumBox(cdColX, ry, 34, 16, cdStr);
            cBox.setResponder(s -> {
                try {
                    float sec = Float.parseFloat(s.trim().replace(',', '.'));
                    if (Float.isFinite(sec)) editCdTicks[gIdx] = Mth.clamp(Math.round(sec * 20.0F), 5, 6000);
                } catch (NumberFormatException ignored) {}
            });
            cdBoxes.add(cBox);
            addRenderableWidget(cBox);

            // Mana EditBox
            EditBox mBox = createNumBox(manaColX, ry, 36, 16, String.valueOf(Math.round(editMana[gIdx])));
            mBox.setResponder(s -> {
                try {
                    float mp = Float.parseFloat(s.trim().replace(',', '.'));
                    if (Float.isFinite(mp)) editMana[gIdx] = Math.round(Mth.clamp(mp, 0.0F, 1000.0F));
                } catch (NumberFormatException ignored) {}
            });
            manaBoxes.add(mBox);
            addRenderableWidget(mBox);
        }
    }

    private EditBox createNumBox(int x, int y, int w, int h, String initVal) {
        EditBox box = new EditBox(this.font, x, y, w, h, Component.empty());
        box.setValue(initVal);
        box.setMaxLength(6);
        box.setEditable(canEdit);
        box.setTextColor(canEdit ? 0xFFF2FAFF : 0xFF94A3B8);
        return box;
    }

    private void initPlayersTab() {
        int px = left + 14;
        int py = top + 52;
        if (selectedPlayerIdx >= players.size()) selectedPlayerIdx = 0;

        // Left online players list
        int maxShown = Math.min(players.size(), 7);
        for (int i = 0; i < maxShown; i++) {
            final int pIdx = i;
            OpenConfigGuiS2C.PlayerEntry pe = players.get(i);
            addRenderableWidget(new DarkButton(px, py + i * 24, 110, 20, pe.name, selectedPlayerIdx == i, 0xFFE5A93C, b -> {
                selectedPlayerIdx = pIdx;
                init();
            }));
        }

        if (players.isEmpty()) return;
        OpenConfigGuiS2C.PlayerEntry cur = players.get(selectedPlayerIdx);
        String targetName = cur.name;

        int rx = left + 138;
        int ry = top + 102;

        // Fruit selector icon row: None (Clear) + 4 Fruits
        DarkButton clearBtn = new DarkButton(rx, ry, 28, 28, "X", cur.fruitId == 0, 0xFFF87171, b -> {
            MaguNetwork.sendToServer(new QuickFruitActionC2S(QuickFruitActionC2S.ACT_CLEAR_ALL, targetName, 0));
            players.set(selectedPlayerIdx, new OpenConfigGuiS2C.PlayerEntry(cur.name, 0, cur.energy));
            init();
        });
        clearBtn.active = canEdit;
        addRenderableWidget(clearBtn);

        int[] giveActs = {QuickFruitActionC2S.ACT_GIVE_MAGU, QuickFruitActionC2S.ACT_GIVE_GURA, QuickFruitActionC2S.ACT_GIVE_HIE, QuickFruitActionC2S.ACT_GIVE_PIKA};
        for (int f = 0; f < 4; f++) {
            final int fid = f + 1;
            final int act = giveActs[f];
            FruitIconButton fb = new FruitIconButton(rx + 34 + f * 34, ry, 28, 28, FRUIT_ITEM_TEX[f], cur.fruitId == fid, FRUIT_ACCENTS[f], b -> {
                MaguNetwork.sendToServer(new QuickFruitActionC2S(act, targetName, 0));
                players.set(selectedPlayerIdx, new OpenConfigGuiS2C.PlayerEntry(cur.name, fid, 1000));
                init();
            });
            fb.active = canEdit;
            addRenderableWidget(fb);
        }

        // Quick Actions row
        int ay = top + 150;
        DarkButton fullBtn = new DarkButton(rx, ay, 96, 20, "100% No + MP", false, 0xFF38BDF8, b -> {
            MaguNetwork.sendToServer(new QuickFruitActionC2S(QuickFruitActionC2S.ACT_FULL_GAUGE_ENERGY, targetName, 0));
            players.set(selectedPlayerIdx, new OpenConfigGuiS2C.PlayerEntry(cur.name, cur.fruitId, 1000));
            init();
        });
        fullBtn.active = canEdit;
        addRenderableWidget(fullBtn);

        DarkButton resetCdBtn = new DarkButton(rx + 102, ay, 84, 20, "Reset CD", false, 0xFF4ADE80, b ->
                MaguNetwork.sendToServer(new QuickFruitActionC2S(QuickFruitActionC2S.ACT_RESET_ALL_CD, targetName, 0)));
        resetCdBtn.active = canEdit;
        addRenderableWidget(resetCdBtn);

        // Energy / Mana presets row (0, 250, 500, 750, 1000)
        int ey = top + 194;
        int[] energySteps = {0, 250, 500, 750, 1000};
        for (int i = 0; i < energySteps.length; i++) {
            final int val = energySteps[i];
            boolean sel = Math.abs(cur.energy - val) <= 125;
            DarkButton eb = new DarkButton(rx + i * 42, ey, 38, 18, String.valueOf(val), sel, 0xFFFFD166, b -> {
                MaguNetwork.sendToServer(new QuickFruitActionC2S(QuickFruitActionC2S.ACT_SET_ENERGY, targetName, val));
                players.set(selectedPlayerIdx, new OpenConfigGuiS2C.PlayerEntry(cur.name, cur.fruitId, val));
                init();
            });
            eb.active = canEdit;
            addRenderableWidget(eb);
        }
    }

    private void initCombatTab() {
        int lx = left + 18;
        int colW = (pw - 48) / 2;
        int rx = lx + colW + 12;
        int y0 = top + 58;

        addDarkSlider(lx, y0, colW, (dmgMult - 0.25) / 4.75, 0xFFE84A27, v -> {
            dmgMult = (float) (Math.round((0.25 + v * 4.75) * 20.0) / 20.0);
            return String.format(Locale.ROOT, "Sat Thuong Tong: %.2fx", dmgMult);
        });
        addDarkSlider(lx, y0 + 28, colW, (cdMult - 0.10) / 2.90, 0xFF4CC9F0, v -> {
            cdMult = (float) (Math.round((0.10 + v * 2.90) * 20.0) / 20.0);
            return String.format(Locale.ROOT, "Hoi Chieu Tong: %.2fx", cdMult);
        });
        addDarkSlider(lx, y0 + 56, colW, (heatMult - 0.50) / 3.50, 0xFFFFD166, v -> {
            heatMult = (float) (Math.round((0.50 + v * 3.50) * 20.0) / 20.0);
            return String.format(Locale.ROOT, "Toc Do Tich No: %.2fx", heatMult);
        });
        addDarkSlider(lx, y0 + 84, colW, energyMult / 2.50, 0xFF38BDF8, v -> {
            energyMult = (float) (Math.round((v * 2.50) * 20.0) / 20.0);
            return String.format(Locale.ROOT, "Tieu Hao Mana Tong: %.2fx", energyMult);
        });

        addDarkSlider(rx, y0, colW, shakePct / 100.0, 0xFFA78BFA, v -> {
            shakePct = (int) Math.round(v * 100.0);
            return "Rung Camera: " + shakePct + "%";
        });

        DarkButton hudBtn = new DarkButton(rx, y0 + 28, colW, 20, "Vi Tri Menu: " + (hudLeft ? "TRAI" : "PHAI"), false, 0xFF56EEE6, b -> {
            hudLeft = !hudLeft;
            b.setMessage(Component.literal("Vi Tri Menu: " + (hudLeft ? "TRAI" : "PHAI")));
        });
        hudBtn.active = canEdit;
        addRenderableWidget(hudBtn);

        DarkButton efBtn = new DarkButton(rx, y0 + 56, colW, 20, "Epic Fight M1: " + (efYieldM1 ? "NHUONG EF" : "TRAI M1"), efYieldM1, 0xFFE5A93C, b -> {
            efYieldM1 = !efYieldM1;
            init();
        });
        efBtn.active = canEdit;
        addRenderableWidget(efBtn);

        DarkButton dmgNumBtn = new DarkButton(rx, y0 + 84, colW, 20, "So Dame 3D: " + (showDmg ? "ON" : "OFF"), showDmg, showDmg ? 0xFF4ADE80 : 0xFFF87171, b -> {
            showDmg = !showDmg;
            init();
        });
        dmgNumBtn.active = canEdit;
        addRenderableWidget(dmgNumBtn);
    }

    private void initWorldTab() {
        int lx = left + 18;
        int colW = (pw - 48) / 2;
        int rx = lx + colW + 12;
        int y0 = top + 64;

        DarkButton destBtn = new DarkButton(lx, y0, colW, 22, "Pha Dia Hinh: " + MaguConfig.destructionLevelName(destLevel), destLevel > 0, destLevel > 0 ? 0xFFE84A27 : 0xFF94A3B8, b -> {
            destLevel = (destLevel + 1) % 4;
            init();
        });
        destBtn.active = canEdit;
        addRenderableWidget(destBtn);

        addDarkSlider(rx, y0 + 1, colW, (destScale - 0.25) / 1.75, 0xFFE84A27, v -> {
            destScale = (float) (Math.round((0.25 + v * 1.75) * 20.0) / 20.0);
            return String.format(Locale.ROOT, "Pham Vi Pha Huy: %.2fx", destScale);
        });

        DarkButton protBtn = new DarkButton(lx, y0 + 36, colW, 22, "Bao Ve Ruong: " + (protectTile ? "ON" : "OFF"), protectTile, protectTile ? 0xFF4ADE80 : 0xFFF87171, b -> {
            protectTile = !protectTile;
            init();
        });
        protBtn.active = canEdit;
        addRenderableWidget(protBtn);

        DarkButton fireBtn = new DarkButton(rx, y0 + 36, colW, 22, "Lua That (Magu): " + (realFire ? "ON" : "OFF"), realFire, realFire ? 0xFFF97316 : 0xFF94A3B8, b -> {
            realFire = !realFire;
            init();
        });
        fireBtn.active = canEdit;
        addRenderableWidget(fireBtn);
    }

    private void addDarkSlider(int x, int y, int w, double init, int accent, java.util.function.DoubleFunction<String> fmt) {
        DarkSlider s = new DarkSlider(x, y, w, 20, init, accent, fmt);
        s.active = canEdit;
        addRenderableWidget(s);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (activeTab == TAB_FRUITS && mx >= listX && mx <= listX + listW + 8 && my >= listY && my <= listY + listH) {
            int cnt = SkillBalanceConfig.getFruitSkillCount(selectedFruit);
            int maxScroll = Math.max(0, cnt - visibleRows);
            int next = Mth.clamp(scrollOffset + (delta > 0 ? -1 : 1), 0, maxScroll);
            if (next != scrollOffset) {
                scrollOffset = next;
                init();
                return true;
            }
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public void render(GuiGraphics gg, int mx, int my, float pt) {
        this.renderBackground(gg);

        int accent = (activeTab == TAB_FRUITS) ? FRUIT_ACCENTS[selectedFruit - 1]
                : (activeTab == TAB_PLAYERS ? 0xFFE5A93C : 0xFF56EEE6);

        // 1) Outer Dark Obsidian Frame + Metallic Double Border + Corner Studs
        gg.fill(left - 3, top - 3, left + pw + 3, top + ph + 3, 0xFF0A080E);
        gg.fill(left - 2, top - 2, left + pw + 2, top + ph + 2, 0xFF3A3244);
        gg.fill(left, top, left + pw, top + ph, 0xF5131018);
        // Subtle inner corner gems
        gg.fill(left - 2, top - 2, left + 3, top + 3, accent);
        gg.fill(left + pw - 3, top - 2, left + pw + 2, top + 3, accent);
        gg.fill(left - 2, top + ph - 3, left + 3, top + ph + 2, accent);
        gg.fill(left + pw - 3, top + ph - 3, left + pw + 2, top + ph + 2, accent);

        // Header Bar
        gg.blit(FRUIT_ITEM_TEX[selectedFruit - 1], left + 10, top + 4, 12, 12, 0, 0, 32, 32, 32, 32);
        gg.drawString(this.font, "Configuration  ·  Yonko Devil Fruits v7.5", left + 26, top + 6, 0xFFD8D0E4, true);

        // Decorative divider line under Tabs with center diamond
        int divY = top + 42;
        gg.fill(left + 12, divY, left + pw - 12, divY + 1, 0xFF352C40);
        gg.fill(left + pw / 2 - 2, divY - 2, left + pw / 2 + 2, divY + 2, accent);

        if (activeTab == TAB_FRUITS) {
            renderFruitsTabDecor(gg, mx, my, accent);
        } else if (activeTab == TAB_PLAYERS) {
            renderPlayersTabDecor(gg);
        } else if (activeTab == TAB_COMBAT) {
            gg.drawString(this.font, "Global Combat Multipliers & HUD Preferences", left + 18, top + 47, 0xFF94A3B8, false);
            gg.drawCenteredString(this.font, "[TAB] Mo Menu Skill  |  [1-8 / Scroll] Chon  |  [R] Dung Chieu  |  [H] Vu Khi  |  [B] Tenrai",
                    left + pw / 2, top + ph - 46, 0xFF8AA8C0);
        } else if (activeTab == TAB_WORLD) {
            gg.drawString(this.font, "Terrain Destruction & World Safety Controls", left + 18, top + 49, 0xFF94A3B8, false);
        }

        super.render(gg, mx, my, pt);
    }

    private void renderFruitsTabDecor(GuiGraphics gg, int mx, int my, int accent) {
        // Selected Fruit name below 2x2 grid
        gg.drawCenteredString(this.font, FRUIT_NAMES[selectedFruit - 1], left + 44, top + 118, accent);

        // Table Column Headers
        int manaColX = listX + listW - 44;
        int cdColX   = manaColX - 66;
        int dmgColX  = cdColX - 44;

        gg.drawString(this.font, "Ability", listX + 4, top + 48, 0xFFB8B0C8, true);
        gg.drawString(this.font, "Damage", dmgColX, top + 48, 0xFFE2D8F0, true);
        gg.drawString(this.font, "CD (s)", cdColX, top + 48, 0xFFE2D8F0, true);
        gg.drawString(this.font, "Mana", manaColX + 4, top + 48, 0xFFE2D8F0, true);
        gg.fill(listX, listY - 2, listX + listW, listY - 1, 0xFF2D2638);

        int off = SkillBalanceConfig.getFruitOffset(selectedFruit);
        int cnt = SkillBalanceConfig.getFruitSkillCount(selectedFruit);
        hoveredSkillGlobalIdx = -1;

        for (int r = 0; r < visibleRows; r++) {
            int slotIdx = scrollOffset + r;
            if (slotIdx >= cnt) break;
            int gIdx = off + slotIdx;
            int ry = listY + r * rowH;

            boolean hovered = mx >= listX && mx <= listX + listW && my >= ry && my < ry + rowH;
            if (hovered) hoveredSkillGlobalIdx = gIdx;

            int rowBg = hovered ? 0xFF221B2B : (r % 2 == 0 ? 0xFF191520 : 0xFF15121B);
            gg.fill(listX, ry, listX + listW, ry + rowH - 2, rowBg);
            if (hovered) {
                gg.fill(listX, ry, listX + 2, ry + rowH - 2, accent);
            }

            // Skill Icon (18x18 inside 20x20 border)
            gg.fill(listX + 4, ry + 2, listX + 24, ry + 22, 0xFF3A3148);
            gg.fill(listX + 5, ry + 3, listX + 23, ry + 21, 0xFF0C0A10);
            RenderSystem.enableBlend();
            gg.blit(skillTex(gIdx), listX + 5, ry + 3, 18, 18, 0, 0, 64, 64, 64, 64);

            // Skill Name (truncate cleanly so it never overlaps EditBoxes)
            String label = "Ab" + (slotIdx + 1) + " · " + SkillBalanceConfig.SKILL_NAMES[gIdx];
            int maxLabelW = (dmgColX - 6) - (listX + 28);
            if (this.font.width(label) > maxLabelW) {
                label = this.font.plainSubstrByWidth(label, Math.max(20, maxLabelW - 8)) + "..";
            }
            gg.drawString(this.font, label, listX + 28, ry + 8, hovered ? 0xFFFFFFFF : 0xFFEAE4F4, true);

            // Live ticks readout beside CD EditBox (just like 800t in reference!)
            String tickStr = editCdTicks[gIdx] + "t";
            gg.drawString(this.font, tickStr, cdColX + 37, ry + 8, 0xFF8C849E, false);
        }

        // Scrollbar on right edge of list
        if (cnt > visibleRows) {
            int sbX = listX + listW + 4;
            gg.fill(sbX, listY, sbX + 3, listY + listH - 2, 0xFF251F30);
            int maxSc = cnt - visibleRows;
            int thumbH = Math.max(18, (listH - 2) * visibleRows / cnt);
            int thumbY = listY + Math.round((listH - 2 - thumbH) * (scrollOffset / (float) maxSc));
            gg.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, accent);
        }

        // Compact Hover Info Box tucked neatly in the BOTTOM-LEFT corner (frees full height for Ability Table!)
        int boxX = left + 10;
        int boxY = top + 132;
        int boxW = 72;
        int boxH = Math.max(46, (top + ph - 32) - boxY);
        gg.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xFF1A1522);
        gg.fill(boxX, boxY, boxX + 2, boxY + boxH, accent);

        gg.pose().pushPose();
        gg.pose().translate(boxX + 4.0F, boxY + 4.0F, 0.0F);
        gg.pose().scale(0.68F, 0.68F, 1.0F);
        int wrapW = Math.round((boxW - 8) / 0.68F);
        if (hoveredSkillGlobalIdx >= 0) {
            int g = hoveredSkillGlobalIdx;
            String title = SkillBalanceConfig.SKILL_KEYS[g] + " " + SkillBalanceConfig.SKILL_NAMES[g];
            String stats = String.format(Locale.ROOT, "Dmg:%.0f CD:%.1fs MP:%d",
                    editDmg[g], editCdTicks[g] / 20.0F, Math.round(editMana[g]));
            gg.drawString(this.font, this.font.plainSubstrByWidth(title, wrapW), 0, 0, accent, true);
            gg.drawString(this.font, this.font.plainSubstrByWidth(stats, wrapW), 0, 11, 0xFFFFFFFF, false);
            var lines = this.font.split(Component.literal(SkillBalanceConfig.SKILL_DESCS[g]), wrapW);
            int maxL = Math.min(lines.size(), Math.max(2, (int) ((boxH - 22) / 7.2F)));
            for (int li = 0; li < maxL; li++) {
                gg.drawString(this.font, lines.get(li), 0, 23 + li * 10, 0xFFD0C8DF, false);
            }
        } else {
            var hint = this.font.split(Component.literal("Di chuot len tung ky nang de xem chi tiet. CD tinh bang giay (s). Cuon chuot de xem them."), wrapW);
            int maxL = Math.min(hint.size(), Math.max(3, (int) ((boxH - 8) / 7.2F)));
            for (int li = 0; li < maxL; li++) {
                gg.drawString(this.font, hint.get(li), 0, li * 10, 0xFFA49BB8, false);
            }
        }
        gg.pose().popPose();
    }

    private void renderPlayersTabDecor(GuiGraphics gg) {
        if (players.isEmpty()) {
            gg.drawCenteredString(this.font, "Khong tim thay nguoi choi online.", left + pw / 2, top + 110, 0xFF94A3B8);
            return;
        }
        OpenConfigGuiS2C.PlayerEntry cur = players.get(Mth.clamp(selectedPlayerIdx, 0, players.size() - 1));
        int rx = left + 138;
        int ry = top + 52;

        // Player Avatar Box + Name + Current Fruit
        int avatarCol = cur.fruitId > 0 ? FRUIT_ACCENTS[cur.fruitId - 1] : 0xFF64748B;
        gg.fill(rx, ry, rx + 30, ry + 30, 0xFF2C2538);
        gg.fill(rx + 1, ry + 1, rx + 29, ry + 29, 0xFF1D1827);
        String initial = cur.name.isEmpty() ? "?" : cur.name.substring(0, 1).toUpperCase(Locale.ROOT);
        gg.drawCenteredString(this.font, initial, rx + 15, ry + 11, avatarCol);

        gg.drawString(this.font, cur.name, rx + 38, ry + 4, 0xFFFFFFFF, true);
        String fLabel = cur.fruitId > 0 ? ("Trai: " + FRUIT_NAMES[cur.fruitId - 1] + " no Mi") : "Chua co Trai Ac Quy";
        gg.drawString(this.font, fLabel, rx + 38, ry + 16, avatarCol, false);

        gg.drawString(this.font, "Fruit (Chon nhanh)", rx, top + 89, 0xFFD4CCE2, true);
        gg.fill(rx, top + 99, left + pw - 16, top + 100, 0xFF2D2638);

        gg.drawString(this.font, "Quick Actions", rx, top + 137, 0xFFD4CCE2, true);
        gg.fill(rx, top + 147, left + pw - 16, top + 148, 0xFF2D2638);

        gg.drawString(this.font, "Energy / Mana (" + cur.energy + " / 1000)", rx, top + 181, 0xFFD4CCE2, true);
        gg.fill(rx, top + 191, left + pw - 16, top + 192, 0xFF2D2638);

        gg.drawString(this.font, "Online players only", rx, top + ph - 21, 0xFF8A809C, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // =========================================================================
    // CUSTOM STYLED DARK UI WIDGETS (ZERO VANILLA GREY BUTTONS!)
    // =========================================================================
    private static class DarkButton extends Button {
        private final boolean selected;
        private final int accent;

        public DarkButton(int x, int y, int w, int h, String label, boolean selected, int accent, OnPress onPress) {
            super(x, y, w, h, Component.literal(label), onPress, DEFAULT_NARRATION);
            this.selected = selected;
            this.accent = accent;
        }

        @Override
        public void renderWidget(GuiGraphics gg, int mx, int my, float pt) {
            int bg = !this.active ? 0xFF14111A : (selected ? 0xFF281F33 : (this.isHoveredOrFocused() ? 0xFF241D2E : 0xFF1B1724));
            int border = !this.active ? 0xFF2A2434 : (selected ? accent : (this.isHoveredOrFocused() ? 0xFF6B5F80 : 0xFF3A3147));
            gg.fill(getX(), getY(), getX() + width, getY() + height, border);
            gg.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, bg);
            if (selected) {
                gg.fill(getX() + 1, getY() + height - 2, getX() + width - 1, getY() + height - 1, accent);
            }
            int txtCol = !this.active ? 0xFF646072 : (selected ? 0xFFFFFFFF : 0xFFE2DAEE);
            gg.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font, getMessage(),
                    getX() + width / 2, getY() + (height - 8) / 2, txtCol);
        }
    }

    private static class FruitIconButton extends Button {
        private final ResourceLocation tex;
        private final boolean selected;
        private final int accent;

        public FruitIconButton(int x, int y, int w, int h, ResourceLocation tex, boolean selected, int accent, OnPress onPress) {
            super(x, y, w, h, Component.empty(), onPress, DEFAULT_NARRATION);
            this.tex = tex;
            this.selected = selected;
            this.accent = accent;
        }

        @Override
        public void renderWidget(GuiGraphics gg, int mx, int my, float pt) {
            int border = selected ? accent : (this.isHoveredOrFocused() ? 0xFF7B6F90 : 0xFF3A3147);
            int bg = selected ? 0xFF2A1F30 : 0xFF16121D;
            gg.fill(getX(), getY(), getX() + width, getY() + height, border);
            gg.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, bg);
            RenderSystem.enableBlend();
            gg.blit(tex, getX() + 3, getY() + 3, width - 6, height - 6, 0, 0, 32, 32, 32, 32);
        }
    }

    private static class DarkSlider extends AbstractSliderButton {
        private final int accent;
        private final java.util.function.DoubleFunction<String> formatter;

        public DarkSlider(int x, int y, int w, int h, double init, int accent, java.util.function.DoubleFunction<String> fmt) {
            super(x, y, w, h, Component.empty(), Mth.clamp(init, 0.0, 1.0));
            this.accent = accent;
            this.formatter = fmt;
            updateMessage();
        }

        @Override protected void updateMessage() { setMessage(Component.literal(formatter.apply(this.value))); }
        @Override protected void applyValue() { updateMessage(); }

        @Override
        public void renderWidget(GuiGraphics gg, int mx, int my, float pt) {
            int border = this.isHoveredOrFocused() ? accent : 0xFF3A3147;
            gg.fill(getX(), getY(), getX() + width, getY() + height, border);
            gg.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, 0xFF16121E);
            int fillW = Math.round((width - 2) * (float) this.value);
            if (fillW > 0) {
                int fillCol = (0x55 << 24) | (accent & 0x00FFFFFF);
                gg.fill(getX() + 1, getY() + 1, getX() + 1 + fillW, getY() + height - 1, fillCol);
                gg.fill(getX() + fillW - 1, getY() + 1, getX() + fillW + 2, getY() + height - 1, accent);
            }
            gg.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font, getMessage(),
                    getX() + width / 2, getY() + (height - 8) / 2, this.active ? 0xFFF2FAFF : 0xFF706C7E);
        }
    }
}
