package com.ronova.mod.network;

import com.ronova.mod.ability.RonovaAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

public class AbilityPacket {
    private final int abilityId; // 0 = Skill 1 [, 1 = Ult ], 2 = Skill 2 P, 3 = Basic Eye Bolt LMB

    public AbilityPacket(int abilityId) {
        this.abilityId = abilityId;
    }

    public AbilityPacket(FriendlyByteBuf buf) {
        this.abilityId = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.abilityId);
    }

    public static void handle(AbilityPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            if (msg.abilityId == 0) {
                RonovaAbilities.activateCrimsonRiftGaze(player);
            } else if (msg.abilityId == 1) {
                RonovaAbilities.activateDeathEdict(player);
            } else if (msg.abilityId == 2) {
                RonovaAbilities.activateWatchersRift(player);
            } else if (msg.abilityId == 3) {
                RonovaAbilities.activateBasicEyeBolt(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
