package ru.itemswap.mixin;

import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.itemswap.ItemSwapModule;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
    private void itemswap$onMouseButton(long window, MouseButton button, int action, CallbackInfo ci) {
        if (action != 1) return; // Только нажатие
        
        if (ItemSwapModule.INSTANCE.isWheelOpen()) {
            // button.ordinal(): 0 = ЛКМ, 1 = ПКМ
            ItemSwapModule.INSTANCE.onWheelClick(button.ordinal());
            ci.cancel();
        }
    }
}
