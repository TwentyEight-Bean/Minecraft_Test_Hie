package com.pikafruit.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * 14 am thanh dac trung cua Pika Pika no Mi (su dung SoundEvents vanilla MC 1.20.1 xep lop — da ghi ro trong PIKA_ASSET_MANIFEST.md).
 */
public final class PikaAudio {
    private PikaAudio() {}

    public static void playChargeStage(ServerLevel sl, Vec3 pos, int stage) {
        float pitch = 0.72F + (stage - 1) * 0.22F;
        float vol = 0.9F + (stage - 1) * 0.25F;
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, vol, pitch);
        if (stage >= 3) {
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, vol * 0.85F, pitch);
        }
        if (stage >= 4) {
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, vol * 0.9F, 1.15F + (stage - 4) * 0.2F);
        }
    }

    public static void playLaserRelease(ServerLevel sl, Vec3 pos, int stage) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F + stage * 0.25F, 1.55F - stage * 0.12F);
        if (stage >= 3) {
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F + stage * 0.35F, 1.35F - stage * 0.12F);
        }
    }

    public static void playLaserImpact(ServerLevel sl, Vec3 pos, int stage) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.1F + stage * 0.45F, 1.45F - stage * 0.16F);
        if (stage >= 4) {
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.2F, 1.15F);
        }
    }

    public static void playTeleport(ServerLevel sl, Vec3 pos) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.25F, 1.65F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.85F);
    }

    public static void playLightSword(ServerLevel sl, Vec3 pos, float pitch) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.35F, pitch);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.95F, pitch + 0.35F);
    }

    public static void playPortalOpen(ServerLevel sl, Vec3 pos) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.4F, 1.55F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2F, 1.45F);
    }

    public static void playTenraiCharge(ServerLevel sl, Vec3 pos, int phaseCue) {
        float pitch = 0.78F + phaseCue * 0.25F;
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.6F, pitch);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.4F, pitch + 0.3F);
        if (phaseCue >= 2) {
            sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.8F, 0.70F + phaseCue * 0.12F);
        }
    }

    public static void playTenraiRelease(ServerLevel sl, Vec3 pos) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.6F, 0.95F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.4F, 0.85F);
    }

    public static void playTenraiImpact(ServerLevel sl, Vec3 pos) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.8F, 0.60F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.6F, 0.55F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 3.6F, 0.65F);
    }

    public static void playCloneAttack(ServerLevel sl, Vec3 pos) {
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.3F, 1.55F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.1F, 1.45F);
    }
}
