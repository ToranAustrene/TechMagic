package com.github.toranaustrene.techmagic.block;

import com.mojang.serialization.MapCodec;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import com.github.toranaustrene.techmagic.block.entity.CombustionGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.MachineBlockEntity;
import com.github.toranaustrene.techmagic.init.TechmagicModBlockEntities;

/** Burns furnace fuel to produce FE and pushes it into neighbouring blocks. */
public class CombustionGeneratorBlock extends MachineBlock {
	public static final MapCodec<CombustionGeneratorBlock> CODEC = simpleCodec(CombustionGeneratorBlock::new);

	public CombustionGeneratorBlock(Properties properties) {
		super(properties);
	}

	public CombustionGeneratorBlock() {
		this(Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).sound(SoundType.TUFF).strength(3.5f, 6f)
				.lightLevel(state -> state.getValue(LIT) ? 13 : 0));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("block.techmagic.combustion_generator.tooltip").withStyle(ChatFormatting.GRAY));
	}

	@Override
	protected MapCodec<CombustionGeneratorBlock> codec() {
		return CODEC;
	}

	@Override
	protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
		return TechmagicModBlockEntities.COMBUSTION_GENERATOR.get();
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CombustionGeneratorBlockEntity(pos, state);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT))
			return;
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 1.0;
		double z = pos.getZ() + 0.5;
		if (random.nextDouble() < 0.1)
			level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0f, 1.0f, false);
		level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5) * 0.4, y, z + (random.nextDouble() - 0.5) * 0.4, 0, 0.05, 0);
	}
}
