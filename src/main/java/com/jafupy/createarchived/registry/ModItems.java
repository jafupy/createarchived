package com.jafupy.createarchived.registry;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.accessor.AccessorItem;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateArchived.MODID);

    public static final DeferredItem<Item> UNSTABLE_ALLOY = ITEMS.registerSimpleItem("unstable_alloy");
    public static final DeferredItem<Item> CRACKED_NETHER_STAR = ITEMS.registerSimpleItem("cracked_nether_star");
    public static final DeferredItem<AccessorItem> ACCESSOR = ITEMS.register("accessor",
            () -> new AccessorItem(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
