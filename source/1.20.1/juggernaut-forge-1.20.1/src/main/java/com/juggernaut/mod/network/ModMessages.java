package com.juggernaut.mod.network;

import com.juggernaut.mod.JuggernautMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModMessages {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(JuggernautMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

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
        INSTANCE.sendToServer(message);
    }

    public static void sendToPlayer(Object message, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
