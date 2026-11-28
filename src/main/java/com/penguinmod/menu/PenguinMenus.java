package com.penguinmod.menu;

import com.penguinmod.PenguinMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

/** Registers the penguin inventory menu. */
public final class PenguinMenus {
    public static final MenuType<PenguinMenu> PENGUIN = Registry.register(
            BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(PenguinMod.MOD_ID, "penguin_inventory"),
            new MenuType<>(PenguinMenu::new, FeatureFlags.VANILLA_SET));

    private PenguinMenus() {}

    /** Call from the mod initializer so the menu type gets registered. */
    public static void register() {
    }
}
