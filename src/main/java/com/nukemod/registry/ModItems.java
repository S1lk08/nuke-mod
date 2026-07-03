package com.nukemod.registry;

import com.nukemod.NukeMod;
import com.nukemod.item.NukeRadioItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {
    public static Item NUKE_RADIO;

    public static void register() {
        NUKE_RADIO = Registry.register(
                Registries.ITEM,
                Identifier.of(NukeMod.MOD_ID, "nuke_radio"),
                new NukeRadioItem(new Item.Settings().maxCount(1))
        );

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(NUKE_RADIO));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(NUKE_RADIO));
    }
}
