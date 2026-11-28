package dev.spaceblade.net;

import dev.spaceblade.client.ClientFxHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class FxPacket {
    public static final int DRAW = 0, SHEATHE = 1, SLASH = 2, ARC = 3, BEAM = 4, AWAKEN_RIFT = 5, RIFT_AT = 6, SCREEN_ZAP = 7;

    public final int type, entityId, life;
    public final Vec3 a, b;

    public FxPacket(int type, int entityId, Vec3 a, Vec3 b, int life) {
        this.type = type; this.entityId = entityId; this.a = a; this.b = b; this.life = life;
    }

    public static FxPacket draw(int entityId, boolean sheathe) {
        return new FxPacket(sheathe ? SHEATHE : DRAW, entityId, Vec3.ZERO, Vec3.ZERO, 0);
    }
    public static FxPacket awakenRift(int entityId) { return new FxPacket(AWAKEN_RIFT, entityId, Vec3.ZERO, Vec3.ZERO, 0); }
    public static FxPacket riftAt(Vec3 pos, int life, double scale) { return new FxPacket(RIFT_AT, 0, pos, new Vec3(scale, 0, 0), life); }
    public static FxPacket screenZap() { return new FxPacket(SCREEN_ZAP, 0, Vec3.ZERO, Vec3.ZERO, 0); }
    public static FxPacket slash(Vec3 origin, Vec3 look) { return new FxPacket(SLASH, 0, origin, look, 0); }
    public static FxPacket arc(Vec3 a, Vec3 b, int life) { return new FxPacket(ARC, 0, a, b, life); }
    public static FxPacket beam(Vec3 a, Vec3 b) { return new FxPacket(BEAM, 0, a, b, 0); }

    public static void encode(FxPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.type); buf.writeVarInt(m.entityId); buf.writeVarInt(m.life);
        buf.writeDouble(m.a.x); buf.writeDouble(m.a.y); buf.writeDouble(m.a.z);
        buf.writeDouble(m.b.x); buf.writeDouble(m.b.y); buf.writeDouble(m.b.z);
    }

    public static FxPacket decode(FriendlyByteBuf buf) {
        int type = buf.readByte(); int id = buf.readVarInt(); int life = buf.readVarInt();
        Vec3 a = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Vec3 b = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        return new FxPacket(type, id, a, b, life);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFxHandler.handle(this)));
        ctx.get().setPacketHandled(true);
    }
}
