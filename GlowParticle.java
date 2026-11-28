package dev.spaceblade.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;

/** Собственная фиолетовая светящаяся частица мода (не ванильная). */
public class GlowParticle extends TextureSheetParticle {
    protected GlowParticle(ClientLevel l, double x, double y, double z, double vx, double vy, double vz,
                           SpriteSet s, float size, int life, float r, float g, float b, float grav) {
        super(l, x, y, z);
        this.xd = vx; this.yd = vy; this.zd = vz;
        this.quadSize = size;
        this.lifetime = life;
        this.rCol = r; this.gCol = g; this.bCol = b;
        this.gravity = grav;
        this.hasPhysics = false;
        this.friction = 0.94f;
        this.pickSprite(s);
        this.roll = this.oRoll = l.random.nextFloat() * 6.2831f;
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += 0.05f;
        this.alpha = Math.max(0f, 1f - (float) age / lifetime);
    }

    @Override
    public float getQuadSize(float pt) {
        float f = (age + pt) / lifetime;
        return quadSize * (1f - f * f * 0.8f);
    }

    @Override
    protected int getLightColor(float pt) { return 0xF000F0; }

    @Override
    public ParticleRenderType getRenderType() { return ModRenderTypes.ADDITIVE; }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float size, r, g, b, grav;
        private final int life;

        public Provider(SpriteSet sprites, float size, int life, float r, float g, float b, float grav) {
            this.sprites = sprites; this.size = size; this.life = life;
            this.r = r; this.g = g; this.b = b; this.grav = grav;
        }

        @Override
        public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new GlowParticle(l, x, y, z, vx, vy, vz, sprites,
                    size * (0.7f + l.random.nextFloat() * 0.6f), life + l.random.nextInt(6), r, g, b, grav);
        }
    }
}
