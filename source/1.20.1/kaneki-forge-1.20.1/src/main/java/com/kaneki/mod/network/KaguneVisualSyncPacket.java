package com.kaneki.mod.network;

import com.kaneki.mod.ability.KaguneAnimState;
import com.kaneki.mod.client.ClientKaguneVisualState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class KaguneVisualSyncPacket {
    private final int entityId;
    private final boolean kaguneActive;
    private final boolean enragedActive;
    private final int animStateOrdinal;
    private final int animDurationTicks;
    private final boolean hasTarget;
    private final double targetX;
    private final double targetY;
    private final double targetZ;

    public KaguneVisualSyncPacket(int entityId, boolean kaguneActive, boolean enragedActive,
                                  KaguneAnimState animState, int animDurationTicks,
                                  boolean hasTarget, double targetX, double targetY, double targetZ) {
        this.entityId = entityId;
        this.kaguneActive = kaguneActive;
        this.enragedActive = enragedActive;
        this.animStateOrdinal = animState != null ? animState.ordinal() : KaguneAnimState.IDLE.ordinal();
        this.animDurationTicks = animDurationTicks;
        this.hasTarget = hasTarget;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
    }

    public KaguneVisualSyncPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readInt();
        this.kaguneActive = buf.readBoolean();
        this.enragedActive = buf.readBoolean();
        this.animStateOrdinal = buf.readInt();
        this.animDurationTicks = buf.readInt();
        this.hasTarget = buf.readBoolean();
        if (this.hasTarget) {
            this.targetX = buf.readDouble();
            this.targetY = buf.readDouble();
            this.targetZ = buf.readDouble();
        } else {
            this.targetX = 0.0;
            this.targetY = 0.0;
            this.targetZ = 0.0;
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeBoolean(this.kaguneActive);
        buf.writeBoolean(this.enragedActive);
        buf.writeInt(this.animStateOrdinal);
        buf.writeInt(this.animDurationTicks);
        buf.writeBoolean(this.hasTarget);
        if (this.hasTarget) {
            buf.writeDouble(this.targetX);
            buf.writeDouble(this.targetY);
            buf.writeDouble(this.targetZ);
        }
    }

    public static void handle(KaguneVisualSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientKaguneVisualState.update(
                msg.entityId,
                msg.kaguneActive,
                msg.enragedActive,
                KaguneAnimState.fromOrdinal(msg.animStateOrdinal),
                msg.animDurationTicks,
                msg.hasTarget,
                msg.targetX,
                msg.targetY,
                msg.targetZ
        ));
        ctx.get().setPacketHandled(true);
    }
}
