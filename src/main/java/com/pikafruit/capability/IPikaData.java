package com.pikafruit.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * Capability Pika Pika no Mi — Radiant Solar v7.2 (8 Skills + [H] Ama no Murakumo + [Mouse 4] Light Mark):
 *  - [Z] 5-Stage Laser Finger Overcharge | Khi dang tren khong sau [F]: CONTINENTAL SWEEP LASER 36 BLOCK!
 *  - [X] Light-Speed Kick (+ Light Mark)
 *  - [C] Dual-Mode: 6 Guong Cao Tren Troi (0 Mark) / Chuoi A->B->C->Da Len Troi->Laser Ket Lieu (1..3 Mark) + No Chuoi Sao '+'!
 *  - [G] Solar Flash (Auto-Mark 3 ke dich)
 *  - [V] Yasakani no Magatama (32 Tia Laser Vang Choi)
 *  - [R] 4 Phan Than Anh Sang + Recast Hoi Tu Ket Lieu
 *  - [F] Dich Chuyen Anh Sang 5 Stack (+ lo lung giua troi de kich hoat Combo F+Z!)
 *  - [B] TENRAI – THOUSAND LIGHT SPEARS (Can 100% Solar Radiance, 30 cong canh Gilgamesh, 5.0s, 3 dot xuyen dia hinh!)
 */
public interface IPikaData {
    int MAX_F_STACKS = 5;

    boolean hasFruit(); void setHasFruit(boolean v);

    float getSolarRadiance(); void setSolarRadiance(float v);
    int getCombatIdleTicks(); void setCombatIdleTicks(int t);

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

    // [M1] Light Combat / Ama no Murakumo
    int getM1Combo(); void setM1Combo(int c);
    int getM1ResetTicks(); void setM1ResetTicks(int t);
    int getM1AnimTicks(); void setM1AnimTicks(int t);

    // [Z] 5-Stage Laser Finger & [F+Z] 36-Block Continental Sweep Laser
    boolean isChargingZ(); void setChargingZ(boolean v);
    int getZChargeTicks(); void setZChargeTicks(int t);
    int getZLastStageCued(); void setZLastStageCued(int s);
    int getZRecoilTicks(); void setZRecoilTicks(int t);
    int getSweepTicks(); void setSweepTicks(int t);
    double getSweepX(); double getSweepY(); double getSweepZ();
    double getSweepRightX(); double getSweepRightZ();
    void setSweepOrigin(double x, double y, double z, double rx, double rz);

    // [X] Light-Speed Kick
    int getXPhase(); void setXPhase(int p);
    int getXTicks(); void setXTicks(int t);
    double getXDirX(); double getXDirZ();
    void setXDir(double dx, double dz);

    // [C] Hold (cMode=1: 5-Mirror Yata + Mark Homing) OR Tap (cMode=2: Mark-3 A->B->C + 1.0s Aerial Charge!)
    boolean isHoldingC(); void setHoldingC(boolean v);
    int getCHoldTicks(); void setCHoldTicks(int t);
    int getCPhase(); void setCPhase(int p);
    int getCTicks(); void setCTicks(int t);
    int getCMode(); void setCMode(int m);
    int getCTargetCount(); void setCTargetCount(int c);
    int getCTargetId0(); int getCTargetId1(); int getCTargetId2();
    void setCTargetIds(int id0, int id1, int id2);

    // [G] Solar Flash
    int getGPhase(); void setGPhase(int p);
    int getGTicks(); void setGTicks(int t);

    // [V] Yasakani no Magatama
    int getVTicks(); void setVTicks(int t);

    // [R] Light Clones (4 Golden Clones + Recast Finisher)
    int getRTicks(); void setRTicks(int t);
    int getRRecastTicks(); void setRRecastTicks(int t);
    double getRCenterX(); double getRCenterY(); double getRCenterZ();
    void setRCenter(double x, double y, double z);

    // [F] 5-Stack Light-Step Teleport + Mid-Air Hover for [F+Z] Combo!
    int getFStacks(); void setFStacks(int s);
    int getFRechargeTicks(); void setFRechargeTicks(int t);
    int getFAirHoverTicks(); void setFAirHoverTicks(int t);

    // [B] TENRAI – Thousand Light Spears (Gilgamesh 30-Gate Sky Ultimate!)
    int getBPhase(); void setBPhase(int p);
    int getBTicks(); void setBTicks(int t);
    int getBSeed(); void setBSeed(int seed);
    float getBLookYaw(); void setBLookYaw(float yaw);
    double getBCenterX(); double getBCenterY(); double getBCenterZ();
    double getBApexY();
    void setBOrigin(double cx, double cy, double cz, double apexY);

    // Light Mark Sync (for 3D golden '+' target reticles & HUD!)
    int getMarkCount(); void setMarkCount(int c);
    int getMarkEntityId0(); int getMarkEntityId1(); int getMarkEntityId2();
    void setMarkEntityIds(int id0, int id1, int id2);

    // Fall immunity, graceful aerial slow-fall recoil & [H] Ama no Murakumo NBT Stash/Restore
    int getFallImmuneTicks(); void setFallImmuneTicks(int t);
    int getSlowFallTicks(); void setSlowFallTicks(int t);
    ItemStack getStashedMainHand(); void setStashedMainHand(ItemStack stack);
    int getStashedSlot(); void setStashedSlot(int slot);

    default boolean hasSuperArmor() {
        return isChargingZ() || getSweepTicks() > 0 || getXPhase() > 0 || getCPhase() > 0
                || getGPhase() > 0 || getVTicks() > 0 || getRRecastTicks() > 0 || getBPhase() > 0;
    }

    default boolean isInvulnerableCast() {
        return getCPhase() > 0 || getRRecastTicks() > 0 || getBPhase() == 1 || (getSweepTicks() > 0 && getSweepTicks() <= 24);
    }

    void resetAllCooldowns();
    void resetTransientStates();
    void copyFrom(IPikaData o);
    void saveNBT(CompoundTag tag);
    void loadNBT(CompoundTag tag);
}
