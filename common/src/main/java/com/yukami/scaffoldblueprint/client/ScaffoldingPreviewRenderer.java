package com.yukami.scaffoldblueprint.client;

import com.yukami.scaffoldblueprint.item.ScaffoldingBlueprintItem;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ScaffoldingBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ScaffoldingPreviewRenderer {
    private static final float GHOST_ALPHA = 0.42F;
    private static World cachedWorld;
    private static List<BlockPos> cachedPositions = List.of();
    private static long cachedSupportSignature;
    private static Map<BlockPos, Integer> cachedSupportDistances = Map.of();

    private ScaffoldingPreviewRenderer() {
    }

    public static void render(
            MatrixStack matrices,
            Camera camera,
            VertexConsumerProvider consumers
    ) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            return;
        }

        ItemStack blueprint = ScaffoldingPreviewState.getHeldBlueprint(client);
        if (blueprint.isEmpty()) {
            return;
        }

        List<BlockPos> positions = ScaffoldingPreviewState.getPositions(blueprint, client.world);
        if (positions.isEmpty()) {
            return;
        }

        Set<BlockPos> previewBlocks = new HashSet<>(positions);
        Map<BlockPos, Integer> supportDistances = getSupportDistances(client, positions, previewBlocks);
        Vec3d cameraPos = camera.getPos();
        for (BlockPos pos : positions) {
            boolean obstructed = !client.world.getBlockState(pos).isAir();
            int distance = supportDistances.getOrDefault(pos, ScaffoldingBlock.MAX_DISTANCE);
            boolean unsupported = distance >= ScaffoldingBlock.MAX_DISTANCE;
            float red = obstructed ? 1.0F : unsupported ? 1.0F : 0.65F;
            float green = obstructed ? 0.2F : unsupported ? 0.9F : 0.85F;
            float blue = obstructed ? 0.2F : unsupported ? 0.25F : 1.0F;
            VertexConsumerProvider ghostConsumers = layer -> new GhostVertexConsumer(
                    consumers.getBuffer(RenderLayer.getTranslucent()),
                    red,
                    green,
                    blue,
                    GHOST_ALPHA
            );

            matrices.push();
            matrices.translate(
                    pos.getX() - cameraPos.x,
                    pos.getY() - cameraPos.y,
                    pos.getZ() - cameraPos.z
            );
            int light = WorldRenderer.getLightmapCoordinates(client.world, pos);
            boolean hanging = distance > 0
                    && !previewBlocks.contains(pos.down())
                    && !client.world.getBlockState(pos.down()).isOf(Blocks.SCAFFOLDING);
            BlockState previewState = Blocks.SCAFFOLDING.getDefaultState()
                    .with(ScaffoldingBlock.DISTANCE, distance)
                    .with(ScaffoldingBlock.BOTTOM, hanging);
            client.getBlockRenderManager().renderBlockAsEntity(
                    previewState,
                    matrices,
                    ghostConsumers,
                    light,
                    OverlayTexture.DEFAULT_UV
            );
            if (obstructed) {
                drawObstructionOverlay(
                        matrices,
                        consumers.getBuffer(RenderLayer.getGuiOverlay())
                );
            }
            matrices.pop();
        }
    }

    private static void drawObstructionOverlay(MatrixStack matrices, VertexConsumer consumer) {
        float min = -0.002F;
        float max = 1.002F;
        int red = 255;
        int green = 32;
        int blue = 32;
        int alpha = 72;

        quad(matrices, consumer, min, min, min, min, max, min, max, max, min, max, min, min, red, green, blue, alpha);
        quad(matrices, consumer, max, min, max, max, max, max, min, max, max, min, min, max, red, green, blue, alpha);
        quad(matrices, consumer, min, min, max, min, max, max, min, max, min, min, min, min, red, green, blue, alpha);
        quad(matrices, consumer, max, min, min, max, max, min, max, max, max, max, min, max, red, green, blue, alpha);
        quad(matrices, consumer, min, min, max, min, min, min, max, min, min, max, min, max, red, green, blue, alpha);
        quad(matrices, consumer, min, max, min, min, max, max, max, max, max, max, max, min, red, green, blue, alpha);
    }

    private static void quad(
            MatrixStack matrices,
            VertexConsumer consumer,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            int red, int green, int blue, int alpha
    ) {
        consumer.vertex(matrices.peek(), x1, y1, z1).color(red, green, blue, alpha);
        consumer.vertex(matrices.peek(), x2, y2, z2).color(red, green, blue, alpha);
        consumer.vertex(matrices.peek(), x3, y3, z3).color(red, green, blue, alpha);
        consumer.vertex(matrices.peek(), x4, y4, z4).color(red, green, blue, alpha);
    }

    private static Map<BlockPos, Integer> getSupportDistances(
            MinecraftClient client,
            List<BlockPos> positions,
            Set<BlockPos> previewBlocks
    ) {
        long supportSignature = calculateSupportSignature(client, positions, previewBlocks);
        if (cachedWorld != client.world
                || !cachedPositions.equals(positions)
                || cachedSupportSignature != supportSignature) {
            cachedWorld = client.world;
            cachedPositions = List.copyOf(positions);
            cachedSupportSignature = supportSignature;
            cachedSupportDistances = calculateSupportDistances(client, positions, previewBlocks);
        }
        return cachedSupportDistances;
    }

    private static long calculateSupportSignature(
            MinecraftClient client,
            List<BlockPos> positions,
            Set<BlockPos> previewBlocks
    ) {
        long signature = 1L;
        for (BlockPos pos : positions) {
            BlockPos below = pos.down();
            if (!previewBlocks.contains(below)) {
                signature = 31L * signature + client.world.getBlockState(below).hashCode();
            }

            for (Direction direction : Direction.Type.HORIZONTAL) {
                BlockPos neighbor = pos.offset(direction);
                if (!previewBlocks.contains(neighbor)) {
                    signature = 31L * signature + client.world.getBlockState(neighbor).hashCode();
                }
            }
        }
        return signature;
    }

    private static Map<BlockPos, Integer> calculateSupportDistances(
            MinecraftClient client,
            List<BlockPos> positions,
            Set<BlockPos> previewBlocks
    ) {
        Map<BlockPos, Integer> distances = new HashMap<>();
        for (BlockPos pos : positions) {
            distances.put(pos, ScaffoldingBlock.MAX_DISTANCE);
        }

        for (int pass = 0; pass < positions.size(); pass++) {
            Map<BlockPos, Integer> nextDistances = new HashMap<>(distances);
            for (BlockPos pos : positions) {
                int distance = getSupportDistanceBelow(client, pos, previewBlocks, distances);

                for (Direction direction : Direction.Type.HORIZONTAL) {
                    BlockPos neighbor = pos.offset(direction);
                    int neighborDistance;
                    if (previewBlocks.contains(neighbor)) {
                        neighborDistance = distances.getOrDefault(neighbor, ScaffoldingBlock.MAX_DISTANCE);
                    } else {
                        BlockState neighborState = client.world.getBlockState(neighbor);
                        if (!neighborState.isOf(Blocks.SCAFFOLDING)) {
                            continue;
                        }
                        neighborDistance = neighborState.get(ScaffoldingBlock.DISTANCE);
                    }
                    distance = Math.min(distance, neighborDistance + 1);
                }

                nextDistances.put(pos, Math.min(distance, ScaffoldingBlock.MAX_DISTANCE));
            }
            if (nextDistances.equals(distances)) {
                break;
            }
            distances = nextDistances;
        }
        return distances;
    }

    private static int getSupportDistanceBelow(
            MinecraftClient client,
            BlockPos pos,
            Set<BlockPos> previewBlocks,
            Map<BlockPos, Integer> distances
    ) {
        BlockPos below = pos.down();
        if (previewBlocks.contains(below)) {
            return distances.getOrDefault(below, ScaffoldingBlock.MAX_DISTANCE);
        }

        BlockState belowState = client.world.getBlockState(below);
        if (belowState.isOf(Blocks.SCAFFOLDING)) {
            return belowState.get(ScaffoldingBlock.DISTANCE);
        }
        if (belowState.isSideSolidFullSquare(client.world, below, Direction.UP)) {
            return 0;
        }
        return ScaffoldingBlock.MAX_DISTANCE;
    }

    private static final class GhostVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final float red;
        private final float green;
        private final float blue;
        private final float alpha;

        private GhostVertexConsumer(VertexConsumer delegate, float red, float green, float blue, float alpha) {
            this.delegate = delegate;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.alpha = alpha;
        }

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            delegate.color(
                    Math.round(red * this.red),
                    Math.round(green * this.green),
                    Math.round(blue * this.blue),
                    Math.round(alpha * this.alpha)
            );
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            delegate.texture(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            delegate.overlay(u, v);
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            delegate.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }
    }
}
