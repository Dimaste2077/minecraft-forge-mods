package com.arlecchino.mod.network;

import com.arlecchino.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final int passiveCdSec;
    private final float masqueSec;
    private final int skillCdSec;
    private final int burstCdSec;
    private final int throwCdSec;
    private final boolean holdingScythe;
    private final float stunSec;

    public HudSyncPacket(boolean hasFullSet, int passiveCdSec, float masqueSec,
                         int skillCdSec, int burstCdSec, int throwCdSec, boolean holdingScythe,
                         float stunSec) {
        this.hasFullSet = hasFullSet;
        this.passiveCdSec = passiveCdSec;
        this.masqueSec = masqueSec;
        this.skillCdSec = skillCdSec;
        this.burstCdSec = burstCdSec;
        this.throwCdSec = throwCdSec;
        this.holdingScythe = holdingScythe;
        this.stunSec = stunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.passiveCdSec = buf.readInt();
        this.masqueSec = buf.readFloat();
        this.skillCdSec = buf.readInt();
        this.burstCdSec = buf.readInt();
        this.throwCdSec = buf.readInt();
        this.holdingScythe = buf.readBoolean();
        this.stunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeInt(this.passiveCdSec);
        buf.writeFloat(this.masqueSec);
        buf.writeInt(this.skillCdSec);
        buf.writeInt(this.burstCdSec);
        buf.writeInt(this.throwCdSec);
        buf.writeBoolean(this.holdingScythe);
        buf.writeFloat(this.stunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet,
                msg.passiveCdSec,
                msg.masqueSec,
                msg.skillCdSec,
                msg.burstCdSec,
                msg.throwCdSec,
                msg.holdingScythe,
                msg.stunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
