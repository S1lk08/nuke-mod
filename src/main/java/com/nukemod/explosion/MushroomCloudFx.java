package com.nukemod.explosion;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Builds the mushroom cloud in stages over several seconds:
 *   1. Blinding flash / fireball at ground zero
 *   2. Rising stem of smoke and fire
 *   3. Cap starting to bloom outward at altitude
 *   4. Cap fully expanded, "cauliflower" churn on the underside
 *   5. Slow drift and dissipation
 */
public class MushroomCloudFx {

    public static void begin(ServerWorld world, BlockPos origin) {
        // Stage 0: instant fireball at ground zero
        spawnFireball(world, origin);

        for (int stage = 1; stage <= 5; stage++) {
            int delay = stage * 12; // spread stages ~0.6s apart
            final int s = stage;
            NukeTickHandler.schedule(world, delay, w -> growStage(w, origin, s));
        }

        // Continued stem/cap churn particles for a while after full bloom, for a "living" cloud
        for (int i = 0; i < 8; i++) {
            int delay = 70 + i * 15;
            double capRadius = 60 + i * 3;
            NukeTickHandler.schedule(world, delay, w -> churnCap(w, origin, capRadius));
        }
    }

    private static void spawnFireball(ServerWorld world, BlockPos origin) {
        double x = origin.getX() + 0.5, y = origin.getY() + 2, z = origin.getZ() + 0.5;
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 3, 2, 1, 2, 0);
        world.spawnParticles(TintedParticleEffect.create(ParticleTypes.FLASH, 0xFFFFFF), x, y, z, 6, 3, 3, 3, 0);
        world.spawnParticles(ParticleTypes.LAVA, x, y, z, 40, 4, 2, 4, 0.2);
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 80, 4, 3, 4, 0.05);
    }

    private static void growStage(ServerWorld world, BlockPos origin, int stage) {
        double baseX = origin.getX() + 0.5;
        double baseZ = origin.getZ() + 0.5;
        double stemTop = origin.getY() + 12 + stage * 8; // stem rises each stage
        double capY = origin.getY() + 20 + stage * 9;
        double capRadius = 3 + stage * 3.2;

        // Stem: a rising column of smoke and embers
        for (double y = origin.getY(); y < stemTop; y += 2.0) {
            double jitter = (stemTop - y) / stemTop; // wider near the bottom
            world.spawnParticles(ParticleTypes.LARGE_SMOKE, baseX, y, baseZ, 4,
                    1.0 + jitter * 1.5, 0.5, 1.0 + jitter * 1.5, 0.02);
            if (world.random.nextFloat() < 0.4f) {
                world.spawnParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, baseX, y, baseZ, 1, 0.8, 0.3, 0.8, 0.01);
            }
        }

        // Cap: expanding ring/dome of cloud particles
        int ringPoints = 24 + stage * 8;
        for (int i = 0; i < ringPoints; i++) {
            double angle = (Math.PI * 2 * i) / ringPoints;
            for (double r = capRadius * 0.3; r <= capRadius; r += capRadius / 3.0) {
                double x = baseX + Math.cos(angle) * r;
                double z = baseZ + Math.sin(angle) * r;
                double yOff = capY + world.random.nextDouble() * (2 + stage);
                world.spawnParticles(ParticleTypes.CLOUD, x, yOff, z, 1,
                        0.4, 0.3, 0.4, 0.005);
                if (stage >= 3 && world.random.nextFloat() < 0.15f) {
                    world.spawnParticles(ParticleTypes.LARGE_SMOKE, x, yOff, z, 1, 0.3, 0.2, 0.3, 0.005);
                }
            }
        }
    }

    /** The cauliflower-like churning on the underside of the cap, and slow drift. */
    private static void churnCap(ServerWorld world, BlockPos origin, double capRadius) {
        double baseX = origin.getX() + 0.5;
        double baseZ = origin.getZ() + 0.5;
        double capY = origin.getY() + 65;
        int points = 30;
        for (int i = 0; i < points; i++) {
            double angle = world.random.nextDouble() * Math.PI * 2;
            double r = world.random.nextDouble() * capRadius;
            double x = baseX + Math.cos(angle) * r;
            double z = baseZ + Math.sin(angle) * r;
            double y = capY + world.random.nextDouble() * 6 - 3;
            world.spawnParticles(ParticleTypes.CLOUD, x, y, z, 1, 0.6, 0.4, 0.6, 0.01);
        }
    }
}
