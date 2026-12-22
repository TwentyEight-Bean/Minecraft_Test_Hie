package com.hiefruit.client.gui;

import com.hiefruit.config.HieConfig;
import com.hiefruit.network.HieNetwork;
import com.hiefruit.network.OpenHieConfigGuiS2C;
import com.hiefruit.network.QuickHieActionC2S;
import com.hiefruit.network.UpdateHieConfigC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class HieConfigScreen extends Screen {
    private double dmgMult, cdMult;
    private int destructionLevel, shakePct;
    private boolean protectTile, showDmg;
    private final boolean canEdit;

    public HieConfigScreen(OpenHieConfigGuiS2C init) {
        super(Component.literal("Hie Hie no Mi — Control Panel"));
        this.dmgMult = init.dmgMult; this.cdMult = init.cdMult;
        this.destructionLevel = init.destructionLevel; this.protectTile = init.protectTile;
        this.shakePct = init.shakePct; this.showDmg = init.showDmg; this.canEdit = init.canEdit;
    }

    @Override
    protected void init() {
        int pw = 290, left = (this.width - pw) / 2, top = (this.height - 230) / 2;
        int sx = left + 14, sw = pw - 28;

        addRenderableWidget(new SimpleSlider(sx, top + 28, sw, 18, (dmgMult - 0.25) / 4.75, v -> {
            dmgMult = Math.round((0.25 + v * 4.75) * 20.0) / 20.0;
            return String.format("Sat Thuong: %.2fx", dmgMult);
        })).active = canEdit;

        addRenderableWidget(new SimpleSlider(sx, top + 50, sw, 18, (cdMult - 0.10) / 2.90, v -> {
            cdMult = Math.round((0.10 + v * 2.90) * 20.0) / 20.0;
            return String.format("Hoi Chieu: %.2fx", cdMult);
        })).active = canEdit;

        addRenderableWidget(new SimpleSlider(sx, top + 72, sw, 18, shakePct / 100.0, v -> {
            shakePct = (int) Math.round(v * 100.0);
            return "Rung Camera: " + shakePct + "%";
        })).active = canEdit;

        Button destBtn = Button.builder(Component.literal("Dong Bang Map: " + HieConfig.destructionLevelName(destructionLevel)), b -> {
            destructionLevel = (destructionLevel + 1) % 4;
            b.setMessage(Component.literal("Dong Bang Map: " + HieConfig.destructionLevelName(destructionLevel)));
        }).bounds(sx, top + 96, sw, 18).build();
        destBtn.active = canEdit;
        addRenderableWidget(destBtn);

        Button tileBtn = Button.builder(Component.literal("Bao Ve Ruong/TE: " + (protectTile ? "ON" : "OFF")), b -> {
            protectTile = !protectTile;
            b.setMessage(Component.literal("Bao Ve Ruong/TE: " + (protectTile ? "ON" : "OFF")));
        }).bounds(sx, top + 118, (sw - 6) / 2, 18).build();
        tileBtn.active = canEdit;
        addRenderableWidget(tileBtn);

        Button dmgBtn = Button.builder(Component.literal("So Dame 3D: " + (showDmg ? "ON" : "OFF")), b -> {
            showDmg = !showDmg;
            b.setMessage(Component.literal("So Dame 3D: " + (showDmg ? "ON" : "OFF")));
        }).bounds(sx + (sw - 6) / 2 + 6, top + 118, (sw - 6) / 2, 18).build();
        dmgBtn.active = canEdit;
        addRenderableWidget(dmgBtn);

        // Quick Test Buttons
        int qw = (sw - 6) / 2;
        addQuick(sx, top + 148, qw, "Nhan Hie + Saber", QuickHieActionC2S.ACT_GIVE_HIE);
        addQuick(sx + qw + 6, top + 148, qw, "Reset Hoi Chieu", QuickHieActionC2S.ACT_RESET_CD);
        addQuick(sx, top + 170, qw, "Lay Ice Saber", QuickHieActionC2S.ACT_GIVE_SABER);
        addQuick(sx + qw + 6, top + 170, qw, "Go Trai Ac Quy", QuickHieActionC2S.ACT_CLEAR);

        Button saveBtn = Button.builder(Component.literal("Luu & Ap Dung"), b -> {
            HieNetwork.sendToServer(new UpdateHieConfigC2S(dmgMult, cdMult, destructionLevel, protectTile, shakePct, showDmg));
            onClose();
        }).bounds(sx, top + 200, qw, 20).build();
        saveBtn.active = canEdit;
        addRenderableWidget(saveBtn);

        addRenderableWidget(Button.builder(Component.literal("Dong"), b -> onClose())
                .bounds(sx + qw + 6, top + 200, qw, 20).build());
    }

    private void addQuick(int x, int y, int w, String label, int act) {
        Button b = Button.builder(Component.literal(label), btn -> HieNetwork.sendToServer(new QuickHieActionC2S(act)))
                .bounds(x, y, w, 18).build();
        b.active = canEdit;
        addRenderableWidget(b);
    }

    @Override
    public void render(GuiGraphics gg, int mx, int my, float pt) {
        this.renderBackground(gg);
        int pw = 290, ph = 230, left = (this.width - pw) / 2, top = (this.height - ph) / 2;
        gg.fill(left, top, left + pw, top + ph, 0xE6081624);
        gg.fill(left, top, left + pw, top + 2, 0xFF5CE1FF);
        gg.drawCenteredString(this.font, "HIE HIE NO MI — CONTROL PANEL", this.width / 2, top + 10, 0xFFE8FCFF);
        super.render(gg, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private static class SimpleSlider extends AbstractSliderButton {
        private final java.util.function.DoubleFunction<String> formatter;
        public SimpleSlider(int x, int y, int w, int h, double init, java.util.function.DoubleFunction<String> fmt) {
            super(x, y, w, h, Component.empty(), Math.max(0, Math.min(1, init)));
            this.formatter = fmt;
            updateMessage();
        }
        @Override protected void updateMessage() { setMessage(Component.literal(formatter.apply(this.value))); }
        @Override protected void applyValue() { updateMessage(); }
    }
}
