package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Фиолетовый след взмаха клинка (диагональный полумесяц). */
public class SlashFx extends Fx {
    private final Vec3 o, f;

    public SlashFx(Vec3 origin, Vec3 look) {
        super(10);
        this.o = origin;
        double l = Math.hypot(look.x, look.z);
        this.f = l < 1e-4 ? new Vec3(0, 0, 1) : new Vec3(look.x / l, 0, look.z / l);
    }

    private Vec3 pt(Vec3 sw, double ang, double rad) {
        return o.add(f.scale(Math.cos(ang) * rad)).add(sw.scale(Math.sin(ang) * rad));
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource.BufferSource buf, Camera cam, float pt) {
        Matrix4f m = ps.last().pose();
        float p = clamp01((age + pt) / life);
        float ease = 1f - (1f - p) * (1f - p);
        double head = Math.toRadians(-80 + 160 * ease);
        double trail = Math.toRadians(100);
        Vec3 right = new Vec3(-f.z, 0, f.x);
        double tilt = Math.toRadians(-28);
        Vec3 sw = right.scale(Math.cos(tilt)).add(0, Math.sin(tilt), 0);
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(FxDraw.STREAK));
        int M = 20;
        float fade = 1f - p * p;
        for (int layer = 0; layer < 2; layer++) {
            for (int j = 0; j < M; j++) {
                float s0 = j / (float) M, s1 = (j + 1) / (float) M;
                double a0 = head - trail * (1 - s0), a1 = head - trail * (1 - s1);
                double w0 = 0.2 + 1.1 * Math.pow(s0, 0.6), w1 = 0.2 + 1.1 * Math.pow(s1, 0.6);
                double rOut0 = 3.0 + w0 * 0.3, rOut1 = 3.0 + w1 * 0.3;
                double rIn0 = rOut0 - w0 * (layer == 0 ? 1.0 : 0.3), rIn1 = rOut1 - w1 * (layer == 0 ? 1.0 : 0.3);
                int al0 = (int) (255 * Math.pow(s0, 1.3) * fade * (layer == 0 ? 0.8 : 1)), al1 = (int) (255 * Math.pow(s1, 1.3) * fade * (layer == 0 ? 0.8 : 1));
                int r = layer == 0 ? 140 : 245, g = layer == 0 ? 60 : 225, b = 255;
                FxDraw.quad(vc, m, new Vec3[]{pt(sw, a0, rIn0), pt(sw, a0, rOut0), pt(sw, a1, rOut1), pt(sw, a1, rIn1)},
                        new float[]{0, 1, 1, 0}, new float[]{0, 0, 1, 1}, r, g, b, new int[]{al0, al0, al1, al1});
            }
        }
    }
}
