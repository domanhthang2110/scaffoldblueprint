package com.yukami.scaffoldblueprint.neoforge.client;

import com.yukami.scaffoldblueprint.client.ScaffoldBlueprintClientNetworking;
import com.yukami.scaffoldblueprint.client.ScaffoldingPreviewRenderer;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class ScaffoldBlueprintNeoForgeClient {
    private ScaffoldBlueprintNeoForgeClient() {
    }

    public static void init() {
        ScaffoldBlueprintClientNetworking.register();
        NeoForge.EVENT_BUS.addListener(ScaffoldBlueprintNeoForgeClient::renderLevel);
    }

    private static void renderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            ScaffoldingPreviewRenderer.render(
                    event.getPoseStack(),
                    event.getCamera(),
                    net.minecraft.client.MinecraftClient.getInstance()
                            .getBufferBuilders()
                            .getEntityVertexConsumers()
            );
        }
    }
}
