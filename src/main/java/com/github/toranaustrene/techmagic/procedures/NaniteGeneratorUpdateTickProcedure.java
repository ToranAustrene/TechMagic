package com.github.toranaustrene.techmagic.procedures;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;

import com.github.toranaustrene.techmagic.block.entity.NaniteGeneratorBlockEntity;

/**
 * Re-checks whether a Nanite Generator can run (after a slot change or the on/off toggle).
 * This never produces anything itself; production happens in {@link NaniteGeneratorBlockEntity#serverTick()}
 * on the block's scheduled tick, so moving items around can't speed it up.
 */
public class NaniteGeneratorUpdateTickProcedure {
	public static boolean execute(LevelAccessor world, double x, double y, double z) {
		if (!(world.getBlockEntity(BlockPos.containing(x, y, z)) instanceof NaniteGeneratorBlockEntity generator))
			return false;
		// The server owns this state; clients receive it through the block entity update packet.
		if (!world.isClientSide())
			generator.refreshRunningState();
		return generator.isRunning();
	}
}
