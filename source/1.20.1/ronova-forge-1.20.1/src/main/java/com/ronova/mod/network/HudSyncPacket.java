package com.ronova.mod.network;

import com.ronova.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final int passiveCdSec;
    private final float shadowSec;
    private final float wingsSec;
    private final int skillCdSec;
    private final int burstCdSec;
    private final int riftCdSec;
    private final boolean holdingRelic;
    private final float stunSec;

    public HudSyncPacket(boolean hasFullSet, int passiveCdSec, float shadowSec, float wingsSec,
                         int skillCdSec, int burstCdSec, int riftCdSec, boolean holdingRelic, float stunSec) {
        this.hasFullSet = hasFullSet;
        this.passiveCdSec = passiveCdSec;
        this.shadowSec = shadowSec;
        this.wingsSec = wingsSec;
        this.skillCdSec = skillCdSec;
        this.burstCdSec = burstCdSec;
        this.riftCdSec = riftCdSec;
        this.holdingRelic = holdingRelic;
        this.stunSec = stunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.passiveCdSec = buf.readInt();
        this.shadowSec = buf.readFloat();
        this.wingsSec = buf.readFloat();
        this.skillCdSec = buf.readInt();
        this.burstCdSec = buf.readInt();
        this.riftCdSec = buf.readInt();
        this.holdingRelic = buf.readBoolean();
        this.stunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeInt(this.passiveCdSec);
        buf.writeFloat(this.shadowSec);
        buf.writeFloat(this.wingsSec);
        buf.writeInt(this.skillCdSec);
        buf.writeInt(this.burstCdSec);
        buf.writeInt(this.riftCdSec);
        buf.writeBoolean(this.holdingRelic);
        buf.writeFloat(this.stunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet,
                msg.passiveCdSec,
                msg.shadowSec,
                msg.wingsSec,
                msg.skillCdSec,
                msg.burstCdSec,
                msg.riftCdSec,
                msg.holdingRelic,
                msg.stunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
