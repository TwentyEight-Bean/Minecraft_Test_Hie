package com.hiefruit.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public interface IHieData {
    boolean hasFruit(); void setHasFruit(boolean v);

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
    int getCdSaber(); void setCdSaber(int t);
    int getCdReflex(); void setCdReflex(int t);
    int getReflexFlashTicks(); void setReflexFlashTicks(int t);

    int getM1Combo(); void setM1Combo(int c);
    int getM1ResetTicks(); void setM1ResetTicks(int t);
    int getM1AnimTicks(); void setM1AnimTicks(int t);

    // [Z] Ice Partisan (3.2s..4.0s Barrage)
    boolean isChargingZ(); void setChargingZ(boolean v);
    int getZChargeTicks(); void setZChargeTicks(int t);
    boolean isPartisanOvercharged(); void setPartisanOvercharged(boolean v);
    int getPartisanVolleyLeft(); void setPartisanVolleyLeft(int n);
    int getPartisanVolleyMax(); void setPartisanVolleyMax(int m);
    int getPartisanVolleyTimer(); void setPartisanVolleyTimer(int t);

    // [C] Ice Time Capsule stomp animation
    int getCapsuleAnimTicks(); void setCapsuleAnimTicks(int t);

    // [X] Pheasant Beak
    int getPheasantTicks(); void setPheasantTicks(int t);

    // [G] Ice Glove
    int getGlovePhase(); void setGlovePhase(int p);
    int getGloveTicks(); void setGloveTicks(int t);

    // [V] Glacial Meteor (1 = Tu Cau Bang Tren Troi 0..90t, 2 = Nhay Len & Nem 0..14t!)
    int getMeteorPhase(); void setMeteorPhase(int p);
    int getMeteorTicks(); void setMeteorTicks(int t);
    float getMeteorChargeRatio(); void setMeteorChargeRatio(float r);

    // [R] ICE AGE Domain
    int getIceAgeCastTicks(); void setIceAgeCastTicks(int t);
    int getIceAgeDomainTicks(); void setIceAgeDomainTicks(int t);
    int getIceAgeCollapseTicks(); void setIceAgeCollapseTicks(int t);
    double getIceAgeX(); double getIceAgeY(); double getIceAgeZ();
    void setIceAgeCenter(double x, double y, double z);

    // [F] Glacial Slipstream (ZERO setNoGravity!)
    boolean isGlideActive(); void setGlideActive(boolean v);
    int getGlideTicks(); void setGlideTicks(int t);
    int getGlideJumpCd(); void setGlideJumpCd(int t);
    int getFallImmuneTicks(); void setFallImmuneTicks(int t);

    default boolean hasSuperArmor() {
        return isChargingZ() || getPartisanVolleyLeft() > 0 || getPheasantTicks() > 0
                || getGlovePhase() > 0 || getMeteorPhase() > 0
                || getIceAgeCastTicks() > 0 || getIceAgeCollapseTicks() > 0;
    }

    default boolean isInvulnerableCast() {
        return getIceAgeCastTicks() > 0;
    }

    // Luu tam item tren tay khi trieu hoi Ice Saber bang [H] (luu NBT, KHONG xoa o resetTransientStates)
    ItemStack getStashedMainHand(); void setStashedMainHand(ItemStack stack);
    int getStashedSlot(); void setStashedSlot(int slot);

    void resetAllCooldowns();
    void resetTransientStates();
    void copyFrom(IHieData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
