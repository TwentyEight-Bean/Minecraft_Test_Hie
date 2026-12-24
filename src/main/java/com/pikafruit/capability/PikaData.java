package com.pikafruit.capability;

import com.pikafruit.config.PikaConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public class PikaData implements IPikaData {
    private boolean hasFruit = false;
    private int photonEnergy = 0;
    private int combatTimerTicks = 0;
    private int m1RewardWindowTicks = 0;
    private int m1RewardUsed = 0;

    private int cdM1, cdZ, cdX, cdC, cdG, cdV, cdR, cdF, cdB, cdSword, cdReflex, reflexFlashTicks, ultLockoutTicks;
    private int m1Combo, m1ResetTicks, m1AnimTicks;

    private int zState = Z_IDLE, zChargeTicks, zCastId, zLastStageCued;
    private int xPhase, xTicks;
    private double xDirX, xDirZ;

    private int cPhase, cTicks, cCastId, cTargetCount, cTargetId0 = -1, cTargetId1 = -1, cTargetId2 = -1, cStageIndex;

    private int vTicks, vCastId, vSeed;
    private double vTargetX, vTargetY, vTargetZ;

    private int rTicks, rRecastTicks, rCastId, rSeed;
    private double rCenterX, rCenterY, rCenterZ;

    private boolean glideActive;
    private int glideTicks, glideBlinksUsed, glideBlinkCd;

    private int bPhase, bTicks, bCastId, bSeed, bGateCount = 30;
    private double bCenterX, bCenterY, bCenterZ, bApexY;

    private int markCount, markEntityId0 = -1, markEntityId1 = -1, markEntityId2 = -1;

    private int fallImmuneTicks;
    private ItemStack stashedMainHand = ItemStack.EMPTY;
    private int stashedSlot = -1;

    @Override public boolean hasFruit() { return hasFruit; }
    @Override public void setHasFruit(boolean v) { this.hasFruit = v; }

    @Override public int getPhotonEnergy() { return photonEnergy; }
    @Override public void setPhotonEnergy(int v) {
        int maxE = PikaConfig.MAX_ENERGY.get();
        this.photonEnergy = Math.max(0, Math.min(maxE, v));
    }
    @Override public int getCombatTimerTicks() { return combatTimerTicks; }
    @Override public void setCombatTimerTicks(int t) { this.combatTimerTicks = Math.max(0, t); }
    @Override public int getM1RewardWindowTicks() { return m1RewardWindowTicks; }
    @Override public void setM1RewardWindowTicks(int t) { this.m1RewardWindowTicks = Math.max(0, t); }
    @Override public int getM1RewardUsed() { return m1RewardUsed; }
    @Override public void setM1RewardUsed(int v) { this.m1RewardUsed = Math.max(0, v); }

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
    @Override public int getUltLockoutTicks() { return ultLockoutTicks; }
    @Override public void setUltLockoutTicks(int t) { this.ultLockoutTicks = Math.max(0, t); }

    @Override public int getM1Combo() { return m1Combo; }
    @Override public void setM1Combo(int c) { this.m1Combo = c; }
    @Override public int getM1ResetTicks() { return m1ResetTicks; }
    @Override public void setM1ResetTicks(int t) { this.m1ResetTicks = Math.max(0, t); }
    @Override public int getM1AnimTicks() { return m1AnimTicks; }
    @Override public void setM1AnimTicks(int t) { this.m1AnimTicks = Math.max(0, t); }

    @Override public int getZState() { return zState; }
    @Override public void setZState(int s) { this.zState = s; }
    @Override public int getZChargeTicks() { return zChargeTicks; }
    @Override public void setZChargeTicks(int t) { this.zChargeTicks = Math.max(0, t); }
    @Override public int getZCastId() { return zCastId; }
    @Override public void setZCastId(int id) { this.zCastId = id; }
    @Override public int getZLastStageCued() { return zLastStageCued; }
    @Override public void setZLastStageCued(int st) { this.zLastStageCued = st; }

    @Override public int getXPhase() { return xPhase; }
    @Override public void setXPhase(int p) { this.xPhase = p; }
    @Override public int getXTicks() { return xTicks; }
    @Override public void setXTicks(int t) { this.xTicks = Math.max(0, t); }
    @Override public double getXDirX() { return xDirX; }
    @Override public double getXDirZ() { return xDirZ; }
    @Override public void setXDir(double dx, double dz) { this.xDirX = dx; this.xDirZ = dz; }

    @Override public int getCPhase() { return cPhase; }
    @Override public void setCPhase(int p) { this.cPhase = p; }
    @Override public int getCTicks() { return cTicks; }
    @Override public void setCTicks(int t) { this.cTicks = Math.max(0, t); }
    @Override public int getCCastId() { return cCastId; }
    @Override public void setCCastId(int id) { this.cCastId = id; }
    @Override public int getCTargetCount() { return cTargetCount; }
    @Override public void setCTargetCount(int c) { this.cTargetCount = Math.max(0, Math.min(3, c)); }
    @Override public int getCTargetId0() { return cTargetId0; }
    @Override public int getCTargetId1() { return cTargetId1; }
    @Override public int getCTargetId2() { return cTargetId2; }
    @Override public void setCTargetIds(int id0, int id1, int id2) {
        this.cTargetId0 = id0; this.cTargetId1 = id1; this.cTargetId2 = id2;
    }
    @Override public int getCStageIndex() { return cStageIndex; }
    @Override public void setCStageIndex(int idx) { this.cStageIndex = Math.max(0, idx); }

    @Override public int getVTicks() { return vTicks; }
    @Override public void setVTicks(int t) { this.vTicks = Math.max(0, t); }
    @Override public int getVCastId() { return vCastId; }
    @Override public void setVCastId(int id) { this.vCastId = id; }
    @Override public int getVSeed() { return vSeed; }
    @Override public void setVSeed(int seed) { this.vSeed = seed; }
    @Override public double getVTargetX() { return vTargetX; }
    @Override public double getVTargetY() { return vTargetY; }
    @Override public double getVTargetZ() { return vTargetZ; }
    @Override public void setVTarget(double x, double y, double z) {
        this.vTargetX = x; this.vTargetY = y; this.vTargetZ = z;
    }

    @Override public int getRTicks() { return rTicks; }
    @Override public void setRTicks(int t) { this.rTicks = Math.max(0, t); }
    @Override public int getRRecastTicks() { return rRecastTicks; }
    @Override public void setRRecastTicks(int t) { this.rRecastTicks = Math.max(0, t); }
    @Override public int getRCastId() { return rCastId; }
    @Override public void setRCastId(int id) { this.rCastId = id; }
    @Override public int getRSeed() { return rSeed; }
    @Override public void setRSeed(int seed) { this.rSeed = seed; }
    @Override public double getRCenterX() { return rCenterX; }
    @Override public double getRCenterY() { return rCenterY; }
    @Override public double getRCenterZ() { return rCenterZ; }
    @Override public void setRCenter(double x, double y, double z) {
        this.rCenterX = x; this.rCenterY = y; this.rCenterZ = z;
    }

    @Override public boolean isGlideActive() { return glideActive; }
    @Override public void setGlideActive(boolean v) { this.glideActive = v; }
    @Override public int getGlideTicks() { return glideTicks; }
    @Override public void setGlideTicks(int t) { this.glideTicks = Math.max(0, t); }
    @Override public int getGlideBlinksUsed() { return glideBlinksUsed; }
    @Override public void setGlideBlinksUsed(int n) { this.glideBlinksUsed = Math.max(0, n); }
    @Override public int getGlideBlinkCd() { return glideBlinkCd; }
    @Override public void setGlideBlinkCd(int t) { this.glideBlinkCd = Math.max(0, t); }

    @Override public int getBPhase() { return bPhase; }
    @Override public void setBPhase(int p) { this.bPhase = p; }
    @Override public int getBTicks() { return bTicks; }
    @Override public void setBTicks(int t) { this.bTicks = Math.max(0, t); }
    @Override public int getBCastId() { return bCastId; }
    @Override public void setBCastId(int id) { this.bCastId = id; }
    @Override public int getBSeed() { return bSeed; }
    @Override public void setBSeed(int seed) { this.bSeed = seed; }
    @Override public int getBGateCount() { return bGateCount; }
    @Override public void setBGateCount(int count) { this.bGateCount = Math.max(12, Math.min(36, count)); }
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
    @Override public ItemStack getStashedMainHand() { return stashedMainHand; }
    @Override public void setStashedMainHand(ItemStack stack) {
        this.stashedMainHand = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack.copy();
    }
    @Override public int getStashedSlot() { return stashedSlot; }
    @Override public void setStashedSlot(int slot) { this.stashedSlot = slot; }

    @Override
    public void resetAllCooldowns() {
        cdM1 = 0; cdZ = 0; cdX = 0; cdC = 0; cdG = 0; cdV = 0; cdR = 0; cdF = 0; cdB = 0;
        cdSword = 0; cdReflex = 0; ultLockoutTicks = 0;
    }

    @Override
    public void resetTransientStates() {
        reflexFlashTicks = 0; m1AnimTicks = 0;
        zState = Z_IDLE; zChargeTicks = 0; zLastStageCued = 0;
        xPhase = 0; xTicks = 0;
        cPhase = 0; cTicks = 0; cTargetCount = 0; cTargetId0 = -1; cTargetId1 = -1; cTargetId2 = -1; cStageIndex = 0;
        vTicks = 0;
        rTicks = 0; rRecastTicks = 0;
        glideActive = false; glideTicks = 0; glideBlinksUsed = 0; glideBlinkCd = 0;
        bPhase = 0; bTicks = 0;
        markCount = 0; markEntityId0 = -1; markEntityId1 = -1; markEntityId2 = -1;
        fallImmuneTicks = 0;
    }

    @Override
    public void copyFrom(IPikaData o) {
        this.hasFruit = o.hasFruit();
        this.photonEnergy = o.getPhotonEnergy();
        this.combatTimerTicks = o.getCombatTimerTicks();
        this.m1RewardWindowTicks = o.getM1RewardWindowTicks();
        this.m1RewardUsed = o.getM1RewardUsed();
        this.cdM1 = o.getCdM1(); this.cdZ = o.getCdZ(); this.cdX = o.getCdX();
        this.cdC = o.getCdC(); this.cdG = o.getCdG(); this.cdV = o.getCdV();
        this.cdR = o.getCdR(); this.cdF = o.getCdF(); this.cdB = o.getCdB();
        this.cdSword = o.getCdSword(); this.cdReflex = o.getCdReflex();
        this.reflexFlashTicks = o.getReflexFlashTicks(); this.ultLockoutTicks = o.getUltLockoutTicks();
        this.m1Combo = o.getM1Combo(); this.m1ResetTicks = o.getM1ResetTicks(); this.m1AnimTicks = o.getM1AnimTicks();
        this.zState = o.getZState(); this.zChargeTicks = o.getZChargeTicks();
        this.zCastId = o.getZCastId(); this.zLastStageCued = o.getZLastStageCued();
        this.xPhase = o.getXPhase(); this.xTicks = o.getXTicks();
        this.xDirX = o.getXDirX(); this.xDirZ = o.getXDirZ();
        this.cPhase = o.getCPhase(); this.cTicks = o.getCTicks(); this.cCastId = o.getCCastId();
        this.cTargetCount = o.getCTargetCount();
        this.cTargetId0 = o.getCTargetId0(); this.cTargetId1 = o.getCTargetId1(); this.cTargetId2 = o.getCTargetId2();
        this.cStageIndex = o.getCStageIndex();
        this.vTicks = o.getVTicks(); this.vCastId = o.getVCastId(); this.vSeed = o.getVSeed();
        this.vTargetX = o.getVTargetX(); this.vTargetY = o.getVTargetY(); this.vTargetZ = o.getVTargetZ();
        this.rTicks = o.getRTicks(); this.rRecastTicks = o.getRRecastTicks();
        this.rCastId = o.getRCastId(); this.rSeed = o.getRSeed();
        this.rCenterX = o.getRCenterX(); this.rCenterY = o.getRCenterY(); this.rCenterZ = o.getRCenterZ();
        this.glideActive = o.isGlideActive(); this.glideTicks = o.getGlideTicks();
        this.glideBlinksUsed = o.getGlideBlinksUsed(); this.glideBlinkCd = o.getGlideBlinkCd();
        this.bPhase = o.getBPhase(); this.bTicks = o.getBTicks(); this.bCastId = o.getBCastId();
        this.bSeed = o.getBSeed(); this.bGateCount = o.getBGateCount();
        this.bCenterX = o.getBCenterX(); this.bCenterY = o.getBCenterY(); this.bCenterZ = o.getBCenterZ();
        this.bApexY = o.getBApexY();
        this.markCount = o.getMarkCount();
        this.markEntityId0 = o.getMarkEntityId0(); this.markEntityId1 = o.getMarkEntityId1(); this.markEntityId2 = o.getMarkEntityId2();
        this.fallImmuneTicks = o.getFallImmuneTicks();
        this.stashedMainHand = o.getStashedMainHand().isEmpty() ? ItemStack.EMPTY : o.getStashedMainHand().copy();
        this.stashedSlot = o.getStashedSlot();
    }

    @Override
    public void saveNBT(CompoundTag tag) {
        tag.putBoolean("PikaHasFruit", hasFruit);
        tag.putInt("PikaPhotonEnergy", photonEnergy);
        tag.putInt("PikaCdZ", cdZ); tag.putInt("PikaCdX", cdX); tag.putInt("PikaCdC", cdC);
        tag.putInt("PikaCdG", cdG); tag.putInt("PikaCdV", cdV); tag.putInt("PikaCdR", cdR);
        tag.putInt("PikaCdF", cdF); tag.putInt("PikaCdB", cdB); tag.putInt("PikaUltLock", ultLockoutTicks);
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
        photonEnergy = tag.contains("PikaPhotonEnergy", Tag.TAG_INT) ? tag.getInt("PikaPhotonEnergy") : 0;
        cdZ = tag.getInt("PikaCdZ"); cdX = tag.getInt("PikaCdX"); cdC = tag.getInt("PikaCdC");
        cdG = tag.getInt("PikaCdG"); cdV = tag.getInt("PikaCdV"); cdR = tag.getInt("PikaCdR");
        cdF = tag.getInt("PikaCdF"); cdB = tag.getInt("PikaCdB"); ultLockoutTicks = tag.getInt("PikaUltLock");
        if (tag.contains("PikaStashedItem", Tag.TAG_COMPOUND)) {
            stashedMainHand = ItemStack.of(tag.getCompound("PikaStashedItem"));
            stashedSlot = tag.contains("PikaStashedSlot", Tag.TAG_INT) ? tag.getInt("PikaStashedSlot") : -1;
        } else {
            stashedMainHand = ItemStack.EMPTY;
            stashedSlot = -1;
        }
    }
}
