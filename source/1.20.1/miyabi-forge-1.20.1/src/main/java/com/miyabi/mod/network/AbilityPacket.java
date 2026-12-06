package com.miyabi.mod.network;

import com.miyabi.mod.ability.MiyabiAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    private final int abilityId; // 0 = E Hisetsu, 1 = Special ; Shimotsuki, 2 = Q Lingering Snow

    public AbilityPacket(int abilityId) { this.abilityId = abilityId; }
    public AbilityPacket(FriendlyByteBuf buf) { this.abilityId = buf.readInt(); }
    public void encode(FriendlyByteBuf buf) { buf.writeInt(this.abilityId); }

    public static void handle(AbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (msg.abilityId == 0) MiyabiAbilities.activateHisetsu(player);
            else if (msg.abilityId == 1) MiyabiAbilities.activateShimotsuki(player);
            else if (msg.abilityId == 2) MiyabiAbilities.activateLingeringSnow(player);
        });
        ctx.get().setPacketHandled(true);
    }
}
