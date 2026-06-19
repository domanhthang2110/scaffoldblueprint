package com.yukami.scaffoldblueprint.client;

import net.minecraft.client.gui.screen.Screen;

public final class ClientInput {
    private ClientInput() {
    }

    public static boolean hasShiftDown() {
        return Screen.hasShiftDown();
    }
}
