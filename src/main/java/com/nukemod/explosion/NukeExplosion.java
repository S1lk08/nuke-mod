package com.nukemod.explosion;

import com.nukemod.NukeMod;
import com.nukemod.network.NukeFlashPayload;
import com.nukemod.registry.ModEffects;
import com.nukemod.registry.ModSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;

import java.util.List;

/**
 * Orchestrates a full nuclear detonation: block destruction / charring,
 * entity damage + knockback (shockwave), flashbang, radiation, lingering
 * fallout, sounds, and kicks off the staged mushroom cloud VFX.
 *
 * Tune the radii below to taste / server performance.
 */
public class NukeExplosion {
    // --- Tunable radii (in blocks) ---
    private static final int CRATER_RADIUS = 14;        // full vaporization / crater
    private static final int SCORCH_RADIUS = 32;         // charred ground, ignited fires
    private static final int LEAF_STRIP_RADIUS = 55;      // leaves removed, glass melted to sand
    private static final double LETHAL_DAMAGE_RADIUS = 45; // near-instant death zone
    private static final double DAMAGE_FALLOFF_RADIUS = 90; // damage tapers to ~0 here
    private static final double SHOCKWAVE_RADIUS = 90;
    private static final double FLASH_RADIUS = 220;
    private static final double INITIAL_RADIATION_RADIUS = 70;
    private static final double FALLOUT_ZONE_RADIUS = 110;
    private static final int FALLOUT_DURATION_TICKS = 20 * 60 * 6; // 6 minutes of lingering fallout

    public static void detonate(ServerWorld world, BlockPos center) {
        NukeMod.LOGGER.info("[NukeMod] Detonation at {}", center);

        // Make sure the tick scheduler is live.
        NukeTickHandler.init();

        playSounds(world, center);
        damageAndShockwave(world, center);
        carveCrater(world, center);
        scorchAndIgnite(world, center);
        stripLeavesAndMeltGlass(world, center);
        flashNearbyPlayers(world, center);
        irradiate(world, center);

        NukeTickHandler.addFalloutZone(world, center, FALLOUT_ZONE_RADIUS, FALLOUT_DURATION_TICKS);

        MushroomCloudFx.begin(world, center);
    }

    private static void playSounds(ServerWorld world, BlockPos center) {
        world.playSound(null, center, ModSounds.NUKE_EXPLOSION, SoundCategory.BLOCKS, 40.0f, 0.9f);
        NukeTickHandler.schedule(world, 20, w ->
                w.playSound(null, center, ModSounds.NUKE_RUMBLE, SoundCategory.AMBIENT, 30.0f, 0.8f));
    }

    private static void damageAndShockwave(ServerWorld world, BlockPos center) {
        Vec3d centerVec = Vec3d.ofCenter(center);
        Box box = new Box(center).expand(SHOCKWAVE_RADIUS, SHOCKWAVE_RADIUS * 0.6, SHOCKWAVE_RADIUS);
        List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, box, e -> true);

        DamageSource explosionDamage = world.getDamageSources().create(DamageTypes.EXPLOSION);

