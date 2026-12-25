package com.intercom;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.resources.Identifier;

public class IntercomMod implements ModInitializer {
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("intercom", path);
    }

    @Override
    public void onInitialize() {
        ModContent.init();
        UseBlockCallback.EVENT.register(DoorLink::onUseBlock);
    }
}
