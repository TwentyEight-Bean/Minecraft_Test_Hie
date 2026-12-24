package com.magufruit.client.gui;

import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguNetwork;
import com.magufruit.network.OpenConfigGuiS2C;
import com.magufruit.network.QuickFruitActionC2S;
import com.magufruit.network.UpdateMaguConfigC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MaguConfigScreen extends Screen {
    private float dmgMult, cdMult, heatMult, energyMult, destScale;
    private int destLevel, shakePct;
    private boolean protectTile, realFire, showDmg, hudLeft, efYieldM1;
    private final boolean canEdit;

    public MaguConfigScreen(OpenConfigGuiS2C init) {
        super(Component.literal("Yonko Devil Fruits v5.0 — Control Panel"));
        this.dmgMult = init.damageMultiplier; this.cdMult = init.cooldownMultiplier;
        this.heatMult = init.heatGainMultiplier; this.energyMult = init.energyCostMultiplier;
        this.destLevel = init.destructionLevel; this.destScale = init.destructionScale;
        this.protectTile = init.protectTileEntities; this.shakePct = init.cameraShakePercent;
        this.realFire = init.realFire; this.showDmg = init.showDamageNumbers;
        this.hudLeft = init.hudLeftSide; this.efYieldM1 = init.epicFightYieldM1;
        this.canEdit = init.canEdit;
    }

    @Override
    protected void init() {
        int pw = 340, ph = 256;
        int left = (this.width - pw) / 2, top = (this.height - ph) / 2;
        int lx = left + 12, hw = (pw - 30) / 2, rx = lx + hw + 6;

        addSlider(lx, top + 28, hw, (dmgMult - 0.25) / 4.75, v -> {
            dmgMult = (float) (Math.round((0.25 + v * 4.75) * 20.0) / 20.0);
            return String.format("Sat Thuong: %.2fx", dmgMult);
        });
        addSlider(lx, top + 49, hw, (cdMult - 0.10) / 2.90, v -> {
            cdMult = (float) (Math.round((0.10 + v * 2.90) * 20.0) / 20.0);
            return String.format("Hoi Chieu: %.2fx", cdMult);
        });
        addSlider(lx, top + 70, hw, energyMult / 2.50, v -> {
            energyMult = (float) (Math.round((v * 2.50) * 20.0) / 20.0);
            return String.format("Tieu Hao Mana: %.2fx", energyMult);
        });
        addSlider(lx, top + 91, hw, shakePct / 100.0, v -> {
            shakePct = (int) Math.round(v * 100.0);
            return "Rung Camera: " + shakePct + "%";
        });

        addToggle(rx, top + 28, hw, "Pha Map: " + MaguConfig.destructionLevelName(destLevel), b -> {
            destLevel = (destLevel + 1) % 4;
            b.setMessage(Component.literal("Pha Map: " + MaguConfig.destructionLevelName(destLevel)));
        });
        addToggle(rx, top + 49, hw, "Vi Tri Menu: " + (hudLeft ? "TRAI" : "PHAI"), b -> {
            hudLeft = !hudLeft;
            b.setMessage(Component.literal("Vi Tri Menu: " + (hudLeft ? "TRAI" : "PHAI")));
        });
        addToggle(rx, top + 70, hw, "Epic Fight M1: " + (efYieldM1 ? "NHUONG EF" : "TRAI M1"), b -> {
            efYieldM1 = !efYieldM1;
            b.setMessage(Component.literal("Epic Fight M1: " + (efYieldM1 ? "NHUONG EF" : "TRAI M1")));
        });
        addToggle(rx, top + 91, hw, "Bao Ve Ruong: " + (protectTile ? "ON" : "OFF"), b -> {
            protectTile = !protectTile;
            b.setMessage(Component.literal("Bao Ve Ruong: " + (protectTile ? "ON" : "OFF")));
        });

        addToggle(lx, top + 114, hw, "Lua That (Magu): " + (realFire ? "ON" : "OFF"), b -> {
            realFire = !realFire;
            b.setMessage(Component.literal("Lua That (Magu): " + (realFire ? "ON" : "OFF")));
        });
        addToggle(rx, top + 114, hw, "So Dame 3D: " + (showDmg ? "ON" : "OFF"), b -> {
            showDmg = !showDmg;
            b.setMessage(Component.literal("So Dame 3D: " + (showDmg ? "ON" : "OFF")));
        });

        int tw4 = (pw - 39) / 4;
        addQuick(lx, top + 146, tw4, "MAGU", QuickFruitActionC2S.ACT_GIVE_MAGU);
        addQuick(lx + tw4 + 5, top + 146, tw4, "GURA", QuickFruitActionC2S.ACT_GIVE_GURA);
        addQuick(lx + (tw4 + 5) * 2, top + 146, tw4, "HIE", QuickFruitActionC2S.ACT_GIVE_HIE);
        addQuick(lx + (tw4 + 5) * 3, top + 146, tw4, "PIKA", QuickFruitActionC2S.ACT_GIVE_PIKA);
        int tw3 = (pw - 36) / 3;

        addQuick(lx, top + 168, tw3, "100% No + MP", QuickFruitActionC2S.ACT_FULL_GAUGE_ENERGY);
        addQuick(lx + tw3 + 6, top + 168, tw3, "Reset CD", QuickFruitActionC2S.ACT_RESET_ALL_CD);
        addQuick(lx + (tw3 + 6) * 2, top + 168, tw3, "Go Trai", QuickFruitActionC2S.ACT_CLEAR_ALL);

        Button save = Button.builder(Component.literal("Luu & Ap Dung"), b -> {
            MaguNetwork.sendToServer(new UpdateMaguConfigC2S(
                    dmgMult, cdMult, heatMult, energyMult, destLevel, destScale,
                    protectTile, shakePct, realFire, showDmg, hudLeft, efYieldM1));
            onClose();
        }).bounds(lx, top + 224, hw, 20).build();
        save.active = canEdit;
        addRenderableWidget(save);

        addRenderableWidget(Button.builder(Component.literal("Dong"), b -> onClose())
                .bounds(rx, top + 224, hw, 20).build());
    }

    private void addSlider(int x, int y, int w, double init, java.util.function.DoubleFunction<String> fmt) {
        SimpleSlider s = new SimpleSlider(x, y, w, 18, init, fmt); s.active = canEdit; addRenderableWidget(s);
    }
    private void addToggle(int x, int y, int w, String label, Button.OnPress onPress) {
        Button b = Button.builder(Component.literal(label), onPress).bounds(x, y, w, 18).build(); b.active = canEdit; addRenderableWidget(b);
    }
    private void addQuick(int x, int y, int w, String label, int act) {
        Button b = Button.builder(Component.literal(label), btn -> MaguNetwork.sendToServer(new QuickFruitActionC2S(act))).bounds(x, y, w, 18).build();
        b.active = canEdit; addRenderableWidget(b);
    }

    @Override
    public void render(GuiGraphics gg, int mx, int my, float pt) {
        this.renderBackground(gg);
        int pw = 340, ph = 256, left = (this.width - pw) / 2, top = (this.height - ph) / 2;
        gg.fill(left, top, left + pw, top + ph, 0xE608111C);
        gg.fill(left, top, left + pw, top + 2, 0xFF56EEE6);
        gg.drawCenteredString(this.font, "YONKO DEVIL FRUITS v7.4 (MAGU · GURA · HIE · PIKA)", this.width / 2, top + 9, 0xFFF2FAFF);
        gg.drawCenteredString(this.font, "[TAB] Mo Menu Skill | [1-7 / Scroll] Chon | [R] Dung Chieu | [H] Vu Khi",
                this.width / 2, top + 198, 0xFF9AC5DC);
        super.render(gg, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }

    private static class SimpleSlider extends AbstractSliderButton {
        private final java.util.function.DoubleFunction<String> formatter;
        public SimpleSlider(int x, int y, int w, int h, double init, java.util.function.DoubleFunction<String> fmt) {
            super(x, y, w, h, Component.empty(), Math.max(0.0, Math.min(1.0, init)));
            this.formatter = fmt; updateMessage();
        }
        @Override protected void updateMessage() { setMessage(Component.literal(formatter.apply(this.value))); }
        @Override protected void applyValue() { updateMessage(); }
    }
}
