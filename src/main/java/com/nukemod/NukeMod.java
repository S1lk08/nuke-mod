package com.nukemod;

import com.nukemod.command.NukeCommand;
import com.nukemod.network.NukeNetworking;
import com.nukemod.registry.ModEffects;
import com.nukemod.registry.ModEntities;
import com.nukemod.registry.ModItems;
import com.nukemod.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NukeMod implements ModInitializer {
    public static final String MOD_ID = "nukemod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[NukeMod] Arming warheads...");

        ModSounds.register();
        ModItems.register();
        ModEntities.register();
        ModEffects.register();
        NukeNetworking.registerCommon();
        NukeCommand.register();

        LOGGER.info("[NukeMod] Ready. Handle with care.");
    }
}
