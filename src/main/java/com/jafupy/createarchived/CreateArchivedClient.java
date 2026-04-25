package com.jafupy.createarchived;

import com.jafupy.createarchived.client.ArchiveLinkOverlay;
import com.jafupy.createarchived.client.ArchiveAccessorClientHandler;
import com.jafupy.createarchived.client.ModPartialModels;
import com.jafupy.createarchived.content.accessor.AccessorScreen;
import com.jafupy.createarchived.content.controller.NetworkControllerRenderer;
import com.jafupy.createarchived.content.stockpile.StockpileRenderer;
import com.jafupy.createarchived.ponder.CreateArchivedPonderPlugin;
import com.jafupy.createarchived.registry.ModBlockEntities;
import com.jafupy.createarchived.registry.ModBlocks;
import com.jafupy.createarchived.registry.ModMenus;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelRenderer;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelModel;
import com.simibubi.create.foundation.model.ModelSwapper;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@Mod(value = CreateArchived.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = CreateArchived.MODID, value = Dist.CLIENT, bus = Bus.MOD)
public class CreateArchivedClient {
    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(ArchiveLinkOverlay::render);
        PonderIndex.addPlugin(new CreateArchivedPonderPlugin());
        CreateArchived.LOGGER.info("{} client setup complete", CreateArchived.NAME);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ACCESSOR.get(), AccessorScreen::new);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.NETWORK_CONTROLLER.get(), NetworkControllerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARCHIVE_GAUGE.get(), FactoryPanelRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.STOCKPILE.get(), StockpileRenderer::new);
    }

    @SubscribeEvent
    static void registerPartialModels(ModelEvent.RegisterAdditional event) {
        ModPartialModels.init();
        event.register(ModelResourceLocation.standalone(ModPartialModels.ARCHIVE_CONTROLLER_SHAFT_STUB.modelLocation()));
    }

    @SubscribeEvent
    static void modifyBakedModels(ModelEvent.ModifyBakingResult event) {
        ModelSwapper.swapModels(event.getModels(),
                ModelSwapper.getAllBlockStateModelLocations(ModBlocks.ARCHIVE_GAUGE.get()), FactoryPanelModel::new);
    }

    @SubscribeEvent
    static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(CreateArchived.MODID, "archive_toolbox"),
                ArchiveAccessorClientHandler.OVERLAY);
    }
}
