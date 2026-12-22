package com.hiefruit.capability;

import net.minecraft.nbt.CompoundTag;

public class HieData implements IHieData {
    private boolean hasFruit = false;
    private int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdReflex, reflexFlashTicks;
    private int m1Combo, m1ResetTicks, m1AnimTicks;
    private boolean chargingZ;
    private int zChargeTicks, partisanVolleyLeft, partisanVolleyTimer;
    private int pheasantTicks;
    private int glovePhase, gloveTicks;
    private int iceAgePhase, iceAgeTicks;
    private double iceAgeX, iceAgeY, iceAgeZ;
    private boolean glideActive;
    private int glideTicks, fallImmuneTicks;

    @Override public boolean hasFruit() { return hasFruit; }
    @Override public void setHasFruit(boolean v) { this.hasFruit = v; }
    @Override public int getCdM1() { return cdM1; }
    @Override public void setCdM1(int t) { this.cdM1 = Math.max(0, t); }
    @Override public int getCdZ() { return cdZ; }
    @Override public void setCdZ(int t) { this.cdZ = Math.max(0, t); }
    @Override public int getCdX() { return cdX; }
    @Override public void setCdX(int t) { this.cdX = Math.max(0, t); }
    @Override public int getCdC() { return cdC; }
    @Override public void setCdC(int t) { this.cdC = Math.max(0, t); }
    @Override public int getCdG() { return cdG; }
    @Override public void setCdG(int t) { this.cdG = Math.max(0, t); }
    @Override public int getCdV() { return cdV; }
    @Override public void setCdV(int t) { this.cdV = Math.max(0, t); }
    @Override public int getCdR() { return cdR; }
    @Override public void setCdR(int t) { this.cdR = Math.max(0, t); }
    @Override public int getCdF() { return cdF; }
    @Override public void setCdF(int t) { this.cdF = Math.max(0, t); }
    @Override public int getCdReflex() { return cdReflex; }
    @Override public void setCdReflex(int t) { this.cdReflex = Math.max(0, t); }
    @Override public int getReflexFlashTicks() { return reflexFlashTicks; }
    @Override public void setReflexFlashTicks(int t) { this.reflexFlashTicks = Math.max(0, t); }

    @Override public int getM1Combo() { return m1Combo; }
    @Override public void setM1Combo(int c) { this.m1Combo = c; }
    @Override public int getM1ResetTicks() { return m1ResetTicks; }
    @Override public void setM1ResetTicks(int t) { this.m1ResetTicks = Math.max(0, t); }
    @Override public int getM1AnimTicks() { return m1AnimTicks; }
    @Override public void setM1AnimTicks(int t) { this.m1AnimTicks = Math.max(0, t); }

    @Override public boolean isChargingZ() { return chargingZ; }
    @Override public void setChargingZ(boolean v) { this.chargingZ = v; }
    @Override public int getZChargeTicks() { return zChargeTicks; }
    @Override public void setZChargeTicks(int t) { this.zChargeTicks = Math.max(0, t); }
    @Override public int getPartisanVolleyLeft() { return partisanVolleyLeft; }
    @Override public void setPartisanVolleyLeft(int n) { this.partisanVolleyLeft = Math.max(0, n); }
    @Override public int getPartisanVolleyTimer() { return partisanVolleyTimer; }
    @Override public void setPartisanVolleyTimer(int t) { this.partisanVolleyTimer = Math.max(0, t); }

    @Override public int getPheasantTicks() { return pheasantTicks; }
    @Override public void setPheasantTicks(int t) { this.pheasantTicks = Math.max(0, t); }

    @Override public int getGlovePhase() { return glovePhase; }
    @Override public void setGlovePhase(int p) { this.glovePhase = p; }
    @Override public int getGloveTicks() { return gloveTicks; }
    @Override public void setGloveTicks(int t) { this.gloveTicks = Math.max(0, t); }

