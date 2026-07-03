package com.nukemod.registry;

import com.nukemod.NukeMod;
import com.nukemod.entity.NukeEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static EntityType<NukeEntity> NUKE;

    public static void register() {
        RegistryKey<EntityType<?>> key =
                RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(NukeMod.MOD_ID, "nuke"));

        NUKE = Registry.register(
                Registries.ENTITY_TYPE,
                key,
                EntityType.Builder.<NukeEntity>create(NukeEntity::new, SpawnGroup.MISC)
                        .dimensions(1.0f, 2.2f)
                        .maxTrackingRange(256)
                        .trackingTickInterval(1)
                        .build(key)
        );
    }
}
