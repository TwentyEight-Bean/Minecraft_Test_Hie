package com.yonkofruits.core;

import net.minecraft.nbt.CompoundTag;

public class YonkoCoreData implements IYonkoCoreData {
    private float energy = MAX_ENERGY;
    private int energyIdleTicks = 100;
    private int globalCooldown = 0;

    @Override public float getEnergy() { return energy; }
    @Override public void setEnergy(float v) { this.energy = Math.max(0.0F, Math.min(MAX_ENERGY, v)); }
    @Override public int getEnergyIdleTicks() { return energyIdleTicks; }
    @Override public void setEnergyIdleTicks(int t) { this.energyIdleTicks = Math.max(0, t); }
    @Override public int getGlobalCooldown() { return globalCooldown; }
    @Override public void setGlobalCooldown(int t) { this.globalCooldown = Math.max(0, t); }

    @Override public void resetCombatTimers() { globalCooldown = 0; energyIdleTicks = 100; }
    @Override public void copyFrom(IYonkoCoreData o) {
        this.energy = o.getEnergy(); this.energyIdleTicks = o.getEnergyIdleTicks(); this.globalCooldown = o.getGlobalCooldown();
    }
    @Override public void saveNBT(CompoundTag tag) { tag.putFloat("YonkoEnergy", energy); }
    @Override public void loadNBT(CompoundTag tag) { energy = tag.contains("YonkoEnergy") ? tag.getFloat("YonkoEnergy") : MAX_ENERGY; }
}
