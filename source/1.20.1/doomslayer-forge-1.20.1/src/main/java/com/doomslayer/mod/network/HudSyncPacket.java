package com.doomslayer.mod.network;

import com.doomslayer.mod.client.ClientHudState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HudSyncPacket {
    private final boolean holdingCrucible;
    private final boolean slamming;
    private final boolean aiming;
    private final boolean dashing;
    private final int slamCdSec;
    private final int hookCdSec;
    private final int chargeCdSec;
    private final int furyHitMask;
    private final float furyWindowSec;
    private final float furyActiveSec;
    private final int furyCdSec;
    private final float stunSec;

    public HudSyncPacket(boolean holdingCrucible, boolean slamming, boolean aiming, boolean dashing,
                         int slamCdSec, int hookCdSec, int chargeCdSec,
                         int furyHitMask, float furyWindowSec, float furyActiveSec, int furyCdSec,
                         float stunSec) {
        this.holdingCrucible = holdingCrucible;
        this.slamming = slamming;
        this.aiming = aiming;
        this.dashing = dashing;
        this.slamCdSec = slamCdSec;
        this.hookCdSec = hookCdSec;
        this.chargeCdSec = chargeCdSec;
        this.furyHitMask = furyHitMask;
        this.furyWindowSec = furyWindowSec;
        this.furyActiveSec = furyActiveSec;
        this.furyCdSec = furyCdSec;
        this.stunSec = stunSec;
    }

    public HudSyncPacket(FriendlyByteBuf buf) {
        this.holdingCrucible = buf.readBoolean();
        this.slamming = buf.readBoolean();
        this.aiming = buf.readBoolean();
        this.dashing = buf.readBoolean();
        this.slamCdSec = buf.readInt();
        this.hookCdSec = buf.readInt();
        this.chargeCdSec = buf.readInt();
        this.furyHitMask = buf.readInt();
        this.furyWindowSec = buf.readFloat();
        this.furyActiveSec = buf.readFloat();
        this.furyCdSec = buf.readInt();
        this.stunSec = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.holdingCrucible);
        buf.writeBoolean(this.slamming);
        buf.writeBoolean(this.aiming);
        buf.writeBoolean(this.dashing);
        buf.writeInt(this.slamCdSec);
        buf.writeInt(this.hookCdSec);
        buf.writeInt(this.chargeCdSec);
        buf.writeInt(this.furyHitMask);
        buf.writeFloat(this.furyWindowSec);
        buf.writeFloat(this.furyActiveSec);
        buf.writeInt(this.furyCdSec);
        buf.writeFloat(this.stunSec);
    }

    public static void handle(HudSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHudState.update(
                msg.holdingCrucible,
                msg.slamming,
                msg.aiming,
                msg.dashing,
                msg.slamCdSec,
                msg.hookCdSec,
                msg.chargeCdSec,
                msg.furyHitMask,
                msg.furyWindowSec,
                msg.furyActiveSec,
                msg.furyCdSec,
                msg.stunSec
        ));
        ctx.get().setPacketHandled(true);
    }
}
