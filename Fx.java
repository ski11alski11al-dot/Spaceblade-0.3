package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;

public abstract class Fx {
    public int age;
    public final int life;
    protected Fx(int life) { this.life = life; }
    public void tick() { age++; }
    public boolean dead() { return age >= life; }
    /** Сущность, к которой привязан эффект (для скрытия руки), иначе -1. */
    public int entityId() { return -1; }
    public boolean hidesHand() { return false; }
    /** PoseStack уже сдвинут на -позицию камеры: передавать мировые координаты. */
    public abstract void render(PoseStack ps, MultiBufferSource.BufferSource buf, Camera cam, float pt);

    public static float clamp01(float x) { return x < 0 ? 0 : Math.min(x, 1); }
    public static float smooth(float x) { x = clamp01(x); return x * x * (3 - 2 * x); }
}
