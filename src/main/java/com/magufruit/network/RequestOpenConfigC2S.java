package com.magufruit.network;

import com.gurafruit.capability.GuraDataProvider;
import com.hiefruit.capability.HieDataProvider;
import com.magufruit.capability.MaguDataProvider;
import com.magufruit.config.MaguConfig;
import com.magufruit.config.SkillBalanceConfig;
import com.pikafruit.capability.PikaDataProvider;
import com.yonkofruits.core.YonkoCoreProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class RequestOpenConfigC2S {
    public RequestOpenConfigC2S() {}
    public static void encode(RequestOpenConfigC2S msg, FriendlyByteBuf buf) {}
    public static RequestOpenConfigC2S decode(FriendlyByteBuf buf) { return new RequestOpenConfigC2S(); }
    public static void handle(RequestOpenConfigC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) sendOpenGuiTo(player);
        ctx.get().setPacketHandled(true);
    }

    private static int resolveFruitId(ServerPlayer p) {
        if (p.getCapability(MaguDataProvider.MAGU_DATA).map(d -> d.hasFruit()).orElse(false)) return 1;
        if (p.getCapability(GuraDataProvider.GURA_DATA).map(d -> d.hasFruit()).orElse(false)) return 2;
        if (p.getCapability(HieDataProvider.HIE_DATA).map(d -> d.hasFruit()).orElse(false)) return 3;
        if (p.getCapability(PikaDataProvider.PIKA_DATA).map(d -> d.hasFruit()).orElse(false)) return 4;
        return 0;
    }

    public static void sendOpenGuiTo(ServerPlayer player) {
        SkillBalanceConfig.loadFromConfig();
        boolean canEdit = player.hasPermissions(2)
                || (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile()));

        List<OpenConfigGuiS2C.PlayerEntry> entries = new ArrayList<>();
        if (player.getServer() != null) {
            for (ServerPlayer sp : player.getServer().getPlayerList().getPlayers()) {
                int fid = resolveFruitId(sp);
                int en = sp.getCapability(YonkoCoreProvider.CORE_DATA).map(c -> Math.round(c.getEnergy())).orElse(1000);
                entries.add(new OpenConfigGuiS2C.PlayerEntry(sp.getGameProfile().getName(), fid, en));
            }
        }
        if (entries.isEmpty()) {
            int fid = resolveFruitId(player);
            int en = player.getCapability(YonkoCoreProvider.CORE_DATA).map(c -> Math.round(c.getEnergy())).orElse(1000);
            entries.add(new OpenConfigGuiS2C.PlayerEntry(player.getGameProfile().getName(), fid, en));
        }

        MaguNetwork.sendToPlayer(new OpenConfigGuiS2C(
                MaguConfig.DAMAGE_MULTIPLIER.get().floatValue(),
                MaguConfig.COOLDOWN_MULTIPLIER.get().floatValue(),
                MaguConfig.HEAT_GAIN_MULTIPLIER.get().floatValue(),
                MaguConfig.ENERGY_COST_MULTIPLIER.get().floatValue(),
                MaguConfig.DESTRUCTION_LEVEL.get(),
                MaguConfig.DESTRUCTION_SCALE.get().floatValue(),
                MaguConfig.PROTECT_TILE_ENTITIES.get(),
                MaguConfig.CAMERA_SHAKE_PERCENT.get(),
                MaguConfig.REAL_FIRE.get(),
                MaguConfig.SHOW_DAMAGE_NUMBERS.get(),
                MaguConfig.HUD_LEFT_SIDE.get(),
                MaguConfig.EPIC_FIGHT_YIELD_M1.get(),
                canEdit,
                SkillBalanceConfig.serialize(),
                entries
        ), player);
    }
}
