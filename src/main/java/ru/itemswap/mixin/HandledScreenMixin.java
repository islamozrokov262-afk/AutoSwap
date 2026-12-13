package ru.itemswap.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.input.Click;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.itemswap.ItemSwapConfig;
import ru.itemswap.ItemSwapModule;

@Mixin(HandledScreen.class)
public class HandledScreenMixin {
    
    @Shadow protected Slot focusedSlot;

    // Теперь метод принимает Click и boolean (двойной клик)
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void itemswap$mouseClicked(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        int pendingSlot = ItemSwapModule.INSTANCE.getPendingPickSlot();
        if (pendingSlot == -1 || !((Object) this instanceof InventoryScreen)) return;
        
        HandledScreen<?> screen = (HandledScreen<?>) (Object) this;
        
        // Проверяем, есть ли предмет на курсоре
        if (screen.getScreenHandler().getCursorStack() != null && !screen.getScreenHandler().getCursorStack().isEmpty()) {
            saveItemToWheel(pendingSlot, screen.getScreenHandler().getCursorStack());
            cir.setReturnValue(true);
        } 
        // Проверяем слот, на который навели мышь
        else if (this.focusedSlot != null && !this.focusedSlot.getStack().isEmpty()) {
            saveItemToWheel(pendingSlot, this.focusedSlot.getStack());
            cir.setReturnValue(true);
        }
    }
    
    private void saveItemToWheel(int index, ItemStack stack) {
        Identifier id = Registries.ITEM.getId(stack.getItem());
        ItemSwapConfig.get().wheelItems[index] = id.toString();
        ItemSwapModule.INSTANCE.setPendingPickSlot(-1);
        net.minecraft.client.MinecraftClient.getInstance().setScreen(null);
    }
}
