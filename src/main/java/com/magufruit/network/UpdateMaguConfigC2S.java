package com.magufruit.network;

import com.magufruit.config.MaguConfig;
import com.magufruit.config.SkillBalanceConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class UpdateMaguConfigC2S {
    private final float damageMultiplier, cooldownMultiplier, heatGainMultiplier, energyCostMultiplier, destructionScale;
    private final int destructionLevel, cameraShakePercent;
    private final boolean protectTileEntities, realFire, showDamageNumbers, hudLeftSide, epicFightYieldM1;
    private final String skillOverrides;

    public UpdateMaguConfigC2S(float damageMultiplier, float cooldownMultiplier, float heatGainMultiplier,
                               float energyCostMultiplier, int destructionLevel, float destructionScale,
                               boolean protectTileEntities, int cameraShakePercent, boolean realFire,
                               boolean showDamageNumbers, boolean hudLeftSide, boolean epicFightYieldM1,
                               String skillOverrides) {
        this.damageMultiplier = damageMultiplier; this.cooldownMultiplier = cooldownMultiplier;
        this.heatGainMultiplier = heatGainMultiplier; this.energyCostMultiplier = energyCostMultiplier;
        this.destructionLevel = destructionLevel; this.destructionScale = destructionScale;
        this.protectTileEntities = protectTileEntities; this.cameraShakePercent = cameraShakePercent;
        this.realFire = realFire; this.showDamageNumbers = showDamageNumbers;
        this.hudLeftSide = hudLeftSide; this.epicFightYieldM1 = epicFightYieldM1;
        this.skillOverrides = skillOverrides != null ? skillOverrides : "";
    }

    public static void encode(UpdateMaguConfigC2S m, FriendlyByteBuf buf) {
        buf.writeFloat(m.damageMultiplier); buf.writeFloat(m.cooldownMultiplier);
        buf.writeFloat(m.heatGainMultiplier); buf.writeFloat(m.energyCostMultiplier);
        buf.writeVarInt(m.destructionLevel); buf.writeFloat(m.destructionScale);
        buf.writeBoolean(m.protectTileEntities); buf.writeVarInt(m.cameraShakePercent);
        buf.writeBoolean(m.realFire); buf.writeBoolean(m.showDamageNumbers);
        buf.writeBoolean(m.hudLeftSide); buf.writeBoolean(m.epicFightYieldM1);
        buf.writeUtf(m.skillOverrides, 4096);
    }

    public static UpdateMaguConfigC2S decode(FriendlyByteBuf buf) {
        return new UpdateMaguConfigC2S(
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readVarInt(), buf.readFloat(), buf.readBoolean(), buf.readVarInt(),
                buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(),
                buf.readUtf(4096));
    }

    public static void handle(UpdateMaguConfigC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            boolean canEdit = player.hasPermissions(2)
                    || (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile()));
            if (!canEdit) {
                player.displayClientMessage(Component.literal("[Yonko Control] Can quyen OP de luu cai dat!").withStyle(ChatFormatting.RED), false);
            } else {
                MaguConfig.DAMAGE_MULTIPLIER.set(Math.round(Mth.clamp(m.damageMultiplier, 0.25F, 5.0F) * 100.0) / 100.0);
                MaguConfig.COOLDOWN_MULTIPLIER.set(Math.round(Mth.clamp(m.cooldownMultiplier, 0.10F, 3.0F) * 100.0) / 100.0);
                MaguConfig.HEAT_GAIN_MULTIPLIER.set(Math.round(Mth.clamp(m.heatGainMultiplier, 0.50F, 4.0F) * 100.0) / 100.0);
                MaguConfig.ENERGY_COST_MULTIPLIER.set(Math.round(Mth.clamp(m.energyCostMultiplier, 0.0F, 2.5F) * 100.0) / 100.0);
                MaguConfig.DESTRUCTION_LEVEL.set(Mth.clamp(m.destructionLevel, MaguConfig.DEST_OFF, MaguConfig.DEST_BRUTAL));
                MaguConfig.DESTRUCTION_SCALE.set(Math.round(Mth.clamp(m.destructionScale, 0.25F, 2.0F) * 100.0) / 100.0);
                MaguConfig.PROTECT_TILE_ENTITIES.set(m.protectTileEntities);
                int sh = Mth.clamp(m.cameraShakePercent, 0, 100);
                MaguConfig.CAMERA_SHAKE_PERCENT.set(sh);
                MaguConfig.REAL_FIRE.set(m.realFire);
                MaguConfig.SHOW_DAMAGE_NUMBERS.set(m.showDamageNumbers);
                MaguConfig.HUD_LEFT_SIDE.set(m.hudLeftSide);
                MaguConfig.EPIC_FIGHT_YIELD_M1.set(m.epicFightYieldM1);

                SkillBalanceConfig.deserialize(m.skillOverrides);
                String normalized = SkillBalanceConfig.serialize();
                MaguConfig.SKILL_OVERRIDES.set(normalized);
                MaguConfig.COMMON_SPEC.save();

                MaguNetwork.sendToAll(new SyncClientConfigS2C(sh, m.hudLeftSide, m.epicFightYieldM1, normalized));
                player.displayClientMessage(Component.literal("[Yonko Control] Da luu cau hinh & chi so tung ky nang thanh cong!").withStyle(ChatFormatting.GOLD), false);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
