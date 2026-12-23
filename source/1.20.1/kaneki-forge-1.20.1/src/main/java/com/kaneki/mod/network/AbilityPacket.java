package com.kaneki.mod.network;

import com.kaneki.mod.ability.KanekiAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityPacket {
    // 0 = Toggle Kagune (R), 1 = Quick Leap, 2 = None Are Free (H), 3 = Enraged Centipede (Q/Shift+RMB),
    // 4 = LMB Strike, 5 = Start Leap Aim, 6 = Execute Leap on Release, 7 = Cancel Leap Aim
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
            switch (msg.abilityId) {
                case 0 -> KanekiAbilities.toggleKagune(player);
                case 1 -> KanekiAbilities.activateKaguneLeap(player);
                case 2 -> KanekiAbilities.activateNoneAreFree(player);
                case 3 -> KanekiAbilities.activateEnragedMode(player);
                case 4 -> KanekiAbilities.performBasicTentacleStrike(player);
                case 5 -> KanekiAbilities.startLeapAim(player);
                case 6 -> KanekiAbilities.releaseLeapAim(player);
                case 7 -> KanekiAbilities.cancelLeapAim(player);
                default -> {}
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
