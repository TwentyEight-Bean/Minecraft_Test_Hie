package com.pikafruit.energy;

import com.magufruit.config.MaguConfig;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.config.PikaConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quan ly tai nguyen PHOTON ENERGY (So nguyen 0..1000, server-authoritative):
 *  - Hoi phuc: +2.5/s ngoai giao tranh, +1.5/s trong giao tranh (dung carry tich luy de luu so nguyen chinh xac).
 *  - Tam dung hoi phuc khi: dang tu Laser [Z], dang thi trien Tenrai [B], hoac dang Photon Glide [F].
 *  - Thuong danh trung: M1 +8 (gioi han +16/2s), Skill +4/muc tieu duy nhat (gioi han +20/cast), Reflex +15 (CD 6s), Diet Mark +12.
 */
public final class PhotonEnergyManager {
    private static final Map<UUID, Double> REGEN_CARRY = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> CAST_REWARD_USED = new ConcurrentHashMap<>();

    public static final int[] LASER_STAGE_COSTS = {30, 60, 100, 155, 230};

    private PhotonEnergyManager() {}

    public static void markInCombat(IPikaData data) {
        data.setCombatTimerTicks(200); // 10 seconds in combat
    }

    public static int scaledCost(int baseCost) {
        double mult = MaguConfig.ENERGY_COST_MULTIPLIER.get();
        if (mult <= 0.0) return 0;
        return Math.max(0, (int) Math.round(baseCost * mult));
    }

    public static boolean tickRegen(ServerPlayer player, IPikaData data) {
        if (data.getCombatTimerTicks() > 0) {
            data.setCombatTimerTicks(data.getCombatTimerTicks() - 1);
        }
        if (data.getM1RewardWindowTicks() > 0) {
            data.setM1RewardWindowTicks(data.getM1RewardWindowTicks() - 1);
            if (data.getM1RewardWindowTicks() == 0) {
                data.setM1RewardUsed(0);
            }
        }

        // Disable passive regen during charge, Tenrai, or Photon Glide
        if (data.getZState() == IPikaData.Z_CHARGING || data.getBPhase() > 0 || data.isGlideActive()) {
            return false;
        }

        int maxE = PikaConfig.MAX_ENERGY.get();
        if (data.getPhotonEnergy() >= maxE) return false;

        double perSec = data.getCombatTimerTicks() > 0
                ? PikaConfig.COMBAT_REGEN_PER_SEC.get()
                : PikaConfig.PASSIVE_REGEN_PER_SEC.get();
        double carry = REGEN_CARRY.getOrDefault(player.getUUID(), 0.0) + (perSec / 20.0);
        int whole = (int) Math.floor(carry);
        if (whole > 0) {
            carry -= whole;
            data.setPhotonEnergy(data.getPhotonEnergy() + whole);
            REGEN_CARRY.put(player.getUUID(), carry);
            return true;
        }
        REGEN_CARRY.put(player.getUUID(), carry);
        return false;
    }

    public static boolean canAfford(IPikaData data, int baseCost) {
        return data.getPhotonEnergy() >= scaledCost(baseCost);
    }

    public static boolean trySpend(ServerPlayer player, IPikaData data, int baseCost, boolean notify) {
        int cost = scaledCost(baseCost);
        if (data.getPhotonEnergy() < cost) {
            if (notify) {
                player.displayClientMessage(Component.literal(
                        String.format("Khong du Photon Energy! (Can %d / Hien co %d)", cost, data.getPhotonEnergy()))
                        .withStyle(ChatFormatting.RED), true);
                player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 0.55F);
            }
            return false;
        }
        data.setPhotonEnergy(data.getPhotonEnergy() - cost);
        return true;
    }

    /** Tra ve stage cao nhat (1..5) du nang luong cho Laser Finger, hoac 0 neu khong du ca Stage 1! */
    public static int resolveAffordableLaserStage(IPikaData data, int requestedStage) {
        for (int st = Math.min(5, Math.max(1, requestedStage)); st >= 1; st--) {
            if (canAfford(data, LASER_STAGE_COSTS[st - 1])) return st;
        }
        return 0;
    }

    public static void rewardM1Hit(IPikaData data) {
        markInCombat(data);
        if (data.getM1RewardWindowTicks() <= 0) {
            data.setM1RewardWindowTicks(40); // 2.0s window
            data.setM1RewardUsed(0);
        }
        int cap = PikaConfig.M1_GAIN_CAP_2S.get();
        int gain = PikaConfig.M1_ENERGY_GAIN.get();
        int room = Math.max(0, cap - data.getM1RewardUsed());
        int award = Math.min(gain, room);
        if (award > 0) {
            data.setM1RewardUsed(data.getM1RewardUsed() + award);
            data.setPhotonEnergy(data.getPhotonEnergy() + award);
        }
    }

    public static void rewardSkillUniqueHit(IPikaData data, int castId) {
        markInCombat(data);
        if (castId <= 0) return;
        int used = CAST_REWARD_USED.getOrDefault(castId, 0);
        int cap = PikaConfig.SKILL_CAST_ENERGY_CAP.get();
        int gain = PikaConfig.SKILL_HIT_ENERGY_GAIN.get();
        int award = Math.min(gain, Math.max(0, cap - used));
        if (award > 0) {
            CAST_REWARD_USED.put(castId, used + award);
            data.setPhotonEnergy(data.getPhotonEnergy() + award);
        }
        if (CAST_REWARD_USED.size() > 256) CAST_REWARD_USED.clear();
    }

    public static void rewardReflex(IPikaData data) {
        markInCombat(data);
        data.setPhotonEnergy(data.getPhotonEnergy() + 15);
    }

    public static void rewardMarkedKill(IPikaData data) {
        markInCombat(data);
        data.setPhotonEnergy(data.getPhotonEnergy() + 12);
    }

    public static void clearPlayerState(UUID uuid) {
        REGEN_CARRY.remove(uuid);
    }
}
