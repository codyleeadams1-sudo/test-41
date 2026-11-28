package com.penguinmod.menu;

import com.penguinmod.entity.PenguinEntity;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The tamed penguin's inventory: slots 0-3 = backpack (2x2), slot 4 = mouth, then the player's
 * inventory. The server side uses the penguin's own container; the client side starts with an
 * empty one that the server fills in through the normal slot syncing.
 */
public class PenguinMenu extends AbstractContainerMenu {
    private final PenguinEntity penguin;

    /** Client side. */
    public PenguinMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(PenguinEntity.INVENTORY_SIZE), null);
    }

    /** Server side. */
    public PenguinMenu(int containerId, Inventory playerInventory, Container container, PenguinEntity penguin) {
        super(PenguinMenus.PENGUIN, containerId);
        this.penguin = penguin;

        for (int i = 0; i < PenguinEntity.BACKPACK_SLOTS; i++) {
            this.addSlot(new Slot(container, i, PenguinGuiLayout.BACKPACK_X[i], PenguinGuiLayout.BACKPACK_Y[i]));
        }
        // the mouth holds exactly one item
        this.addSlot(new Slot(container, PenguinEntity.MOUTH_SLOT, PenguinGuiLayout.MOUTH_X, PenguinGuiLayout.MOUTH_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return PenguinEntity.canHoldInMouth(stack);   // food and tools yes, blocks no
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                // only totems may stack here (spares for when the first one is used up)
                return stack.is(Items.TOTEM_OF_UNDYING) ? stack.getMaxStackSize() : 1;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        PenguinGuiLayout.INV_X + col * 18, PenguinGuiLayout.INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, PenguinGuiLayout.INV_X + col * 18, PenguinGuiLayout.HOTBAR_Y));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return this.penguin == null
                || (this.penguin.isAlive() && this.penguin.isTamed() && this.penguin.distanceToSqr(player) < 64.0D);
    }

    /** Shift-click: backpack/mouth -> player inventory, player inventory -> backpack (the mouth is filled by hand). */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < PenguinEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, PenguinEntity.INVENTORY_SIZE, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, PenguinEntity.BACKPACK_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }
}
