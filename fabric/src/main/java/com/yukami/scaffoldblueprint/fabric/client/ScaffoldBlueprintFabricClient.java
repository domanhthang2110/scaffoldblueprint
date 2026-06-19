package com.yukami.scaffoldblueprint.fabric.client;

import com.yukami.scaffoldblueprint.client.ScaffoldBlueprintClientNetworking;
import com.yukami.scaffoldblueprint.client.ScaffoldingPreviewRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public final class ScaffoldBlueprintFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScaffoldBlueprintClientNetworking.register();
        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                ScaffoldingPreviewRenderer.render(context.matrixStack(), context.camera(), context.consumers()));
    }
}
