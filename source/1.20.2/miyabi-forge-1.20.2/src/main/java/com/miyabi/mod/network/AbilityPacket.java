package com.miyabi.mod.network;

import com.miyabi.mod.ability.MiyabiAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

public class AbilityPacket {
    private final int abilityId;

    public AbilityPacket(int abilityId) { this.abilityId = abilityId; }
    public AbilityPacket(FriendlyByteBuf buf) { this.abilityId = buf.readInt(); }
    public void encode(FriendlyByteBuf buf) { buf.writeInt(this.abilityId); }

    public static void handle(AbilityPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            if (msg.abilityId == 0) MiyabiAbilities.activateHisetsu(player);
            else if (msg.abilityId == 1) MiyabiAbilities.activateShimotsuki(player);
            else if (msg.abilityId == 2) MiyabiAbilities.activateLingeringSnow(player);
        });
        ctx.setPacketHandled(true);
    }
}
