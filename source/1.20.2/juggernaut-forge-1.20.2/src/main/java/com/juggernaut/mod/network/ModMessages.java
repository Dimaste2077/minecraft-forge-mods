package com.juggernaut.mod.network;

import com.juggernaut.mod.JuggernautMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public class ModMessages {
    private static final int PROTOCOL_VERSION = 1;
    public static final SimpleChannel INSTANCE = ChannelBuilder
            .named(new ResourceLocation(JuggernautMod.MODID, "main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel();

    private static int packetId = 0;

    public static void register() {
        INSTANCE.messageBuilder(AbilityPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AbilityPacket::encode)
                .decoder(AbilityPacket::new)
                .consumerMainThread(AbilityPacket::handle)
                .add();

        INSTANCE.messageBuilder(HudSyncPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HudSyncPacket::encode)
                .decoder(HudSyncPacket::new)
                .consumerMainThread(HudSyncPacket::handle)
                .add();
    }

    public static void sendToServer(Object message) {
        INSTANCE.send(message, PacketDistributor.SERVER.noArg());
    }

    public static void sendToPlayer(Object message, ServerPlayer player) {
        INSTANCE.send(message, PacketDistributor.PLAYER.with(player));
    }
}
