package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Аккуратный разлом: гладкая линзообразная щель с космосом внутри и всего 6 трещин,
 * которые отходят только от её краёв.
 */
public final class RiftDraw {
    public static final double H = 2.3, W = 0.55;
    private static final int N = 12;

    private RiftDraw() { }

    /**
     * @param c    центр разлома (в системе координат ps)
     * @param cam  позиция камеры в той же системе
     */
    public static void draw(PoseStack ps, MultiBufferSource buf, Vec3 c, Vec3 cam, Vector3f left, Vector3f look,
                            float grow, float open, float fade, float time, double scale, long seed) {
        Matrix4f m = ps.last().pose();
        double ll = Math.hypot(left.x(), left.z());
        Vec3 right = ll < 1e-4 ? new Vec3(1, 0, 0) : new Vec3(-left.x() / ll, 0, -left.z() / ll);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 toCam = new Vec3(-look.x(), -look.y(), -look.z());

        Random r = new Random(seed * 7919L + 13);
        double[][] jit = new double[2][N + 1];
        for (int s = 0; s < 2; s++) for (int i = 1; i < N; i++) jit[s][i] = (r.nextDouble() - 0.5) * 0.14;

        if (open > 0.01f) {
            slit(buf.getBuffer(RenderType.entityTranslucentEmissive(FxDraw.COSMOS)), m, c, right, up, open, scale, jit, 0.35, time * 0.003, 255);
            slit(buf.getBuffer(RenderType.eyes(FxDraw.STARS)), m, c.add(toCam.scale(0.02)), right, up, open, scale, jit, 0.5, time * 0.008, 230);
            slit(buf.getBuffer(RenderType.eyes(FxDraw.STARS)), m, c.add(toCam.scale(0.04)), right, up, open, scale, jit, 0.9, time * 0.016, 200);
        }

        VertexConsumer vc = buf.getBuffer(RenderType.eyes(FxDraw.STREAK));
        Vec3 off = c.add(toCam.scale(0.05));

        // 6 трещин — каждая стартует на краю (кончики и боковые точки), идёт наружу
        double[] starts = {-0.95, -0.5, -0.15, 0.2, 0.55, 0.95};
        for (int k = 0; k < starts.length; k++) {
            double tt = starts[k];
            boolean tip = Math.abs(tt) > 0.9;
            int side = (k % 2 == 0) ? -1 : 1;
            double sx = tip ? 0 : side * W * scale * (1 - tt * tt);
            double sy = tt * H * scale / 2;
            double ang = tip ? (tt > 0 ? Math.PI / 2 : -Math.PI / 2) : (side < 0 ? Math.PI : 0);
            ang += (r.nextDouble() - 0.5) * 0.7;
            double len = (0.5 + r.nextDouble() * 0.6) * scale;
            int segs = 4;
            double[][] pts = new double[segs + 1][2];
            pts[0][0] = sx; pts[0][1] = sy;
            double x = sx, y = sy;
            for (int s = 1; s <= segs; s++) {
                ang += (r.nextDouble() - 0.5) * 0.5;
                x += Math.cos(ang) * len / segs;
                y += Math.sin(ang) * len / segs;
                pts[s][0] = x; pts[s][1] = y;
            }
            int visible = (int) Math.floor(grow * segs);
            double part = grow * segs - visible;
            for (int s = 0; s < Math.min(segs, visible + 1); s++) {
                double[] p0 = pts[s], p1 = pts[Math.min(segs, s + 1)];
                if (s == visible) {
                    if (visible >= segs) break;
                    p1 = new double[]{p0[0] + (p1[0] - p0[0]) * part, p0[1] + (p1[1] - p0[1]) * part};
                }
                Vec3 a = off.add(right.scale(p0[0])).add(up.scale(p0[1]));
                Vec3 b = off.add(right.scale(p1[0])).add(up.scale(p1[1]));
                double w = 0.045 * (1 - s / 7.0) * Math.max(0.8, scale * 0.8);
                FxDraw.line(vc, m, a, b, cam, w * 4, 110, 40, 230, (int) (70 * fade));
                FxDraw.line(vc, m, a, b, cam, w, 190, 120, 255, (int) (230 * fade));
                FxDraw.line(vc, m, a, b, cam, w * 0.4, 255, 240, 255, (int) (255 * fade));
            }
        }

        // светящийся контур щели
        if (open > 0.01f) {
            for (int side = 0; side < 2; side++) {
                Vec3 prev = null;
                for (int i = 0; i <= N; i++) {
                    Vec3 e = edge(c, right, up, i, side, open, scale, jit);
                    if (prev != null) {
                        FxDraw.line(vc, m, prev, e, cam, 0.13 * scale, 150, 70, 255, (int) (120 * fade));
                        FxDraw.line(vc, m, prev, e, cam, 0.04 * scale, 245, 225, 255, (int) (255 * fade));
                    }
                    prev = e;
                }
            }
        }
    }

    private static Vec3 edge(Vec3 c, Vec3 right, Vec3 up, int i, int side, float open, double scale, double[][] jit) {
        double tt = -1 + 2.0 * i / N;
        double hw = W * scale * open * (1 - tt * tt) * (1 + jit[side][i]);
        return c.add(right.scale(side == 0 ? -hw : hw)).add(up.scale(tt * H * scale / 2));
    }

    private static void slit(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 right, Vec3 up, float open, double scale,
                             double[][] jit, double uvScale, double scroll, int alpha) {
        double k = uvScale / scale;
        for (int i = 0; i < N; i++) {
            Vec3[] p = {
                    edge(c, right, up, i, 0, open, scale, jit), edge(c, right, up, i, 1, open, scale, jit),
                    edge(c, right, up, i + 1, 1, open, scale, jit), edge(c, right, up, i + 1, 0, open, scale, jit)};
            float[] u = new float[4], v = new float[4];
            for (int j = 0; j < 4; j++) {
                Vec3 d = p[j].subtract(c);
                u[j] = (float) (0.5 + d.dot(right) * k + scroll);
                v[j] = (float) (0.5 - d.y * k + scroll * 0.6);
            }
            FxDraw.quad(vc, m, p, u, v, 255, 255, 255, new int[]{alpha, alpha, alpha, alpha});
        }
    }
}
