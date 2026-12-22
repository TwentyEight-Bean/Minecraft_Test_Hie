package com.yonkofruits.core;

import net.minecraft.nbt.CompoundTag;

public interface IYonkoCoreData {
    float MAX_ENERGY = 1000.0F;
    int GLOBAL_COOLDOWN_TICKS = 25; // 1.25 giay hoi chung giua moi lan dung skill!

    float getEnergy();
    void setEnergy(float v);
    int getEnergyIdleTicks();
    void setEnergyIdleTicks(int t);
    int getGlobalCooldown();
    void setGlobalCooldown(int t);

    void resetCombatTimers();
    void copyFrom(IYonkoCoreData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
