package com.github.toranaustrene.techmagic.procedures;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.extensions.ILevelExtension;
import net.neoforged.neoforge.energy.IEnergyStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;

/** Creative Power is an infinite source: push as much energy as each adjacent block will accept. */
public class CreativePowerNeighbourBlockChangesProcedure {
	public static void execute(LevelAccessor world, double x, double y, double z) {
		if (world.isClientSide() || !(world instanceof ILevelExtension ext))
			return;
		BlockPos pos = BlockPos.containing(x, y, z);
		for (Direction direction : Direction.values()) {
			// Ask the neighbour for its energy handler on the face that touches this block.
			IEnergyStorage target = ext.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(direction), direction.getOpposite());
			if (target != null && target.canReceive())
				target.receiveEnergy(Integer.MAX_VALUE, false);
		}
	}
}
