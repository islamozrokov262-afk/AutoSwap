package ru.itemswap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class ItemSwapMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemSwapConfig.init();
        ClientTickEvents.END_CLIENT_TICK.register(ItemSwapModule.INSTANCE::onTick);
        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            ItemSwapModule.INSTANCE.renderWheel(context, tickCounter); // ИЗМЕНЕНО
        });
    }
}
