package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Космический плазменный луч со спиралями. */
public class BeamFx extends Fx {
    private final Vec3 a, b;

    public BeamFx(Vec3 a, Vec3 b) { super(18); this.a = a; this.b = b; }

    @Override
    public void render(PoseStack ps, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        Matrix4f m = ps.last().pose();
        Vec3 cp = cam.getPosition();
        float t = age + pt;
        float p = t / life;
        double env = Math.min(1.0, t / 1.5) * (1 - p * p);
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(FxDraw.STREAK));
        FxDraw.line(vc, m, a, b, cp, 1.5 * env, 110, 40, 230, 90);
        FxDraw.line(vc, m, a, b, cp, 0.9 * env, 170, 90, 255, 170);
        FxDraw.line(vc, m, a, b, cp, 0.38 * env, 255, 240, 255, 255);

        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.1) return;
        Vec3 dir = d.scale(1 / len);
        Vec3 u = dir.cross(new Vec3(0, 1, 0));
        if (u.lengthSqr() < 1e-6) u = dir.cross(new Vec3(1, 0, 0));
        u = u.normalize();
        Vec3 v = dir.cross(u).normalize();
        int n = (int) Math.min(80, len * 2.5);
        for (int s = 0; s < 2; s++) {
            Vec3 prev = null;
            for (int i = 0; i <= n; i++) {
                double dist = len * i / n;
                double ang = dist * 1.6 - t * 0.9 + s * Math.PI;
                double rad = 0.55 * env * (1 + 0.2 * Math.sin(dist * 0.5 + t));
                Vec3 pos = a.add(dir.scale(dist)).add(u.scale(Math.cos(ang) * rad)).add(v.scale(Math.sin(ang) * rad));
                if (prev != null) FxDraw.line(vc, m, prev, pos, cp, 0.12, 200, 120, 255, (int) (230 * env));
                prev = pos;
            }
        }
    }
}
