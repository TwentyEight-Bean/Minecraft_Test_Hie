package com.magufruit.network;

import com.gurafruit.network.GuraEffectS2C;
import com.gurafruit.network.GuraInputC2S;
import com.gurafruit.network.SyncGuraDataS2C;
import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieInputC2S;
import com.hiefruit.network.SyncHieDataS2C;
import com.magufruit.MaguFruitMod;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.network.PikaInputC2S;
import com.pikafruit.network.SyncPikaDataS2C;
import com.yonkofruits.core.SyncYonkoCoreS2C;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class MaguNetwork {
    private static final String PROTOCOL = "6";
    public static SimpleChannel CHANNEL;
    private static int id = 0;

    private MaguNetwork() {}

    public static void register() {
        CHANNEL = NetworkRegistry.newSimpleChannel(
                new ResourceLocation(MaguFruitMod.MOD_ID, "main"),
                () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

        CHANNEL.messageBuilder(SyncYonkoCoreS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncYonkoCoreS2C::decode).encoder(SyncYonkoCoreS2C::encode).consumerMainThread(SyncYonkoCoreS2C::handle).add();
        CHANNEL.messageBuilder(MaguInputC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(MaguInputC2S::decode).encoder(MaguInputC2S::encode).consumerMainThread(MaguInputC2S::handle).add();
        CHANNEL.messageBuilder(SyncMaguDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncMaguDataS2C::decode).encoder(SyncMaguDataS2C::encode).consumerMainThread(SyncMaguDataS2C::handle).add();
        CHANNEL.messageBuilder(MaguEffectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(MaguEffectS2C::decode).encoder(MaguEffectS2C::encode).consumerMainThread(MaguEffectS2C::handle).add();
        CHANNEL.messageBuilder(GuraInputC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(GuraInputC2S::decode).encoder(GuraInputC2S::encode).consumerMainThread(GuraInputC2S::handle).add();
        CHANNEL.messageBuilder(SyncGuraDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncGuraDataS2C::decode).encoder(SyncGuraDataS2C::encode).consumerMainThread(SyncGuraDataS2C::handle).add();
        CHANNEL.messageBuilder(GuraEffectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(GuraEffectS2C::decode).encoder(GuraEffectS2C::encode).consumerMainThread(GuraEffectS2C::handle).add();
        CHANNEL.messageBuilder(HieInputC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(HieInputC2S::decode).encoder(HieInputC2S::encode).consumerMainThread(HieInputC2S::handle).add();
        CHANNEL.messageBuilder(SyncHieDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncHieDataS2C::decode).encoder(SyncHieDataS2C::encode).consumerMainThread(SyncHieDataS2C::handle).add();
        CHANNEL.messageBuilder(HieEffectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(HieEffectS2C::decode).encoder(HieEffectS2C::encode).consumerMainThread(HieEffectS2C::handle).add();
        CHANNEL.messageBuilder(PikaInputC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(PikaInputC2S::decode).encoder(PikaInputC2S::encode).consumerMainThread(PikaInputC2S::handle).add();
        CHANNEL.messageBuilder(SyncPikaDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncPikaDataS2C::decode).encoder(SyncPikaDataS2C::encode).consumerMainThread(SyncPikaDataS2C::handle).add();
        CHANNEL.messageBuilder(PikaEffectS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(PikaEffectS2C::decode).encoder(PikaEffectS2C::encode).consumerMainThread(PikaEffectS2C::handle).add();
        CHANNEL.messageBuilder(RequestOpenConfigC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(RequestOpenConfigC2S::decode).encoder(RequestOpenConfigC2S::encode).consumerMainThread(RequestOpenConfigC2S::handle).add();
        CHANNEL.messageBuilder(OpenConfigGuiS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(OpenConfigGuiS2C::decode).encoder(OpenConfigGuiS2C::encode).consumerMainThread(OpenConfigGuiS2C::handle).add();
        CHANNEL.messageBuilder(UpdateMaguConfigC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(UpdateMaguConfigC2S::decode).encoder(UpdateMaguConfigC2S::encode).consumerMainThread(UpdateMaguConfigC2S::handle).add();
        CHANNEL.messageBuilder(QuickFruitActionC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .decoder(QuickFruitActionC2S::decode).encoder(QuickFruitActionC2S::encode).consumerMainThread(QuickFruitActionC2S::handle).add();
        CHANNEL.messageBuilder(MaguDamageNumberS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(MaguDamageNumberS2C::decode).encoder(MaguDamageNumberS2C::encode).consumerMainThread(MaguDamageNumberS2C::handle).add();
        CHANNEL.messageBuilder(SyncClientConfigS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncClientConfigS2C::decode).encoder(SyncClientConfigS2C::encode).consumerMainThread(SyncClientConfigS2C::handle).add();
    }

    public static void sendToServer(Object msg) { CHANNEL.sendToServer(msg); }
    public static void sendToAll(Object msg) { CHANNEL.send(PacketDistributor.ALL.noArg(), msg); }
    public static void sendToPlayer(Object msg, ServerPlayer p) { CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg); }
    public static void sendToTrackingAndSelf(Object msg, ServerPlayer p) { CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), msg); }
    public static void sendNear(Object msg, ServerLevel sl, Vec3 pos, double r) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, r, sl.dimension())), msg);
    }
}
