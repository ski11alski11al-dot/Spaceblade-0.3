package dev.spaceblade.client;

import dev.spaceblade.client.fx.*;
import dev.spaceblade.net.AwakenPacket;
import dev.spaceblade.net.CooldownPacket;
import dev.spaceblade.net.FxPacket;
import net.minecraft.client.Minecraft;

public class ClientFxHandler {
    public static void handle(FxPacket p) {
        switch (p.type) {
            case FxPacket.DRAW -> ClientFx.add(new DrawFx(p.entityId, false));
            case FxPacket.SHEATHE -> ClientFx.add(new DrawFx(p.entityId, true));
            case FxPacket.SLASH -> ClientFx.add(new SlashFx(p.a, p.b));
            case FxPacket.ARC -> ClientFx.add(new ArcFx(p.a, p.b, p.life));
            case FxPacket.BEAM -> ClientFx.add(new BeamFx(p.a, p.b));
            case FxPacket.AWAKEN_RIFT -> ClientFx.add(RiftFx.awaken(p.entityId));
            case FxPacket.RIFT_AT -> ClientFx.add(RiftFx.marker(p.a, p.life, p.b.x));
            case FxPacket.SCREEN_ZAP -> ClientState.zapEnd = System.currentTimeMillis() + 1500;
            default -> { }
        }
    }

    public static void cooldown(CooldownPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || p.slot < 0 || p.slot > 4) return;
        ClientState.END[p.slot] = mc.level.getGameTime() + p.ticks;
        ClientState.TOTAL[p.slot] = p.ticks;
    }

    public static void awaken(AwakenPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ClientState.AWAKEN.put(p.entityId, mc.level.getGameTime() + p.ticks);
    }
}
