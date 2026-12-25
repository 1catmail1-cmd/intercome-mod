package com.intercom;

import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class IntercomBlockEntity extends BlockEntity implements MenuProvider {
    static final String SERVICE_CODE = "*100#7272";
    static final String ADMIN_CODE = "*41#1410";
    static final int MAX_INPUT = 12;
    private static final int OPEN_TICKS = 100;
    private static final int ERR_TICKS = 40;
    private static final int LOCK_TICKS = 600;
    private static final Codec<List<UUID>> UUIDS = UUIDUtil.CODEC.listOf();

    private UUID id = UUID.randomUUID();
    private UUID owner;
    private String pin = "";
    private boolean universal;
    private final Set<UUID> keys = new HashSet<>();
    private int timer;
    private int fails;
    private String input = "";

    public IntercomBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.PANEL_ENTITY, pos, state);
    }

    public UUID panelId() {
        return this.id;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        this.setChanged();
    }

    public boolean isOwner(Player player) {
        return this.owner != null && this.owner.equals(player.getUUID());
    }

    public String input() {
        return this.input;
    }

    public boolean universal() {
        return this.universal;
    }

    public boolean hasPin() {
        return !this.pin.isEmpty();
    }

    public int secondsLeft() {
        return (this.timer + 19) / 20;
    }

    public boolean isOpen() {
        return this.display() == Display.OPEN && this.timer > 0;
    }

    public Display display() {
        if (this.level != null) {
            BlockState state = this.level.getBlockState(this.worldPosition);
            if (state.getBlock() instanceof PanelBlock) {
                return state.getValue(PanelBlock.DISPLAY);
            }
        }
        return Display.IDLE;
    }

    private boolean busy() {
        Display d = this.display();
        return d == Display.OPEN || d == Display.WAIT;
    }

    public void clearInput() {
        this.input = "";
    }

    public boolean press(char c, boolean admin) {
        if (this.busy()) {
            return false;
        }
        if (this.display() == Display.ERR) {
            this.show(Display.IDLE, 0);
        }
        this.beep(ModSounds.BEEP, 0.7f, 1.0f);
        if (c == 'C') {
            this.input = this.input.isEmpty() ? "*" : "";
            return false;
        }
        if (c == 'B') {
            if (this.input.startsWith("*") && !this.input.contains("#")) {
                this.input = this.input + "#";
            } else if (!this.input.isEmpty()) {
                this.input = this.input.substring(0, this.input.length() - 1);
            }
            return false;
        }
        if (this.input.length() < MAX_INPUT) {
            this.input = this.input + c;
        }
        boolean autoSubmit = this.input.equals(SERVICE_CODE)
            || this.input.equals(ADMIN_CODE)
            || (!admin && !this.input.startsWith("*") && this.input.length() == 4)
            || (this.input.startsWith("*") && this.input.length() == SERVICE_CODE.length());
        return autoSubmit && this.submit();
    }

    public boolean call() {
        if (this.busy()) {
            return false;
        }
        if (!ADMIN_CODE.equals(this.input)) {
            this.beep(ModSounds.CALL, 0.85f, 1.0f);
        }
        if (this.input.isEmpty()) {
            if (this.level != null && this.owner != null
                && this.level.getPlayerByUUID(this.owner) instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("message.intercom.call"));
            }
            return false;
        }
        return this.submit();
    }

    private boolean submit() {
        String code = this.input;
        this.input = "";
        if (code.equals(ADMIN_CODE)) {
            this.fails = 0;
            this.beep(ModSounds.ADMIN, 0.85f, 1.0f);
            return true;
        }
        if ((this.universal && code.equals(SERVICE_CODE)) || (this.hasPin() && code.equals(this.pin))) {
            this.open();
        } else {
            this.fail();
        }
        return false;
    }

    public void tryKey(ItemStack stack) {
        if (this.busy()) {
            return;
        }
        KeyData kd = stack.get(ModContent.KEY);
        if (kd == null) {
            return;
        }
        ModContent.styleKey(stack, kd);
        if (kd.panel().equals(this.id) && this.keys.contains(kd.key())) {
            this.open();
        } else {
            this.fail();
        }
    }

    public KeyData newKey() {
        UUID keyId = UUID.randomUUID();
        this.keys.add(keyId);
        this.setChanged();
        return new KeyData(this.id, keyId);
    }

    public void setPin() {
        if (this.input.matches("\\d{4}")) {
            this.pin = this.input;
            this.setChanged();
            this.beep(ModSounds.ADMIN, 0.8f, 1.05f);
        } else {
            this.beep(ModSounds.ERROR, 0.7f, 1.0f);
        }
        this.input = "";
    }

    public void wipeKeys() {
        this.keys.clear();
        this.setChanged();
        this.beep(ModSounds.WIPE, 0.85f, 1.0f);
    }

    public void toggleUniversal() {
        this.universal = !this.universal;
        this.setChanged();
        this.beep(ModSounds.BEEP, 0.7f, this.universal ? 1.15f : 0.85f);
    }

    public void openFromExit() {
        this.fails = 0;
        this.input = "";
        this.show(Display.OPEN, OPEN_TICKS);
        if (this.level != null) {
            BlockPos door = DoorLink.findDoor(this.level, this.worldPosition);
            if (door != null) {
                DoorLink.setDoor(this.level, door, true);
            }
        }
    }

    private void open() {
        this.fails = 0;
        this.input = "";
        this.show(Display.OPEN, OPEN_TICKS);
        if (this.level != null) {
            BlockPos door = DoorLink.findDoor(this.level, this.worldPosition);
            if (door != null) {
                DoorLink.setDoor(this.level, door, true);
            }
        }
        this.beep(ModSounds.OPEN, 0.9f, 1.0f);
    }

    private void fail() {
        this.input = "";
        this.fails++;
        if (this.fails >= 5) {
            this.fails = 0;
            this.show(Display.WAIT, LOCK_TICKS);
            this.beep(ModSounds.ALARM, 0.9f, 1.0f);
        } else {
            this.show(Display.ERR, ERR_TICKS);
            this.beep(ModSounds.ERROR, 0.85f, 1.0f);
        }
    }

    private void show(Display display, int ticks) {
        this.timer = ticks;
        if (this.level != null) {
            BlockState state = this.level.getBlockState(this.worldPosition);
            if (state.getBlock() instanceof PanelBlock) {
                this.level.setBlock(this.worldPosition, state.setValue(PanelBlock.DISPLAY, display), 3);
            }
        }
        this.setChanged();
    }

    public void serverTick(BlockState state) {
        if (this.timer <= 0) {
            return;
        }
        this.timer--;
        this.setChanged();
        Display d = state.getValue(PanelBlock.DISPLAY);
        if (d == Display.WAIT && this.timer > LOCK_TICKS - 60 && this.timer % 10 == 0) {
            this.beep(ModSounds.ALARM, 0.9f, 1.0f);
        } else if (d == Display.OPEN && this.timer > 0 && this.timer % 20 == 0) {
            this.beep(ModSounds.TICK, 0.7f, 1.0f);
        }
        if (this.timer == 0) {
            if (d == Display.OPEN && this.level != null) {
                BlockPos door = DoorLink.findDoor(this.level, this.worldPosition);
                if (door != null && DoorLink.isOpen(this.level, door)) {
                    DoorLink.setDoor(this.level, door, false);
                    this.beep(ModSounds.LOCK, 0.85f, 1.0f);
                }
            }
            this.show(Display.IDLE, 0);
        }
    }

    private void beep(SoundEvent sound, float volume, float pitch) {
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("id", UUIDUtil.CODEC, this.id);
        if (this.owner != null) {
            out.store("owner", UUIDUtil.CODEC, this.owner);
        }
        out.putString("pin", this.pin);
        out.putBoolean("universal", this.universal);
        out.store("keys", UUIDS, List.copyOf(this.keys));
        out.putInt("timer", this.timer);
        out.putInt("fails", this.fails);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.id = in.read("id", UUIDUtil.CODEC).orElse(this.id);
        this.owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        this.pin = in.getStringOr("pin", "");
        this.universal = in.getBooleanOr("universal", false);
        this.keys.clear();
        in.read("keys", UUIDS).ifPresent(this.keys::addAll);
        this.timer = in.getIntOr("timer", 0);
        this.fails = in.getIntOr("fails", 0);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.intercom.intercom_panel");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new IntercomMenu(syncId, inv, this);
    }
}
