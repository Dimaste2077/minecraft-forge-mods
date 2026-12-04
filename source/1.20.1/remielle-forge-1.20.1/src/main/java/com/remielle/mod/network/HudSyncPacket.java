package com.remielle.mod.network;

import com.remielle.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final int passiveCdSec;
    private final float wingSec;
    private final int stepCdSec;
    private final int burstCdSec;
    private final int radianceStacks;
    private final boolean flightActive;
    private final boolean dualWielding;
    private final boolean holdingBlade;
    private final float stunSec;
    private final float ownStunSec;

    public HudSyncPacket(boolean hasFullSet, int passiveCdSec, float wingSec, int stepCdSec, int burstCdSec,
                         int radianceStacks, boolean flightActive, boolean dualWielding,
                         boolean holdingBlade, float stunSec, float ownStunSec) {
        this.hasFullSet = hasFullSet;
        this.passiveCdSec = passiveCdSec;
        this.wingSec = wingSec;
        this.stepCdSec = stepCdSec;
        this.burstCdSec = burstCdSec;
        this.radianceStacks = radianceStacks;
        this.flightActive = flightActive;
        this.dualWielding = dualWielding;
        this.holdingBlade = holdingBlade;
        this.stunSec = stunSec;
        this.ownStunSec = ownStunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.passiveCdSec = buf.readInt();
        this.wingSec = buf.readFloat();
        this.stepCdSec = buf.readInt();
        this.burstCdSec = buf.readInt();
        this.radianceStacks = buf.readInt();
        this.flightActive = buf.readBoolean();
        this.dualWielding = buf.readBoolean();
        this.holdingBlade = buf.readBoolean();
        this.stunSec = buf.readFloat();
        this.ownStunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeInt(this.passiveCdSec);
        buf.writeFloat(this.wingSec);
        buf.writeInt(this.stepCdSec);
        buf.writeInt(this.burstCdSec);
        buf.writeInt(this.radianceStacks);
        buf.writeBoolean(this.flightActive);
        buf.writeBoolean(this.dualWielding);
        buf.writeBoolean(this.holdingBlade);
        buf.writeFloat(this.stunSec);
        buf.writeFloat(this.ownStunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet, msg.passiveCdSec, msg.wingSec, msg.stepCdSec, msg.burstCdSec,
                msg.radianceStacks, msg.flightActive, msg.dualWielding, msg.holdingBlade, msg.stunSec, msg.ownStunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
