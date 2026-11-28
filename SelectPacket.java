package dev.spaceblade.net;

import dev.spaceblade.server.AbilityHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент выбрал способность в колесе. */
public class SelectPacket {
    public final int slot;
    public SelectPacket(int slot) { this.slot = slot; }
    public static void encode(SelectPacket m, FriendlyByteBuf b) { b.writeByte(m.slot); }
    public static SelectPacket decode(FriendlyByteBuf b) { return new SelectPacket(b.readByte()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) AbilityHandler.select(p, slot);
        });
        ctx.get().setPacketHandled(true);
    }
}
