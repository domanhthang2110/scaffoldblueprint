package com.yukami.scaffoldblueprint.item;

import com.yukami.scaffoldblueprint.client.ClientInput;
import com.yukami.scaffoldblueprint.client.ScaffoldingPreviewState;
import com.yukami.scaffoldblueprint.config.ScaffoldBlueprintConfig;
import com.yukami.scaffoldblueprint.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ScaffoldingBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

public class ScaffoldingBlueprintItem extends Item {
    private static final String BLOCKS_KEY = "Blocks";
    private static final String BLUEPRINT_ID_KEY = "BlueprintId";
    private static final Direction[] DIRECTIONS = Direction.values();
    private final boolean filled;

    public ScaffoldingBlueprintItem(Settings settings, boolean filled) {
        super(settings);
        this.filled = filled;
    }

    @Override
    public Text getName(ItemStack stack) {
        return Text.translatable(filled
                ? "item.scaffoldblueprint.scaffolding_blueprint"
                : "item.scaffoldblueprint.empty_scaffolding_blueprint");
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int count = filled ? getBlueprintCount(stack) : 0;
        if (filled) {
            tooltip.add(Text.translatable("tooltip.scaffoldblueprint.saved_blocks", count).formatted(Formatting.GRAY));
        } else {
            tooltip.add(Text.translatable("tooltip.scaffoldblueprint.empty").formatted(Formatting.GRAY));
        }

        if (ClientInput.hasShiftDown()) {
            if (filled) {
                tooltip.add(Text.translatable("tooltip.scaffoldblueprint.filled.preview").formatted(Formatting.GOLD));
                tooltip.add(Text.translatable("tooltip.scaffoldblueprint.filled.place").formatted(Formatting.GOLD));
            } else {
                tooltip.add(Text.translatable("tooltip.scaffoldblueprint.empty.copy").formatted(Formatting.GOLD));
                tooltip.add(Text.translatable("tooltip.scaffoldblueprint.empty.retract").formatted(Formatting.GOLD));
            }
        } else {
            tooltip.add(Text.translatable("tooltip.scaffoldblueprint.hold_shift").formatted(Formatting.DARK_GRAY));
        }
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (filled && hasBlueprint(stack)) {
            if (world.isClient()) {
                if (user.isSneaking()) {
                    ScaffoldingPreviewState.place(hand);
                } else if (ScaffoldingPreviewState.clear()) {
                    user.sendMessage(Text.translatable("message.scaffoldblueprint.preview_cancelled"), true);
                }
            }
            return TypedActionResult.success(stack);
        }
        return TypedActionResult.pass(stack);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        if (player == null) {
            return ActionResult.PASS;
        }

        BlockPos clickedPos = context.getBlockPos();
        ItemStack stack = context.getStack();
        if (filled) {
            if (world.isClient()) {
                if (player.isSneaking()) {
                    if (!ScaffoldingPreviewState.place(context.getHand())) {
                        ScaffoldingPreviewState.placeAt(
                                clickedPos.offset(context.getSide()),
                                player.getHorizontalFacing(),
                                context.getHand()
                        );
                    }
                } else {
                    ScaffoldingPreviewState.set(
                            stack,
                            clickedPos.offset(context.getSide()),
                            player.getHorizontalFacing(),
                            world
                    );
                }
            }
            return ActionResult.SUCCESS;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        if (world.getBlockState(clickedPos).isOf(Blocks.SCAFFOLDING)) {
            return capture(world, clickedPos, stack, player, context.getHand(), player.isSneaking());
        }
        return ActionResult.SUCCESS;
    }

    public static boolean deployPreview(
            World world,
            ItemStack stack,
            PlayerEntity player,
            BlockPos origin,
            Direction facing,
            Hand hand
    ) {
        if (!hasBlueprint(stack) || facing.getAxis().isVertical()) {
            return false;
        }
        NbtList blueprint = getBlueprint(stack);
        if (blueprint != null && !blueprint.isEmpty()) {
            return deploy(world, origin, facing, blueprint, stack, player, hand).isAccepted();
        }
        return false;
    }

    private static ActionResult capture(
            World world,
            BlockPos origin,
            ItemStack stack,
            PlayerEntity player,
            Hand hand,
            boolean retract
    ) {
        int limit = ScaffoldBlueprintConfig.getMaxScaffoldingBlocks();
        List<BlockPos> blocks = findConnectedScaffolding(world, origin, limit);
        if (blocks == null) {
            player.sendMessage(Text.translatable("message.scaffoldblueprint.structure_too_large", limit), true);
            return ActionResult.FAIL;
        }

        NbtCompound data = new NbtCompound();
        NbtList list = new NbtList();
        Direction forward = player.getHorizontalFacing();
        Direction right = forward.rotateYClockwise();

        for (BlockPos pos : blocks) {
            BlockPos relative = pos.subtract(origin);
            NbtCompound entry = new NbtCompound();
            entry.putInt("forward", dotHorizontal(relative, forward));
            entry.putInt("right", dotHorizontal(relative, right));
            entry.putInt("up", relative.getY());
            list.add(entry);
        }

        data.put(BLOCKS_KEY, list);
        data.putUuid(BLUEPRINT_ID_KEY, UUID.randomUUID());
        ItemStack filledBlueprint = new ItemStack(ModItems.SCAFFOLDING_BLUEPRINT.get());
        filledBlueprint.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(data));
        exchangeHeldItem(player, hand, stack, filledBlueprint);

        if (retract && !player.isCreative()) {
            giveScaffolding(player, blocks.size());
        }

        if (retract) {
            int quietFlags = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
            for (BlockPos pos : blocks) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), quietFlags);
            }
            player.sendMessage(Text.translatable("message.scaffoldblueprint.retracted", blocks.size()), true);
        } else {
            player.sendMessage(Text.translatable("message.scaffoldblueprint.copied", blocks.size()), true);
        }

        return ActionResult.SUCCESS;
    }

    private static ActionResult deploy(
            World world,
            BlockPos origin,
            Direction forward,
            NbtList blueprint,
            ItemStack stack,
            PlayerEntity player,
            Hand hand
    ) {
        List<BlockPos> positions = new ArrayList<>(blueprint.size());
        Direction right = forward.rotateYClockwise();

        for (NbtElement element : blueprint) {
            NbtCompound entry = (NbtCompound) element;
            positions.add(origin.add(toWorldOffset(entry, forward, right)));
        }

        boolean structureInReach = positions.stream().anyMatch(pos -> player.squaredDistanceTo(
                pos.getX() + 0.5D,
                pos.getY() + 0.5D,
                pos.getZ() + 0.5D
        ) <= 64.0D);
        if (!structureInReach) {
            player.sendMessage(Text.translatable("message.scaffoldblueprint.preview_too_far"), true);
            return ActionResult.FAIL;
        }

        for (BlockPos pos : positions) {
            if (!world.getBlockState(pos).isAir()) {
                player.sendMessage(Text.translatable("message.scaffoldblueprint.obstructed"), true);
                return ActionResult.FAIL;
            }
        }

        if (!player.isCreative() && countScaffolding(player) < positions.size()) {
            player.sendMessage(Text.translatable("message.scaffoldblueprint.need_scaffolding", positions.size()), true);
            return ActionResult.FAIL;
        }

        if (!player.isCreative()) {
            consumeScaffolding(player, positions.size());
        }

        placeScaffoldingShape(world, positions);

        if (!player.isCreative() && ScaffoldBlueprintConfig.shouldConsumeBlueprintAfterPlacing()) {
            player.setStackInHand(hand, new ItemStack(ModItems.EMPTY_SCAFFOLDING_BLUEPRINT.get()));
        }
        player.sendMessage(Text.translatable("message.scaffoldblueprint.placed", positions.size()), true);
        return ActionResult.SUCCESS;
    }

    private static BlockPos toWorldOffset(NbtCompound entry, Direction forward, Direction right) {
        int forwardDistance = entry.getInt("forward");
        int rightDistance = entry.getInt("right");
        int upDistance = entry.getInt("up");
        int x = forward.getOffsetX() * forwardDistance + right.getOffsetX() * rightDistance;
        int z = forward.getOffsetZ() * forwardDistance + right.getOffsetZ() * rightDistance;
        return new BlockPos(x, upDistance, z);
    }

    private static int dotHorizontal(BlockPos pos, Direction direction) {
        return pos.getX() * direction.getOffsetX() + pos.getZ() * direction.getOffsetZ();
    }

    public static List<BlockPos> getPreviewPositions(ItemStack stack, BlockPos origin, Direction facing) {
        NbtList blueprint = getBlueprint(stack);
        if (blueprint == null || blueprint.isEmpty() || facing.getAxis().isVertical()) {
            return List.of();
        }

        Direction right = facing.rotateYClockwise();
        List<BlockPos> positions = new ArrayList<>(blueprint.size());
        for (NbtElement element : blueprint) {
            NbtCompound entry = (NbtCompound) element;
            positions.add(origin.add(toWorldOffset(entry, facing, right)));
        }
        return positions;
    }

    public static UUID getBlueprintId(ItemStack stack) {
        if (!stack.isOf(ModItems.SCAFFOLDING_BLUEPRINT.get())) {
            return null;
        }

        NbtCompound data = getOrCreateData(stack);
        return data.containsUuid(BLUEPRINT_ID_KEY) ? data.getUuid(BLUEPRINT_ID_KEY) : null;
    }

    private static void placeScaffoldingShape(World world, List<BlockPos> positions) {
        int quietFlags = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
        BlockState placeholder = Blocks.SCAFFOLDING.getDefaultState()
                .with(ScaffoldingBlock.DISTANCE, ScaffoldingBlock.MAX_DISTANCE)
                .with(ScaffoldingBlock.BOTTOM, false)
                .with(ScaffoldingBlock.WATERLOGGED, false);

        for (BlockPos pos : positions) {
            world.setBlockState(pos, placeholder, quietFlags);
        }

        for (int pass = 0; pass <= ScaffoldingBlock.MAX_DISTANCE; pass++) {
            for (BlockPos pos : positions) {
                world.setBlockState(pos, getStableScaffoldingState(world, pos), quietFlags);
            }
        }
    }

    private static BlockState getStableScaffoldingState(World world, BlockPos pos) {
        int distance = ScaffoldingBlock.calculateDistance(world, pos);
        boolean bottom = distance > 0 && !world.getBlockState(pos.down()).isOf(Blocks.SCAFFOLDING);
        return Blocks.SCAFFOLDING.getDefaultState()
                .with(ScaffoldingBlock.DISTANCE, distance)
                .with(ScaffoldingBlock.BOTTOM, bottom)
                .with(ScaffoldingBlock.WATERLOGGED, false);
    }

    private static List<BlockPos> findConnectedScaffolding(World world, BlockPos origin, int limit) {
        List<BlockPos> result = new ArrayList<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();

        queue.add(origin);
        visited.add(origin);

        while (!queue.isEmpty()) {
            if (result.size() >= limit) {
                return null;
            }

            BlockPos current = queue.remove();
            result.add(current);

            for (Direction direction : DIRECTIONS) {
                BlockPos next = current.offset(direction);
                if (!visited.add(next)) {
                    continue;
                }
                if (world.getBlockState(next).isOf(Blocks.SCAFFOLDING)) {
                    queue.add(next);
                }
            }
        }

        return result;
    }

    private static NbtCompound getOrCreateData(ItemStack stack) {
        NbtComponent component = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        return component.copyNbt();
    }

    private static NbtList getBlueprint(ItemStack stack) {
        NbtCompound data = getOrCreateData(stack);
        if (!data.contains(BLOCKS_KEY, NbtElement.LIST_TYPE)) {
            return null;
        }
        return data.getList(BLOCKS_KEY, NbtElement.COMPOUND_TYPE);
    }

    private static int getBlueprintCount(ItemStack stack) {
        NbtList blueprint = getBlueprint(stack);
        return blueprint == null ? 0 : blueprint.size();
    }

    private static boolean hasBlueprint(ItemStack stack) {
        return stack.isOf(ModItems.SCAFFOLDING_BLUEPRINT.get()) && getBlueprintCount(stack) > 0;
    }

    private static void exchangeHeldItem(PlayerEntity player, Hand hand, ItemStack heldStack, ItemStack result) {
        if (player.isCreative()) {
            giveOrDrop(player, result);
            return;
        }

        if (heldStack.getCount() == 1) {
            player.setStackInHand(hand, result);
            return;
        }

        heldStack.decrement(1);
        giveOrDrop(player, result);
    }

    private static void giveOrDrop(PlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack) && !stack.isEmpty()) {
            player.dropItem(stack, false);
        }
    }

    private static int countScaffolding(PlayerEntity player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(Items.SCAFFOLDING)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void consumeScaffolding(PlayerEntity player, int count) {
        int remaining = count;
        for (int slot = 0; slot < player.getInventory().size() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!stack.isOf(Items.SCAFFOLDING)) {
                continue;
            }

            int removed = Math.min(remaining, stack.getCount());
            stack.decrement(removed);
            remaining -= removed;
        }
    }

    private static void giveScaffolding(PlayerEntity player, int count) {
        int remaining = count;
        while (remaining > 0) {
            int amount = Math.min(remaining, Items.SCAFFOLDING.getMaxCount());
            ItemStack stack = new ItemStack(Items.SCAFFOLDING, amount);
            if (!player.getInventory().insertStack(stack) && !stack.isEmpty()) {
                player.dropItem(stack, false);
            }
            remaining -= amount;
        }
    }
}
