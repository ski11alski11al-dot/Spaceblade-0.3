package dev.spaceblade.net;

import dev.spaceblade.SpaceBladeMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    private static final String PV = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SpaceBladeMod.MODID, "main"), () -> PV, PV::equals, PV::equals);

    public static void init() {
        int id = 0;
        CHANNEL.registerMessage(id++, AbilityPacket.class, AbilityPacket::encode, AbilityPacket::decode, AbilityPacket::handle);
        CHANNEL.registerMessage(id++, SelectPacket.class, SelectPacket::encode, SelectPacket::decode, SelectPacket::handle);
        CHANNEL.registerMessage(id++, FxPacket.class, FxPacket::encode, FxPacket::decode, FxPacket::handle);
        CHANNEL.registerMessage(id++, CooldownPacket.class, CooldownPacket::encode, CooldownPacket::decode, CooldownPacket::handle);
        CHANNEL.registerMessage(id++, AwakenPacket.class, AwakenPacket::encode, AwakenPacket::decode, AwakenPacket::handle);
    }

    private Net() { }
}
