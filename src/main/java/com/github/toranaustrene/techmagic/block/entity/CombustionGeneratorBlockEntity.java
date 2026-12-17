package com.github.toranaustrene.techmagic.block.entity;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

import com.github.toranaustrene.techmagic.init.TechmagicModBlockEntities;
import com.github.toranaustrene.techmagic.world.inventory.CombustionGeneratorMenu;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class CombustionGeneratorBlockEntity extends MachineBlockEntity {
	public static final int FUEL_SLOT = 0;
	public static final int CAPACITY = 100_000;
	/** FE produced per tick while burning. One coal (1600 ticks) gives 64,000 FE. */
	public static final int FE_PER_TICK = 40;
	/** FE pushed out per tick, shared between all neighbours that accept energy. */
	public static final int MAX_OUTPUT = 200;

	private static final int[] SLOTS = { FUEL_SLOT };

	/** Ticks left on the current fuel item, and how long that item burns in total. */
	private int burnTime;
	private int burnDuration;
	/** Which neighbour gets the first leftover FE when the output doesn't divide evenly; advances every tick. */
	private int outputRotation;

	public CombustionGeneratorBlockEntity(BlockPos pos, BlockState state) {
		// Other blocks may pull energy out (up to MAX_OUTPUT), but can't insert it.
		super(TechmagicModBlockEntities.COMBUSTION_GENERATOR.get(), pos, state, 1, CAPACITY, 0, MAX_OUTPUT);
	}

	public static int getFuelValue(ItemStack stack) {
		return stack.isEmpty() ? 0 : stack.getBurnTime(RecipeType.SMELTING);
	}

	@Override
	public void serverTick() {
		boolean hasRoom = energy.getEnergyStored() + FE_PER_TICK <= energy.getMaxEnergyStored();
		// Only start a new fuel item when the energy will go somewhere; a full generator pauses instead of wasting fuel.
		if (burnTime <= 0 && hasRoom)
			tryStartBurning();
		if (burnTime > 0 && hasRoom) {
			burnTime--;
			energy.generate(FE_PER_TICK);
		}
		pushEnergy();
		setLit(burnTime > 0);
	}

	private void tryStartBurning() {
		ItemStack fuel = items.get(FUEL_SLOT);
		int value = getFuelValue(fuel);
		if (value <= 0)
			return;
		burnTime = burnDuration = value;
		// Lava buckets leave an empty bucket behind, like in a furnace.
		ItemStack remainder = fuel.getCraftingRemainingItem();
		fuel.shrink(1);
		if (fuel.isEmpty())
			items.set(FUEL_SLOT, remainder);
		setChanged();
	}

	/**
	 * Shares up to {@link #MAX_OUTPUT} FE this tick evenly between every neighbour that accepts energy. A neighbour that
	 * takes less than its share (full, or limited by its own input rate) drops out, and the rest is split again among the
	 * others. Leftover single FE from uneven division go to a different side each tick so no face is favoured.
	 */
	private void pushEnergy() {
		if (level == null || energy.getEnergyStored() <= 0)
			return;
		List<IEnergyStorage> targets = new ArrayList<>(6);
		for (Direction dir : Direction.values()) {
			IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(dir), dir.getOpposite());
			// Leave out full neighbours up front so they don't skew who gets the leftover FE.
			if (target != null && target.canReceive() && target.receiveEnergy(1, true) > 0)
				targets.add(target);
		}
		if (targets.isEmpty())
			return;
		int budget = Math.min(MAX_OUTPUT, energy.getEnergyStored());
		int sent = 0;
		int start = Math.floorMod(outputRotation++, targets.size());
		Collections.rotate(targets, -start);
		while (budget - sent > 0 && !targets.isEmpty()) {
			int remaining = budget - sent;
			int share = remaining / targets.size();
			int extra = remaining % targets.size();
			boolean anyAccepted = false;
			for (Iterator<IEnergyStorage> it = targets.iterator(); it.hasNext();) {
				IEnergyStorage target = it.next();
				int offer = share + (extra-- > 0 ? 1 : 0);
				if (offer <= 0)
					continue;
				int accepted = target.receiveEnergy(offer, false);
				sent += accepted;
				anyAccepted |= accepted > 0;
				// Took less than offered: it can't take more this tick, so stop offering it any.
				if (accepted < offer)
					it.remove();
			}
			if (!anyAccepted)
				break;
		}
		if (sent > 0)
			energy.consume(sent);
	}

	@Override
	protected int getProgress() {
		return burnTime;
	}

	@Override
	protected int getMaxProgress() {
		return burnDuration;
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		burnTime = tag.getInt("burnTime");
		burnDuration = tag.getInt("burnDuration");
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putInt("burnTime", burnTime);
		tag.putInt("burnDuration", burnDuration);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.techmagic.combustion_generator");
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new CombustionGeneratorMenu(id, inventory, this, data);
	}

	@Override
	public boolean canPlaceItem(int index, ItemStack stack) {
		return index == FUEL_SLOT && getFuelValue(stack) > 0;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
		return canPlaceItem(index, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
		// Hoppers may only pull out leftovers such as empty buckets, never unburnt fuel.
		return getFuelValue(stack) <= 0;
	}
}
