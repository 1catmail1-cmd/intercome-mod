package com.intercom;

import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModContent {
    public static final Block PANEL = block("intercom_panel", PanelBlock::new);
    public static final Block EXIT_BUTTON = block("exit_button", ExitButtonBlock::new);

    public static final Item BLANK_KEYFOB = item("blank_keyfob");
    public static final Item KEYFOB = item("keyfob");

    public static final DataComponentType<KeyData> KEY = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, IntercomMod.id("key"),
            DataComponentType.<KeyData>builder()
                    .persistent(KeyData.CODEC)
                    .networkSynchronized(KeyData.STREAM_CODEC)
                    .build());

    public static final BlockEntityType<IntercomBlockEntity> PANEL_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, IntercomMod.id("intercom_panel"),
            FabricBlockEntityTypeBuilder.create(IntercomBlockEntity::new, PANEL).build());

    public static final MenuType<IntercomMenu> MENU = Registry.register(
            BuiltInRegistries.MENU, IntercomMod.id("intercom"),
            new MenuType<>(IntercomMenu::new, FeatureFlagSet.of()));

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, IntercomMod.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key,
                factory.apply(BlockBehaviour.Properties.of().setId(key).strength(2.0f).noOcclusion()));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, IntercomMod.id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    private static Item item(String name) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, IntercomMod.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key,
                new Item(new Item.Properties().setId(key).stacksTo(16)));
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(out -> {
            out.accept(PANEL);
            out.accept(EXIT_BUTTON);
            out.accept(BLANK_KEYFOB);
        });
    }
}
