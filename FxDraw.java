package dev.spaceblade.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.spaceblade.SpaceBladeMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class FxDraw {
    public static final ResourceLocation STREAK = new ResourceLocation(SpaceBladeMod.MODID, "textures/fx/streak.png");
    public static final ResourceLocation COSMOS = new ResourceLocation(SpaceBladeMod.MODID, "textures/fx/cosmos.png");
    public static final ResourceLocation STARS = new ResourceLocation(SpaceBladeMod.MODID, "textures/fx/stars.png");

    private FxDraw() { }

    private static void vert(VertexConsumer vc, Matrix4f m, Vec3 p, float u, float v, int r, int g, int b, int a) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0f, 1f, 0f).endVertex();
    }

    /** Двусторонний четырёхугольник (чтобы не зависеть от culling). */
    public static void quad(VertexConsumer vc, Matrix4f m, Vec3[] p, float[] u, float[] v, int r, int g, int b, int[] a) {
        for (int i = 0; i < 4; i++) vert(vc, m, p[i], u[i], v[i], r, g, b, a[i]);
        for (int i = 3; i >= 0; i--) vert(vc, m, p[i], u[i], v[i], r, g, b, a[i]);
    }

    private static final float[] LU = {0, 1, 1, 0}, LV = {0, 0, 1, 1};

    /** Линия-лента, повёрнутая к камере. Текстура STREAK даёт мягкие края. */
    public static void line(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 cam, double w, int r, int g, int bl, int al) {
        Vec3 d = b.subtract(a);
        Vec3 side = d.cross(cam.subtract(a.add(b).scale(0.5)));
        double l = side.length();
        if (l < 1e-6 || al <= 0) return;
        side = side.scale(w * 0.5 / l);
        quad(vc, m, new Vec3[]{a.subtract(side), a.add(side), b.add(side), b.subtract(side)}, LU, LV, r, g, bl, new int[]{al, al, al, al});
    }

    /** Зубчатая молния от a к b. */
    public static List<Vec3> bolt(Vec3 a, Vec3 b, Random rnd, int segs, double amp) {
        Vec3 d = b.subtract(a);
        Vec3 n1 = d.cross(new Vec3(0, 1, 0));
        if (n1.lengthSqr() < 1e-6) n1 = d.cross(new Vec3(1, 0, 0));
        n1 = n1.normalize();
        Vec3 n2 = d.cross(n1).normalize();
        List<Vec3> pts = new ArrayList<>();
        pts.add(a);
        for (int i = 1; i < segs; i++) {
            double t = i / (double) segs;
            double k = Math.sin(Math.PI * t) * amp;
            pts.add(a.add(d.scale(t)).add(n1.scale((rnd.nextDouble() * 2 - 1) * k)).add(n2.scale((rnd.nextDouble() * 2 - 1) * k)));
        }
        pts.add(b);
        return pts;
    }

    /** Фиолетовая молния: широкий ореол + основной разряд + белое ядро. */
    public static void drawBolt(VertexConsumer vc, Matrix4f m, List<Vec3> pts, Vec3 cam, double scale, float alpha) {
        for (int i = 0; i < pts.size() - 1; i++) {
            Vec3 p0 = pts.get(i), p1 = pts.get(i + 1);
            line(vc, m, p0, p1, cam, 0.26 * scale, 110, 40, 220, (int) (70 * alpha));
            line(vc, m, p0, p1, cam, 0.09 * scale, 160, 80, 255, (int) (210 * alpha));
            line(vc, m, p0, p1, cam, 0.035 * scale, 240, 220, 255, (int) (255 * alpha));
        }
    }
}
