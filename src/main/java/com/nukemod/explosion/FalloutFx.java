package com.nukemod.explosion;

import com.nukemod.registry.ModEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Box;

import java.util.List;

public class FalloutFx {

    /** Slow gray ash drifting down over the irradiated area. */
    public static void tickFalloutAsh(ServerWorld world, BlockPos center, double radius) {
        int particles = 12;
        for (int i = 0; i < particles; i++) {
            double angle = world.random.nextDouble() * Math.PI * 2;
            double dist = world.random.nextDouble() * radius;
            double x = center.getX() + Math.cos(angle) * dist;
            double z = center.getZ() + Math.sin(angle) * dist;
            int topY = world.getTopY();
            double y = center.getY() + 20 + world.random.nextDouble() * 30;

            world.spawnParticles(ParticleTypes.WHITE_ASH, x, y, z, 1, 0.2, 0.1, 0.2, 0.01);
            if (world.random.nextFloat() < 0.3f) {
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y - 5, z, 1, 0.3, 0.3, 0.3, 0.005);
            }
        }
    }

    /** Reapplies mild radiation to anything lingering in the fallout zone. */
    public static void applyLingeringRadiation(ServerWorld world, BlockPos center, double radius) {
        Box box = new Box(center).expand(radius, 30, radius);
        List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, box, e -> true);
        for (LivingEntity entity : entities) {
            double dist = entity.getPos().distanceTo(Vec3d.ofCenter(center));
            if (dist > radius) continue;
            int amplifier = dist < radius * 0.3 ? 2 : (dist < radius * 0.6 ? 1 : 0);
            entity.addStatusEffect(new StatusEffectInstance(ModEffects.RADIATION, 20 * 12, amplifier, false, true, true));
        }
    }
}
