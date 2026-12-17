package com.github.toranaustrene.techmagic.implant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import com.github.toranaustrene.techmagic.block.SurgicalFrameBlock;
import com.github.toranaustrene.techmagic.block.entity.SurgicalFrameBlockEntity;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

/**
 * The Surgery Bed multiblock: any bed with a Surgical Frame beside each bed half on both long sides (four frames).
 * Using a Medical Scanner on one of the frames forms it; that frame becomes the controller that holds the staged
 * implants. Breaking a frame or the bed takes it apart again.
 *
 * <pre>
 *   # H #     H = bed head, F = bed foot, # = Surgical Frame
 *   # F #
 * </pre>
 */
public final class SurgeryBedStructure {
	private SurgeryBedStructure() {
	}

	/** Where a particular bed's halves and frames are. */
	public record Layout(BlockPos head, BlockPos foot, Direction facing) {
		public List<BlockPos> framePositions() {
			Direction side = facing.getClockWise();
			return List.of(head.relative(side), head.relative(side.getOpposite()), foot.relative(side), foot.relative(side.getOpposite()));
		}
	}

	/** The layout for the bed at {@code pos} (either half), if both halves are there. */
	public static Optional<Layout> fromBed(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof BedBlock))
			return Optional.empty();
		Direction facing = state.getValue(BedBlock.FACING);
		BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(facing);
		BlockPos foot = head.relative(facing.getOpposite());
		BlockState headState = level.getBlockState(head);
		BlockState footState = level.getBlockState(foot);
		if (!(headState.getBlock() instanceof BedBlock) || headState.getValue(BedBlock.PART) != BedPart.HEAD
				|| !(footState.getBlock() instanceof BedBlock) || footState.getValue(BedBlock.PART) != BedPart.FOOT)
			return Optional.empty();
		return Optional.of(new Layout(head, foot, facing));
	}

	/** The layout of a bed this frame sits beside, checking each neighbouring bed. */
	public static Optional<Layout> findAroundFrame(Level level, BlockPos framePos) {
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			Optional<Layout> layout = fromBed(level, framePos.relative(dir));
			if (layout.isPresent() && layout.get().framePositions().contains(framePos))
				return layout;
		}
		return Optional.empty();
	}

	/** True if the bed is still there and all four frame positions hold Surgical Frames (formed or not). */
	public static boolean hasAllBlocks(Level level, Layout layout) {
		if (fromBed(level, layout.head()).filter(layout::equals).isEmpty())
			return false;
		for (BlockPos pos : layout.framePositions())
			if (!(level.getBlockState(pos).getBlock() instanceof SurgicalFrameBlock))
				return false;
		return true;
	}

	/** True if every frame around the bed is formed. Only uses block states, so it works on the client too. */
	public static boolean isFormed(Level level, Layout layout) {
		if (!hasAllBlocks(level, layout))
			return false;
		for (BlockPos pos : layout.framePositions())
			if (!level.getBlockState(pos).getValue(SurgicalFrameBlock.FORMED))
				return false;
		return true;
	}

	/** Result of trying to form the multiblock from a frame. */
	public enum FormResult {
		FORMED,
		ALREADY_FORMED,
		NO_BED,
		MISSING_FRAMES
	}

	/** Forms the Surgery Bed around the bed next to {@code framePos}, making that frame the controller. */
	public static FormResult tryForm(Level level, BlockPos framePos) {
		Optional<Layout> found = findAroundFrame(level, framePos);
		if (found.isEmpty())
			return FormResult.NO_BED;
		Layout layout = found.get();
		if (!hasAllBlocks(level, layout))
			return FormResult.MISSING_FRAMES;
		if (isFormed(level, layout))
			return FormResult.ALREADY_FORMED;
		// Link every frame before any of them turns FORMED: each state change notifies the neighbouring frame, which
		// checks its controller and takes the structure apart if it can't find one yet.
		for (BlockPos pos : layout.framePositions())
			if (level.getBlockEntity(pos) instanceof SurgicalFrameBlockEntity frame)
				frame.link(framePos, pos.equals(framePos) ? layout : null);
		for (BlockPos pos : layout.framePositions())
			level.setBlock(pos, level.getBlockState(pos).setValue(SurgicalFrameBlock.FORMED, true), 3);
		// Pool any FE left in the frames (from an earlier bed) into the new controller.
		if (level.getBlockEntity(framePos) instanceof SurgicalFrameBlockEntity controller)
			for (BlockPos pos : layout.framePositions())
				if (level.getBlockEntity(pos) instanceof SurgicalFrameBlockEntity frame)
					frame.giveEnergyTo(controller);
		return FormResult.FORMED;
	}

	/** {@link #tryForm} plus a message to the player saying how it went (what a Medical Scanner does on a frame). */
	public static FormResult formAndReport(Level level, BlockPos framePos, @Nullable Player player) {
		FormResult result = tryForm(level, framePos);
		if (player != null)
			player.displayClientMessage(Component.translatable("message.techmagic.surgery." + result.name().toLowerCase(java.util.Locale.ROOT)), true);
		return result;
	}

	/** The controller frame of a formed Surgery Bed (server side: it reads block entity data). */
	@Nullable
	public static SurgicalFrameBlockEntity controllerFor(Level level, Layout layout) {
		for (BlockPos pos : layout.framePositions())
			if (level.getBlockEntity(pos) instanceof SurgicalFrameBlockEntity frame) {
				SurgicalFrameBlockEntity controller = frame.controller();
				if (controller != null)
					return controller;
			}
		return null;
	}

	/**
	 * Takes the Surgery Bed apart: every frame goes back to unformed and the controller drops its staged implants.
	 * Called when a frame or the bed is broken.
	 */
	public static void disassemble(Level level, SurgicalFrameBlockEntity controller) {
		Layout layout = controller.layout();
		Containers.dropContents(level, controller.getBlockPos(), controller);
		if (layout == null)
			return;
		for (BlockPos pos : layout.framePositions()) {
			BlockState state = level.getBlockState(pos);
			if (level.getBlockEntity(pos) instanceof SurgicalFrameBlockEntity frame)
				frame.unlink();
			if (state.getBlock() instanceof SurgicalFrameBlock && state.getValue(SurgicalFrameBlock.FORMED))
				level.setBlock(pos, state.setValue(SurgicalFrameBlock.FORMED, false), 3);
		}
	}
}
