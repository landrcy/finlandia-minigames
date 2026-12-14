package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.gungame.FinlandiaParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Client-side animated particle implementations &amp; provider registrations for all 6 custom
 * Finlandia Gun Game VFX particles!
 */
public final class GunCustomParticles {

    private static final int FULL_BRIGHT = 0xF000F0;

    private GunCustomParticles() {}

    public static void register() {
        ParticleProviderRegistry reg = ParticleProviderRegistry.getInstance();
        reg.register(FinlandiaParticles.MUZZLE_FLASH, sprites ->
                (SimpleParticleType type, ClientLevel level, double x, double y, double z,
                 double xd, double yd, double zd, RandomSource rng) ->
                        new MuzzleFlashParticle(level, x, y, z, xd, yd, zd, sprites, rng));
        reg.register(FinlandiaParticles.BULLET_TRACER, sprites ->
                (SimpleParticleType type, ClientLevel level, double x, double y, double z,
                 double xd, double yd, double zd, RandomSource rng) ->
                        new BulletTracerParticle(level, x, y, z, xd, yd, zd, sprites, rng));
        reg.register(FinlandiaParticles.IMPACT_SPARK, sprites ->
                (SimpleParticleType type, ClientLevel level, double x, double y, double z,
                 double xd, double yd, double zd, RandomSource rng) ->
                        new ImpactSparkParticle(level, x, y, z, xd, yd, zd, sprites, rng));
        reg.register(FinlandiaParticles.SHELL_CASING, sprites ->
                (SimpleParticleType type, ClientLevel level, double x, double y, double z,
                 double xd, double yd, double zd, RandomSource rng) ->
                        new ShellCasingParticle(level, x, y, z, xd, yd, zd, sprites, rng));
        reg.register(FinlandiaParticles.RAILGUN_PLASMA, sprites ->
                (SimpleParticleType type, ClientLevel level, double x, double y, double z,
                 double xd, double yd, double zd, RandomSource rng) ->
                        new RailgunPlasmaParticle(level, x, y, z, xd, yd, zd, sprites, rng));
        reg.register(FinlandiaParticles.GUN_SMOKE, sprites ->
                (SimpleParticleType type, ClientLevel level, double x, double y, double z,
                 double xd, double yd, double zd, RandomSource rng) ->
                        new GunSmokeParticle(level, x, y, z, xd, yd, zd, sprites, rng));
    }

    /** Crisp 3-tick full-bright tactical starburst muzzle flash with random roll angle. */
    private static final class MuzzleFlashParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float baseSize;

