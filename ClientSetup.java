package dev.spaceblade.client;

import dev.spaceblade.SpaceBladeMod;
import dev.spaceblade.client.particle.GlowParticle;
import dev.spaceblade.registry.ModEntities;
import dev.spaceblade.registry.ModItems;
import dev.spaceblade.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Random;

@Mod.EventBusSubscriber(modid = SpaceBladeMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        // свойство для смены модели меча: 0 = обычный, 0.5 = угасающий (x1.25), 1 = пробуждённый (x1.5)
        e.enqueueWork(() -> ItemProperties.register(ModItems.SPACE_BLADE.get(),
                new ResourceLocation(SpaceBladeMod.MODID, "awakened"), (stack, level, entity, seed) -> {
                    CompoundTag t = stack.getTag();
                    if (t != null && t.contains("AwakenStage")) return t.getFloat("AwakenStage");
                    return entity == null ? 0f : ClientState.awakenStage(entity.getId());
                }));
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(Keys.WHEEL);
        for (var k : Keys.SKILL) e.register(k);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.AFTERIMAGE.get(), AfterimageRenderer::new);
        e.registerEntityRenderer(ModEntities.RIFT_PORTAL.get(), RiftPortalRenderer::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.VOID_SPARK.get(), s -> new GlowParticle.Provider(s, 0.14f, 18, 0.72f, 0.45f, 1.0f, 0f));
        e.registerSpriteSet(ModParticles.PLASMA.get(), s -> new GlowParticle.Provider(s, 0.35f, 14, 0.85f, 0.5f, 1.0f, 0f));
        e.registerSpriteSet(ModParticles.ELECTRIC.get(), s -> new GlowParticle.Provider(s, 0.09f, 7, 0.9f, 0.8f, 1.0f, 0f));
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        // панель способностей с иконками
        e.registerAboveAll("abilities", (gui, g, pt, w, h) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || mc.options.hideGui) return;
            if (!mc.player.getMainHandItem().is(ModItems.SPACE_BLADE.get())) return;
            long now = mc.level.getGameTime();
            int x0 = w / 2 + 98, y = h - 24;
            for (int i = 0; i < AbilityWheelScreen.COUNT; i++) {
                int x = x0 + i * 22;
                g.fill(x, y, x + 20, y + 20, 0xAA10051E);
                g.blit(AbilityWheelScreen.ICONS[i], x + 2, y + 2, 0, 0, 16, 16, 16, 16);
                long rem = ClientState.END[i] - now;
                if (rem > 0) {
                    int hh = (int) (20 * rem / (float) ClientState.TOTAL[i]);
                    g.fill(x, y, x + 20, y + Math.min(20, hh), 0xCC000000);
                    g.drawCenteredString(mc.font, String.valueOf((int) Math.ceil(rem / 20.0)), x + 10, y + 6, 0xDDDDDD);
                }
                boolean sel = i == ClientState.selected;
                g.renderOutline(x, y, 20, 20, sel ? 0xFFE6D9FF : rem > 0 ? 0xFF553388 : 0xFFB070FF);
            }
            long aw = ClientState.awakenRemaining(mc.player.getId());
            if (aw > 100) {
                g.drawCenteredString(mc.font, Math.max(0, (aw - 100) / 20) + " c", w / 2 + 98 + 55, y - 12, 0xFFB070FF);
            }
        });

        // молнии на экране после выхода из портала
        e.registerAboveAll("zap", (gui, g, pt, w, h) -> {
            long left = ClientState.zapEnd - System.currentTimeMillis();
            if (left <= 0) return;
            float f = left / 1500f;
            Random r = new Random((System.currentTimeMillis() / 70) * 31L);
            g.fill(0, 0, w, h, ((int) (55 * f) << 24) | 0x6A2FE0);
            for (int b = 0; b < 4; b++) {
                int px = r.nextInt(w), py = (b % 2 == 0) ? 0 : h;
                int tx = r.nextInt(w), ty = h / 2 + r.nextInt(h / 3) - h / 6;
                for (int s = 1; s <= 9; s++) {
                    int nx = px + (tx - px) / (10 - s) + r.nextInt(61) - 30;
                    int ny = py + (ty - py) / (10 - s) + r.nextInt(31) - 15;
                    line(g, px, py, nx, ny);
                    px = nx; py = ny;
                }
            }
        });
    }

    private static void line(GuiGraphics g, int x0, int y0, int x1, int y1) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) / 2);
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps, y = y0 + (y1 - y0) * i / steps;
            g.fill(x - 1, y - 1, x + 2, y + 2, 0xAAB57BFF);
            g.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
        }
    }
}
