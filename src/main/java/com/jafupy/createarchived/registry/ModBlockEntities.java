package com.jafupy.createarchived.registry;

import java.util.Set;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.controller.NetworkControllerBlockEntity;
import com.jafupy.createarchived.content.gauge.ArchiveGaugeBlockEntity;
import com.jafupy.createarchived.content.itemsink.ItemSinkBlockEntity;
import com.jafupy.createarchived.content.reader.ArchiveReaderBlockEntity;
import com.jafupy.createarchived.content.stockpile.StockpileBlockEntity;
import com.jafupy.createarchived.content.uplink.NetworkUplinkBlockEntity;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;

public class ModBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateArchived.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NetworkControllerBlockEntity>> NETWORK_CONTROLLER =
            BLOCK_ENTITIES.register("network_controller", () -> new BlockEntityType<>(
                    NetworkControllerBlockEntity::new, Set.of(ModBlocks.NETWORK_CONTROLLER.get()), null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NetworkUplinkBlockEntity>> NETWORK_UPLINK =
            BLOCK_ENTITIES.register("network_uplink", () -> new BlockEntityType<>(
                    NetworkUplinkBlockEntity::new, Set.of(ModBlocks.NETWORK_UPLINK.get()), null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArchiveReaderBlockEntity>> ARCHIVE_READER =
            BLOCK_ENTITIES.register("archive_reader", () -> new BlockEntityType<>(
                    ArchiveReaderBlockEntity::new, Set.of(ModBlocks.ARCHIVE_READER.get()), null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArchiveGaugeBlockEntity>> ARCHIVE_GAUGE =
            BLOCK_ENTITIES.register("archive_gauge", () -> new BlockEntityType<>(
                    ArchiveGaugeBlockEntity::new, Set.of(ModBlocks.ARCHIVE_GAUGE.get()), null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StockpileBlockEntity>> STOCKPILE =
            BLOCK_ENTITIES.register("stockpile", () -> new BlockEntityType<>(
                    StockpileBlockEntity::new, Set.of(ModBlocks.STOCKPILE.get()), null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ItemSinkBlockEntity>> ITEM_SINK =
            BLOCK_ENTITIES.register("item_sink", () -> new BlockEntityType<>(
                    ItemSinkBlockEntity::new, Set.of(ModBlocks.ITEM_SINK.get()), null));

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
