package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.spaceblade.registry.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** Быстрая молния в руке: разряды стягиваются в точку и превращаются в клинок (или наоборот при убирании). */
public class DrawFx extends Fx {
    private final int entityId;
    private final boolean sheathe;
    private final Random rnd = new Random();

    public DrawFx(int entityId, boolean sheathe) {
        super(sheathe ? 5 : 7);
        this.entityId = entityId;
        this.sheathe = sheathe;
    }

    @Override public int entityId() { return entityId; }
    @Override public boolean hidesHand() { return !sheathe && age < life - 1; }

    private Vec3 hand(Entity en, float pt) {
        Vec3 eye = en.getEyePosition(pt);
        Vec3 look = en.getViewVector(pt);
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
        return eye.add(look.scale(0.9)).add(right.scale(0.38)).add(0, -0.32, 0);
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        Entity en = mc.level == null ? null : mc.level.getEntity(entityId);
        if (en == null) return;
        Vec3 h = hand(en, 1f);
        mc.level.addParticle(ModParticles.PLASMA.get(), h.x, h.y, h.z, 0, 0, 0);
        for (int i = 0; i < 3; i++)
            mc.level.addParticle(ModParticles.ELECTRIC.get(), h.x, h.y, h.z,
                    (rnd.nextDouble() - 0.5) * 0.25, (rnd.nextDouble() - 0.5) * 0.25, (rnd.nextDouble() - 0.5) * 0.25);
        if (age == life - 1 && !sheathe) {
            for (int i = 0; i < 12; i++)
                mc.level.addParticle(ModParticles.VOID_SPARK.get(), h.x, h.y + 0.5, h.z,
                        (rnd.nextDouble() - 0.5) * 0.2, rnd.nextDouble() * 0.2, (rnd.nextDouble() - 0.5) * 0.2);
        }
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        Minecraft mc = Minecraft.getInstance();
        Entity en = mc.level == null ? null : mc.level.getEntity(entityId);
        if (en == null) return;
        Vec3 h = hand(en, pt);
        float p = clamp01((age + pt) / life);
        double radius = sheathe ? 0.15 + 0.85 * p : 0.95 * (1 - p) + 0.08;
        float alpha = sheathe ? 1f - p : 0.5f + 0.5f * p;
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(FxDraw.STREAK));
        Random r = new Random(entityId * 31L + age * 7919L);
        for (int i = 0; i < 5; i++) {
            Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
            d = d.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : d.normalize();
            Vec3 outer = h.add(d.scale(radius));
            FxDraw.drawBolt(vc, ps.last().pose(), FxDraw.bolt(outer, h, r, 4, 0.12), cam.getPosition(), 0.85, alpha);
        }
    }
}
