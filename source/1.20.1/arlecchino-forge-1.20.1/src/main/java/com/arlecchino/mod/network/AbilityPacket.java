package com.arlecchino.mod.network;

import com.arlecchino.mod.ability.ArlecchinoAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    private final int abilityId; // 0 = E Skill, 1 = Q Burst, 2 = Throw Scythe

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
                ArlecchinoAbilities.activateAllIsAsh(player);
            } else if (msg.abilityId == 1) {
                ArlecchinoAbilities.activateBalemoonRising(player);
            } else if (msg.abilityId == 2) {
                ArlecchinoAbilities.throwScythe(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
