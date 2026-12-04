package com.juggernaut.mod.network;

import com.juggernaut.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final int passiveCdSec;
    private final float furySec;
    private final int furyCdSec;
    private final int wardCdSec;
    private final int omniCdSec;
    private final int critCount;
    private final boolean holdingBlade;
    private final float stunSec;
    private final float ownStunSec;

    public HudSyncPacket(boolean hasFullSet, int passiveCdSec, float furySec, int furyCdSec,
                         int wardCdSec, int omniCdSec, int critCount, boolean holdingBlade,
                         float stunSec, float ownStunSec) {
        this.hasFullSet = hasFullSet;
        this.passiveCdSec = passiveCdSec;
        this.furySec = furySec;
        this.furyCdSec = furyCdSec;
        this.wardCdSec = wardCdSec;
        this.omniCdSec = omniCdSec;
        this.critCount = critCount;
        this.holdingBlade = holdingBlade;
        this.stunSec = stunSec;
        this.ownStunSec = ownStunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.passiveCdSec = buf.readInt();
        this.furySec = buf.readFloat();
        this.furyCdSec = buf.readInt();
        this.wardCdSec = buf.readInt();
        this.omniCdSec = buf.readInt();
        this.critCount = buf.readInt();
        this.holdingBlade = buf.readBoolean();
        this.stunSec = buf.readFloat();
        this.ownStunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeInt(this.passiveCdSec);
        buf.writeFloat(this.furySec);
        buf.writeInt(this.furyCdSec);
        buf.writeInt(this.wardCdSec);
        buf.writeInt(this.omniCdSec);
        buf.writeInt(this.critCount);
        buf.writeBoolean(this.holdingBlade);
        buf.writeFloat(this.stunSec);
        buf.writeFloat(this.ownStunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet, msg.passiveCdSec, msg.furySec, msg.furyCdSec,
                msg.wardCdSec, msg.omniCdSec, msg.critCount, msg.holdingBlade,
                msg.stunSec, msg.ownStunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
