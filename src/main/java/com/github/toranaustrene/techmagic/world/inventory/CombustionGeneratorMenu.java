package com.github.toranaustrene.techmagic.world.inventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.github.toranaustrene.techmagic.block.entity.CombustionGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.MachineBlockEntity;
import com.github.toranaustrene.techmagic.init.TechmagicModMenus;

public class CombustionGeneratorMenu extends MachineMenu {
	/** Client-side constructor; slot contents and data are filled in by the server's sync packets. */
	public CombustionGeneratorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf extraData) {
		this(id, inventory, new SimpleContainer(1), new SimpleContainerData(MachineBlockEntity.DATA_COUNT));
	}

	public CombustionGeneratorMenu(int id, Inventory inventory, Container container, ContainerData data) {
		super(TechmagicModMenus.COMBUSTION_GENERATOR.get(), id, container, data);
		addSlot(new Slot(container, CombustionGeneratorBlockEntity.FUEL_SLOT, 80, 53) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return CombustionGeneratorBlockEntity.getFuelValue(stack) > 0;
			}
		});
		addPlayerInventory(inventory);
	}

	@Override
	public int getMaxEnergy() {
		return CombustionGeneratorBlockEntity.CAPACITY;
	}

	public boolean isBurning() {
		return getProgress() > 0;
	}
}
