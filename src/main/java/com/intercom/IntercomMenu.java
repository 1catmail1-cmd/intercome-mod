package com.intercom;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class IntercomMenu extends AbstractContainerMenu {
    public static final char[] KEYS = {'1', '2', '3', '4', '5', '6', '7', '8', '9', 'C', '0', 'B'};
    public static final int CALL = 12, SET_PIN = 20, PROGRAM = 21, WIPE = 22, UNIVERSAL = 23;
    public static final int FLAG_ADMIN = 1, FLAG_UNIVERSAL = 2, FLAG_PIN = 4;
    private static final int DATA_SIZE = 4 + IntercomBlockEntity.MAX_INPUT;

    private final IntercomBlockEntity panel; // null on the client
    private final SimpleContainer keySlot = new SimpleContainer(1);
    private final ContainerData data;
    private boolean admin;
    private boolean keyChecked;

    public IntercomMenu(int id, Inventory inventory) {
        this(id, inventory, (IntercomBlockEntity) null);
    }

    public IntercomMenu(int id, Inventory inventory, IntercomBlockEntity panel) {
        super(ModContent.MENU, id);
        this.panel = panel;
        this.admin = panel != null && panel.isOwner(inventory.player);
        this.data = panel == null ? new SimpleContainerData(DATA_SIZE) : serverData();

        addSlot(new Slot(keySlot, 0, 142, 62, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.KEYFOB) || stack.is(ModContent.BLANK_KEYFOB);
            }
        });
        addStandardInventorySlots(inventory, 8, 150);
        addDataSlots(data);
    }

    private ContainerData serverData() {
        return new ContainerData() {
            @Override
            public int get(int i) {
                String in = panel.input();
                return switch (i) {
                    case 0 -> panel.display().ordinal();
                    case 1 -> (admin ? FLAG_ADMIN : 0) | (panel.universal() ? FLAG_UNIVERSAL : 0)
                            | (panel.hasPin() ? FLAG_PIN : 0);
                    case 2 -> panel.secondsLeft();
                    case 3 -> in.length();
                    default -> i - 4 < in.length() ? in.charAt(i - 4) : 0;
                };
            }

            @Override
            public void set(int i, int value) {}

            @Override
            public int getCount() { return DATA_SIZE; }
        };
    }

    public Display display() { return Display.values()[data.get(0)]; }
    public int flags() { return data.get(1); }
    public int seconds() { return data.get(2); }

    public String typed() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < data.get(3); i++) s.append((char) data.get(4 + i));
        return s.toString();
    }

    /** All GUI buttons arrive here on the server; no custom packets needed. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (panel == null || !stillValid(player)) return false;
        if (id >= 0 && id < KEYS.length) admin |= panel.press(KEYS[id], admin);
        else if (id == CALL) admin |= panel.call();
        else if (!admin) return false;
        else if (id == SET_PIN) panel.setPin();
        else if (id == PROGRAM) program(player);
        else if (id == WIPE) panel.wipeKeys();
        else if (id == UNIVERSAL) panel.toggleUniversal();
        else return false;
        return true;
    }

    private void program(Player player) {
        ItemStack blank = keySlot.getItem(0);
        if (!blank.is(ModContent.BLANK_KEYFOB)) return;
        ItemStack fob = new ItemStack(ModContent.KEYFOB);
        fob.set(ModContent.KEY, panel.newKey());
        keyChecked = true; // a freshly programmed fob must not open the door by itself
        if (blank.getCount() == 1) {
            keySlot.setItem(0, fob);
        } else {
            blank.shrink(1);
            if (!player.getInventory().add(fob) && player.level() instanceof net.minecraft.server.level.ServerLevel sl) player.spawnAtLocation(sl, fob);
    }
}
    @Override
    public void broadcastChanges() {
        if (panel != null) {
            ItemStack stack = keySlot.getItem(0);
            boolean isKey = stack.has(ModContent.KEY);
            if (isKey && !keyChecked) panel.tryKey(stack);
            keyChecked = isKey;
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index == 0
                ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return panel == null || (!panel.isRemoved()
                && player.distanceToSqr(Vec3.atCenterOf(panel.getBlockPos())) < 64);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (panel != null) {
            panel.clearInput();
            clearContainer(player, keySlot);
        }
    }
}
