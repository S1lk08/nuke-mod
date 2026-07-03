package com.nukemod.item;

import com.nukemod.entity.NukeEntity;
import com.nukemod.registry.ModEntities;
import com.nukemod.registry.ModSounds;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.hit.BlockHitResult;
import net.minecraft.hit.HitResult;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.server.world.ServerWorld;

public class NukeRadioItem extends Item {
    /** Height above the target the bomb is spawned at before it falls. */
    private static final double DROP_HEIGHT = 180.0;
    /** How far out the player's look-ray is projected to find a strike target. */
    private static final double MAX_RANGE = 128.0;
    private static final int COOLDOWN_TICKS = 20 * 30; // 30 second cooldown so it can't be spammed

    public NukeRadioItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        if (player.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }

        BlockPos targetPos = findTargetPos(world, player);

        if (!world.isClient) {
            ServerWorld serverWorld = (ServerWorld) world;

            world.playSound(null, player.getBlockPos(), ModSounds.RADIO_ACTIVATE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            player.sendMessage(Text.literal("§c§l[RADIO] §rStrike coordinates locked. Ordnance inbound..."), true);

            NukeEntity nuke = new NukeEntity(ModEntities.NUKE, serverWorld);
            nuke.setPosition(targetPos.getX() + 0.5, targetPos.getY() + DROP_HEIGHT, targetPos.getZ() + 0.5);
            serverWorld.spawnEntity(nuke);

            // Whistle plays from the falling bomb itself (see NukeEntity), tracking the descent.
            player.getItemCooldownManager().set(this, COOLDOWN_TICKS);
        }

        player.swingHand(hand);
        return TypedActionResult.success(stack, world.isClient);
    }

    private BlockPos findTargetPos(World world, PlayerEntity player) {
        Vec3d start = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d end = start.add(look.multiply(MAX_RANGE));

        BlockHitResult hit = world.raycast(new net.minecraft.world.RaycastContext(
                start, end,
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                player
        ));

        if (hit.getType() == HitResult.Type.BLOCK) {
            return hit.getBlockPos();
        }

        // No block in range - strike straight ahead at max range, clamped to a sane height.
        Vec3d fallback = start.add(look.multiply(MAX_RANGE));
        return BlockPos.ofFloored(fallback.x, Math.max(fallback.y, world.getBottomY() + 1), fallback.z);
    }
}
