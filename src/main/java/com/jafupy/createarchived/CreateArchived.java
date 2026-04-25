package com.jafupy.createarchived;

import org.slf4j.Logger;

import com.jafupy.createarchived.network.ModPackets;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.registry.ModBlocks;
import com.jafupy.createarchived.registry.ModCapabilities;
import com.jafupy.createarchived.registry.ModCreativeTabs;
import com.jafupy.createarchived.registry.ModItems;
import com.jafupy.createarchived.registry.ModMenus;
import com.mojang.logging.LogUtils;
import com.simibubi.create.api.stress.BlockStressValues;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(CreateArchived.MODID)
public class CreateArchived {
    public static final String MODID = "createarchived";
    public static final String NAME = "Create: Archived";

    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateArchived(IEventBus modEventBus) {
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModCapabilities::register);
        modEventBus.addListener(ModPackets::register);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> BlockStressValues.IMPACTS.register(ModBlocks.NETWORK_CONTROLLER.get(), () -> 16.0));
        LOGGER.info("{} loaded as a Create addon", NAME);
    }
}