        MuzzleFlashParticle(ClientLevel level, double x, double y, double z,
                            double xd, double yd, double zd, SpriteSet sprites, RandomSource rng) {
            super(level, x, y, z, xd * 0.15, yd * 0.15, zd * 0.15, sprites.first());
            this.sprites = sprites;
            this.hasPhysics = false;
            this.gravity = 0.0f;
            this.friction = 0.85f;
            this.lifetime = 3;
            this.baseSize = 0.24f + rng.nextFloat() * 0.12f;
            this.quadSize = this.baseSize;
            this.roll = rng.nextFloat() * ((float) Math.PI * 2.0f);
            this.oRoll = this.roll;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.setSpriteFromAge(this.sprites);
            float t = (float) this.age / (float) this.lifetime;
            this.quadSize = this.baseSize * (t < 0.45f ? 1.25f : (1.15f - t * 0.75f));
            this.alpha = Mth.clamp(1.1f - t * 0.9f, 0.0f, 1.0f);
            this.move(this.xd, this.yd, this.zd);
        }

        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.TRANSLUCENT;
        }

        @Override
        protected int getLightCoords(float partialTick) {
            return FULL_BRIGHT;
        }
    }

    /** Luminous golden-yellow video-game bullet tracer wake spark. */
    private static final class BulletTracerParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float baseSize;

        BulletTracerParticle(ClientLevel level, double x, double y, double z,
                             double xd, double yd, double zd, SpriteSet sprites, RandomSource rng) {
            super(level, x, y, z, xd, yd, zd, sprites.first());
            this.sprites = sprites;
            this.hasPhysics = false;
            this.gravity = 0.0f;
            this.friction = 0.82f;
            this.lifetime = 4 + rng.nextInt(2);
            this.baseSize = 0.11f + rng.nextFloat() * 0.05f;
            this.quadSize = this.baseSize;
            this.roll = rng.nextFloat() * ((float) Math.PI * 2.0f);
            this.oRoll = this.roll;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.setSpriteFromAge(this.sprites);
            float t = (float) this.age / (float) this.lifetime;
            this.quadSize = this.baseSize * (1.0f - t * 0.72f);
            this.alpha = Mth.clamp(1.0f - t * 0.85f, 0.0f, 1.0f);
            this.xd *= this.friction;
            this.yd *= this.friction;
            this.zd *= this.friction;
            this.move(this.xd, this.yd, this.zd);
        }

        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.TRANSLUCENT;
        }

        @Override
        protected int getLightCoords(float partialTick) {
            return FULL_BRIGHT;
        }
    }

    /** Hot fiery yellow-orange ricochet sparks with gravity bounce off blocks. */
    private static final class ImpactSparkParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float spinSpeed;
        private final float baseSize;

        ImpactSparkParticle(ClientLevel level, double x, double y, double z,
                            double xd, double yd, double zd, SpriteSet sprites, RandomSource rng) {
            super(level, x, y, z, xd, yd, zd, sprites.first());
            this.sprites = sprites;
            this.hasPhysics = true;
            this.gravity = 0.65f;
            this.friction = 0.94f;
            this.lifetime = 7 + rng.nextInt(5);
            this.baseSize = 0.10f + rng.nextFloat() * 0.06f;
            this.quadSize = this.baseSize;
            this.roll = rng.nextFloat() * ((float) Math.PI * 2.0f);
            this.oRoll = this.roll;
            this.spinSpeed = (rng.nextBoolean() ? 1.0f : -1.0f) * (0.25f + rng.nextFloat() * 0.35f);
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.oRoll = this.roll;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.setSpriteFromAge(this.sprites);
            this.yd -= 0.04 * this.gravity;
            double prevYd = this.yd;
            this.move(this.xd, this.yd, this.zd);
            if (this.onGround && prevYd < -0.04) {
                this.yd = -prevYd * 0.42;
                this.xd *= 0.72;
                this.zd *= 0.72;
            } else {
                this.xd *= this.friction;
                this.yd *= this.friction;
                this.zd *= this.friction;
            }
            this.roll += this.spinSpeed;
            float t = (float) this.age / (float) this.lifetime;
            this.quadSize = this.baseSize * (1.0f - t * 0.55f);
            this.alpha = Mth.clamp(1.0f - t * 0.75f, 0.0f, 1.0f);
        }

        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.TRANSLUCENT;
        }

        @Override
        protected int getLightCoords(float partialTick) {
            return FULL_BRIGHT;
        }
    }

    /** Tumbling shiny brass spent shell casing ejected from breech with realistic floor bounce! */
    private static final class ShellCasingParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private float spinSpeed;
        private int bounces = 0;

        ShellCasingParticle(ClientLevel level, double x, double y, double z,
                            double xd, double yd, double zd, SpriteSet sprites, RandomSource rng) {
            super(level, x, y, z, xd, yd, zd, sprites.first());
            this.sprites = sprites;
            this.hasPhysics = true;
            this.gravity = 0.75f;
            this.friction = 0.96f;
            this.lifetime = 28 + rng.nextInt(10);
            this.quadSize = 0.085f;
            this.roll = rng.nextFloat() * ((float) Math.PI * 2.0f);
            this.oRoll = this.roll;
            this.spinSpeed = (rng.nextBoolean() ? 1.0f : -1.0f) * (0.45f + rng.nextFloat() * 0.35f);
            this.setSprite(sprites.get(0, 6));
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.oRoll = this.roll;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.yd -= 0.04 * this.gravity;
            double prevYd = this.yd;
            this.move(this.xd, this.yd, this.zd);
            if (this.onGround) {
                if (bounces < 2 && prevYd < -0.05) {
                    bounces++;
                    this.yd = -prevYd * 0.38;
                    this.xd *= 0.62;
                    this.zd *= 0.62;
                    this.spinSpeed *= 0.65f;
                } else {
                    this.xd *= 0.55;
                    this.zd *= 0.55;
                    this.spinSpeed *= 0.4f;
                }
            } else {
                this.xd *= this.friction;
                this.yd *= this.friction;
                this.zd *= this.friction;
                // Cycle tumbling brass shell sprite frames while airborne
                this.setSprite(this.sprites.get((this.age * 2) % 6, 6));
            }
            this.roll += this.spinSpeed;
            if (this.age > this.lifetime - 6) {
                this.alpha = Mth.clamp((this.lifetime - this.age) / 6.0f, 0.0f, 1.0f);
            }
        }

        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.TRANSLUCENT;
        }
    }

    /** Expanding electric cyan-white plasma shockwave ring for the Electromagnetic Railgun! */
    private static final class RailgunPlasmaParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;

        RailgunPlasmaParticle(ClientLevel level, double x, double y, double z,
                              double xd, double yd, double zd, SpriteSet sprites, RandomSource rng) {
            super(level, x, y, z, xd, yd, zd, sprites.first());
            this.sprites = sprites;
            this.hasPhysics = false;
            this.gravity = 0.0f;
            this.friction = 0.88f;
            this.lifetime = 7;
            this.startSize = 0.14f + rng.nextFloat() * 0.06f;
            this.quadSize = this.startSize;
            this.roll = rng.nextFloat() * ((float) Math.PI * 2.0f);
            this.oRoll = this.roll;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.oRoll = this.roll;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.setSpriteFromAge(this.sprites);
            float t = (float) this.age / (float) this.lifetime;
            this.quadSize = this.startSize * (1.0f + t * 1.45f);
            this.alpha = Mth.clamp(1.0f - t * 0.85f, 0.0f, 1.0f);
            this.roll += 0.14f;
            this.move(this.xd, this.yd, this.zd);
        }

        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.TRANSLUCENT;
        }

        @Override
        protected int getLightCoords(float partialTick) {
            return FULL_BRIGHT;
        }
    }

    /** Soft wispy translucent cordite gunsmoke puff expanding and rising gently after shots. */
    private static final class GunSmokeParticle extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float startSize;
        private final float spinSpeed;

        GunSmokeParticle(ClientLevel level, double x, double y, double z,
                         double xd, double yd, double zd, SpriteSet sprites, RandomSource rng) {
            super(level, x, y, z, xd, yd, zd, sprites.first());
            this.sprites = sprites;
            this.hasPhysics = false;
            this.gravity = 0.0f;
            this.friction = 0.90f;
            this.lifetime = 14 + rng.nextInt(8);
            this.startSize = 0.10f + rng.nextFloat() * 0.05f;
            this.quadSize = this.startSize;
            this.alpha = 0.62f;
            this.roll = rng.nextFloat() * ((float) Math.PI * 2.0f);
            this.oRoll = this.roll;
            this.spinSpeed = (rng.nextFloat() - 0.5f) * 0.08f;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.oRoll = this.roll;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.setSpriteFromAge(this.sprites);
            float t = (float) this.age / (float) this.lifetime;
            this.quadSize = this.startSize * (1.0f + t * 2.1f);
            this.alpha = Mth.clamp(0.62f * (1.0f - t), 0.0f, 1.0f);
            this.yd += 0.0032;
            this.xd *= this.friction;
            this.yd *= this.friction;
            this.zd *= this.friction;
            this.roll += this.spinSpeed;
            this.move(this.xd, this.yd, this.zd);
        }

        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.TRANSLUCENT;
        }
    }
}
