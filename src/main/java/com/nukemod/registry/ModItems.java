package com.nukemod.registry;

import com.nukemod.NukeMod;
import com.nukemod.item.NukeRadioItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class ModItems {
    public static Item NUKE_RADIO;

    public static void register() {
        RegistryKey<Item> key =
                RegistryKey.of(RegistryKeys.ITEM, Identifier.of(NukeMod.MOD_ID, "nuke_radio"));

        NUKE_RADIO = Registry.register(
                Registries.ITEM,
                key,
                new NukeRadioItem(new Item.Settings().registryKey(key).maxCount(1))
        );

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(NUKE_RADIO));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(NUKE_RADIO));
    }
}
