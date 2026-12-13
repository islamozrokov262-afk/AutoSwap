package ru.itemswap;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

@Config(name = "itemswap")
public class ItemSwapConfig implements ConfigData {
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
    public SwapMode mode = SwapMode.WHEEL;

    @ConfigEntry.Gui.Tooltip
    public InputUtil.Key openWheelKey = InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_R);

    @ConfigEntry.Gui.Tooltip
    public InputUtil.Key modeSwitchKey = InputUtil.Type.MOUSE.createFromCode(GLFW.GLFW_MOUSE_BUTTON_MIDDLE);

    @ConfigEntry.Gui.Tooltip
    public InputUtil.Key simpleSwapKey = InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_F);

    @ConfigEntry.Gui.Tooltip
    public String simpleItem1 = "minecraft:shield";

    @ConfigEntry.Gui.Tooltip
    public String simpleItem2 = "minecraft:golden_apple";

    @ConfigEntry.Gui.Tooltip
    public String[] wheelItems = new String[]{
            "minecraft:shield",
            "minecraft:golden_apple",
            "minecraft:totem_of_undying",
            "minecraft:ender_pearl",
            "minecraft:air",
            "minecraft:air",
            "minecraft:air",
            "minecraft:air"
    };

    public static void init() {
        AutoConfig.register(ItemSwapConfig.class, GsonConfigSerializer::new);
    }

    public static ItemSwapConfig get() {
        return AutoConfig.getConfigHolder(ItemSwapConfig.class).getConfig();
    }
}
