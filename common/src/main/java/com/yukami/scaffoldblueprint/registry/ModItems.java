package com.yukami.scaffoldblueprint.registry;

import com.yukami.scaffoldblueprint.ScaffoldBlueprint;
import com.yukami.scaffoldblueprint.item.ScaffoldingBlueprintItem;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.RegistryKeys;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ScaffoldBlueprint.MOD_ID, RegistryKeys.ITEM);

    public static final RegistrySupplier<Item> EMPTY_SCAFFOLDING_BLUEPRINT = ITEMS.register(
            "empty_scaffolding_blueprint",
            () -> new ScaffoldingBlueprintItem(new Item.Settings().maxCount(16), false)
    );

    public static final RegistrySupplier<Item> SCAFFOLDING_BLUEPRINT = ITEMS.register(
            "scaffolding_blueprint",
            () -> new ScaffoldingBlueprintItem(new Item.Settings().maxCount(1), true)
    );

    private ModItems() {
    }

    public static void register() {
        ITEMS.register();
        CreativeTabRegistry.append(ItemGroups.REDSTONE, EMPTY_SCAFFOLDING_BLUEPRINT);
    }
}
