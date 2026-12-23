package com.remielle.mod.network;

import com.remielle.mod.ability.RemielleAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    private final int abilityId; // 0 = Crescent Step (E), 1 = Luminize Burst (Q), 2 = Winged Flight / Entry (O)

    public AbilityPacket(int abilityId) {
        this.abilityId = abilityId;
    }

    public AbilityPacket(FriendlyByteBuf buf) {
        this.abilityId = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(abilityId);
    }

    public static void handle(AbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (msg.abilityId == 0) {
                RemielleAbilities.activateCrescentStep(player);
            } else if (msg.abilityId == 1) {
                RemielleAbilities.activateLuminizeBurst(player);
            } else if (msg.abilityId == 2) {
                RemielleAbilities.triggerWingedFlight(player);
            } else if (msg.abilityId == 3) {
                RemielleAbilities.performLunarAirDash(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
