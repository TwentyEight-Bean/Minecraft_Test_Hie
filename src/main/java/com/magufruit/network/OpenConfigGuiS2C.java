package com.magufruit.network;

import com.magufruit.client.MaguClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class OpenConfigGuiS2C {
    public static final class PlayerEntry {
        public final String name;
        public final int fruitId; // 0=None, 1=Magu, 2=Gura, 3=Hie, 4=Pika
        public final int energy;

        public PlayerEntry(String name, int fruitId, int energy) {
            this.name = name;
            this.fruitId = fruitId;
            this.energy = energy;
        }
    }

    public final float damageMultiplier, cooldownMultiplier, heatGainMultiplier, energyCostMultiplier, destructionScale;
    public final int destructionLevel, cameraShakePercent;
    public final boolean protectTileEntities, realFire, showDamageNumbers, hudLeftSide, epicFightYieldM1, canEdit;
    public final String skillOverrides;
    public final List<PlayerEntry> players;

    public OpenConfigGuiS2C(float damageMultiplier, float cooldownMultiplier, float heatGainMultiplier,
                            float energyCostMultiplier, int destructionLevel, float destructionScale,
                            boolean protectTileEntities, int cameraShakePercent, boolean realFire,
                            boolean showDamageNumbers, boolean hudLeftSide, boolean epicFightYieldM1, boolean canEdit,
                            String skillOverrides, List<PlayerEntry> players) {
        this.damageMultiplier = damageMultiplier; this.cooldownMultiplier = cooldownMultiplier;
        this.heatGainMultiplier = heatGainMultiplier; this.energyCostMultiplier = energyCostMultiplier;
        this.destructionLevel = destructionLevel; this.destructionScale = destructionScale;
        this.protectTileEntities = protectTileEntities; this.cameraShakePercent = cameraShakePercent;
        this.realFire = realFire; this.showDamageNumbers = showDamageNumbers;
        this.hudLeftSide = hudLeftSide; this.epicFightYieldM1 = epicFightYieldM1; this.canEdit = canEdit;
        this.skillOverrides = skillOverrides != null ? skillOverrides : "";
        this.players = players != null ? players : new ArrayList<>();
    }

    public static void encode(OpenConfigGuiS2C m, FriendlyByteBuf buf) {
        buf.writeFloat(m.damageMultiplier); buf.writeFloat(m.cooldownMultiplier);
        buf.writeFloat(m.heatGainMultiplier); buf.writeFloat(m.energyCostMultiplier);
        buf.writeVarInt(m.destructionLevel); buf.writeFloat(m.destructionScale);
        buf.writeBoolean(m.protectTileEntities); buf.writeVarInt(m.cameraShakePercent);
        buf.writeBoolean(m.realFire); buf.writeBoolean(m.showDamageNumbers);
        buf.writeBoolean(m.hudLeftSide); buf.writeBoolean(m.epicFightYieldM1); buf.writeBoolean(m.canEdit);
        buf.writeUtf(m.skillOverrides, 4096);
        buf.writeVarInt(m.players.size());
        for (PlayerEntry pe : m.players) {
            buf.writeUtf(pe.name, 64);
            buf.writeVarInt(pe.fruitId);
            buf.writeVarInt(pe.energy);
        }
    }

    public static OpenConfigGuiS2C decode(FriendlyByteBuf buf) {
        float dmg = buf.readFloat(), cd = buf.readFloat(), heat = buf.readFloat(), en = buf.readFloat();
        int dLvl = buf.readVarInt(); float dSc = buf.readFloat();
        boolean prot = buf.readBoolean(); int shake = buf.readVarInt();
        boolean rf = buf.readBoolean(), sd = buf.readBoolean(), hl = buf.readBoolean(), ef = buf.readBoolean(), ce = buf.readBoolean();
        String ov = buf.readUtf(4096);
        int cnt = buf.readVarInt();
        List<PlayerEntry> list = new ArrayList<>(Math.min(64, Math.max(0, cnt)));
        for (int i = 0; i < cnt; i++) {
            list.add(new PlayerEntry(buf.readUtf(64), buf.readVarInt(), buf.readVarInt()));
        }
        return new OpenConfigGuiS2C(dmg, cd, heat, en, dLvl, dSc, prot, shake, rf, sd, hl, ef, ce, ov, list);
    }

    public static void handle(OpenConfigGuiS2C m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MaguClientPacketHandler.openConfigGui(m));
        ctx.get().setPacketHandled(true);
    }
}
