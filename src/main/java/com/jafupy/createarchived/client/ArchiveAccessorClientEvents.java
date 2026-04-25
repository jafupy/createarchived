package com.jafupy.createarchived.client;

import com.jafupy.createarchived.CreateArchived;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

@EventBusSubscriber(modid = CreateArchived.MODID, value = Dist.CLIENT)
public class ArchiveAccessorClientEvents {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ArchiveAccessorClientHandler.clientTick();
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (Minecraft.getInstance().screen != null) {
            return;
        }
        ArchiveAccessorClientHandler.onKeyInput(event.getKey(), event.getAction() != 0, event.getModifiers());
    }
}
