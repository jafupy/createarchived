package com.jafupy.createarchived.ponder;

import com.jafupy.createarchived.registry.ModBlocks;

import net.createmod.catnip.registry.RegisteredObjectsHelper;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.world.level.ItemLike;

public class CreateArchivedPonderScenes {
    public static void register(PonderSceneRegistrationHelper<net.minecraft.resources.ResourceLocation> helper) {
        PonderSceneRegistrationHelper<ItemLike> itemHelper =
                helper.withKeyFunction(RegisteredObjectsHelper::getKeyOrThrow);

        itemHelper.forComponents(ModBlocks.NETWORK_CONTROLLER.get())
                .addStoryBoard("archive/controller", ArchiveScenes::controller);
        itemHelper.forComponents(ModBlocks.NETWORK_UPLINK.get())
                .addStoryBoard("archive/uplink", ArchiveScenes::uplink);
    }
}
