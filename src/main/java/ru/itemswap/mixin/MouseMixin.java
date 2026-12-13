package ru.itemswap.mixin;

import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput; // ИЗМЕНЕНО
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.itemswap.ItemSwapModule;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
    private void itemswap$onMouseButton(long window, MouseInput input, int action, CallbackInfo ci) { // ИЗМЕНЕНО
        if (action != 1) return;
        if (ItemSwapModule.INSTANCE.isWheelOpen()) {
            ItemSwapModule.INSTANCE.onWheelClick(input.button()); // ИЗМЕНЕНО
            ci.cancel();
        }
    }
}
