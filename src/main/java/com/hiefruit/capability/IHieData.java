package com.hiefruit.capability;

import net.minecraft.nbt.CompoundTag;

public interface IHieData {
    boolean hasFruit(); void setHasFruit(boolean v);

    // Noi tai tich diem ABSOLUTE ZERO (0% -> 100%, bat buoc 100% moi kich hoat duoc [R] ICE AGE!)
    float getAbsoluteZero(); void setAbsoluteZero(float v);
    int getCombatIdleTicks(); void setCombatIdleTicks(int t);

    int getCdM1(); void setCdM1(int t);
    int getCdZ();  void setCdZ(int t);
    int getCdX();  void setCdX(int t);
    int getCdC();  void setCdC(int t);
    int getCdG();  void setCdG(int t);
    int getCdV();  void setCdV(int t);
    int getCdR();  void setCdR(int t);
    int getCdF();  void setCdF(int t);
    int getCdReflex(); void setCdReflex(int t);
    int getReflexFlashTicks(); void setReflexFlashTicks(int t);

    // [M1] 3-hit combo
    int getM1Combo(); void setM1Combo(int c);
    int getM1ResetTicks(); void setM1ResetTicks(int t);
    int getM1AnimTicks(); void setM1AnimTicks(int t);

    // [Z] Ice Partisan — 3.2s..4.0s Continuous Glacial Barrage!
    boolean isChargingZ(); void setChargingZ(boolean v);
    int getZChargeTicks(); void setZChargeTicks(int t);
    boolean isPartisanOvercharged(); void setPartisanOvercharged(boolean v);
    int getPartisanVolleyLeft(); void setPartisanVolleyLeft(int n);
    int getPartisanVolleyMax(); void setPartisanVolleyMax(int m);
    int getPartisanVolleyTimer(); void setPartisanVolleyTimer(int t);

    // [X] Pheasant Beak wind-up
    int getPheasantTicks(); void setPheasantTicks(int t);

    // [G] Ice Glove (Conqueror's Frost)
    int getGlovePhase(); void setGlovePhase(int p);
    int getGloveTicks(); void setGloveTicks(int t);

    // [R] ICE AGE — Persistent 36-Block Eternal Glacial Domain (12s) + Recast Shatter Collapse!
    int getIceAgeCastTicks(); void setIceAgeCastTicks(int t);       // 1..36 (1.8s gong & dam dat)
    int getIceAgeDomainTicks(); void setIceAgeDomainTicks(int t);   // 1..240 (12.0s lanh dia ton tai!)
    int getIceAgeCollapseTicks(); void setIceAgeCollapseTicks(int t); // 1..34 (1.7s thu gom & vo tan!)
    double getIceAgeX(); double getIceAgeY(); double getIceAgeZ();
    void setIceAgeCenter(double x, double y, double z);

    // [F] Glacial Flash-Skate (Toggle + Aerial Ice Ramp Jump, ZERO setNoGravity!)
    boolean isGlideActive(); void setGlideActive(boolean v);
    int getGlideTicks(); void setGlideTicks(int t);
    int getGlideJumpCd(); void setGlideJumpCd(int t);
    int getFallImmuneTicks(); void setFallImmuneTicks(int t);

    default boolean hasSuperArmor() {
        return isChargingZ() || getPartisanVolleyLeft() > 0 || getPheasantTicks() > 0
                || getGlovePhase() > 0 || getIceAgeCastTicks() > 0 || getIceAgeCollapseTicks() > 0;
    }

    default boolean isInvulnerableCast() {
        return getIceAgeCastTicks() > 0;
    }

    void resetAllCooldowns();
    void resetTransientStates();
    void copyFrom(IHieData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
