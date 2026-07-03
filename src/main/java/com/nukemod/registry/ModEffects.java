package com.nukemod.registry;

import com.nukemod.NukeMod;
import com.nukemod.effect.RadiationEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

public class ModEffects {
    public static RegistryEntry<StatusEffect> RADIATION;

    public static void register() {
        RADIATION = Registry.registerReference(
                Registries.STATUS_EFFECT,
                Identifier.of(NukeMod.MOD_ID, "radiation"),
                new RadiationEffect()
        );
    }
}
