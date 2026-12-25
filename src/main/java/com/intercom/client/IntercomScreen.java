package com.intercom.client;

import com.intercom.Display;
import com.intercom.IntercomMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class IntercomScreen extends AbstractContainerScreen<IntercomMenu> {
    private int shownFlags;

    public IntercomScreen(IntercomMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 232);
        this.inventoryLabelY = 139;
    }

    @Override
    protected void init() {
        super.init();
        shownFlags = menu.flags();
        for (int i = 0; i < IntercomMenu.KEYS.length; i++) {
            char k = IntercomMenu.KEYS[i];
            String label = k == 'C' ? "C/*" : k == 'B' ? "B/#" : String.valueOf(k);
            key(label, i, leftPos + 50 + (i % 3) * 26, topPos + 40 + (i / 3) * 20, 24);
        }
        key("Call", IntercomMenu.CALL, leftPos + 50, topPos + 120, 76);

        if ((shownFlags & IntercomMenu.FLAG_ADMIN) != 0) {
            int x = leftPos + 178;
            boolean universal = (shownFlags & IntercomMenu.FLAG_UNIVERSAL) != 0;
            key("Set PIN", IntercomMenu.SET_PIN, x, topPos + 20, 66);
            key("New key", IntercomMenu.PROGRAM, x, topPos + 40, 66);
            key("Wipe keys", IntercomMenu.WIPE, x, topPos + 60, 66);
            key(universal ? "Univ: ON" : "Univ: OFF", IntercomMenu.UNIVERSAL, x, topPos + 80, 66);
        }
    }

    private void key(String label, int id, int x, int y, int width) {
        addRenderableWidget(Button.builder(Component.literal(label),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                .bounds(x, y, width, 18).build());
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (menu.flags() != shownFlags) rebuildWidgets();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        bevel(g, leftPos, topPos, imageWidth, imageHeight, 0xFFC6C6C6, 0xFFFFFFFF, 0xFF555555);
        if ((shownFlags & IntercomMenu.FLAG_ADMIN) != 0) {
            bevel(g, leftPos + 175, topPos + 16, 72, 86, 0xFFC6C6C6, 0xFFFFFFFF, 0xFF555555);
        }
        bevel(g, leftPos + 30, topPos + 17, 116, 19, 0xFF10240F, 0xFF373737, 0xFFFFFFFF);
        for (Slot slot : menu.slots) {
            bevel(g, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, 0xFF8B8B8B, 0xFF373737, 0xFFFFFFFF);
        }
    }

    private static void bevel(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int topLeft, int bottomRight) {
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + w - 1, y + 1, topLeft);
        g.fill(x, y, x + 1, y + h - 1, topLeft);
        g.fill(x + 1, y + h - 1, x + w, y + h, bottomRight);
        g.fill(x + w - 1, y + 1, x + w, y + h, bottomRight);
    }

    @Override
    public void extractLabels(GuiGraphicsExtractor g) {
        super.extractLabels(g);
        Display display = menu.display();
        String typed = menu.typed();
        String text = switch (display) {
            case OPEN -> "OPEN";
            case ERR -> "ERR";
            case WAIT -> "WAIT " + menu.seconds();
            case IDLE -> typed.isEmpty() ? "----" : typed;
        };
        int color = switch (display) {
            case ERR -> 0xFFFF5555;
            case WAIT -> 0xFFFFAA00;
            default -> 0xFF55FF55;
        };
        g.centeredText(font, text, 88, 22, color);
        g.text(font, "Key", 141, 50, 0xFF404040, false);
    }
}
