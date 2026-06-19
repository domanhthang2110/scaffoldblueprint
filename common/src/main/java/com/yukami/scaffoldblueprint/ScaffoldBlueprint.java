package com.yukami.scaffoldblueprint;

import com.yukami.scaffoldblueprint.config.ScaffoldBlueprintConfig;
import com.yukami.scaffoldblueprint.network.ScaffoldBlueprintNetworking;
import com.yukami.scaffoldblueprint.registry.ModItems;

public final class ScaffoldBlueprint {
    public static final String MOD_ID = "scaffoldblueprint";

    private ScaffoldBlueprint() {
    }

    public static void init() {
        ScaffoldBlueprintConfig.load();
        ScaffoldBlueprintNetworking.register();
        ModItems.register();
    }
}
