package com.github.toranaustrene.techmagic.world.inventory;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.github.toranaustrene.techmagic.block.entity.MachineBlockEntity;

/**
 * Base menu for FE machines: the machine's slots come first (added by the subclass before calling
 * {@link #addPlayerInventory}), then the player's inventory, using the standard 176x166 layout.
 */
public abstract class MachineMenu extends AbstractContainerMenu {
	protected final Container container;
	protected final ContainerData data;
	private final int machineSlots;

	protected MachineMenu(MenuType<?> type, int id, Container container, ContainerData data) {
		super(type, id);
		checkContainerSize(container, container.getContainerSize());
		checkContainerDataCount(data, MachineBlockEntity.DATA_COUNT);
		this.container = container;
		this.data = data;
		this.machineSlots = container.getContainerSize();
		addDataSlots(data);
	}

	protected void addPlayerInventory(Inventory inventory) {
		for (int row = 0; row < 3; ++row)
			for (int col = 0; col < 9; ++col)
				addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
		for (int col = 0; col < 9; ++col)
			addSlot(new Slot(inventory, col, 8 + col * 18, 142));
	}

	public abstract int getMaxEnergy();

	public int getEnergy() {
		// Data slots arrive on the client as signed shorts, so mask each half back to 16 bits.
		return (data.get(MachineBlockEntity.DATA_ENERGY_HIGH) & 0xFFFF) << 16 | (data.get(MachineBlockEntity.DATA_ENERGY_LOW) & 0xFFFF);
	}

	public int getProgress() {
		return data.get(MachineBlockEntity.DATA_PROGRESS);
	}

	public int getMaxProgress() {
		return data.get(MachineBlockEntity.DATA_MAX_PROGRESS);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		int playerStart = machineSlots;
		int hotbarStart = playerStart + 27;
		int end = hotbarStart + 9;
		if (index < machineSlots) {
			// Machine -> player
			if (!moveItemStackTo(stack, playerStart, end, true))
				return ItemStack.EMPTY;
			slot.onQuickCraft(stack, original);
		} else if (!moveItemStackTo(stack, 0, machineSlots, false)) {
			// Couldn't go into the machine: swap between main inventory and hotbar instead.
			if (index < hotbarStart) {
				if (!moveItemStackTo(stack, hotbarStart, end, false))
					return ItemStack.EMPTY;
			} else if (!moveItemStackTo(stack, playerStart, hotbarStart, false)) {
				return ItemStack.EMPTY;
			}
		}
		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			slot.setChanged();
		if (stack.getCount() == original.getCount())
			return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return original;
	}
}
