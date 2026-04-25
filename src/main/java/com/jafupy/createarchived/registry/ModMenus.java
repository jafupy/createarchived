package com.jafupy.createarchived.registry;

import com.jafupy.createarchived.CreateArchived;
import com.jafupy.createarchived.content.accessor.AccessorMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CreateArchived.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<AccessorMenu>> ACCESSOR =
            MENUS.register("accessor", () -> IMenuTypeExtension.create(AccessorMenu::new));

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
