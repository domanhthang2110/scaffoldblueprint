package com.yukami.scaffoldblueprint.network;

import com.yukami.scaffoldblueprint.ScaffoldBlueprint;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ClearPreviewPayload() implements CustomPayload {
    public static final ClearPreviewPayload INSTANCE = new ClearPreviewPayload();
    public static final Id<ClearPreviewPayload> ID =
            new Id<>(Identifier.of(ScaffoldBlueprint.MOD_ID, "clear_preview"));
    public static final PacketCodec<RegistryByteBuf, ClearPreviewPayload> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
