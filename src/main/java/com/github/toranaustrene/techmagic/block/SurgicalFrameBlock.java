package com.github.toranaustrene.techmagic.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

import com.github.toranaustrene.techmagic.block.entity.SurgicalFrameBlockEntity;
import com.github.toranaustrene.techmagic.implant.ImplantContainer;
import com.github.toranaustrene.techmagic.implant.SurgeryBedStructure;
import com.github.toranaustrene.techmagic.item.MedicalScannerItem;
import com.github.toranaustrene.techmagic.world.inventory.SurgeryMenu;

import java.util.List;

/**
 * Four of these beside a bed (two along each long side) make a Surgery Bed once a Medical Scanner is used on one.
 * Right-clicking a formed frame opens the operation menu.
 */
public class SurgicalFrameBlock extends BaseEntityBlock {
	public static final MapCodec<SurgicalFrameBlock> CODEC = simpleCodec(SurgicalFrameBlock::new);
	public static final BooleanProperty FORMED = BooleanProperty.create("formed");

	public SurgicalFrameBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FORMED, false));
	}

	public SurgicalFrameBlock() {
		this(Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).sound(SoundType.TUFF).strength(3.5f, 6f)
				.lightLevel(state -> state.getValue(FORMED) ? 7 : 0));
	}

	@Override
	protected MapCodec<SurgicalFrameBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FORMED);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new SurgicalFrameBlockEntity(pos, state);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("block.techmagic.surgical_frame.tooltip").withStyle(ChatFormatting.GRAY));
	}

	/** A plain click with a Medical Scanner on an unformed frame builds the Surgery Bed. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (state.getValue(FORMED) || !(stack.getItem() instanceof MedicalScannerItem))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!level.isClientSide())
			SurgeryBedStructure.formAndReport(level, pos, player);
		return ItemInteractionResult.sidedSuccess(level.isClientSide());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!state.getValue(FORMED)) {
			if (!level.isClientSide())
				player.displayClientMessage(Component.translatable("message.techmagic.surgery.not_formed"), true);
			return InteractionResult.sidedSuccess(level.isClientSide());
		}
		if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof SurgicalFrameBlockEntity frame) {
			SurgicalFrameBlockEntity controller = frame.controller();
			if (controller != null)
				serverPlayer.openMenu(new SimpleMenuProvider(
						(id, inventory, p) -> new SurgeryMenu(id, inventory, controller, new ImplantContainer(p), controller.data()),
						Component.translatable("gui.techmagic.surgery_bed")));
		}
		return InteractionResult.sidedSuccess(level.isClientSide());
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		// The bed is next to every frame, so breaking it (or another frame) lands here.
		if (!level.isClientSide() && state.getValue(FORMED) && level.getBlockEntity(pos) instanceof SurgicalFrameBlockEntity frame) {
			SurgicalFrameBlockEntity controller = frame.controller();
			if (controller == null || controller.layout() == null || !SurgeryBedStructure.hasAllBlocks(level, controller.layout())) {
				if (controller != null)
					SurgeryBedStructure.disassemble(level, controller);
				else {
					frame.unlink();
					level.setBlock(pos, state.setValue(FORMED, false), 3);
				}
			}
		}
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof SurgicalFrameBlockEntity frame) {
			SurgicalFrameBlockEntity controller = frame.controller();
			if (controller != null)
				SurgeryBedStructure.disassemble(level, controller);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}
}
