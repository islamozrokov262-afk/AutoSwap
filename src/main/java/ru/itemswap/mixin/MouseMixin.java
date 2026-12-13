package ru.itemswap.mixin;

import net.minecraft.client.Mouse;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.itemswap.ItemSwapModule;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
    private void itemswap$onMouseButton(long window, InputUtil.Key key, int action, CallbackInfo ci) {
        if (action != 1) return; // 1 = GLFW_PRESS
        if (ItemSwapModule.INSTANCE.isWheelOpen()) {
            ItemSwapModule.INSTANCE.onWheelClick(key.getCode());
            ci.cancel(); // Блокируем стандартную обработку клика
        }
    }
}
