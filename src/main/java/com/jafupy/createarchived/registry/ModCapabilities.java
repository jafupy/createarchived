package com.jafupy.createarchived.registry;

import com.jafupy.createarchived.content.uplink.NetworkUplinkBlockEntity;
import com.jafupy.createarchived.content.stockpile.StockpileGroupItemHandler;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public class ModCapabilities {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.NETWORK_UPLINK.get(),
                (uplink, side) -> uplink.getBuffer());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ARCHIVE_READER.get(),
                (reader, side) -> reader.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STOCKPILE.get(),
                (stockpile, side) -> new StockpileGroupItemHandler(stockpile));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ITEM_SINK.get(),
                (sink, side) -> sink.getItemHandler(side));
    }
}
