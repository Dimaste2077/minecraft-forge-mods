package com.ronova.mod.network;

import com.ronova.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final int denialCdSec;
    private final float shadowSec;
    private final float wingsSec;
    private final int skillCdSec;
    private final int burstCdSec;
    private final int riftCdSec;
    private final float stunSec;

    public HudSyncPacket(boolean hasFullSet, int denialCdSec, float shadowSec, float wingsSec,
                         int skillCdSec, int burstCdSec, int riftCdSec, float stunSec) {
        this.hasFullSet = hasFullSet;
        this.denialCdSec = denialCdSec;
        this.shadowSec = shadowSec;
        this.wingsSec = wingsSec;
        this.skillCdSec = skillCdSec;
        this.burstCdSec = burstCdSec;
        this.riftCdSec = riftCdSec;
        this.stunSec = stunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.denialCdSec = buf.readInt();
        this.shadowSec = buf.readFloat();
        this.wingsSec = buf.readFloat();
        this.skillCdSec = buf.readInt();
        this.burstCdSec = buf.readInt();
        this.riftCdSec = buf.readInt();
        this.stunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeInt(this.denialCdSec);
        buf.writeFloat(this.shadowSec);
        buf.writeFloat(this.wingsSec);
        buf.writeInt(this.skillCdSec);
        buf.writeInt(this.burstCdSec);
        buf.writeInt(this.riftCdSec);
        buf.writeFloat(this.stunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet,
                msg.denialCdSec,
                msg.shadowSec,
                msg.wingsSec,
                msg.skillCdSec,
                msg.burstCdSec,
                msg.riftCdSec,
                msg.stunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
