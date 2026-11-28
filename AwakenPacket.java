package dev.spaceblade.net;

import dev.spaceblade.client.ClientFxHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AwakenPacket {
    public final int entityId, ticks;
    public AwakenPacket(int entityId, int ticks) { this.entityId = entityId; this.ticks = ticks; }
    public static void encode(AwakenPacket m, FriendlyByteBuf b) { b.writeVarInt(m.entityId); b.writeVarInt(m.ticks); }
    public static AwakenPacket decode(FriendlyByteBuf b) { return new AwakenPacket(b.readVarInt(), b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFxHandler.awaken(this)));
        ctx.get().setPacketHandled(true);
    }
}
