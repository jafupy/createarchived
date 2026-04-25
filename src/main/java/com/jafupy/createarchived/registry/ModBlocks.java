package com.jafupy.createarchived.registry;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.NetworkBoundBlockItem;
import com.jafupy.createarchived.content.controller.NetworkControllerBlock;
import com.jafupy.createarchived.content.gauge.ArchiveGaugeBlock;
import com.jafupy.createarchived.content.itemsink.ItemSinkBlock;
import com.jafupy.createarchived.content.reader.ArchiveReaderBlock;
import com.jafupy.createarchived.content.stockpile.StockpileBlock;
import com.jafupy.createarchived.content.stockpile.StockpileBlockItem;
import com.jafupy.createarchived.content.uplink.NetworkUplinkBlock;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateArchived.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateArchived.MODID);

    public static final DeferredBlock<NetworkControllerBlock> NETWORK_CONTROLLER = BLOCKS.registerBlock("network_controller",
            NetworkControllerBlock::new, properties().noOcclusion());
    public static final DeferredBlock<NetworkUplinkBlock> NETWORK_UPLINK = BLOCKS.registerBlock("network_uplink",
            NetworkUplinkBlock::new, properties().noOcclusion());
    public static final DeferredBlock<ArchiveReaderBlock> ARCHIVE_READER = BLOCKS.registerBlock("archive_reader",
            ArchiveReaderBlock::new, properties());
    public static final DeferredBlock<ArchiveGaugeBlock> ARCHIVE_GAUGE = BLOCKS.registerBlock("archive_gauge",
            ArchiveGaugeBlock::new, properties().noOcclusion());
    public static final DeferredBlock<StockpileBlock> STOCKPILE = BLOCKS.registerBlock("stockpile",
            StockpileBlock::new, properties());
    public static final DeferredBlock<ItemSinkBlock> ITEM_SINK = BLOCKS.registerBlock("item_sink",
            ItemSinkBlock::new, properties().noOcclusion());
    public static final DeferredBlock<Block> UNSTABLE_ALLOY_BLOCK = BLOCKS.registerSimpleBlock("unstable_alloy_block",
            properties());
    public static final DeferredBlock<Block> UNSTABLE_CASING = BLOCKS.registerSimpleBlock("unstable_casing",
            properties());

    public static final DeferredItem<NetworkBoundBlockItem> NETWORK_CONTROLLER_ITEM = ITEMS.register("network_controller",
            () -> new NetworkBoundBlockItem(NETWORK_CONTROLLER.get(), new Item.Properties()));
    public static final DeferredItem<NetworkBoundBlockItem> NETWORK_UPLINK_ITEM = ITEMS.register("network_uplink",
            () -> new NetworkBoundBlockItem(NETWORK_UPLINK.get(), new Item.Properties()));
    public static final DeferredItem<NetworkBoundBlockItem> ARCHIVE_READER_ITEM = ITEMS.register("archive_reader",
            () -> new NetworkBoundBlockItem(ARCHIVE_READER.get(), new Item.Properties()));
    public static final DeferredItem<NetworkBoundBlockItem> ARCHIVE_GAUGE_ITEM = ITEMS.register("archive_gauge",
            () -> new NetworkBoundBlockItem(ARCHIVE_GAUGE.get(), new Item.Properties()));
    public static final DeferredItem<StockpileBlockItem> STOCKPILE_ITEM = ITEMS.register("stockpile",
            () -> new StockpileBlockItem(STOCKPILE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> ITEM_SINK_ITEM = ITEMS.registerSimpleBlockItem("item_sink",
            ITEM_SINK);
    public static final DeferredItem<BlockItem> UNSTABLE_ALLOY_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("unstable_alloy_block",
            UNSTABLE_ALLOY_BLOCK);
    public static final DeferredItem<BlockItem> UNSTABLE_CASING_ITEM = ITEMS.registerSimpleBlockItem("unstable_casing",
            UNSTABLE_CASING);

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).requiresCorrectToolForDrops();
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }
}
