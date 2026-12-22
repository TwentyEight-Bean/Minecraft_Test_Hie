package com.hiefruit.network;

import com.hiefruit.HieFruitMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class HieNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HieFruitMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private HieNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(HieInputC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(HieInputC2S::decode).encoder(HieInputC2S::encode).consumerMainThread(HieInputC2S::handle).add();
        CHANNEL.messageBuilder(SyncHieDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncHieDataS2C::decode).encoder(SyncHieDataS2C::encode).consumerMainThread(SyncHieDataS2C::handle).add();
        CHANNEL.messageBuilder(HieEffectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(HieEffectS2C::decode).encoder(HieEffectS2C::encode).consumerMainThread(HieEffectS2C::handle).add();
        CHANNEL.messageBuilder(HieDamageNumberS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(HieDamageNumberS2C::decode).encoder(HieDamageNumberS2C::encode).consumerMainThread(HieDamageNumberS2C::handle).add();
        CHANNEL.messageBuilder(RequestOpenHieConfigC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(RequestOpenHieConfigC2S::decode).encoder(RequestOpenHieConfigC2S::encode).consumerMainThread(RequestOpenHieConfigC2S::handle).add();
        CHANNEL.messageBuilder(OpenHieConfigGuiS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(OpenHieConfigGuiS2C::decode).encoder(OpenHieConfigGuiS2C::encode).consumerMainThread(OpenHieConfigGuiS2C::handle).add();
        CHANNEL.messageBuilder(UpdateHieConfigC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(UpdateHieConfigC2S::decode).encoder(UpdateHieConfigC2S::encode).consumerMainThread(UpdateHieConfigC2S::handle).add();
        CHANNEL.messageBuilder(QuickHieActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(QuickHieActionC2S::decode).encoder(QuickHieActionC2S::encode).consumerMainThread(QuickHieActionC2S::handle).add();
        CHANNEL.messageBuilder(SyncHieClientConfigS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncHieClientConfigS2C::decode).encoder(SyncHieClientConfigS2C::encode).consumerMainThread(SyncHieClientConfigS2C::handle).add();
    }

    public static void sendToServer(Object msg) { CHANNEL.sendToServer(msg); }
    public static void sendToAll(Object msg) { CHANNEL.send(PacketDistributor.ALL.noArg(), msg); }
    public static void sendToPlayer(Object msg, ServerPlayer p) { CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg); }
    public static void sendToTrackingAndSelf(Object msg, ServerPlayer p) { CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), msg); }
    public static void sendNear(Object msg, ServerLevel sl, Vec3 pos, double radius) {
        CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, radius, sl.dimension())), msg);
    }
}
