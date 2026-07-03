package com.nukemod.entity;

import com.nukemod.explosion.NukeExplosion;
import com.nukemod.registry.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.world.World;

/**
 * The bomb dropped by the radio strike. Falls under simple gravity, whistles
 * on the way down, and detonates a NukeExplosion on impact with the ground
 * (or after a maximum fall time, in case it never actually hits a solid block).
 */
public class NukeEntity extends Entity {
    private static final int MAX_FUSE = 20 * 12; // safety fuse: detonate after 12s no matter what

    private int fuseTicks = 0;
    private boolean whistlePlayed = false;

    public NukeEntity(EntityType<? extends NukeEntity> type, World world) {
        super(type, world);
        this.noClip = false;
        this.setNoGravity(false);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();

        World world = getEntityWorld();

        if (!whistlePlayed) {
            whistlePlayed = true;
            world.playSound(null, getBlockPos(), ModSounds.NUKE_WHISTLE, SoundCategory.HOSTILE, 4.0f, 1.0f);
        }

        fuseTicks++;

        // simple accelerating fall, capped, plus a very slight forward drift for visual interest
        double fallSpeed = Math.min(1.6, 0.05 * fuseTicks);
        this.setVelocity(this.getVelocity().x * 0.98, -fallSpeed, this.getVelocity().z * 0.98);
        this.move(MovementType.SELF, this.getVelocity());

        if (!world.isClient()) {
            boolean hitGround = world.getBlockState(getBlockPos().down()).isSolidBlock(world, getBlockPos().down())
                    || this.verticalCollision;

            if (hitGround || fuseTicks > MAX_FUSE) {
                detonate();
            }
        } else {
            // client-side falling smoke trail
            if (world.random.nextFloat() < 0.6f) {
                world.addParticleClient(ParticleTypes.SMOKE,
                        getX() + (world.random.nextDouble() - 0.5) * 0.3,
                        getY() + 0.8,
                        getZ() + (world.random.nextDouble() - 0.5) * 0.3,
                        0.0, 0.02, 0.0);
                world.addParticleClient(ParticleTypes.SMALL_FLAME,
                        getX(), getY() + 0.5, getZ(), 0.0, -0.05, 0.0);
            }
        }
    }

    private void detonate() {
        World world = getEntityWorld();
        if (world.isClient()) return;
        NukeExplosion.detonate((ServerWorld) world, this.getBlockPos());
        this.discard();
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        // The falling bomb is indestructible; it detonates on impact or fuse timeout.
        return false;
    }

    @Override
    protected void readCustomData(ReadView view) {
        this.fuseTicks = view.getInt("FuseTicks", 0);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        view.putInt("FuseTicks", this.fuseTicks);
    }

    @Override
    public Packet<net.minecraft.network.listener.ClientPlayPacketListener> createSpawnPacket(net.minecraft.server.network.EntityTrackerEntry entityTrackerEntry) {
        return new EntitySpawnS2CPacket(this, entityTrackerEntry);
    }
}