        for (LivingEntity entity : entities) {
            double dist = entity.getPos().distanceTo(centerVec);
            if (dist > DAMAGE_FALLOFF_RADIUS) continue;

            if (dist <= LETHAL_DAMAGE_RADIUS) {
                entity.damage(world, explosionDamage, 10000.0f);
            } else {
                double falloff = 1.0 - ((dist - LETHAL_DAMAGE_RADIUS) / (DAMAGE_FALLOFF_RADIUS - LETHAL_DAMAGE_RADIUS));
                float dmg = (float) (falloff * 80.0);
                entity.damage(world, explosionDamage, dmg);
            }

            // Shockwave knockback, falls off with distance, always outward from ground zero.
            if (dist <= SHOCKWAVE_RADIUS && dist > 0.1) {
                double strength = Math.max(0, 1.0 - dist / SHOCKWAVE_RADIUS) * 3.5;
                Vec3d dir = entity.getPos().subtract(centerVec).normalize();
                entity.setVelocity(entity.getVelocity().add(dir.x * strength, Math.max(0.3, strength * 0.5), dir.z * strength));
                entity.velocityModified = true;
            }
        }
    }

    private static void carveCrater(ServerWorld world, BlockPos center) {
        int r = CRATER_RADIUS;
        for (BlockPos pos : BlockPos.iterate(center.add(-r, -r / 2, -r), center.add(r, r, r))) {
            double dist = Math.sqrt(pos.getSquaredDistance(center));
            // slightly flattened sphere so it reads as a crater, not a ball
            if (dist <= r) {
                BlockPos immutable = pos.toImmutable();
                if (world.getBlockState(immutable).isAir()) continue;
                if (dist > r * 0.85 && world.random.nextFloat() < 0.4f) continue; // rough crater lip
                world.setBlockState(immutable, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
    }

    private static void scorchAndIgnite(ServerWorld world, BlockPos center) {
        int r = SCORCH_RADIUS;
        for (BlockPos pos : BlockPos.iterate(center.add(-r, -6, -r), center.add(r, 12, r))) {
            double dist = Math.sqrt(pos.getSquaredDistance(center));
            if (dist > r || dist <= CRATER_RADIUS) continue;

            BlockPos immutable = pos.toImmutable();
            BlockState state = world.getBlockState(immutable);
            if (state.isAir()) continue;

            Block block = state.getBlock();

            if (isTopSurfaceBlock(world, immutable, state)) {
                double intensity = 1.0 - (dist - CRATER_RADIUS) / (r - CRATER_RADIUS);
                if (world.random.nextDouble() < intensity) {
                    world.setBlockState(immutable, charredReplacementFor(state), Block.NOTIFY_ALL);
                    // occasionally set the block above alight
                    BlockPos above = immutable.up();
                    if (world.getBlockState(above).isAir() && world.random.nextFloat() < intensity * 0.5f) {
                        world.setBlockState(above, Blocks.FIRE.getDefaultState(), Block.NOTIFY_ALL);
                    }
                }
            }
        }
    }

    private static boolean isTopSurfaceBlock(World world, BlockPos pos, BlockState state) {
        return world.getBlockState(pos.up()).isAir() && !state.isAir();
    }

    private static BlockState charredReplacementFor(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.GRASS_BLOCK || block == Blocks.DIRT || block == Blocks.COARSE_DIRT
                || block == Blocks.PODZOL || block == Blocks.MYCELIUM) {
            return Blocks.BLACK_CONCRETE_POWDER.getDefaultState();
        }
        if (block == Blocks.SAND || block == Blocks.RED_SAND) {
            return Blocks.BLACKSTONE.getDefaultState();
        }
        if (block == Blocks.OAK_LOG || block == Blocks.SPRUCE_LOG || block == Blocks.BIRCH_LOG
                || block == Blocks.JUNGLE_LOG || block == Blocks.ACACIA_LOG || block == Blocks.DARK_OAK_LOG
                || block == Blocks.MANGROVE_LOG || block == Blocks.CHERRY_LOG) {
            return Blocks.BASALT.getDefaultState();
        }
        if (block instanceof PlantBlock || block instanceof TallPlantBlock || block instanceof SaplingBlock) {
            return Blocks.AIR.getDefaultState();
        }
        if (state.isIn(BlockTags.PLANKS)) {
            return Blocks.BLACKSTONE.getDefaultState();
        }
        // default: just darken via coarse dirt fallback so nothing looks untouched
        return Blocks.BLACK_CONCRETE_POWDER.getDefaultState();
    }

    private static void stripLeavesAndMeltGlass(ServerWorld world, BlockPos center) {
        int r = LEAF_STRIP_RADIUS;
        for (BlockPos pos : BlockPos.iterate(center.add(-r, -8, -r), center.add(r, 20, r))) {
            double dist = Math.sqrt(pos.getSquaredDistance(center));
            if (dist > r) continue;

            BlockPos immutable = pos.toImmutable();
            BlockState state = world.getBlockState(immutable);
            if (state.isAir()) continue;
            Block block = state.getBlock();

            if (state.isIn(BlockTags.LEAVES)) {
                double chance = 1.0 - (dist / r);
                if (world.random.nextDouble() < Math.max(0.15, chance)) {
                    world.setBlockState(immutable, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                }
            } else if (isGlass(block)) {
                if (dist <= r * 0.7) {
                    world.setBlockState(immutable, Blocks.SAND.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
    }

    private static boolean isGlass(Block block) {
        return block instanceof net.minecraft.block.AbstractGlassBlock
                || block instanceof net.minecraft.block.StainedGlassBlock
                || block instanceof net.minecraft.block.StainedGlassPaneBlock
                || block == Blocks.GLASS || block == Blocks.GLASS_PANE || block == Blocks.TINTED_GLASS;
    }

    private static void flashNearbyPlayers(ServerWorld world, BlockPos center) {
        Vec3d centerVec = Vec3d.ofCenter(center);
        for (ServerPlayerEntity player : world.getPlayers()) {
            double dist = player.getPos().distanceTo(centerVec);
            if (dist > FLASH_RADIUS) continue;
            float intensity = (float) Math.max(0.15, 1.0 - (dist / FLASH_RADIUS));
            ServerPlayNetworking.send(player, new NukeFlashPayload(intensity));
        }
    }

    private static void irradiate(ServerWorld world, BlockPos center) {
        Vec3d centerVec = Vec3d.ofCenter(center);
        Box box = new Box(center).expand(INITIAL_RADIATION_RADIUS, 30, INITIAL_RADIATION_RADIUS);
        List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, box, e -> true);
        for (LivingEntity entity : entities) {
            double dist = entity.getPos().distanceTo(centerVec);
            if (dist > INITIAL_RADIATION_RADIUS) continue;
            int amplifier = dist < INITIAL_RADIATION_RADIUS * 0.4 ? 3 : (dist < INITIAL_RADIATION_RADIUS * 0.7 ? 2 : 1);
            entity.addStatusEffect(new StatusEffectInstance(ModEffects.RADIATION, 20 * 90, amplifier, false, true, true));
        }
    }
}
