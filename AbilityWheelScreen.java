package dev.spaceblade.client;

import dev.spaceblade.SpaceBladeMod;
import dev.spaceblade.net.Net;
import dev.spaceblade.net.SelectPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Колесо выбора способности (R). Выбранная способность применяется ПКМ с мечом в руке. */
public class AbilityWheelScreen extends Screen {
    public static final int COUNT = 5;
    public static final ResourceLocation[] ICONS = new ResourceLocation[COUNT];
    static {
        for (int i = 0; i < COUNT; i++) ICONS[i] = new ResourceLocation(SpaceBladeMod.MODID, "textures/gui/ability_" + i + ".png");
    }

    private int hovered = -1;

    public AbilityWheelScreen() { super(Component.literal("wheel")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int cx = width / 2, cy = height / 2;
        g.fill(0, 0, width, height, 0x66000000);
        double dx = mx - cx, dy = my - cy;
        hovered = -1;
        if (Math.hypot(dx, dy) > 28) {
            double ang = Math.atan2(dx, -dy);
            if (ang < 0) ang += Math.PI * 2;
            hovered = (int) Math.round(ang / (Math.PI * 2 / COUNT)) % COUNT;
        }
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        for (int i = 0; i < COUNT; i++) {
            double a = i * Math.PI * 2 / COUNT;
            int ix = cx + (int) Math.round(Math.sin(a) * 78), iy = cy - (int) Math.round(Math.cos(a) * 78);
            boolean hov = i == hovered, sel = i == ClientState.selected;
            int s = hov ? 28 : 25;
            g.fill(ix - s, iy - s, ix + s, iy + s, 0xDD10051E);
            g.renderOutline(ix - s, iy - s, 2 * s, 2 * s, hov ? 0xFFE6D9FF : sel ? 0xFFB070FF : 0xFF553388);
            g.blit(ICONS[i], ix - 16, iy - 16, 0, 0, 32, 32, 32, 32);
            long rem = ClientState.END[i] - now;
            if (rem > 0) {
                int hh = (int) (2 * s * rem / (float) ClientState.TOTAL[i]);
                g.fill(ix - s, iy - s, ix + s, iy - s + Math.min(2 * s, hh), 0xCC000000);
                g.drawCenteredString(font, String.valueOf((int) Math.ceil(rem / 20.0)), ix, iy - 4, 0xFFFFFF);
            }
        }
        int shown = hovered >= 0 ? hovered : ClientState.selected;
        g.drawCenteredString(font, Component.translatable("ability.spaceblade." + shown), cx, cy - 4, hovered >= 0 ? 0xE6D9FF : 0xB070FF);
        super.render(g, mx, my, pt);
    }

    private void choose() {
        if (hovered < 0) return;
        ClientState.selected = hovered;
        Net.CHANNEL.sendToServer(new SelectPacket(hovered));
        onClose();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (hovered >= 0) { choose(); return true; }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (Keys.WHEEL.matches(key, scan) && hovered >= 0) { choose(); return true; }
        return super.keyReleased(key, scan, mods);
    }
}
