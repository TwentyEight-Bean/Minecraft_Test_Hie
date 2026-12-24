package com.pikafruit.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public interface IPikaData {
    int Z_IDLE = 0;
    int Z_CHARGING = 1;

    boolean hasFruit(); void setHasFruit(boolean v);

    // Server-authoritative integer Photon Energy (0..1000)
    int getPhotonEnergy(); void setPhotonEnergy(int v);
    int getCombatTimerTicks(); void setCombatTimerTicks(int t);
    int getM1RewardWindowTicks(); void setM1RewardWindowTicks(int t);
    int getM1RewardUsed(); void setM1RewardUsed(int v);

    // Cooldowns (ticks)
    int getCdM1(); void setCdM1(int t);
    int getCdZ();  void setCdZ(int t);
    int getCdX();  void setCdX(int t);
    int getCdC();  void setCdC(int t);
    int getCdG();  void setCdG(int t);
    int getCdV();  void setCdV(int t);
    int getCdR();  void setCdR(int t);
    int getCdF();  void setCdF(int t);
    int getCdB();  void setCdB(int t);
    int getCdSword(); void setCdSword(int t);
    int getCdReflex(); void setCdReflex(int t);
    int getReflexFlashTicks(); void setReflexFlashTicks(int t);
    int getUltLockoutTicks(); void setUltLockoutTicks(int t);

    // [M1] Light Combat / Ama no Murakumo 3-hit combo
    int getM1Combo(); void setM1Combo(int c);
    int getM1ResetTicks(); void setM1ResetTicks(int t);
    int getM1AnimTicks(); void setM1AnimTicks(int t);

    // [Z] Laser Finger 5-Stage Charge
    int getZState(); void setZState(int s);
    int getZChargeTicks(); void setZChargeTicks(int t);
    int getZCastId(); void setZCastId(int id);
    int getZLastStageCued(); void setZLastStageCued(int st);

    // [X] Light Speed Kick
    int getXPhase(); void setXPhase(int p);
    int getXTicks(); void setXTicks(int t);
    double getXDirX(); double getXDirZ();
    void setXDir(double dx, double dz);

    // [C] Photon Execution (up to 3 ordered targets)
    int getCPhase(); void setCPhase(int p);
    int getCTicks(); void setCTicks(int t);
    int getCCastId(); void setCCastId(int id);
    int getCTargetCount(); void setCTargetCount(int c);
    int getCTargetId0(); int getCTargetId1(); int getCTargetId2();
    void setCTargetIds(int id0, int id1, int id2);
    int getCStageIndex(); void setCStageIndex(int idx);

    // [V] Yasakani no Magatama
    int getVTicks(); void setVTicks(int t);
    int getVCastId(); void setVCastId(int id);
    int getVSeed(); void setVSeed(int seed);
    double getVTargetX(); double getVTargetY(); double getVTargetZ();
    void setVTarget(double x, double y, double z);

    // [R] Light Clones (Ultimate A)
    int getRTicks(); void setRTicks(int t);
    int getRRecastTicks(); void setRRecastTicks(int t);
    int getRCastId(); void setRCastId(int id);
    int getRSeed(); void setRSeed(int seed);
    double getRCenterX(); double getRCenterY(); double getRCenterZ();
    void setRCenter(double x, double y, double z);

    // [F] Photon Glide
    boolean isGlideActive(); void setGlideActive(boolean v);
    int getGlideTicks(); void setGlideTicks(int t);
    int getGlideBlinksUsed(); void setGlideBlinksUsed(int n);
    int getGlideBlinkCd(); void setGlideBlinkCd(int t);

    // [B] Tenrai – Thousand Light Spears (Ultimate B)
    int getBPhase(); void setBPhase(int p);
    int getBTicks(); void setBTicks(int t);
    int getBCastId(); void setBCastId(int id);
    int getBSeed(); void setBSeed(int seed);
    int getBGateCount(); void setBGateCount(int count);
    double getBCenterX(); double getBCenterY(); double getBCenterZ();
    double getBApexY();
    void setBOrigin(double cx, double cy, double cz, double apexY);

    // Synced Light Mark info for HUD & 3D Target Reticles
    int getMarkCount(); void setMarkCount(int c);
    int getMarkEntityId0(); int getMarkEntityId1(); int getMarkEntityId2();
    void setMarkEntityIds(int id0, int id1, int id2);

    // Safe fall immunity & [H] Ama no Murakumo NBT Stash/Restore
    int getFallImmuneTicks(); void setFallImmuneTicks(int t);
    ItemStack getStashedMainHand(); void setStashedMainHand(ItemStack stack);
    int getStashedSlot(); void setStashedSlot(int slot);

    default boolean hasSuperArmor() {
        return getZState() == Z_CHARGING || getXPhase() > 0 || getCPhase() > 0
                || getVTicks() > 0 || getRRecastTicks() > 0 || getBPhase() > 0;
    }

    default boolean isInvulnerableCast() {
        return getCPhase() > 0 || getRRecastTicks() > 0 || (getBPhase() == 1);
    }

    void resetAllCooldowns();
    void resetTransientStates();
    void copyFrom(IPikaData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
