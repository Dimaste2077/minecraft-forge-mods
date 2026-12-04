package com.doomslayer.mod.network;

import com.doomslayer.mod.ability.DoomAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    // 0 = E Slam, 1 = H Chain, 2 = Q Aim Start, 3 = Q Aim Release (Dash 30m), 4 = Hellish Fury
    private final int abilityId;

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
            if (DoomAbilities.isStunned(player) && msg.abilityId != 3) {
                return;
            }
            switch (msg.abilityId) {
                case 0 -> DoomAbilities.activateHellfireSlam(player);
                case 1 -> DoomAbilities.activateChainHook(player);
                case 2 -> DoomAbilities.startChargeAim(player);
                case 3 -> DoomAbilities.releaseChargeDash(player);
                case 4 -> DoomAbilities.activateHellishFury(player);
                default -> {}
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
