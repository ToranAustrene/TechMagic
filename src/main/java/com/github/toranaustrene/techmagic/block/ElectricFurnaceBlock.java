package com.github.toranaustrene.techmagic.block;

import com.mojang.serialization.MapCodec;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import com.github.toranaustrene.techmagic.block.entity.ElectricFurnaceBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.MachineBlockEntity;
import com.github.toranaustrene.techmagic.init.TechmagicModBlockEntities;

/** Smelts with FE instead of fuel, using the vanilla smelting recipes. */
public class ElectricFurnaceBlock extends MachineBlock {
	public static final MapCodec<ElectricFurnaceBlock> CODEC = simpleCodec(ElectricFurnaceBlock::new);

	public ElectricFurnaceBlock(Properties properties) {
		super(properties);
	}

	public ElectricFurnaceBlock() {
		this(Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).sound(SoundType.TUFF).strength(3.5f, 6f)
				.lightLevel(state -> state.getValue(LIT) ? 10 : 0));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("block.techmagic.electric_furnace.tooltip").withStyle(ChatFormatting.GRAY));
	}

	@Override
	protected MapCodec<ElectricFurnaceBlock> codec() {
		return CODEC;
	}

	@Override
	protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
		return TechmagicModBlockEntities.ELECTRIC_FURNACE.get();
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ElectricFurnaceBlockEntity(pos, state);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT) || random.nextInt(3) != 0)
			return;
		// Small red "redstone" sparks off the front face while smelting.
		Direction facing = state.getValue(FACING);
		double x = pos.getX() + 0.5 + facing.getStepX() * 0.52 + (random.nextDouble() - 0.5) * 0.5 * Math.abs(facing.getStepZ());
		double y = pos.getY() + 0.3 + random.nextDouble() * 0.4;
		double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.52 + (random.nextDouble() - 0.5) * 0.5 * Math.abs(facing.getStepX());
		level.addParticle(DustParticleOptions.REDSTONE, x, y, z, 0, 0, 0);
	}
}
