package dev.spaceblade.net;

import dev.spaceblade.server.AbilityHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Быстрые клавиши Z/X/C. */
public class AbilityPacket {
    public final int slot;
    public AbilityPacket(int slot) { this.slot = slot; }
    public static void encode(AbilityPacket m, FriendlyByteBuf b) { b.writeByte(m.slot); }
    public static AbilityPacket decode(FriendlyByteBuf b) { return new AbilityPacket(b.readByte()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null && slot >= 0 && slot < AbilityHandler.COUNT) AbilityHandler.use(p, slot);
        });
        ctx.get().setPacketHandled(true);
    }
}
