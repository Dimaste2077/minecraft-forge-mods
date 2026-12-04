package com.raiden.mod.network;

import com.raiden.mod.ability.RaidenAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    private final int abilityId; // 0 = E Skill, 1 = Q Burst, 2 = Heavenly Descent (5 stacks)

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
                RaidenAbilities.activateStormyJudgment(player);
            } else if (msg.abilityId == 1) {
                RaidenAbilities.activateMusouShinsetsu(player);
            } else if (msg.abilityId == 2) {
                RaidenAbilities.triggerHeavenlyDescent(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
