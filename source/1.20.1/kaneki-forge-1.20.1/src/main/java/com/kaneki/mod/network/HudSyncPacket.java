package com.kaneki.mod.network;

import com.kaneki.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final boolean holdingKagune;
    private final boolean kaguneActive;
    private final float enragedSec;
    private final int rcCells;
    private final int passiveCdSec;
    private final int leapCharges;
    private final int leapMaxCharges;
    private final int leapCdSec;
    private final float leapChainSec;
    private final int entwinedStacks;
    private final boolean hasMarkedTarget;
    private final int whipCdSec;
    private final int enragedCdSec;
    private final float stunSec;
    private final boolean leapAiming;

    public HudSyncPacket(boolean hasFullSet, boolean holdingKagune, boolean kaguneActive,
                         float enragedSec, int rcCells, int passiveCdSec,
                         int leapCharges, int leapMaxCharges, int leapCdSec, float leapChainSec,
                         int entwinedStacks, boolean hasMarkedTarget,
                         int whipCdSec, int enragedCdSec, float stunSec,
                         boolean leapAiming) {
        this.hasFullSet = hasFullSet;
        this.holdingKagune = holdingKagune;
        this.kaguneActive = kaguneActive;
        this.enragedSec = enragedSec;
        this.rcCells = rcCells;
        this.passiveCdSec = passiveCdSec;
        this.leapCharges = leapCharges;
        this.leapMaxCharges = leapMaxCharges;
        this.leapCdSec = leapCdSec;
        this.leapChainSec = leapChainSec;
        this.entwinedStacks = entwinedStacks;
        this.hasMarkedTarget = hasMarkedTarget;
        this.whipCdSec = whipCdSec;
        this.enragedCdSec = enragedCdSec;
        this.stunSec = stunSec;
        this.leapAiming = leapAiming;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.holdingKagune = buf.readBoolean();
        this.kaguneActive = buf.readBoolean();
        this.enragedSec = buf.readFloat();
        this.rcCells = buf.readInt();
        this.passiveCdSec = buf.readInt();
        this.leapCharges = buf.readInt();
        this.leapMaxCharges = buf.readInt();
        this.leapCdSec = buf.readInt();
        this.leapChainSec = buf.readFloat();
        this.entwinedStacks = buf.readInt();
        this.hasMarkedTarget = buf.readBoolean();
        this.whipCdSec = buf.readInt();
        this.enragedCdSec = buf.readInt();
        this.stunSec = buf.readFloat();
        this.leapAiming = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeBoolean(this.holdingKagune);
        buf.writeBoolean(this.kaguneActive);
        buf.writeFloat(this.enragedSec);
        buf.writeInt(this.rcCells);
        buf.writeInt(this.passiveCdSec);
        buf.writeInt(this.leapCharges);
        buf.writeInt(this.leapMaxCharges);
        buf.writeInt(this.leapCdSec);
        buf.writeFloat(this.leapChainSec);
        buf.writeInt(this.entwinedStacks);
        buf.writeBoolean(this.hasMarkedTarget);
        buf.writeInt(this.whipCdSec);
        buf.writeInt(this.enragedCdSec);
        buf.writeFloat(this.stunSec);
        buf.writeBoolean(this.leapAiming);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet,
                msg.holdingKagune,
                msg.kaguneActive,
                msg.enragedSec,
                msg.rcCells,
                msg.passiveCdSec,
                msg.leapCharges,
                msg.leapMaxCharges,
                msg.leapCdSec,
                msg.leapChainSec,
                msg.entwinedStacks,
                msg.hasMarkedTarget,
                msg.whipCdSec,
                msg.enragedCdSec,
                msg.stunSec,
                msg.leapAiming
        ));
        ctx.get().setPacketHandled(true);
    }
}
