package dev.spaceblade.client;

import dev.spaceblade.client.fx.ArcFx;
import dev.spaceblade.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** Постоянные эффекты у держащих меч: молнии из спины; в пробуждении — ещё и аура и частицы у клинка. */
public class Ambient {
    private static final Random R = new Random();

    public static void tick(AbstractClientPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long rem = ClientState.awakenRemaining(p.getId());
        boolean awake = rem > 0;
        float k = awake ? Math.min(1f, rem / 100f) : 0f;      // плавное затухание в конце

        float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 back = p.position().add(0, p.getBbHeight() * 0.7, 0).subtract(fwd.scale(0.3));

        if (R.nextFloat() < 0.35f + 0.45f * k) {
            Vec3 v = fwd.scale(-0.04).add((R.nextDouble() - 0.5) * 0.08, (R.nextDouble() - 0.5) * 0.08, (R.nextDouble() - 0.5) * 0.08);
            mc.level.addParticle(ModParticles.ELECTRIC.get(), back.x, back.y + (R.nextDouble() - 0.5) * 0.5, back.z, v.x, v.y, v.z);
        }
        int period = awake ? 4 : 12;
        if (p.tickCount % period == 0) {
            Vec3 dir = fwd.scale(-0.7).add(R.nextGaussian() * 0.6, R.nextGaussian() * 0.6, R.nextGaussian() * 0.6).normalize();
            double len = (awake ? 1.2 : 0.6) + R.nextDouble() * (awake ? 1.0 : 0.6);
            ClientFx.add(new ArcFx(back, back.add(dir.scale(len)), 4));
        }
        if (awake) {
            // эффекты клинка: искры вдоль лезвия и дуги вокруг игрока
            Vec3 look = p.getLookAngle();
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
            Vec3 hand = p.getEyePosition().add(look.scale(0.7)).add(right.scale(0.4)).add(0, -0.4, 0);
            if (R.nextFloat() < 0.8f * k + 0.1f) {
                double h = R.nextDouble() * 1.5;
                mc.level.addParticle(ModParticles.VOID_SPARK.get(), hand.x, hand.y + h, hand.z,
                        (R.nextDouble() - 0.5) * 0.05, 0.02, (R.nextDouble() - 0.5) * 0.05);
            }
            if (R.nextFloat() < 0.5f * k) {
                mc.level.addParticle(ModParticles.PLASMA.get(), hand.x, hand.y + 1.2 + R.nextDouble() * 0.5, hand.z, 0, 0.01, 0);
            }
            if (p.tickCount % 5 == 0 && R.nextFloat() < k) {
                Vec3 a = p.position().add(0, 0.2 + R.nextDouble() * 1.6, 0);
                Vec3 d = new Vec3(R.nextGaussian(), R.nextGaussian() * 0.3, R.nextGaussian()).normalize().scale(1.3);
                ClientFx.add(new ArcFx(a, a.add(d), 4));
            }
        }
    }
}
