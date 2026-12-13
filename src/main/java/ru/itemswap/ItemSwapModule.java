package ru.itemswap;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.PlayerInput;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

public class ItemSwapModule {
    public static final ItemSwapModule INSTANCE = new ItemSwapModule();

    private boolean wheelOpen = false;
    private int selectedWheelIndex = -1;
    private boolean simpleToggle = false;
    private int pendingPickSlot = -1; // Для выбора предмета

    public boolean isWheelOpen() { return wheelOpen; }
    public int getPendingPickSlot() { return pendingPickSlot; }
    public void setPendingPickSlot(int slot) { this.pendingPickSlot = slot; }

    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;

        ItemSwapConfig cfg = ItemSwapConfig.get();

        // Переключение режима по бинду (Middle Mouse / Mouse 4)
        if (InputUtil.isKeyPressed(mc.getWindow(), KeybindManager.modeSwitchKey().getCode())) {
            cfg.mode = (cfg.mode == SwapMode.WHEEL) ? SwapMode.SIMPLE : SwapMode.WHEEL;
            mc.player.sendMessage(Text.literal("§a[ItemSwap] Режим: " + cfg.mode), true);
        }

        if (cfg.mode == SwapMode.WHEEL) {
            if (InputUtil.isKeyPressed(mc.getWindow(), KeybindManager.openWheelKey().getCode())) {
                if (!wheelOpen && mc.currentScreen == null) {
                    wheelOpen = true;
                    mc.mouse.unlockCursor();
                }
            } else if (wheelOpen) {
                closeWheel();
            }
        } else if (cfg.mode == SwapMode.SIMPLE) {
            if (InputUtil.isKeyPressed(mc.getWindow(), KeybindManager.simpleSwapKey().getCode())) {
                doSimpleSwap(mc);
            }
        }
    }

    public void onWheelClick(int button) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!wheelOpen || mc.player == null) return;

        if (selectedWheelIndex != -1) {
            String itemId = ItemSwapConfig.get().wheelItems[selectedWheelIndex];
            
            // ЛКМ - Выбрать/Использовать
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                if (itemId.equals("minecraft:air") || itemId.isEmpty()) {
                    // Если слот пуст - открываем инвентарь для выбора
                    pendingPickSlot = selectedWheelIndex;
                    wheelOpen = false; // Закрываем колесо
                    mc.mouse.lockCursor();
                    mc.setScreen(new InventoryScreen(mc.player));
                } else {
                    // Если предмет есть - свапаем в офф-хенд
                    executeGrimSwap(itemId, 45);
                    closeWheel();
                }
            } 
            // ПКМ - Очистить слот
            else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                ItemSwapConfig.get().wheelItems[selectedWheelIndex] = "minecraft:air";
                mc.player.sendMessage(Text.literal("§e[ItemSwap] Слот " + (selectedWheelIndex + 1) + " очищен"), true);
                closeWheel();
            }
        }
    }

    private void closeWheel() {
        MinecraftClient mc = MinecraftClient.getInstance();
        wheelOpen = false;
        selectedWheelIndex = -1;
        if (mc.currentScreen == null) mc.mouse.lockCursor();
    }

    private void doSimpleSwap(MinecraftClient mc) {
        ItemSwapConfig cfg = ItemSwapConfig.get();
        String targetItem = simpleToggle ? cfg.simpleItem1 : cfg.simpleItem2;
        simpleToggle = !simpleToggle;

        Item item = Registries.ITEM.get(Identifier.tryParse(targetItem));
        if (item == Items.AIR) return;

        int slot = findItemSlot(mc, item);
        if (slot != -1) {
            executeGrimSwapBySlot(slot, 45);
        }
    }

    private int findItemSlot(MinecraftClient mc, Item item) {
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == item) return i;
        }
        return -1;
    }

    private void executeGrimSwap(String itemId, int targetSlot) {
        Item item = Registries.ITEM.get(Identifier.tryParse(itemId));
        if (item == Items.AIR) return;
        int slot = findItemSlot(MinecraftClient.getInstance(), item);
        if (slot != -1) executeGrimSwapBySlot(slot, targetSlot);
    }

    private void executeGrimSwapBySlot(int invSlot, int targetSlot) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.interactionManager == null) return;

        int syncId = mc.player.currentScreenHandler.syncId;
        boolean wasSprinting = mc.player.isSprinting();

        if (wasSprinting) mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        mc.player.networkHandler.sendPacket(new PlayerInputC2SPacket(new PlayerInput(false, false, false, false, false, false, false)));

        if (invSlot >= 0 && invSlot <= 8) {
            mc.interactionManager.clickSlot(syncId, targetSlot, invSlot, SlotActionType.SWAP, mc.player);
        } else {
            mc.interactionManager.clickSlot(syncId, invSlot, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(syncId, targetSlot, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(syncId, invSlot, 0, SlotActionType.PICKUP, mc.player);
        }

        mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(syncId));
        if (wasSprinting) mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
    }

    public void renderWheel(DrawContext context, RenderTickCounter tickCounter) {
        // (Оставляем без изменений, рендер круга)
        if (!wheelOpen) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int centerX = mc.getWindow().getScaledWidth() / 2;
        int centerY = mc.getWindow().getScaledHeight() / 2;
        double mouseX = mc.mouse.getX() * mc.getWindow().getScaledWidth() / (double) mc.getWindow().getWidth();
        double mouseY = mc.mouse.getY() * mc.getWindow().getScaledHeight() / (double) mc.getWindow().getHeight();
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        double dist = Math.sqrt(dx * dx + dy * dy);

        if (dist > 50 && dist < 100) {
            double angle = Math.atan2(dy, dx);
            if (angle < 0) angle += Math.PI * 2;
            selectedWheelIndex = (int) (angle / ((Math.PI * 2) / 8));
        } else {
            selectedWheelIndex = -1;
        }

        context.fill(centerX - 100, centerY - 100, centerX + 100, centerY + 100, new Color(0, 0, 0, 100).getRGB());
        context.drawCenteredTextWithShadow(mc.textRenderer, "Слот: " + selectedWheelIndex, centerX, centerY - 10, 0xFFFFFF);
        context.drawCenteredTextWithShadow(mc.textRenderer, "ЛКМ — свап/выбор | ПКМ — очистить", centerX, centerY + 10, 0xFFFFFF);
    }
}
