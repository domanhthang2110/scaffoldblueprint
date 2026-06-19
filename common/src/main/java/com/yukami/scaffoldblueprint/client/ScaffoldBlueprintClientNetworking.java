package com.yukami.scaffoldblueprint.client;

import com.yukami.scaffoldblueprint.network.ClearPreviewPayload;
import dev.architectury.networking.NetworkManager;

public final class ScaffoldBlueprintClientNetworking {
    private ScaffoldBlueprintClientNetworking() {
    }

    public static void register() {
        NetworkManager.registerReceiver(
                NetworkManager.s2c(),
                ClearPreviewPayload.ID,
                ClearPreviewPayload.CODEC,
                (payload, context) -> context.queue(ScaffoldingPreviewState::clear)
        );
    }
}
