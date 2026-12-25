package com.intercom;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    public static final SoundEvent BEEP = register("beep");
    public static final SoundEvent OPEN = register("open");
    public static final SoundEvent EXIT_BTN = register("exit_btn");
    public static final SoundEvent TICK = register("tick");
    public static final SoundEvent LOCK = register("lock");
    public static final SoundEvent ERROR = register("error");
    public static final SoundEvent ALARM = register("alarm");
    public static final SoundEvent CALL = register("call");
    public static final SoundEvent ADMIN = register("admin");
    public static final SoundEvent WIPE = register("wipe");

    private ModSounds() {
    }

    private static SoundEvent register(String name) {
        Identifier id = IntercomMod.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
    }
}
