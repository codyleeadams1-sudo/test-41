package com.penguinmod.client;

import com.penguinmod.PenguinMod;
import com.penguinmod.menu.PenguinGuiLayout;
import com.penguinmod.menu.PenguinMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The tamed penguin's inventory screen (picture: textures/gui/penguin_inventory.png). */
public class PenguinScreen extends AbstractContainerScreen<PenguinMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(PenguinMod.MOD_ID, "textures/gui/penguin_inventory.png");

    public PenguinScreen(PenguinMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = PenguinGuiLayout.WIDTH;
        this.imageHeight = PenguinGuiLayout.HEIGHT;
        this.titleLabelY = -1000;   // no title text on top of the penguin picture
        this.inventoryLabelY = PenguinGuiLayout.INV_Y - 10;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, this.leftPos, this.topPos,
                0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
    }
}
