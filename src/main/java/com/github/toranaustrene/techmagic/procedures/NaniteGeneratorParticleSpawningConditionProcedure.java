package com.github.toranaustrene.techmagic.procedures;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;

import com.github.toranaustrene.techmagic.block.entity.NaniteGeneratorBlockEntity;

public class NaniteGeneratorParticleSpawningConditionProcedure {
	public static boolean execute(LevelAccessor world, BlockPos pos) {
		return world.getBlockEntity(pos) instanceof NaniteGeneratorBlockEntity be && be.isRunning();
	}
}
