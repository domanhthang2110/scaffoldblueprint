package com.yukami.scaffoldblueprint.neoforge;

import com.yukami.scaffoldblueprint.ScaffoldBlueprint;
import com.yukami.scaffoldblueprint.neoforge.client.ScaffoldBlueprintNeoForgeClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.common.Mod;

@Mod(ScaffoldBlueprint.MOD_ID)
public final class ScaffoldBlueprintNeoForge {
    public ScaffoldBlueprintNeoForge() {
        ScaffoldBlueprint.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ScaffoldBlueprintNeoForgeClient.init();
        }
    }
}
