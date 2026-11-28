package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;

/** Собственная фиолетовая электрическая дуга (мерцает каждый тик). */
public class ArcFx extends Fx {
    private final Vec3 a, b;
    private final long seed = System.nanoTime();

    public ArcFx(Vec3 a, Vec3 b, int life) { super(Math.max(2, life)); this.a = a; this.b = b; }

    @Override
    public void render(PoseStack ps, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        Matrix4f m = ps.last().pose();
        Vec3 cp = cam.getPosition();
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(FxDraw.STREAK));
        Random r = new Random(seed + age * 104729L);
        double len = a.distanceTo(b);
        int segs = Math.max(4, (int) (len * 3));
        List<Vec3> pts = FxDraw.bolt(a, b, r, segs, Math.min(0.5, 0.12 + len * 0.05));
        float f = 1f - (age + pt) / life * 0.7f;
        FxDraw.drawBolt(vc, m, pts, cp, 1.0, f);
        for (int k = 0; k < 2; k++) {
            Vec3 s = pts.get(1 + r.nextInt(segs - 1));
            Vec3 e = s.add((r.nextDouble() - .5) * 1.6, (r.nextDouble() - .5) * 1.6, (r.nextDouble() - .5) * 1.6);
            FxDraw.drawBolt(vc, m, FxDraw.bolt(s, e, r, 4, 0.15), cp, 0.6, f);
        }
    }
}
