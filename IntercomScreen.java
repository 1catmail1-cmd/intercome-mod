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
    private static final int ADMIN_W = 96;
    private static final int ADMIN_H = 86;
    private int shownFlags;

    public IntercomScreen(IntercomMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 222);
        this.inventoryLabelY = 129;
    }

    @Override
    protected void init() {
        super.init();
        this.shownFlags = this.menu.flags();
        for (int i = 0; i < IntercomMenu.KEYS.length; i++) {
            char c = IntercomMenu.KEYS[i];
            String label = c == 'C' ? "C/*" : (c == 'B' ? "B/#" : String.valueOf(c));
            int col = i % 3;
            int row = i / 3;
            this.key(label, this.leftPos + 30 + col * 34, this.topPos + 38 + row * 18, 30, 16, i);
        }
        this.key(Component.translatable("gui.intercom.call").getString(),
            this.leftPos + 30, this.topPos + 111, 98, 16, IntercomMenu.CALL);

        if ((this.shownFlags & IntercomMenu.FLAG_ADMIN) != 0) {
            int ax = this.leftPos - ADMIN_W + 1;
            int bw = ADMIN_W - 6;
            boolean univ = (this.shownFlags & IntercomMenu.FLAG_UNIVERSAL) != 0;
            this.key(Component.translatable("gui.intercom.set_pin").getString(), ax, this.topPos + 20, bw, 18, IntercomMenu.SET_PIN);
            this.key(Component.translatable("gui.intercom.new_key").getString(), ax, this.topPos + 40, bw, 18, IntercomMenu.PROGRAM);
            this.key(Component.translatable("gui.intercom.wipe_keys").getString(), ax, this.topPos + 60, bw, 18, IntercomMenu.WIPE);
            this.key(Component.translatable(univ ? "gui.intercom.univ_on" : "gui.intercom.univ_off").getString(),
                ax, this.topPos + 80, bw, 18, IntercomMenu.UNIVERSAL);
        }
    }

    private void key(String label, int x, int y, int w, int h, int id) {
        this.addRenderableWidget(
            Button.builder(Component.literal(label), b -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id))
                .bounds(x, y, w, h)
                .build()
        );
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (this.menu.flags() != this.shownFlags) {
            this.rebuildWidgets();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        bevel(g, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, 0xFFC6C6C6, 0xFF555555);
        if ((this.shownFlags & IntercomMenu.FLAG_ADMIN) != 0) {
            bevel(g, this.leftPos - ADMIN_W - 2, this.topPos + 16, ADMIN_W, ADMIN_H, 0xFFC6C6C6, 0xFF555555);
        }
        bevel(g, this.leftPos + 30, this.topPos + 16, 116, 18, 0xFF10200F, 0xFF373737);
        for (Slot s : this.menu.slots) {
            bevel(g, this.leftPos + s.x - 1, this.topPos + s.y - 1, 18, 18, 0xFF8B8B8B, 0xFF373737);
        }
    }

    private static void bevel(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    @Override
    public void extractLabels(GuiGraphicsExtractor g) {
        super.extractLabels(g);
        Display d = this.menu.display();
        String typed = this.menu.typed();
        String text = switch (d) {
            case OPEN -> Component.translatable("gui.intercom.open").getString();
            case ERR -> Component.translatable("gui.intercom.err").getString();
            case WAIT -> Component.translatable("gui.intercom.wait", this.menu.seconds()).getString();
            case IDLE -> typed.isEmpty() ? "----" : typed;
        };
        int color = (d == Display.ERR || d == Display.WAIT) ? 0xFFFF5555 : 0xFF55FF55;
        g.centeredText(this.font, text, 88, 21, color);
        g.centeredText(this.font, Component.translatable("gui.intercom.key").getString(), 150, 50, 0xFF404040);
    }
}
