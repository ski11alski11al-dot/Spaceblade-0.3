package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spaceblade.registry.ModItems;
import dev.spaceblade.registry.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.Random;

/**
 * Разлом в пространстве. Два режима:
 *  MARKER  — короткий разлом в точке (вход/выход портала);
 *  AWAKEN  — разлом перед игроком: клинок уходит в него и возвращается пробуждённым (1.5x).
 */
public class RiftFx extends Fx {
    public static final int MARKER = 0, AWAKEN = 1;

    private final int mode, entityId;
    private final Vec3 fixed;
    private final double scale;
    private final long seed = new Random().nextLong();
    private final Random rnd = new Random();
    private final ItemStack normalBlade = new ItemStack(ModItems.SPACE_BLADE.get());
    private final ItemStack awakenedBlade = new ItemStack(ModItems.SPACE_BLADE.get());

    private RiftFx(int mode, int entityId, Vec3 fixed, int life, double scale) {
        super(life);
        this.mode = mode; this.entityId = entityId; this.fixed = fixed; this.scale = scale;
        awakenedBlade.getOrCreateTag().putFloat("AwakenStage", 1.0f);
    }

    public static RiftFx awaken(int entityId) { return new RiftFx(AWAKEN, entityId, Vec3.ZERO, 56, 1.5); }
    public static RiftFx marker(Vec3 pos, int life, double scale) { return new RiftFx(MARKER, -1, pos, Math.max(10, life), scale); }

    @Override public int entityId() { return mode == AWAKEN ? entityId : -1; }
    @Override public boolean hidesHand() { return mode == AWAKEN && age >= 3 && age < 46; }

    private Vec3 center(Entity en, float pt) {
        if (mode == MARKER) return fixed;
        Vec3 pos = en.getPosition(pt);
        float yaw = en.getViewYRot(pt) * Mth.DEG_TO_RAD;
        Vec3 f = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        return pos.add(0, 1.55, 0).add(f.scale(1.7));
    }

    private float open(float t) {
        if (mode == MARKER) return smooth(t / 0.25f) * (1 - smooth((t - 0.6f) / 0.4f));
        float o = smooth((t - 0.06f) / 0.12f) * (1 - smooth((t - 0.86f) / 0.12f));
        if (t > 0.42f && t < 0.58f) o *= 1f + 0.3f * Mth.sin((float) Math.PI * (t - 0.42f) / 0.16f);
        return o;
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity en = mode == AWAKEN ? mc.level.getEntity(entityId) : null;
        if (mode == AWAKEN && en == null) return;
        Vec3 c = center(en, 1f);
        float t = age / (float) life;
        if (open(t) > 0.3f) {
            for (int i = 0; i < 2; i++) {
                mc.level.addParticle(ModParticles.VOID_SPARK.get(),
                        c.x + (rnd.nextDouble() - 0.5) * 0.7 * scale, c.y + (rnd.nextDouble() - 0.5) * 2.0 * scale,
                        c.z + (rnd.nextDouble() - 0.5) * 0.7 * scale,
                        (rnd.nextDouble() - 0.5) * 0.04, 0.01, (rnd.nextDouble() - 0.5) * 0.04);
            }
        }
        if (mode == AWAKEN && (age == 24 || age == 46)) {
            for (int i = 0; i < 36; i++) {
                Vec3 d = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize().scale(0.25 + rnd.nextDouble() * 0.2);
                mc.level.addParticle(i % 2 == 0 ? ModParticles.PLASMA.get() : ModParticles.ELECTRIC.get(), c.x, c.y, c.z, d.x, d.y, d.z);
            }
            for (int i = 0; i < 4; i++) {
                Vec3 e = c.add((rnd.nextDouble() - 0.5) * 3, (rnd.nextDouble() - 0.5) * 3, (rnd.nextDouble() - 0.5) * 3);
                ClientFxAccess.add(new ArcFx(c, e, 5));
            }
        }
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity en = mode == AWAKEN ? mc.level.getEntity(entityId) : null;
        if (mode == AWAKEN && en == null) return;

        float t = (age + pt) / life;
        float grow = clamp01(t / (mode == AWAKEN ? 0.14f : 0.2f));
        float fade = 1f - smooth((t - (mode == AWAKEN ? 0.9f : 0.8f)) / 0.1f);
        float open = open(t);
        Vec3 c = center(en, pt);
        long seed = this.seed;

        RiftDraw.draw(ps, buf, c, cam.getPosition(), cam.getLeftVector(), cam.getLookVector(), grow, open, fade, age + pt, scale, seed);

        if (mode == AWAKEN) {
            Vec3 pos = en.getPosition(pt);
            Vec3 toPlayer = new Vec3(pos.x - c.x, 0, pos.z - c.z);
            toPlayer = toPlayer.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toPlayer.normalize();
            if (t > 0.14f && t < 0.44f) {                       // обычный клинок уходит в разлом
                float bp = smooth((t - 0.16f) / 0.24f);
                ghost(ps, buf, cam, mc, normalBlade, c.add(toPlayer.scale(0.15 - 1.3 * bp)), 0.85f);
            } else if (t > 0.52f && t < 0.84f) {                // пробуждённый выходит, в полтора раза больше
                float bp = smooth((t - 0.54f) / 0.26f);
                ghost(ps, buf, cam, mc, awakenedBlade, c.add(toPlayer.scale(-1.4 + 1.65 * bp)), 0.85f * 1.5f);
            }
        }
        buf.endBatch();
    }

    private void ghost(PoseStack ps, MultiBufferSource.BufferSource buf, Camera cam, Minecraft mc, ItemStack stack, Vec3 pos, float s) {
        ps.pushPose();
        ps.translate(pos.x, pos.y - 0.3 * s, pos.z);
        ps.mulPose(Axis.YP.rotationDegrees(-cam.getYRot()));
        ps.scale(s, s, s);
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, ps, buf, mc.level, 0);
        ps.popPose();
        buf.endBatch();
    }
}