    @Override public int getIceAgePhase() { return iceAgePhase; }
    @Override public void setIceAgePhase(int p) { this.iceAgePhase = p; }
    @Override public int getIceAgeTicks() { return iceAgeTicks; }
    @Override public void setIceAgeTicks(int t) { this.iceAgeTicks = Math.max(0, t); }
    @Override public double getIceAgeX() { return iceAgeX; }
    @Override public double getIceAgeY() { return iceAgeY; }
    @Override public double getIceAgeZ() { return iceAgeZ; }
    @Override public void setIceAgeCenter(double x, double y, double z) { this.iceAgeX = x; this.iceAgeY = y; this.iceAgeZ = z; }

    @Override public boolean isGlideActive() { return glideActive; }
    @Override public void setGlideActive(boolean v) { this.glideActive = v; }
    @Override public int getGlideTicks() { return glideTicks; }
    @Override public void setGlideTicks(int t) { this.glideTicks = Math.max(0, t); }
    @Override public int getFallImmuneTicks() { return fallImmuneTicks; }
    @Override public void setFallImmuneTicks(int t) { this.fallImmuneTicks = Math.max(0, t); }

    @Override
    public void resetAllCooldowns() {
        cdM1 = 0; cdZ = 0; cdX = 0; cdC = 0; cdG = 0; cdV = 0; cdR = 0; cdF = 0; cdReflex = 0;
    }

    @Override
    public void resetTransientStates() {
        reflexFlashTicks = 0;
        m1AnimTicks = 0;
        chargingZ = false; zChargeTicks = 0;
        partisanVolleyLeft = 0; partisanVolleyTimer = 0;
        pheasantTicks = 0;
        glovePhase = 0; gloveTicks = 0;
        iceAgePhase = 0; iceAgeTicks = 0;
        glideActive = false; glideTicks = 0;
        fallImmuneTicks = 0;
    }

    @Override
    public void copyFrom(IHieData o) {
        this.hasFruit = o.hasFruit();
        this.cdM1 = o.getCdM1(); this.cdZ = o.getCdZ(); this.cdX = o.getCdX();
        this.cdC = o.getCdC(); this.cdG = o.getCdG(); this.cdV = o.getCdV();
        this.cdR = o.getCdR(); this.cdF = o.getCdF(); this.cdReflex = o.getCdReflex();
        this.reflexFlashTicks = o.getReflexFlashTicks();
        this.m1Combo = o.getM1Combo(); this.m1ResetTicks = o.getM1ResetTicks(); this.m1AnimTicks = o.getM1AnimTicks();
        this.chargingZ = o.isChargingZ(); this.zChargeTicks = o.getZChargeTicks();
        this.partisanVolleyLeft = o.getPartisanVolleyLeft(); this.partisanVolleyTimer = o.getPartisanVolleyTimer();
        this.pheasantTicks = o.getPheasantTicks();
        this.glovePhase = o.getGlovePhase(); this.gloveTicks = o.getGloveTicks();
        this.iceAgePhase = o.getIceAgePhase(); this.iceAgeTicks = o.getIceAgeTicks();
        this.iceAgeX = o.getIceAgeX(); this.iceAgeY = o.getIceAgeY(); this.iceAgeZ = o.getIceAgeZ();
        this.glideActive = o.isGlideActive(); this.glideTicks = o.getGlideTicks();
        this.fallImmuneTicks = o.getFallImmuneTicks();
    }

    @Override
    public void saveNBT(CompoundTag tag) {
        tag.putBoolean("HieHasFruit", hasFruit);
        tag.putInt("HieCdZ", cdZ); tag.putInt("HieCdX", cdX); tag.putInt("HieCdC", cdC);
        tag.putInt("HieCdG", cdG); tag.putInt("HieCdV", cdV); tag.putInt("HieCdR", cdR);
        tag.putInt("HieCdF", cdF);
    }

    @Override
    public void loadNBT(CompoundTag tag) {
        hasFruit = tag.getBoolean("HieHasFruit");
        cdZ = tag.getInt("HieCdZ"); cdX = tag.getInt("HieCdX"); cdC = tag.getInt("HieCdC");
        cdG = tag.getInt("HieCdG"); cdV = tag.getInt("HieCdV"); cdR = tag.getInt("HieCdR");
        cdF = tag.getInt("HieCdF");
    }
}
