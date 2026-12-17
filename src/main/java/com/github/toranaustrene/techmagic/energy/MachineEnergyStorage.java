package com.github.toranaustrene.techmagic.energy;

import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * Energy buffer for TechMagic machines. The external receive/extract limits apply to other blocks
 * (cables, neighbouring machines); the machine itself adds and removes energy through
 * {@link #generate(int)} and {@link #consume(int)}, which ignore those limits.
 */
public class MachineEnergyStorage extends EnergyStorage {
	private final Runnable onChanged;

	public MachineEnergyStorage(int capacity, int maxReceive, int maxExtract, Runnable onChanged) {
		super(capacity, maxReceive, maxExtract, 0);
		this.onChanged = onChanged;
	}

	/** Adds energy produced by the machine itself. Returns how much fit. */
	public int generate(int amount) {
		int added = Math.min(capacity - energy, Math.max(0, amount));
		if (added > 0) {
			energy += added;
			onChanged.run();
		}
		return added;
	}

	/** Uses up energy for the machine's own work. Returns how much was taken. */
	public int consume(int amount) {
		int used = Math.min(energy, Math.max(0, amount));
		if (used > 0) {
			energy -= used;
			onChanged.run();
		}
		return used;
	}

	/** Sets the stored energy directly; used when syncing the value to an open GUI. */
	public void setEnergy(int energy) {
		this.energy = Math.max(0, Math.min(capacity, energy));
	}

	@Override
	public int receiveEnergy(int maxReceive, boolean simulate) {
		int received = super.receiveEnergy(maxReceive, simulate);
		if (!simulate && received > 0)
			onChanged.run();
		return received;
	}

	@Override
	public int extractEnergy(int maxExtract, boolean simulate) {
		int extracted = super.extractEnergy(maxExtract, simulate);
		if (!simulate && extracted > 0)
			onChanged.run();
		return extracted;
	}
}
