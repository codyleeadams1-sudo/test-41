package com.penguinmod.client;

import com.penguinmod.PenguinMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import com.penguinmod.menu.PenguinMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class PenguinModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(PenguinModel.LAYER, PenguinModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(BabyPenguinModel.LAYER, BabyPenguinModel::createBodyLayer);
        EntityRenderers.register(PenguinMod.PENGUIN, PenguinRenderer::new);
        MenuScreens.register(PenguinMenus.PENGUIN, PenguinScreen::new);
    }
}
