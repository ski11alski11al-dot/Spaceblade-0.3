package dev.spaceblade.client;

import dev.spaceblade.SpaceBladeMod;
import dev.spaceblade.client.fx.DrawFx;
import dev.spaceblade.net.AbilityPacket;
import dev.spaceblade.net.Net;
import dev.spaceblade.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SpaceBladeMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    private static Player lastPlayer;
    private static boolean lastHeld;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        ClientFx.tickAll();

        boolean ok = mc.player != null && mc.screen == null;
        boolean holding = mc.player != null && mc.player.getMainHandItem().is(ModItems.SPACE_BLADE.get());

        // молния в руке при взятии/убирании меча (для себя — мгновенно, без задержки сети)
        if (mc.player != lastPlayer) { lastPlayer = mc.player; lastHeld = holding; }
        else if (mc.player != null && holding != lastHeld) {
            lastHeld = holding;
            ClientFx.add(new DrawFx(mc.player.getId(), !holding));
        }

        for (int i = 0; i < 3; i++) {
            while (Keys.SKILL[i].consumeClick()) {
                if (ok && holding) Net.CHANNEL.sendToServer(new AbilityPacket(i));
            }
        }
        while (Keys.WHEEL.consumeClick()) {
            if (ok && holding) mc.setScreen(new AbilityWheelScreen());
        }

        if (mc.level != null) {
            for (AbstractClientPlayer p : mc.level.players()) {
                if (p.getMainHandItem().is(ModItems.SPACE_BLADE.get())) Ambient.tick(p);
            }
        }
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && e.getHand() == InteractionHand.MAIN_HAND
                && e.getItemStack().is(ModItems.SPACE_BLADE.get()) && ClientFx.handHidden(mc.player.getId())) {
            e.setCanceled(true);
        }
    }
}
