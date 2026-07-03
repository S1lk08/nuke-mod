package com.nukemod.network;

import com.nukemod.NukeMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Sent from server to nearby clients when a nuke detonates, so they can
 * render a full-screen white flashbang overlay that fades out.
 *
 * @param intensity 0..1, how strong the flash should be (falls off with distance)
 */
public record NukeFlashPayload(float intensity) implements CustomPayload {
    public static final CustomPayload.Id<NukeFlashPayload> ID =
            new CustomPayload.Id<>(Identifier.of(NukeMod.MOD_ID, "flash"));

    public static final PacketCodec<RegistryByteBuf, NukeFlashPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, NukeFlashPayload::intensity,
            NukeFlashPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
