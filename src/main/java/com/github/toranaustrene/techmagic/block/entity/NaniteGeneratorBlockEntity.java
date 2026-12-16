package com.github.toranaustrene.techmagic.block.entity;

import net.neoforged.neoforge.energy.EnergyStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.github.toranaustrene.techmagic.init.TechmagicModBlockEntities;
import com.github.toranaustrene.techmagic.item.NaniteInjectorItem;
import com.github.toranaustrene.techmagic.world.inventory.NaniteGeneratorGuiMenu;

import javax.annotation.Nullable;

import java.util.stream.IntStream;

import io.netty.buffer.Unpooled;

public class NaniteGeneratorBlockEntity extends RandomizableContainerBlockEntity implements WorldlyContainer {
	private NonNullList<ItemStack> stacks = NonNullList.<ItemStack>withSize(3, ItemStack.EMPTY);
	public static final int INPUT_COPPER_SLOT = 0;
	public static final int INPUT_REDSTONE_SLOT = 1;
	public static final int INJECTOR_SLOT = 2;
	// One copper + one redstone is turned into this many nanites.
	public static final int NANITES_PER_BATCH = 10;
	// Energy used up for each nanite moved into the injector.
	public static final int ENERGY_PER_NANITE = 100;
	// Player-controlled on/off switch (toggled from the GUI). Generators start switched off when placed.
	private boolean enabled = false;
	// Whether this generator is currently producing (enabled, has energy, inputs and an injector with room).
	private boolean running = false;
	// Nanites from the current batch whose copper + redstone have already been used up but that haven't
	// been moved into the injector yet. They are handed over one per generator tick.
	private int pendingNanites = 0;

	public NaniteGeneratorBlockEntity(BlockPos position, BlockState state) {
		super(TechmagicModBlockEntities.NANITE_GENERATOR.get(), position, state);
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled != enabled) {
			this.enabled = enabled;
			syncToClients();
		}
	}

	public boolean isRunning() {
		return running;
	}

	public void setRunning(boolean running) {
		if (this.running != running) {
			this.running = running;
			syncToClients();
		}
	}

	public int getPendingNanites() {
		return pendingNanites;
	}

	private boolean hasInputs() {
		return stacks.get(INPUT_COPPER_SLOT).is(Items.COPPER_INGOT) && stacks.get(INPUT_REDSTONE_SLOT).is(Items.REDSTONE);
	}

	/** True if the generator can hand over a nanite this tick. */
	private boolean canWork() {
		if (!enabled || energyStorage.getEnergyStored() < ENERGY_PER_NANITE)
			return false;
		ItemStack injector = stacks.get(INJECTOR_SLOT);
		if (!(injector.getItem() instanceof NaniteInjectorItem))
			return false;
		int space = NaniteInjectorItem.getSpace(injector);
		// Finishing a batch that's already paid for: room for at least one more is enough.
		if (pendingNanites > 0)
			return space > 0;
		// Starting a new batch: it needs fresh inputs and room for the whole batch.
		return space >= NANITES_PER_BATCH && hasInputs();
	}

	/** Re-checks whether the generator can work, e.g. after its slots change or it's switched on/off. */
	public void refreshRunningState() {
		setRunning(canWork());
	}

	/** Runs once per generator tick (every 20 game ticks) on the server. Moves one nanite into the injector. */
	public void serverTick() {
		if (canWork()) {
			if (pendingNanites == 0) {
				stacks.get(INPUT_COPPER_SLOT).shrink(1);
				stacks.get(INPUT_REDSTONE_SLOT).shrink(1);
				pendingNanites = NANITES_PER_BATCH;
			}
			ItemStack injector = stacks.get(INJECTOR_SLOT);
			NaniteInjectorItem.setNanites(injector, NaniteInjectorItem.getNanites(injector) + 1);
			energyStorage.consume(ENERGY_PER_NANITE);
			pendingNanites--;
			setChanged();
		}
		refreshRunningState();
	}

	private void syncToClients() {
		setChanged();
		if (level != null && !level.isClientSide())
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
		super.loadAdditional(compound, registries);
		if (!this.tryLoadLootTable(compound))
			this.stacks = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(compound, this.stacks, registries);
		if (compound.contains("energyStorage"))
			energyStorage.deserializeNBT(registries, compound.get("energyStorage"));
		this.enabled = compound.getBoolean("enabled");
		this.running = compound.getBoolean("running");
		this.pendingNanites = compound.getInt("pendingNanites");
	}

	@Override
	protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
		super.saveAdditional(compound, registries);
		if (!this.trySaveLootTable(compound)) {
			ContainerHelper.saveAllItems(compound, this.stacks, registries);
		}
		compound.put("energyStorage", energyStorage.serializeNBT(registries));
		compound.putBoolean("enabled", enabled);
		compound.putBoolean("running", running);
		compound.putInt("pendingNanites", pendingNanites);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveWithFullMetadata(registries);
	}

	@Override
	public int getContainerSize() {
		return stacks.size();
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack itemstack : this.stacks)
			if (!itemstack.isEmpty())
				return false;
		return true;
	}

	@Override
	public Component getDefaultName() {
		return Component.literal("nanite_generator");
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new NaniteGeneratorGuiMenu(id, inventory, new FriendlyByteBuf(Unpooled.buffer()).writeBlockPos(this.worldPosition));
	}

	@Override
	public Component getDisplayName() {
		return Component.literal("Nanite Generator");
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.stacks;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> stacks) {
		this.stacks = stacks;
	}

	/** Which items each slot accepts. Used by the GUI slots, hoppers and pipes alike. */
	public static boolean isItemValidForSlot(int index, ItemStack stack) {
		return switch (index) {
			case INPUT_COPPER_SLOT -> stack.is(Items.COPPER_INGOT);
			case INPUT_REDSTONE_SLOT -> stack.is(Items.REDSTONE);
			case INJECTOR_SLOT -> stack.getItem() instanceof NaniteInjectorItem;
			default -> true;
		};
	}

	@Override
	public boolean canPlaceItem(int index, ItemStack stack) {
		return isItemValidForSlot(index, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return IntStream.range(0, this.getContainerSize()).toArray();
	}

	@Override
	public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
		return this.canPlaceItem(index, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
		return true;
	}

	private final GeneratorEnergyStorage energyStorage = new GeneratorEnergyStorage();

	/**
	 * Accepts up to 200 FE/t from any side. Other blocks can't pull energy back out (max extract is 0);
	 * only the generator itself uses it, through {@link #consume(int)}.
	 */
	private class GeneratorEnergyStorage extends EnergyStorage {
		GeneratorEnergyStorage() {
			super(400000, 200, 0, 0);
		}

		/** Uses up energy for the generator's own work, ignoring the external extract limit. */
		int consume(int amount) {
			int used = Math.min(energy, amount);
			if (used > 0) {
				energy -= used;
				onEnergyChanged();
			}
			return used;
		}

		private void onEnergyChanged() {
			setChanged();
			if (level != null)
				level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
		}

		@Override
		public int receiveEnergy(int maxReceive, boolean simulate) {
			int retval = super.receiveEnergy(maxReceive, simulate);
			if (!simulate && retval > 0)
				onEnergyChanged();
			return retval;
		}
	}

	public EnergyStorage getEnergyStorage() {
		return energyStorage;
	}
}
