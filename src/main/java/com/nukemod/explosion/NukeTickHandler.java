package com.nukemod.explosion;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Lightweight scheduler so we can spread mushroom-cloud growth and fallout
 * ash over many ticks instead of doing it all in one instant (which both
 * looks bad and would spike the server).
 */
public class NukeTickHandler {
    private record DelayedTask(ServerWorld world, int ticksLeft, Consumer<ServerWorld> task) {
    }

    private record FalloutZone(ServerWorld world, BlockPos center, double radius, int ticksLeft) {
    }

    private static final List<DelayedTask> TASKS = new ArrayList<>();
    private static final List<FalloutZone> ZONES = new ArrayList<>();
    private static boolean registered = false;

    public static void init() {
        if (registered) return;
        registered = true;
        ServerTickEvents.END_WORLD_TICK.register(NukeTickHandler::onWorldTick);
    }

    public static void schedule(ServerWorld world, int delayTicks, Consumer<ServerWorld> task) {
        TASKS.add(new DelayedTask(world, delayTicks, task));
    }

    public static void addFalloutZone(ServerWorld world, BlockPos center, double radius, int durationTicks) {
        ZONES.add(new FalloutZone(world, center, radius, durationTicks));
    }

    private static void onWorldTick(ServerWorld world) {
        Iterator<DelayedTask> taskIt = TASKS.iterator();
        List<DelayedTask> toRun = new ArrayList<>();
        List<DelayedTask> remaining = new ArrayList<>();
        while (taskIt.hasNext()) {
            DelayedTask t = taskIt.next();
            if (t.world() != world) {
                remaining.add(t);
                continue;
            }
            if (t.ticksLeft() <= 0) {
                toRun.add(t);
            } else {
                remaining.add(new DelayedTask(t.world(), t.ticksLeft() - 1, t.task()));
            }
        }
        TASKS.clear();
        TASKS.addAll(remaining);
        for (DelayedTask t : toRun) {
            t.task().accept(t.world());
        }

        Iterator<FalloutZone> zoneIt = ZONES.iterator();
        List<FalloutZone> nextZones = new ArrayList<>();
        while (zoneIt.hasNext()) {
            FalloutZone z = zoneIt.next();
            if (z.world() != world) {
                nextZones.add(z);
                continue;
            }
            if (z.ticksLeft() <= 0) continue;

            if (world.getTime() % 10 == 0) {
                FalloutFx.tickFalloutAsh(world, z.center(), z.radius());
            }
            if (world.getTime() % 100 == 0) {
                FalloutFx.applyLingeringRadiation(world, z.center(), z.radius());
            }
            nextZones.add(new FalloutZone(z.world(), z.center(), z.radius(), z.ticksLeft() - 1));
        }
        ZONES.clear();
        ZONES.addAll(nextZones);
    }
}
