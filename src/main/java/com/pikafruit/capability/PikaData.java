package com.pikafruit.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public class PikaData implements IPikaData {
    private boolean hasFruit = false;
    private float solarRadiance = 0.0F;
    private int combatIdleTicks = 0;

    private int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdB, cdSword, cdReflex, reflexFlashTicks;
    private int m1Combo, m1ResetTicks, m1AnimTicks;

    private boolean chargingZ;
    private int zChargeTicks, zLastStageCued, zRecoilTicks;
    private int sweepTicks;
    private double sweepX, sweepY, sweepZ, sweepRightX, sweepRightZ;

    private int xPhase, xTicks;
    private double xDirX, xDirZ;

    private boolean holdingC;
    private int cHoldTicks, cPhase, cTicks, cMode, cTargetCount, cTargetId0 = -1, cTargetId1 = -1, cTargetId2 = -1;
    private int gPhase, gTicks;
    private int vTicks;

    private int rTicks, rRecastTicks;
    private double rCenterX, rCenterY, rCenterZ;

    private int fStacks = MAX_F_STACKS;
    private int fRechargeTicks = 0;
    private int fAirHoverTicks = 0;

    private int bPhase, bTicks, bSeed;
    private float bLookYaw;
    private double bCenterX, bCenterY, bCenterZ, bApexY;

    private int markCount, markEntityId0 = -1, markEntityId1 = -1, markEntityId2 = -1;

    private int fallImmuneTicks, slowFallTicks;
    private ItemStack stashedMainHand = ItemStack.EMPTY;
    private int stashedSlot = -1;

    @Override public boolean hasFruit() { return hasFruit; }
    @Override public void setHasFruit(boolean v) { this.hasFruit = v; }
    @Override public float getSolarRadiance() { return solarRadiance; }
    @Override public void setSolarRadiance(float v) { this.solarRadiance = Math.max(0.0F, Math.min(100.0F, v)); }
    @Override public int getCombatIdleTicks() { return combatIdleTicks; }
    @Override public void setCombatIdleTicks(int t) { this.combatIdleTicks = Math.max(0, t); }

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
    @Override public int getCdB() { return cdB; }
    @Override public void setCdB(int t) { this.cdB = Math.max(0, t); }
    @Override public int getCdSword() { return cdSword; }
    @Override public void setCdSword(int t) { this.cdSword = Math.max(0, t); }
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
    @Override public int getZLastStageCued() { return zLastStageCued; }
    @Override public void setZLastStageCued(int s) { this.zLastStageCued = s; }
    @Override public int getZRecoilTicks() { return zRecoilTicks; }
    @Override public void setZRecoilTicks(int t) { this.zRecoilTicks = Math.max(0, t); }
    @Override public int getSweepTicks() { return sweepTicks; }
    @Override public void setSweepTicks(int t) { this.sweepTicks = Math.max(0, t); }
    @Override public double getSweepX() { return sweepX; }
    @Override public double getSweepY() { return sweepY; }
    @Override public double getSweepZ() { return sweepZ; }
    @Override public double getSweepRightX() { return sweepRightX; }
    @Override public double getSweepRightZ() { return sweepRightZ; }
    @Override public void setSweepOrigin(double x, double y, double z, double rx, double rz) {
        this.sweepX = x; this.sweepY = y; this.sweepZ = z;
        this.sweepRightX = rx; this.sweepRightZ = rz;
    }

    @Override public int getXPhase() { return xPhase; }
    @Override public void setXPhase(int p) { this.xPhase = p; }
    @Override public int getXTicks() { return xTicks; }
    @Override public void setXTicks(int t) { this.xTicks = Math.max(0, t); }
    @Override public double getXDirX() { return xDirX; }
    @Override public double getXDirZ() { return xDirZ; }
    @Override public void setXDir(double dx, double dz) { this.xDirX = dx; this.xDirZ = dz; }

    @Override public boolean isHoldingC() { return holdingC; }
    @Override public void setHoldingC(boolean v) { this.holdingC = v; }
    @Override public int getCHoldTicks() { return cHoldTicks; }
    @Override public void setCHoldTicks(int t) { this.cHoldTicks = Math.max(0, t); }
    @Override public int getCPhase() { return cPhase; }
    @Override public void setCPhase(int p) { this.cPhase = p; }
    @Override public int getCTicks() { return cTicks; }
    @Override public void setCTicks(int t) { this.cTicks = Math.max(0, t); }
    @Override public int getCMode() { return cMode; }
    @Override public void setCMode(int m) { this.cMode = m; }
    @Override public int getCTargetCount() { return cTargetCount; }
    @Override public void setCTargetCount(int c) { this.cTargetCount = Math.max(0, Math.min(3, c)); }
    @Override public int getCTargetId0() { return cTargetId0; }
    @Override public int getCTargetId1() { return cTargetId1; }
    @Override public int getCTargetId2() { return cTargetId2; }
    @Override public void setCTargetIds(int id0, int id1, int id2) {
        this.cTargetId0 = id0; this.cTargetId1 = id1; this.cTargetId2 = id2;
    }

    @Override public int getGPhase() { return gPhase; }
    @Override public void setGPhase(int p) { this.gPhase = p; }
    @Override public int getGTicks() { return gTicks; }
    @Override public void setGTicks(int t) { this.gTicks = Math.max(0, t); }

    @Override public int getVTicks() { return vTicks; }
    @Override public void setVTicks(int t) { this.vTicks = Math.max(0, t); }

    @Override public int getRTicks() { return rTicks; }
    @Override public void setRTicks(int t) { this.rTicks = Math.max(0, t); }
    @Override public int getRRecastTicks() { return rRecastTicks; }
    @Override public void setRRecastTicks(int t) { this.rRecastTicks = Math.max(0, t); }
    @Override public double getRCenterX() { return rCenterX; }
    @Override public double getRCenterY() { return rCenterY; }
    @Override public double getRCenterZ() { return rCenterZ; }
    @Override public void setRCenter(double x, double y, double z) {
        this.rCenterX = x; this.rCenterY = y; this.rCenterZ = z;
    }

    @Override public int getFStacks() { return fStacks; }
    @Override public void setFStacks(int s) { this.fStacks = Math.max(0, Math.min(MAX_F_STACKS, s)); }
    @Override public int getFRechargeTicks() { return fRechargeTicks; }
    @Override public void setFRechargeTicks(int t) { this.fRechargeTicks = Math.max(0, t); }
    @Override public int getFAirHoverTicks() { return fAirHoverTicks; }
    @Override public void setFAirHoverTicks(int t) { this.fAirHoverTicks = Math.max(0, t); }

    @Override public int getBPhase() { return bPhase; }
    @Override public void setBPhase(int p) { this.bPhase = p; }
    @Override public int getBTicks() { return bTicks; }
    @Override public void setBTicks(int t) { this.bTicks = Math.max(0, t); }
    @Override public int getBSeed() { return bSeed; }
    @Override public void setBSeed(int seed) { this.bSeed = seed; }
    @Override public float getBLookYaw() { return bLookYaw; }
    @Override public void setBLookYaw(float yaw) { this.bLookYaw = yaw; }
    @Override public double getBCenterX() { return bCenterX; }
    @Override public double getBCenterY() { return bCenterY; }
    @Override public double getBCenterZ() { return bCenterZ; }
    @Override public double getBApexY() { return bApexY; }
    @Override public void setBOrigin(double cx, double cy, double cz, double apexY) {
        this.bCenterX = cx; this.bCenterY = cy; this.bCenterZ = cz; this.bApexY = apexY;
    }

    @Override public int getMarkCount() { return markCount; }
    @Override public void setMarkCount(int c) { this.markCount = Math.max(0, Math.min(3, c)); }
    @Override public int getMarkEntityId0() { return markEntityId0; }
    @Override public int getMarkEntityId1() { return markEntityId1; }
    @Override public int getMarkEntityId2() { return markEntityId2; }
    @Override public void setMarkEntityIds(int id0, int id1, int id2) {
        this.markEntityId0 = id0; this.markEntityId1 = id1; this.markEntityId2 = id2;
    }

    @Override public int getFallImmuneTicks() { return fallImmuneTicks; }
    @Override public void setFallImmuneTicks(int t) { this.fallImmuneTicks = Math.max(0, t); }
    @Override public int getSlowFallTicks() { return slowFallTicks; }
    @Override public void setSlowFallTicks(int t) { this.slowFallTicks = Math.max(0, t); }
    @Override public ItemStack getStashedMainHand() { return stashedMainHand; }
    @Override public void setStashedMainHand(ItemStack stack) {
        this.stashedMainHand = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack.copy();
    }
    @Override public int getStashedSlot() { return stashedSlot; }
    @Override public void setStashedSlot(int slot) { this.stashedSlot = slot; }

    @Override
    public void resetAllCooldowns() {
        cdM1 = 0; cdZ = 0; cdX = 0; cdC = 0; cdG = 0; cdV = 0; cdR = 0; cdF = 0; cdB = 0; cdSword = 0; cdReflex = 0;
        fStacks = MAX_F_STACKS; fRechargeTicks = 0;
    }

    @Override
    public void resetTransientStates() {
        reflexFlashTicks = 0; m1AnimTicks = 0;
        chargingZ = false; zChargeTicks = 0; zLastStageCued = 0; zRecoilTicks = 0;
        sweepTicks = 0;
        xPhase = 0; xTicks = 0;
        holdingC = false; cHoldTicks = 0; cPhase = 0; cTicks = 0; cMode = 0; cTargetCount = 0; cTargetId0 = -1; cTargetId1 = -1; cTargetId2 = -1;
        gPhase = 0; gTicks = 0;
        vTicks = 0;
        rTicks = 0; rRecastTicks = 0;
        fAirHoverTicks = 0;
        bPhase = 0; bTicks = 0;
        markCount = 0; markEntityId0 = -1; markEntityId1 = -1; markEntityId2 = -1;
        fallImmuneTicks = 0; slowFallTicks = 0;
    }

    @Override
    public void copyFrom(IPikaData o) {
        this.hasFruit = o.hasFruit();
        this.solarRadiance = o.getSolarRadiance();
        this.combatIdleTicks = o.getCombatIdleTicks();
        this.cdM1 = o.getCdM1(); this.cdZ = o.getCdZ(); this.cdX = o.getCdX();
        this.cdC = o.getCdC(); this.cdG = o.getCdG(); this.cdV = o.getCdV();
        this.cdR = o.getCdR(); this.cdF = o.getCdF(); this.cdB = o.getCdB();
        this.cdSword = o.getCdSword(); this.cdReflex = o.getCdReflex();
        this.reflexFlashTicks = o.getReflexFlashTicks();
        this.m1Combo = o.getM1Combo(); this.m1ResetTicks = o.getM1ResetTicks(); this.m1AnimTicks = o.getM1AnimTicks();
        this.chargingZ = o.isChargingZ(); this.zChargeTicks = o.getZChargeTicks();
        this.zLastStageCued = o.getZLastStageCued(); this.zRecoilTicks = o.getZRecoilTicks();
        this.sweepTicks = o.getSweepTicks();
        this.sweepX = o.getSweepX(); this.sweepY = o.getSweepY(); this.sweepZ = o.getSweepZ();
        this.sweepRightX = o.getSweepRightX(); this.sweepRightZ = o.getSweepRightZ();
        this.xPhase = o.getXPhase(); this.xTicks = o.getXTicks();
        this.xDirX = o.getXDirX(); this.xDirZ = o.getXDirZ();
        this.holdingC = o.isHoldingC(); this.cHoldTicks = o.getCHoldTicks();
        this.cPhase = o.getCPhase(); this.cTicks = o.getCTicks(); this.cMode = o.getCMode();
        this.cTargetCount = o.getCTargetCount();
        this.cTargetId0 = o.getCTargetId0(); this.cTargetId1 = o.getCTargetId1(); this.cTargetId2 = o.getCTargetId2();
        this.gPhase = o.getGPhase(); this.gTicks = o.getGTicks();
        this.vTicks = o.getVTicks();
        this.rTicks = o.getRTicks(); this.rRecastTicks = o.getRRecastTicks();
        this.rCenterX = o.getRCenterX(); this.rCenterY = o.getRCenterY(); this.rCenterZ = o.getRCenterZ();
        this.fStacks = o.getFStacks(); this.fRechargeTicks = o.getFRechargeTicks(); this.fAirHoverTicks = o.getFAirHoverTicks();
        this.bPhase = o.getBPhase(); this.bTicks = o.getBTicks(); this.bSeed = o.getBSeed(); this.bLookYaw = o.getBLookYaw();
        this.bCenterX = o.getBCenterX(); this.bCenterY = o.getBCenterY(); this.bCenterZ = o.getBCenterZ(); this.bApexY = o.getBApexY();
        this.markCount = o.getMarkCount();
        this.markEntityId0 = o.getMarkEntityId0(); this.markEntityId1 = o.getMarkEntityId1(); this.markEntityId2 = o.getMarkEntityId2();
        this.fallImmuneTicks = o.getFallImmuneTicks(); this.slowFallTicks = o.getSlowFallTicks();
        this.stashedMainHand = o.getStashedMainHand().isEmpty() ? ItemStack.EMPTY : o.getStashedMainHand().copy();
        this.stashedSlot = o.getStashedSlot();
    }

    @Override
    public void saveNBT(CompoundTag tag) {
        tag.putBoolean("PikaHasFruit", hasFruit);
        tag.putFloat("PikaSolarRadiance", solarRadiance);
        tag.putInt("PikaFStacks", fStacks);
        tag.putInt("PikaCdZ", cdZ); tag.putInt("PikaCdX", cdX); tag.putInt("PikaCdC", cdC);
        tag.putInt("PikaCdG", cdG); tag.putInt("PikaCdV", cdV); tag.putInt("PikaCdR", cdR);
        tag.putInt("PikaCdF", cdF); tag.putInt("PikaCdB", cdB);
        if (!stashedMainHand.isEmpty()) {
            CompoundTag itemTag = new CompoundTag();
            stashedMainHand.save(itemTag);
            tag.put("PikaStashedItem", itemTag);
            tag.putInt("PikaStashedSlot", stashedSlot);
        }
    }

    @Override
    public void loadNBT(CompoundTag tag) {
        hasFruit = tag.getBoolean("PikaHasFruit");
        solarRadiance = tag.getFloat("PikaSolarRadiance");
        fStacks = tag.contains("PikaFStacks", Tag.TAG_INT) ? Math.max(0, Math.min(MAX_F_STACKS, tag.getInt("PikaFStacks"))) : MAX_F_STACKS;
        cdZ = tag.getInt("PikaCdZ"); cdX = tag.getInt("PikaCdX"); cdC = tag.getInt("PikaCdC");
        cdG = tag.getInt("PikaCdG"); cdV = tag.getInt("PikaCdV"); cdR = tag.getInt("PikaCdR");
        cdF = tag.getInt("PikaCdF"); cdB = tag.getInt("PikaCdB");
        if (tag.contains("PikaStashedItem", Tag.TAG_COMPOUND)) {
            stashedMainHand = ItemStack.of(tag.getCompound("PikaStashedItem"));
            stashedSlot = tag.contains("PikaStashedSlot", Tag.TAG_INT) ? tag.getInt("PikaStashedSlot") : -1;
        } else {
            stashedMainHand = ItemStack.EMPTY;
            stashedSlot = -1;
        }
    }
}
