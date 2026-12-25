package com.intercom;

import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

public final class ModContent {
    public static final Block PANEL = block("intercom_panel",
        p -> new PanelBlock(p.strength(3.0f).noOcclusion().sound(SoundType.METAL)));
    public static final Block EXIT_BUTTON = block("exit_button",
        p -> new ExitButtonBlock(p.strength(2.0f).noOcclusion().sound(SoundType.METAL)));
    public static final Block ENTRANCE_DOOR = block("entrance_door",
        p -> new DoorBlock(BlockSetType.IRON, p.strength(700.0f, 1200.0f).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL)));
    public static final Block BREAD_ORE = block("bread_ore",
        p -> new DropExperienceBlock(UniformInt.of(1, 3), p.strength(3.0f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block DEEPSLATE_BREAD_ORE = block("deepslate_bread_ore",
        p -> new DropExperienceBlock(UniformInt.of(1, 3), p.strength(4.5f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    public static final Block BREAD_BLOCK = blockWithItem("bread_block",
        p -> new Block(p.strength(0.6f).sound(SoundType.WOOL)),
        ip -> ip.food(
            new FoodProperties.Builder().nutrition(20).saturationModifier(1.2f).build(),
            Consumables.defaultFood().consumeSeconds(4.8f).build()
        ));

    public static final Item BLANK_KEYFOB = item("blank_keyfob");
    public static final Item KEYFOB = item("keyfob");

    public static final DataComponentType<KeyData> KEY = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE,
        IntercomMod.id("key"),
        DataComponentType.<KeyData>builder()
            .persistent(KeyData.CODEC)
            .networkSynchronized(KeyData.STREAM_CODEC)
            .build()
    );

    public static final BlockEntityType<IntercomBlockEntity> PANEL_ENTITY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        IntercomMod.id("intercom_panel"),
        FabricBlockEntityTypeBuilder.create(IntercomBlockEntity::new, PANEL).build()
    );

    public static final MenuType<IntercomMenu> MENU = Registry.register(
        BuiltInRegistries.MENU,
        IntercomMod.id("intercom"),
        new MenuType<>(IntercomMenu::new, FeatureFlagSet.of())
    );

    private ModContent() {
    }

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory) {
        return blockWithItem(name, factory, ip -> ip);
    }

    private static Block blockWithItem(String name, Function<BlockBehaviour.Properties, Block> factory,
                                       Function<Item.Properties, Item.Properties> itemCustomizer) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, IntercomMod.id(name));
        Block b = Registry.register(BuiltInRegistries.BLOCK, blockKey,
            factory.apply(BlockBehaviour.Properties.of().setId(blockKey)));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, IntercomMod.id(name));
        Item.Properties ip = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(b, itemCustomizer.apply(ip)));
        return b;
    }

    private static Item item(String name) {
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, IntercomMod.id(name));
        return Registry.register(BuiltInRegistries.ITEM, itemKey,
            new Item(new Item.Properties().setId(itemKey).stacksTo(1)));
    }

    public static void styleKey(ItemStack stack, KeyData data) {
        int idx = KeyData.colorIndex(data.panel());
        int hex = KeyData.colorHex(data.panel());
        String shortId = "#" + KeyData.shortId(data.panel());
        stack.set(DataComponents.ITEM_MODEL, IntercomMod.id("keyfob_" + idx));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
            Component.translatable("item.intercom.keyfob.door", shortId)
                .withStyle(style -> style.withColor(hex).withItalic(false))
        )));
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(out -> {
            out.accept(PANEL);
            out.accept(EXIT_BUTTON);
            out.accept(ENTRANCE_DOOR);
            out.accept(BLANK_KEYFOB);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(out -> {
            out.accept(BREAD_ORE);
            out.accept(DEEPSLATE_BREAD_ORE);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(out -> {
            out.accept(BREAD_BLOCK);
        });
    }
}
