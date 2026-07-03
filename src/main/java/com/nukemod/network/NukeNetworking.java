package com.nukemod.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class NukeNetworking {
    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(NukeFlashPayload.ID, NukeFlashPayload.CODEC);
    }
}
