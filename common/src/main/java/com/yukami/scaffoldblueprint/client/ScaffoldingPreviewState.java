package com.yukami.scaffoldblueprint.client;

import com.yukami.scaffoldblueprint.item.ScaffoldingBlueprintItem;
import com.yukami.scaffoldblueprint.network.PlacePreviewPayload;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

public final class ScaffoldingPreviewState {
    private static BlockPos origin;
    private static Direction facing;
    private static World previewWorld;
    private static UUID blueprintId;

    private ScaffoldingPreviewState() {
    }

    public static void set(ItemStack blueprint, BlockPos newOrigin, Direction newFacing, World world) {
        blueprintId = ScaffoldingBlueprintItem.getBlueprintId(blueprint);
        if (blueprintId == null) {
            clear();
            return;
        }
        origin = newOrigin.toImmutable();
        facing = newFacing;
        previewWorld = world;
    }

    public static boolean clear() {
        boolean hadPreview = origin != null;
        origin = null;
        facing = null;
        previewWorld = null;
        blueprintId = null;
        return hadPreview;
    }

    public static boolean place(Hand hand) {
        MinecraftClient client = MinecraftClient.getInstance();
        ItemStack heldStack = client.player == null ? ItemStack.EMPTY : client.player.getStackInHand(hand);
        if (client.world == null
                || origin == null
                || facing == null
                || previewWorld != client.world
                || !matches(heldStack)) {
            return false;
        }
        NetworkManager.sendToServer(new PlacePreviewPayload(origin, facing, hand));
        return true;
    }

    public static void placeAt(BlockPos targetOrigin, Direction targetFacing, Hand hand) {
        NetworkManager.sendToServer(new PlacePreviewPayload(targetOrigin, targetFacing, hand));
    }

    public static List<BlockPos> getPositions(ItemStack stack, World world) {
        if (origin == null
                || facing == null
                || previewWorld != world
                || !matches(stack)) {
            return List.of();
        }
        return ScaffoldingBlueprintItem.getPreviewPositions(stack, origin, facing);
    }

    public static ItemStack getHeldBlueprint(MinecraftClient client) {
        if (origin == null || client.player == null || previewWorld != client.world) {
            clear();
            return ItemStack.EMPTY;
        }

        ItemStack mainHand = client.player.getMainHandStack();
        if (matches(mainHand)) {
            return mainHand;
        }

        ItemStack offHand = client.player.getOffHandStack();
        if (matches(offHand)) {
            return offHand;
        }

        for (int slot = 0; slot < client.player.getInventory().size(); slot++) {
            if (matches(client.player.getInventory().getStack(slot))) {
                return ItemStack.EMPTY;
            }
        }

        clear();
        return ItemStack.EMPTY;
    }

    private static boolean matches(ItemStack stack) {
        UUID stackId = ScaffoldingBlueprintItem.getBlueprintId(stack);
        return blueprintId != null && blueprintId.equals(stackId);
    }
}
