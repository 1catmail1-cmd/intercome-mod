package com.intercom;

import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
    private static final String SERVICE_CODE = "*100#7272";
    private static final String ADMIN_CODE = "*41#1410";
    public static final int MAX_INPUT = 12;
    private static final int OPEN_TICKS = 100, ERR_TICKS = 40, LOCK_TICKS = 600;
    private static final Codec<List<UUID>> UUIDS = UUIDUtil.CODEC.listOf();

    private UUID id = UUID.randomUUID();
    private UUID owner;
    private String pin = "";
    private boolean universal = true;
    private final Set<UUID> keys = new HashSet<>();
    private int timer, fails;
    private String input = "";

    public IntercomBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.PANEL_ENTITY, pos, state);
    }

    public void setOwner(UUID owner) { this.owner = owner; setChanged(); }
    public boolean isOwner(Player player) { return player.getUUID().equals(owner); }
    public String input() { return input; }
    public boolean universal() { return universal; }
    public boolean hasPin() { return !pin.isEmpty(); }
    public int secondsLeft() { return (timer + 19) / 20; }
    public Display display() { return getBlockState().getValue(PanelBlock.DISPLAY); }

    private boolean busy() {
        return display() == Display.OPEN || display() == Display.WAIT;
    }

    public void clearInput() { input = ""; }

    // ---- keypad ----

    /** Returns true when the engineering code was entered. */
    public boolean press(char c, boolean admin) {
        if (busy()) return false;
        if (display() == Display.ERR) show(Display.IDLE, 0);
        beep(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8f, 0.6f);

        if (c == 'C') {                       // C/* : '*' on empty, otherwise clear
            input = input.isEmpty() ? "*" : "";
            return false;
        }
        if (c == 'B') {                       // B/# : '#' in a service code, otherwise backspace
            if (input.startsWith("*") && !input.contains("#")) input += '#';
            else if (!input.isEmpty()) input = input.substring(0, input.length() - 1);
            return false;
        }
        if (input.length() >= MAX_INPUT) return false;
        input += c;

        boolean complete = input.equals(SERVICE_CODE) || input.equals(ADMIN_CODE)
                || (input.startsWith("*") && input.length() >= SERVICE_CODE.length())
                || (!admin && !input.startsWith("*") && input.length() == 4);
        return complete && submit();
    }

    /** Call button. Returns true when the engineering code was entered. */
    public boolean call() {
        if (busy()) return false;
        if (input.isEmpty()) {
            beep(SoundEvents.NOTE_BLOCK_BELL.value(), 1.0f, 2.0f);
            if (level != null && owner != null && level.getPlayerByUUID(owner) instanceof net.minecraft.server.level.ServerPlayer p) {
                p.sendSystemMessage(Component.translatable("message.intercom.call"));
            }
            return false;
        }
        return submit();
    }

    private boolean submit() {
        String code = input;
        input = "";
        if (code.equals(ADMIN_CODE)) {
            fails = 0;
            beep(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5f, 1.0f);
            return true;
        }
        if ((universal && code.equals(SERVICE_CODE)) || (hasPin() && code.equals(pin))) open();
        else fail();
        return false;
    }

    // ---- keys ----

    public void tryKey(ItemStack stack) {
        if (busy()) return;
        KeyData data = stack.get(ModContent.KEY);
        if (data != null && data.panel().equals(id) && keys.contains(data.key())) open();
        else fail();
    }

    public KeyData newKey() {
        UUID key = UUID.randomUUID();
        keys.add(key);
        setChanged();
        beep(SoundEvents.NOTE_BLOCK_CHIME.value(), 2.0f, 1.0f);
        return new KeyData(id, key);
    }

    // ---- settings ----

    public void setPin() {
        if (input.matches("\\d{4}")) {
            pin = input;
            setChanged();
            beep(SoundEvents.NOTE_BLOCK_CHIME.value(), 2.0f, 1.0f);
        } else {
            beep(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, 1.0f);
        }
        input = "";
    }

    public void wipeKeys() {
        keys.clear();
        setChanged();
        beep(SoundEvents.NOTE_BLOCK_BASS.value(), 1.0f, 1.0f);
    }

    public void toggleUniversal() {
        universal = !universal;
        setChanged();
    }

    // ---- state ----

    private void open() {
        fails = 0;
        input = "";
        show(Display.OPEN, OPEN_TICKS);
        BlockPos door = DoorLink.findDoor(level, worldPosition);
        if (door != null) DoorLink.setDoor(level, door, true);
        beep(SoundEvents.NOTE_BLOCK_PLING.value(), 2.0f, 1.0f);
    }

    private void fail() {
        input = "";
        beep(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, 1.5f);
        if (++fails >= 3) {
            fails = 0;
            show(Display.WAIT, LOCK_TICKS);
        } else {
            show(Display.ERR, ERR_TICKS);
        }
    }

    private void show(Display display, int ticks) {
        if (!(level.getBlockState(worldPosition).getBlock() instanceof PanelBlock)) return;
        timer = ticks;
        level.setBlock(worldPosition, level.getBlockState(worldPosition).setValue(PanelBlock.DISPLAY, display), 3);
        setChanged();
    }

    public void serverTick(BlockState state) {
        if (timer <= 0) return;
        timer--;
        setChanged();
        Display d = state.getValue(PanelBlock.DISPLAY);
        if (d == Display.WAIT && timer > LOCK_TICKS - 60 && timer % 5 == 0) {
            beep(SoundEvents.NOTE_BLOCK_BIT.value(), timer % 10 == 0 ? 2.0f : 1.4f, 3.0f);
        }
        if (d == Display.OPEN && timer > 0 && timer % 20 == 0) beep(SoundEvents.NOTE_BLOCK_HAT.value(), 2.0f, 0.8f);
        if (timer == 0) {
            if (d == Display.OPEN) {
                BlockPos door = DoorLink.findDoor(level, worldPosition);
                if (door != null) DoorLink.setDoor(level, door, false);
            }
            show(Display.IDLE, 0);
        }
    }

    private void beep(SoundEvent sound, float pitch, float volume) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    // ---- persistence (never synced to clients) ----

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("id", UUIDUtil.CODEC, id);
        if (owner != null) out.store("owner", UUIDUtil.CODEC, owner);
        out.putString("pin", pin);
        out.putBoolean("universal", universal);
        out.store("keys", UUIDS, List.copyOf(keys));
        out.putInt("timer", timer);
        out.putInt("fails", fails);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        id = in.read("id", UUIDUtil.CODEC).orElse(id);
        owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
        pin = in.getStringOr("pin", "");
        universal = in.getBooleanOr("universal", true);
        keys.clear();
        in.read("keys", UUIDS).ifPresent(keys::addAll);
        timer = in.getIntOr("timer", 0);
        fails = in.getIntOr("fails", 0);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.intercom.intercom_panel");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new IntercomMenu(containerId, inventory, this);
    }
}
