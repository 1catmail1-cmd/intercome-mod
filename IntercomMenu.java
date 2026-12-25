package com.intercom;

import net.minecraft.server.level.ServerLevel;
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
    public static final int CALL = 12;
    public static final int SET_PIN = 20;
    public static final int PROGRAM = 21;
    public static final int WIPE = 22;
    public static final int UNIVERSAL = 23;
    public static final int FLAG_ADMIN = 1;
    public static final int FLAG_UNIVERSAL = 2;
    public static final int FLAG_PIN = 4;
    private static final int DATA_SIZE = 16;

    private final IntercomBlockEntity panel;
    private final SimpleContainer keySlot = new SimpleContainer(1);
    private final ContainerData data;
    private boolean admin = false;
    private boolean keyChecked;

    public IntercomMenu(int syncId, Inventory inv) {
        this(syncId, inv, null);
    }

    public IntercomMenu(int syncId, Inventory inv, IntercomBlockEntity panel) {
        super(ModContent.MENU, syncId);
        this.panel = panel;
        this.admin = false;
        this.data = panel == null ? new SimpleContainerData(DATA_SIZE) : this.serverData();
        this.addSlot(new Slot(this.keySlot, 0, 142, 62, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.KEYFOB) || stack.is(ModContent.BLANK_KEYFOB);
            }
        });
        this.addStandardInventorySlots(inv, 8, 140);
        this.addDataSlots(this.data);
    }

    private ContainerData serverData() {
        return new ContainerData() {
            @Override
            public int get(int i) {
                if (i == 0) {
                    return IntercomMenu.this.panel.display().ordinal();
                }
                if (i == 1) {
                    return (IntercomMenu.this.admin ? FLAG_ADMIN : 0)
                        | (IntercomMenu.this.panel.universal() ? FLAG_UNIVERSAL : 0)
                        | (IntercomMenu.this.panel.hasPin() ? FLAG_PIN : 0);
                }
                if (i == 2) {
                    return IntercomMenu.this.panel.secondsLeft();
                }
                String s = IntercomMenu.this.panel.input();
                if (i == 3) {
                    return s.length();
                }
                int idx = i - 4;
                return idx >= 0 && idx < s.length() ? s.charAt(idx) : 0;
            }

            @Override
            public void set(int i, int v) {
            }

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };
    }

    public Display display() {
        int ord = this.data.get(0);
        Display[] vals = Display.values();
        return ord >= 0 && ord < vals.length ? vals[ord] : Display.IDLE;
    }

    public int flags() {
        return this.data.get(1);
    }

    public int seconds() {
        return this.data.get(2);
    }

    public String typed() {
        int len = Math.min(IntercomBlockEntity.MAX_INPUT, Math.max(0, this.data.get(3)));
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append((char) this.data.get(4 + i));
        }
        return sb.toString();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.panel == null || !this.stillValid(player)) {
            return false;
        }
        if (id >= 0 && id < KEYS.length) {
            if (this.panel.press(KEYS[id], this.admin)) {
                this.admin = true;
            }
            return true;
        }
        if (id == CALL) {
            if (this.panel.call()) {
                this.admin = true;
            }
            return true;
        }
        if (!this.admin) {
            return false;
        }
        switch (id) {
            case SET_PIN -> {
                this.panel.setPin();
                return true;
            }
            case PROGRAM -> {
                this.program(player);
                return true;
            }
            case WIPE -> {
                this.panel.wipeKeys();
                return true;
            }
            case UNIVERSAL -> {
                this.panel.toggleUniversal();
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private void program(Player player) {
        ItemStack in = this.keySlot.getItem(0);
        if (!in.is(ModContent.BLANK_KEYFOB)) {
            return;
        }
        ItemStack out = new ItemStack(ModContent.KEYFOB);
        KeyData kd = this.panel.newKey();
        out.set(ModContent.KEY, kd);
        ModContent.styleKey(out, kd);
        if (in.getCount() == 1) {
            this.keySlot.setItem(0, out);
        } else {
            in.shrink(1);
            if (!player.getInventory().add(out) && player.level() instanceof ServerLevel sl) {
                player.spawnAtLocation(sl, out);
            }
        }
    }

    @Override
    public void broadcastChanges() {
        if (this.panel != null) {
            ItemStack stack = this.keySlot.getItem(0);
            if (stack.has(ModContent.KEY)) {
                if (!this.keyChecked) {
                    this.panel.tryKey(stack);
                    this.keyChecked = true;
                }
            } else {
                this.keyChecked = false;
            }
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.panel != null
            && !this.panel.isRemoved()
            && player.distanceToSqr(Vec3.atCenterOf(this.panel.getBlockPos())) <= 64.0;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (this.panel != null) {
            this.panel.clearInput();
        }
        this.clearContainer(player, this.keySlot);
    }
}
