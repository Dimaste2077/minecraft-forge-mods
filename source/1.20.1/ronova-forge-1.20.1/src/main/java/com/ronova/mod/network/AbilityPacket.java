package com.ronova.mod.network;

import com.ronova.mod.ability.RonovaAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    private final int abilityId; // 0 = E Gaze, 1 = Q Death Edict, 2 = P Watcher's Rift

    public AbilityPacket(int abilityId) {
        this.abilityId = abilityId;
    }

    public AbilityPacket(FriendlyByteBuf buf) {
        this.abilityId = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.abilityId);
    }

    public static void handle(AbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (msg.abilityId == 0) {
                RonovaAbilities.activateCrimsonRiftGaze(player);
            } else if (msg.abilityId == 1) {
                RonovaAbilities.activateDeathEdict(player);
            } else if (msg.abilityId == 2) {
                RonovaAbilities.activateWatchersRift(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
