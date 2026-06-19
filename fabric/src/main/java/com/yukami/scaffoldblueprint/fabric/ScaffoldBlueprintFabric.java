package com.yukami.scaffoldblueprint.fabric;

import com.yukami.scaffoldblueprint.ScaffoldBlueprint;
import net.fabricmc.api.ModInitializer;

public final class ScaffoldBlueprintFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ScaffoldBlueprint.init();
    }
}
