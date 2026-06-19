package com.yukami.scaffoldblueprint.network;

import com.yukami.scaffoldblueprint.item.ScaffoldingBlueprintItem;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ScaffoldBlueprintNetworking {
    private ScaffoldBlueprintNetworking() {
    }

    public static void register() {
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(ClearPreviewPayload.ID, ClearPreviewPayload.CODEC);
        }
        NetworkManager.registerReceiver(
                NetworkManager.c2s(),
                PlacePreviewPayload.ID,
                PlacePreviewPayload.CODEC,
                ScaffoldBlueprintNetworking::handlePlacePreview
        );
    }

    private static void handlePlacePreview(
            PlacePreviewPayload payload,
            NetworkManager.PacketContext context
    ) {
        context.queue(() -> {
            PlayerEntity player = context.getPlayer();
            boolean placed = ScaffoldingBlueprintItem.deployPreview(
                    player.getWorld(),
                    player.getStackInHand(payload.hand()),
                    player,
                    payload.origin(),
                    payload.facing(),
                    payload.hand()
            );
            if (placed && player instanceof ServerPlayerEntity serverPlayer) {
                NetworkManager.sendToPlayer(serverPlayer, ClearPreviewPayload.INSTANCE);
            }
        });
    }
}
