package com.raiden.mod.network;

import com.raiden.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final int passiveCdSec;
    private final float stormSec;
    private final float eyeSec;
    private final float burstSec;
    private final int eyeCdSec;
    private final int burstCdSec;
    private final int chakraStacks;
    private final int skyStacks;
    private final boolean holdingSword;
    private final float stunSec;

    public HudSyncPacket(boolean hasFullSet, int passiveCdSec, float stormSec, float eyeSec, float burstSec,
                         int eyeCdSec, int burstCdSec, int chakraStacks, int skyStacks, boolean holdingSword,
                         float stunSec) {
        this.hasFullSet = hasFullSet;
        this.passiveCdSec = passiveCdSec;
        this.stormSec = stormSec;
        this.eyeSec = eyeSec;
        this.burstSec = burstSec;
        this.eyeCdSec = eyeCdSec;
        this.burstCdSec = burstCdSec;
        this.chakraStacks = chakraStacks;
        this.skyStacks = skyStacks;
        this.holdingSword = holdingSword;
        this.stunSec = stunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.passiveCdSec = buf.readInt();
        this.stormSec = buf.readFloat();
        this.eyeSec = buf.readFloat();
        this.burstSec = buf.readFloat();
        this.eyeCdSec = buf.readInt();
        this.burstCdSec = buf.readInt();
        this.chakraStacks = buf.readInt();
        this.skyStacks = buf.readInt();
        this.holdingSword = buf.readBoolean();
        this.stunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeInt(this.passiveCdSec);
        buf.writeFloat(this.stormSec);
        buf.writeFloat(this.eyeSec);
        buf.writeFloat(this.burstSec);
        buf.writeInt(this.eyeCdSec);
        buf.writeInt(this.burstCdSec);
        buf.writeInt(this.chakraStacks);
        buf.writeInt(this.skyStacks);
        buf.writeBoolean(this.holdingSword);
        buf.writeFloat(this.stunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet,
                msg.passiveCdSec,
                msg.stormSec,
                msg.eyeSec,
                msg.burstSec,
                msg.eyeCdSec,
                msg.burstCdSec,
                msg.chakraStacks,
                msg.skyStacks,
                msg.holdingSword,
                msg.stunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
