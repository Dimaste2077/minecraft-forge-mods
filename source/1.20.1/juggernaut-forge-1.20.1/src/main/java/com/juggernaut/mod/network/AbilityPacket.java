package com.juggernaut.mod.network;

import com.juggernaut.mod.ability.JuggernautAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    private final int action;

    public AbilityPacket(int action) {
        this.action = action;
    }

    public AbilityPacket(FriendlyByteBuf buf) {
        this.action = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.action);
    }

    public static void handle(AbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            switch (msg.action) {
                case 0 -> JuggernautAbilities.activateBladeFury(player);
                case 1 -> JuggernautAbilities.summonHealingWard(player);
                case 2 -> JuggernautAbilities.activateOmnislash(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
