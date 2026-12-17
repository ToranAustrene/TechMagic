package com.github.toranaustrene.techmagic.world.inventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.github.toranaustrene.techmagic.block.entity.ElectricFurnaceBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.MachineBlockEntity;
import com.github.toranaustrene.techmagic.init.TechmagicModMenus;

public class ElectricFurnaceMenu extends MachineMenu {
	/** Client-side constructor; slot contents and data are filled in by the server's sync packets. */
	public ElectricFurnaceMenu(int id, Inventory inventory, RegistryFriendlyByteBuf extraData) {
		this(id, inventory, new SimpleContainer(2), new SimpleContainerData(MachineBlockEntity.DATA_COUNT));
	}

	public ElectricFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
		super(TechmagicModMenus.ELECTRIC_FURNACE.get(), id, container, data);
		addSlot(new Slot(container, ElectricFurnaceBlockEntity.INPUT_SLOT, 56, 35) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return ElectricFurnaceBlockEntity.isSmeltable(inventory.player.level(), stack);
			}
		});
		addSlot(new Slot(container, ElectricFurnaceBlockEntity.OUTPUT_SLOT, 116, 35) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}

			@Override
			public void onTake(Player player, ItemStack stack) {
				super.onTake(player, stack);
				// On the server the container is the furnace itself; pay out its smelting XP.
				if (!player.level().isClientSide() && container instanceof ElectricFurnaceBlockEntity furnace)
					furnace.awardExperience(player);
			}
		});
		addPlayerInventory(inventory);
	}

	@Override
	public int getMaxEnergy() {
		return ElectricFurnaceBlockEntity.CAPACITY;
	}
}
