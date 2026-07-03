package com.nukemod.registry;

import com.nukemod.NukeMod;
import com.nukemod.entity.NukeEntity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static EntityType<NukeEntity> NUKE;

    public static void register() {
        NUKE = Registry.register(
                Registries.ENTITY_TYPE,
                Identifier.of(NukeMod.MOD_ID, "nuke"),
                EntityType.Builder.<NukeEntity>create(NukeEntity::new, SpawnGroup.MISC)
                        .dimensions(EntityDimensions.fixed(1.0f, 2.2f))
                        .maxTrackingRange(256)
                        .trackingTickInterval(1)
                        .build("nuke")
        );
    }
}
