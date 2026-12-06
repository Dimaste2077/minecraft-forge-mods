package com.miyabi.mod.network;

import com.miyabi.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean hasFullSet;
    private final int frostStacks;
    private final boolean deflectActive;
    private final float auraSec;
    private final int skillCdSec;
    private final int shimotsukiCdSec;
    private final int burstCdSec;
    private final boolean holdingKatana;
    private final float stunSec;

    public HudSyncPacket(boolean hasFullSet, int frostStacks, boolean deflectActive, float auraSec,
                         int skillCdSec, int shimotsukiCdSec, int burstCdSec, boolean holdingKatana, float stunSec) {
        this.hasFullSet = hasFullSet;
        this.frostStacks = frostStacks;
        this.deflectActive = deflectActive;
        this.auraSec = auraSec;
        this.skillCdSec = skillCdSec;
        this.shimotsukiCdSec = shimotsukiCdSec;
        this.burstCdSec = burstCdSec;
        this.holdingKatana = holdingKatana;
        this.stunSec = stunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.hasFullSet = buf.readBoolean();
        this.frostStacks = buf.readInt();
        this.deflectActive = buf.readBoolean();
        this.auraSec = buf.readFloat();
        this.skillCdSec = buf.readInt();
        this.shimotsukiCdSec = buf.readInt();
        this.burstCdSec = buf.readInt();
        this.holdingKatana = buf.readBoolean();
        this.stunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasFullSet);
        buf.writeInt(this.frostStacks);
        buf.writeBoolean(this.deflectActive);
        buf.writeFloat(this.auraSec);
        buf.writeInt(this.skillCdSec);
        buf.writeInt(this.shimotsukiCdSec);
        buf.writeInt(this.burstCdSec);
        buf.writeBoolean(this.holdingKatana);
        buf.writeFloat(this.stunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.hasFullSet, msg.frostStacks, msg.deflectActive, msg.auraSec,
                msg.skillCdSec, msg.shimotsukiCdSec, msg.burstCdSec, msg.holdingKatana, msg.stunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
