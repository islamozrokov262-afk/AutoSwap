package ru.itemswap;

import net.minecraft.client.util.InputUtil;

public class KeybindManager {
    public static InputUtil.Key openWheelKey() {
        return ItemSwapConfig.get().openWheelKey;
    }
    public static InputUtil.Key modeSwitchKey() {
        return ItemSwapConfig.get().modeSwitchKey;
    }
    public static InputUtil.Key simpleSwapKey() {
        return ItemSwapConfig.get().simpleSwapKey;
    }
}
