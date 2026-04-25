package com.jafupy.createarchived.registry;

import com.jafupy.createarchived.CreateArchived;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateArchived.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = CREATIVE_TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.createarchived"))
                    .icon(() -> ModItems.UNSTABLE_ALLOY.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.UNSTABLE_ALLOY);
                        output.accept(ModBlocks.UNSTABLE_ALLOY_BLOCK_ITEM);
                        output.accept(ModBlocks.UNSTABLE_CASING_ITEM);
                        output.accept(ModBlocks.NETWORK_CONTROLLER_ITEM);
                        output.accept(ModBlocks.NETWORK_UPLINK_ITEM);
                        output.accept(ModBlocks.ARCHIVE_READER_ITEM);
                        output.accept(ModBlocks.ARCHIVE_GAUGE_ITEM);
                        output.accept(ModBlocks.STOCKPILE_ITEM);
                        output.accept(ModBlocks.ITEM_SINK_ITEM);
                        output.accept(ModItems.ACCESSOR);
                    })
                    .build());

    public static void register(IEventBus modEventBus) {
        CREATIVE_TABS.register(modEventBus);
    }
}
