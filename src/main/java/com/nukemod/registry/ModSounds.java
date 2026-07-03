package com.nukemod.registry;

import com.nukemod.NukeMod;
import net.minecraft.registry.Registry;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {
    public static SoundEvent RADIO_ACTIVATE;
    public static SoundEvent NUKE_WHISTLE;
    public static SoundEvent NUKE_EXPLOSION;
    public static SoundEvent NUKE_RUMBLE;
    public static SoundEvent GEIGER_CLICK;

    private static SoundEvent register(String path) {
        Identifier id = Identifier.of(NukeMod.MOD_ID, path);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void register() {
        RADIO_ACTIVATE = register("radio_activate");
        NUKE_WHISTLE = register("nuke_whistle");
        NUKE_EXPLOSION = register("nuke_explosion");
        NUKE_RUMBLE = register("nuke_rumble");
        GEIGER_CLICK = register("geiger_click");
    }
}
