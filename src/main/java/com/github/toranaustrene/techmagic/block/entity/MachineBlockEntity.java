package com.github.toranaustrene.techmagic.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.github.toranaustrene.techmagic.block.MachineBlock;
import com.github.toranaustrene.techmagic.energy.MachineEnergyStorage;

/**
 * Shared base for FE machines: an item inventory, an energy buffer and the data an open GUI needs
 * (energy, progress). Subclasses implement {@link #serverTick()}.
 */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** ContainerData indices. Vanilla syncs these as 16-bit values, so energy is split into two halves. */
	public static final int DATA_ENERGY_LOW = 0;
	public static final int DATA_ENERGY_HIGH = 1;
	public static final int DATA_PROGRESS = 2;
	public static final int DATA_MAX_PROGRESS = 3;
	public static final int DATA_COUNT = 4;

	protected NonNullList<ItemStack> items;
	protected final MachineEnergyStorage energy;

	protected final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case DATA_ENERGY_LOW -> energy.getEnergyStored() & 0xFFFF;
				case DATA_ENERGY_HIGH -> (energy.getEnergyStored() >>> 16) & 0xFFFF;
				case DATA_PROGRESS -> getProgress();
				case DATA_MAX_PROGRESS -> getMaxProgress();
				default -> 0;
			};
		}

		@Override
		public void set(int index, int value) {
			// Only the client copy (SimpleContainerData) is ever written to.
		}

		@Override
		public int getCount() {
			return DATA_COUNT;
		}
	};

	protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, int capacity, int maxReceive, int maxExtract) {
		super(type, pos, state);
		this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
		this.energy = new MachineEnergyStorage(capacity, maxReceive, maxExtract, this::setChanged);
	}

	/** Called every game tick on the server. */
	public abstract void serverTick();

	/** Progress shown by the GUI's arrow/flame (e.g. cook ticks done, or burn ticks left). */
	protected abstract int getProgress();

	protected abstract int getMaxProgress();

	public MachineEnergyStorage getEnergyStorage() {
		return energy;
	}

	/** Updates the block's LIT state (light level, front texture) if it changed. */
	protected void setLit(boolean lit) {
		BlockState state = getBlockState();
		if (level != null && state.hasProperty(MachineBlock.LIT) && state.getValue(MachineBlock.LIT) != lit)
			level.setBlock(worldPosition, state.setValue(MachineBlock.LIT, lit), 3);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, this.items, registries);
		if (tag.contains("energy"))
			energy.deserializeNBT(registries, tag.get("energy"));
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, this.items, registries);
		tag.put("energy", energy.serializeNBT(registries));
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}
}
