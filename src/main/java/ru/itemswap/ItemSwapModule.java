package ru.itemswap;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class ItemSwapModule {
    public static final ItemSwapModule INSTANCE = new ItemSwapModule();

    private boolean wheelOpen = false;
    private int selectedWheelIndex = -1;

    // Для режима Simple: какой предмет сейчас "активен" (0 или 1)
    private boolean simpleToggle = false;

    public boolean isWheelOpen() {
        return wheelOpen;
    }

    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;

        ItemSwapConfig cfg = ItemSwapConfig.get();

        // Переключение режима по бинду
        if (InputUtil.isKeyPressed(mc.getWindow().getHandle(), KeybindManager.modeSwitchKey().getCode())) {
            cfg.mode = (cfg.mode == SwapMode.WHEEL) ? SwapMode.SIMPLE : SwapMode.WHEEL;
            mc.player.sendMessage(Text.literal("§a[ItemSwap] Режим: " + cfg.mode), true);
        }

        if (cfg.mode == SwapMode.WHEEL) {
            // Открытие/закрытие колеса
            if (InputUtil.isKeyPressed(mc.getWindow().getHandle(), KeybindManager.openWheelKey().getCode())) {
                if (!wheelOpen) {
                    wheelOpen = true;
                    mc.mouse.unlockCursor();
                }
            } else if (wheelOpen) {
                closeWheel();
            }
        } else if (cfg.mode == SwapMode.SIMPLE) {
            // Двойной свап по бинду
            if (InputUtil.isKeyPressed(mc.getWindow().getHandle(), KeybindManager.simpleSwapKey().getCode())) {
                doSimpleSwap(mc);
            }
        }
    }

    public void onWheelClick(int button) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!wheelOpen || mc.player == null) return;

        if (selectedWheelIndex != -1) {
            String itemId = ItemSwapConfig.get().wheelItems[selectedWheelIndex];
            if (!itemId.equals("minecraft:air")) {
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    executeGrimSwap(itemId, 45); // 45 = офф-хенд
                    closeWheel();
                } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    executeGrimSwap(itemId, 5); // 5 = шлем
                    closeWheel();
                }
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

        // Ищем слот с нужным предметом в инвентаре
        Item item = Registries.ITEM.get(Identifier.tryParse(targetItem));
        if (item == Items.AIR) return;

        int slot = findItemSlot(mc, item);
        if (slot != -1) {
            executeGrimSwapBySlot(slot, 45); // 45 = офф-хенд
        }
    }

    private int findItemSlot(MinecraftClient mc, Item item) {
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == item) {
                return i;
            }
        }
        return -1;
    }

    // --- ЛОГИКА GRIM SWAP ---
    private void executeGrimSwap(String itemId, int targetSlot) {
        Item item = Registries.ITEM.get(Identifier.tryParse(itemId));
        if (item == Items.AIR) return;
        int slot = findItemSlot(MinecraftClient.getInstance(), item);
        if (slot != -1) {
            executeGrimSwapBySlot(slot, targetSlot);
        }
    }

    private void executeGrimSwapBySlot(int invSlot, int targetSlot) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.interactionManager == null) return;

        int syncId = mc.player.currentScreenHandler.syncId;
        boolean wasSprinting = mc.player.isSprinting();

        if (wasSprinting) {
            mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        }
        mc.player.networkHandler.sendPacket(new PlayerInputC2SPacket(new PlayerInput(false, false, false, false, false, false, false)));

        if (invSlot >= 0 && invSlot <= 8) {
            mc.interactionManager.clickSlot(syncId, targetSlot, invSlot, SlotActionType.SWAP, mc.player);
        } else {
            mc.interactionManager.clickSlot(syncId, invSlot, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(syncId, targetSlot, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(syncId, invSlot, 0, SlotActionType.PICKUP, mc.player);
        }

        mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(syncId));

        if (wasSprinting) {
            mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
        }
    }

    // --- РЕНДЕР КОЛЕСА ---
    public void renderWheel(DrawContext context, float tickDelta) {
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

        // Заглушка: рисуем круг и текст (можно заменить на красивые сектора)
        context.fill(centerX - 100, centerY - 100, centerX + 100, centerY + 100, new Color(0, 0, 0, 100).getRGB());
        context.drawCenteredTextWithShadow(mc.textRenderer, "Колесо открыто. Слот: " + selectedWheelIndex, centerX, centerY - 10, 0xFFFFFF);
        context.drawCenteredTextWithShadow(mc.textRenderer, "ЛКМ — в руку, ПКМ — на голову", centerX, centerY + 10, 0xFFFFFF);
    }
}
