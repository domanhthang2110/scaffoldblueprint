package com.yukami.scaffoldblueprint.network;

import com.yukami.scaffoldblueprint.ScaffoldBlueprint;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public record PlacePreviewPayload(BlockPos origin, Direction facing, Hand hand) implements CustomPayload {
    public static final Id<PlacePreviewPayload> ID =
            new Id<>(Identifier.of(ScaffoldBlueprint.MOD_ID, "place_preview"));
    public static final PacketCodec<RegistryByteBuf, PlacePreviewPayload> CODEC = CustomPayload.codecOf(
            (payload, buffer) -> {
                buffer.writeBlockPos(payload.origin);
                buffer.writeEnumConstant(payload.facing);
                buffer.writeEnumConstant(payload.hand);
            },
            buffer -> new PlacePreviewPayload(
                    buffer.readBlockPos(),
                    buffer.readEnumConstant(Direction.class),
                    buffer.readEnumConstant(Hand.class)
            )
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
