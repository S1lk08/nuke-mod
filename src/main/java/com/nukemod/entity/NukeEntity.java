package com.nukemod.entity;

import com.nukemod.explosion.NukeExplosion;
import com.nukemod.registry.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * The bomb dropped by the radio strike. Falls under simple gravity, whistles
 * on the way down, and detonates a NukeExplosion on impact with the ground
 * (or after a maximum fall time, in case it never actually hits a solid block).
 */
public class NukeEntity extends Entity {
    private static final TrackedData<Boolean> ARMED =
            DataTracker.registerData(NukeEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private int fuseTicks = 0;
    private static final int MAX_FUSE = 20 * 12; // safety fuse: detonate after 12s no matter what
    private boolean whistlePlayed = false;

    public NukeEntity(EntityType<? extends NukeEntity> type, World world) {
        super(type, world);
        this.noClip = false;
        this.setNoGravity(false);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(ARMED, true);
    }

    @Override
    public void tick() {
        super.tick();

        if (!whistlePlayed) {
            whistlePlayed = true;
            getWorld().playSound(null, getBlockPos(), ModSounds.NUKE_WHISTLE, SoundCategory.HOSTILE, 4.0f, 1.0f);
        }

        fuseTicks++;

        // simple accelerating fall, capped, plus a very slight forward drift for visual interest
        double fallSpeed = Math.min(1.6, 0.05 * fuseTicks);
        this.setVelocity(this.getVelocity().x * 0.98, -fallSpeed, this.getVelocity().z * 0.98);
        this.move(net.minecraft.entity.MovementType.SELF, this.getVelocity());

        if (!getWorld().isClient) {
            boolean hitGround = getWorld().getBlockState(getBlockPos().down()).isSolidBlock(getWorld(), getBlockPos().down())
                    || this.verticalCollision;

            if (hitGround || fuseTicks > MAX_FUSE) {
                detonate();
            }
        } else {
            // client-side falling smoke trail
            if (getWorld().random.nextFloat() < 0.6f) {
                getWorld().addParticle(net.minecraft.particle.ParticleTypes.SMOKE,
                        getX() + (getWorld().random.nextDouble() - 0.5) * 0.3,
                        getY() + 0.8,
                        getZ() + (getWorld().random.nextDouble() - 0.5) * 0.3,
                        0, 0.02, 0);
                getWorld().addParticle(net.minecraft.particle.ParticleTypes.SMALL_FLAME,
                        getX(), getY() + 0.5, getZ(), 0, -0.05, 0);
            }
        }
    }

    private void detonate() {
        if (getWorld().isClient) return;
        BlockPos pos = this.getBlockPos();
        NukeExplosion.detonate((ServerWorld) getWorld(), pos);
        this.discard();
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.fuseTicks = nbt.getInt("FuseTicks");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("FuseTicks", this.fuseTicks);
    }

    @Override
    public Packet<net.minecraft.network.listener.ClientPlayPacketListener> createSpawnPacket(net.minecraft.server.network.EntityTrackerEntry entityTrackerEntry) {
        return new EntitySpawnS2CPacket(this, entityTrackerEntry);
    }
}
