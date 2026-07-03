package com.nukemod.client;

import com.nukemod.network.NukeFlashPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class NukeModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(NukeFlashPayload.ID, (payload, context) ->
                context.client().execute(() -> FlashOverlay.trigger(payload.intensity())));

        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> FlashOverlay.render(drawContext));
    }
}
