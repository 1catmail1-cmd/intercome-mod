package com.intercom.client;

import com.intercom.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

public class IntercomClient implements ClientModInitializer {
    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        MenuScreens.register(
            (WritableRegistry) BuiltInClientRegistries.MENU_SCREEN,
            ModContent.MENU,
            IntercomScreen::new
        );
    }
}
