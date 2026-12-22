package com.hiefruit.capability;

import net.minecraft.nbt.CompoundTag;

public interface IHieData {
    boolean hasFruit(); void setHasFruit(boolean v);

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

    // [Z] Ice Partisan Tap / Hold
    boolean isChargingZ(); void setChargingZ(boolean v);
    int getZChargeTicks(); void setZChargeTicks(int t);
    int getPartisanVolleyLeft(); void setPartisanVolleyLeft(int n);
    int getPartisanVolleyTimer(); void setPartisanVolleyTimer(int t);

    // [X] Pheasant Beak wind-up
    int getPheasantTicks(); void setPheasantTicks(int t);

    // [G] Ice Glove (Conqueror's Frost)
    int getGlovePhase(); void setGlovePhase(int p);
    int getGloveTicks(); void setGloveTicks(int t);

    // [R] ICE AGE Ultimate
    int getIceAgePhase(); void setIceAgePhase(int p);
    int getIceAgeTicks(); void setIceAgeTicks(int t);
    double getIceAgeX(); double getIceAgeY(); double getIceAgeZ();
    void setIceAgeCenter(double x, double y, double z);

    // [F] Glacial Glide (Toggle, ZERO setNoGravity!)
    boolean isGlideActive(); void setGlideActive(boolean v);
    int getGlideTicks(); void setGlideTicks(int t);
    int getFallImmuneTicks(); void setFallImmuneTicks(int t);

    default boolean hasSuperArmor() {
        return isChargingZ() || getPheasantTicks() > 0 || getGlovePhase() > 0 || getIceAgePhase() > 0;
    }

    default boolean isInvulnerableCast() {
        return getIceAgePhase() == 1;
    }

    void resetAllCooldowns();
    void resetTransientStates();
    void copyFrom(IHieData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
