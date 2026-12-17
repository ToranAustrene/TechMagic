package com.github.toranaustrene.techmagic.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.block.SurgicalFrameBlock;
import com.github.toranaustrene.techmagic.block.entity.SurgicalFrameBlockEntity;
import com.github.toranaustrene.techmagic.implant.ImplantContainer;
import com.github.toranaustrene.techmagic.implant.ImplantEffects;
import com.github.toranaustrene.techmagic.implant.ImplantSlot;
import com.github.toranaustrene.techmagic.implant.SurgeryBedStructure;
import com.github.toranaustrene.techmagic.implant.SurgeryManager;
import com.github.toranaustrene.techmagic.init.TechmagicModBlocks;
import com.github.toranaustrene.techmagic.init.TechmagicModItems;
import com.github.toranaustrene.techmagic.world.inventory.SurgeryMenu;

/**
 * Game tests for the Surgery Bed multiblock. The shrine template is cleared above its floor, then a bed is placed
 * facing south (foot at z=0, head at z=1) with frame spots on both long sides:
 *
 * <pre>
 *   x: 0 1 2
 *      # F #   z=0
 *      # H #   z=1
 * </pre>
 */
@GameTestHolder(TechMagic.MODID)
@PrefixGameTestTemplate(false)
public class SurgeryGameTests {
	private static final BlockPos FOOT = new BlockPos(1, 1, 0);
	private static final BlockPos HEAD = new BlockPos(1, 1, 1);
	private static final BlockPos[] FRAMES = { new BlockPos(0, 1, 0), new BlockPos(2, 1, 0), new BlockPos(0, 1, 1), new BlockPos(2, 1, 1) };
	/** The frame the scanner is "used" on. */
	private static final BlockPos CONTROLLER = FRAMES[0];

	private static ServerPlayer freshPlayer(GameTestHelper helper) {
		ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "surgery_test"));
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 2));
		player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		return player;
	}

	private static void clear(GameTestHelper helper) {
		for (int x = 0; x < 3; x++)
			for (int y = 1; y < 3; y++)
				for (int z = 0; z < 3; z++)
					helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
	}

	private static void placeBed(GameTestHelper helper) {
		BlockState bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
		helper.setBlock(FOOT, bed.setValue(BedBlock.PART, BedPart.FOOT));
		helper.setBlock(HEAD, bed.setValue(BedBlock.PART, BedPart.HEAD));
	}

	/** Bed and all four (unformed) frames. */
	private static void build(GameTestHelper helper) {
		clear(helper);
		placeBed(helper);
		for (BlockPos frame : FRAMES)
			helper.setBlock(frame, TechmagicModBlocks.SURGICAL_FRAME.get());
	}

	private static SurgicalFrameBlockEntity buildAndForm(GameTestHelper helper) {
		build(helper);
		return buildAndFormKeepingBlocks(helper);
	}

	/** Forms the already-built bed from {@link #CONTROLLER}. */
	private static SurgicalFrameBlockEntity buildAndFormKeepingBlocks(GameTestHelper helper) {
		SurgeryBedStructure.FormResult result = SurgeryBedStructure.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER));
		helper.assertTrue(result == SurgeryBedStructure.FormResult.FORMED, "Expected the bed to form, got " + result);
		SurgicalFrameBlockEntity controller = helper.getBlockEntity(CONTROLLER);
		helper.assertTrue(controller.isController(), "The scanned frame should be the controller");
		return controller;
	}

	private static boolean formed(GameTestHelper helper, BlockPos pos) {
		BlockState state = helper.getBlockState(pos);
		return state.getBlock() instanceof SurgicalFrameBlock && state.getValue(SurgicalFrameBlock.FORMED);
	}

	private static void install(ServerPlayer player, ImplantSlot slot, Item implant) {
		new ImplantContainer(player).setItem(slot.ordinal(), new ItemStack(implant));
	}

	private static void charge(SurgicalFrameBlockEntity controller) {
		controller.energy().setEnergy(SurgicalFrameBlockEntity.ENERGY_CAPACITY);
	}

	private static IEnergyStorage energyAt(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(pos), Direction.UP);
	}

	private static boolean hasInInventory(ServerPlayer player, Item item) {
		return player.getInventory().contains(new ItemStack(item));
	}

	@GameTest(template = "nanite_shrine")
	public static void formingNeedsBedAndAllFourFrames(GameTestHelper helper) {
		clear(helper);
		placeBed(helper);
		for (int i = 0; i < 3; i++)
			helper.setBlock(FRAMES[i], TechmagicModBlocks.SURGICAL_FRAME.get());
		helper.assertTrue(SurgeryBedStructure.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER)) == SurgeryBedStructure.FormResult.MISSING_FRAMES,
				"Three frames must not be enough");
		helper.assertFalse(formed(helper, CONTROLLER), "Nothing should form with a frame missing");

		helper.setBlock(new BlockPos(0, 1, 2), TechmagicModBlocks.SURGICAL_FRAME.get());
		helper.assertTrue(SurgeryBedStructure.tryForm(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 2))) == SurgeryBedStructure.FormResult.NO_BED,
				"A frame that isn't beside a bed half's long side should report no bed");

		helper.setBlock(FRAMES[3], TechmagicModBlocks.SURGICAL_FRAME.get());
		helper.assertTrue(SurgeryBedStructure.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER)) == SurgeryBedStructure.FormResult.FORMED,
				"Four frames and a bed should form");
		for (BlockPos frame : FRAMES)
			helper.assertTrue(formed(helper, frame), "Every frame should be formed: " + frame);
		helper.assertFalse(formed(helper, new BlockPos(0, 1, 2)), "The stray frame isn't part of it");
		helper.assertTrue(SurgeryBedStructure.tryForm(helper.getLevel(), helper.absolutePos(FRAMES[3])) == SurgeryBedStructure.FormResult.ALREADY_FORMED,
				"Scanning again should say it's already built");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void breakingAFrameDisassemblesAndDropsStagedImplants(GameTestHelper helper) {
		SurgicalFrameBlockEntity controller = buildAndForm(helper);
		controller.setItem(ImplantSlot.HEART.ordinal(), new ItemStack(TechmagicModItems.SYNTHETIC_HEART.get()));
		helper.destroyBlock(FRAMES[3]);
		for (int i = 0; i < 3; i++)
			helper.assertFalse(formed(helper, FRAMES[i]), "Remaining frames should go back to unformed: " + FRAMES[i]);
		helper.assertItemEntityPresent(TechmagicModItems.SYNTHETIC_HEART.get(), CONTROLLER, 2.0);
		helper.assertTrue(controller.isEmpty(), "The staged heart should have been dropped, not kept");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void breakingTheBedDisassembles(GameTestHelper helper) {
		buildAndForm(helper);
		helper.destroyBlock(HEAD);
		for (BlockPos frame : FRAMES)
			helper.assertFalse(formed(helper, frame), "Frames should go back to unformed when the bed is broken: " + frame);
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void operationSwapsStagedAndRemovesMarked(GameTestHelper helper) {
		SurgicalFrameBlockEntity controller = buildAndForm(helper);
		ServerPlayer player = freshPlayer(helper);
		install(player, ImplantSlot.LEFT_LEG, TechmagicModItems.SERVO_LEG.get());
		install(player, ImplantSlot.LEFT_ARM, TechmagicModItems.HYDRAULIC_ARM.get());
		install(player, ImplantSlot.HEART, TechmagicModItems.SYNTHETIC_HEART.get());
		helper.assertFalse(controller.hasWorkFor(player), "Nothing staged or marked yet");

		controller.setItem(ImplantSlot.LEFT_LEG.ordinal(), new ItemStack(TechmagicModItems.SPRING_LEG.get()));
		controller.toggleRemovalMark(ImplantSlot.LEFT_ARM);
		helper.assertTrue(controller.hasWorkFor(player), "A staged implant or removal mark is work");

		int cost = SurgicalFrameBlockEntity.costPerImplant();
		helper.assertTrue(controller.operationCost(player) == 2 * cost, "Two changes cost twice the per-implant FE");
		charge(controller);
		int changed = controller.operateOn(player);
		helper.assertTrue(controller.energy().getEnergyStored() == SurgicalFrameBlockEntity.ENERGY_CAPACITY - 2 * cost,
				"The operation should use " + 2 * cost + " FE, left " + controller.energy().getEnergyStored());
		helper.assertTrue(changed == 2, "Expected 2 changed slots, got " + changed);
		var body = ImplantEffects.implants(player);
		helper.assertTrue(body.get(ImplantSlot.LEFT_LEG).is(TechmagicModItems.SPRING_LEG.get()), "Spring leg should replace the servo leg");
		helper.assertTrue(body.get(ImplantSlot.LEFT_ARM).isEmpty(), "Marked arm should be removed");
		helper.assertTrue(body.get(ImplantSlot.HEART).is(TechmagicModItems.SYNTHETIC_HEART.get()), "Unmarked heart stays");
		helper.assertTrue(hasInInventory(player, TechmagicModItems.SERVO_LEG.get()), "Swapped-out leg goes to the inventory");
		helper.assertTrue(hasInInventory(player, TechmagicModItems.HYDRAULIC_ARM.get()), "Removed arm goes to the inventory");
		helper.assertTrue(controller.isEmpty(), "Staged implants are used up");
		helper.assertFalse(controller.isMarkedForRemoval(ImplantSlot.LEFT_ARM), "Marks are cleared after the operation");
		helper.assertFalse(controller.hasWorkFor(player), "Nothing left to do");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void lyingDownRunsTheOperationThenStandsUp(GameTestHelper helper) {
		SurgicalFrameBlockEntity controller = buildAndForm(helper);
		ServerPlayer player = freshPlayer(helper);
		helper.assertFalse(SurgeryManager.tryStart(player, helper.absolutePos(FOOT)), "Nothing staged: surgery shouldn't start");
		helper.assertFalse(player.isSleeping(), "...and the player shouldn't be put to bed");

		controller.setItem(ImplantSlot.RIGHT_EYE.ordinal(), new ItemStack(TechmagicModItems.NIGHT_VISION_EYE.get()));
		helper.assertFalse(SurgeryManager.tryStart(player, helper.absolutePos(FOOT)), "No FE: surgery shouldn't start");
		helper.assertFalse(player.isSleeping(), "...and the player stays up");
		controller.energy().setEnergy(SurgicalFrameBlockEntity.costPerImplant());
		helper.assertTrue(SurgeryManager.tryStart(player, helper.absolutePos(FOOT)), "Surgery should start from either bed half");
		helper.assertTrue(player.isSleeping(), "The patient should be lying in the bed");
		helper.assertTrue(helper.getBlockState(HEAD).getValue(BedBlock.OCCUPIED), "The bed should be occupied");

		ServerPlayer other = freshPlayer(helper);
		helper.assertFalse(SurgeryManager.tryStart(other, helper.absolutePos(HEAD)), "An occupied bed can't take a second patient");

		for (int i = 0; i < SurgeryManager.SURGERY_TICKS - 1; i++)
			SurgeryManager.tick(player);
		helper.assertTrue(player.isSleeping(), "Still operating one tick before the end");
		helper.assertTrue(ImplantEffects.implants(player).get(ImplantSlot.RIGHT_EYE).isEmpty(), "Not installed until the operation finishes");

		SurgeryManager.tick(player);
		helper.assertTrue(ImplantEffects.implants(player).get(ImplantSlot.RIGHT_EYE).is(TechmagicModItems.NIGHT_VISION_EYE.get()), "Eye installed");
		helper.assertFalse(player.isSleeping(), "The patient should be stood back up");
		helper.assertFalse(SurgeryManager.isInSurgery(player), "Surgery should be over");
		helper.assertFalse(helper.getBlockState(HEAD).getValue(BedBlock.OCCUPIED), "The bed should be free again");
		helper.assertTrue(controller.energy().getEnergyStored() == 0, "Exactly one implant's worth of FE should be used");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void breakingTheBedMidOperationCancelsIt(GameTestHelper helper) {
		SurgicalFrameBlockEntity controller = buildAndForm(helper);
		ServerPlayer player = freshPlayer(helper);
		controller.setItem(ImplantSlot.STOMACH.ordinal(), new ItemStack(TechmagicModItems.BIOREACTOR_STOMACH.get()));
		charge(controller);
		helper.assertTrue(SurgeryManager.tryStart(player, helper.absolutePos(HEAD)), "Surgery should start");
		SurgeryManager.tick(player);
		helper.destroyBlock(FRAMES[1]);
		SurgeryManager.tick(player);
		helper.assertFalse(SurgeryManager.isInSurgery(player), "Surgery should be cancelled");
		helper.assertFalse(player.isSleeping(), "The patient should be stood up");
		helper.assertTrue(ImplantEffects.implants(player).get(ImplantSlot.STOMACH).isEmpty(), "Nothing installed on a cancelled operation");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void surgeryMenuStagesAndMarks(GameTestHelper helper) {
		SurgicalFrameBlockEntity controller = buildAndForm(helper);
		ServerPlayer player = freshPlayer(helper);
		install(player, ImplantSlot.LEFT_ARM, TechmagicModItems.HYDRAULIC_ARM.get());
		SurgeryMenu menu = new SurgeryMenu(1, player.getInventory(), controller, new ImplantContainer(player), controller.data());
		int installedArm = SurgeryMenu.INSTALLED_START + ImplantSlot.LEFT_ARM.ordinal();
		helper.assertTrue(menu.getSlot(installedArm).getItem().is(TechmagicModItems.HYDRAULIC_ARM.get()), "Installed implants are shown");

		// Installed slots are read-only.
		menu.clicked(installedArm, 0, ClickType.PICKUP, player);
		helper.assertTrue(menu.getCarried().isEmpty(), "Installed implants can't be picked up");
		menu.clicked(installedArm, 0, ClickType.QUICK_MOVE, player);
		helper.assertTrue(ImplantEffects.implants(player).get(ImplantSlot.LEFT_ARM).is(TechmagicModItems.HYDRAULIC_ARM.get()), "Or shift-clicked out");

		// The button toggles the removal mark on the controller.
		helper.assertTrue(menu.clickMenuButton(player, ImplantSlot.LEFT_ARM.ordinal()), "Mark button should be accepted");
		helper.assertTrue(controller.isMarkedForRemoval(ImplantSlot.LEFT_ARM), "The arm should be marked");
		helper.assertTrue(menu.isMarkedForRemoval(ImplantSlot.LEFT_ARM), "The menu should see the mark");
		menu.clickMenuButton(player, ImplantSlot.LEFT_ARM.ordinal());
		helper.assertFalse(controller.isMarkedForRemoval(ImplantSlot.LEFT_ARM), "Clicking again unmarks it");

		// Staged slots only take the matching body part.
		menu.setCarried(new ItemStack(TechmagicModItems.SERVO_LEG.get()));
		menu.clicked(SurgeryMenu.STAGED_START + ImplantSlot.HEART.ordinal(), 0, ClickType.PICKUP, player);
		helper.assertTrue(controller.getItem(ImplantSlot.HEART.ordinal()).isEmpty(), "A leg must not stage in the heart slot");
		menu.clicked(SurgeryMenu.STAGED_START + ImplantSlot.RIGHT_LEG.ordinal(), 0, ClickType.PICKUP, player);
		helper.assertTrue(controller.getItem(ImplantSlot.RIGHT_LEG.ordinal()).is(TechmagicModItems.SERVO_LEG.get()), "The leg stages in a leg slot");
		helper.assertTrue(ImplantEffects.implants(player).get(ImplantSlot.RIGHT_LEG).isEmpty(), "Staging doesn't install anything");
		helper.assertTrue(menu.stillValid(player), "The menu stays valid while the bed is formed");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void plainScannerClickBuildsIt(GameTestHelper helper) {
		build(helper);
		ServerPlayer player = freshPlayer(helper);
		ItemStack scanner = new ItemStack(TechmagicModItems.MEDICAL_SCANNER.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, scanner);
		BlockPos pos = helper.absolutePos(FRAMES[2]);
		BlockState state = helper.getBlockState(FRAMES[2]);
		var result = state.useItemOn(scanner, helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		helper.assertTrue(result.consumesAction(), "The frame should handle a scanner click itself, got " + result);
		for (BlockPos frame : FRAMES)
			helper.assertTrue(formed(helper, frame), "Every frame should be formed: " + frame);
		SurgicalFrameBlockEntity clicked = helper.getBlockEntity(FRAMES[2]);
		helper.assertTrue(clicked.isController(), "The clicked frame becomes the controller");

		// Once formed, a scanner click falls through to opening the menu.
		var again = helper.getBlockState(FRAMES[2]).useItemOn(scanner, helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		helper.assertTrue(again == net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION, "Formed frames pass to the menu, got " + again);
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void anyFrameFeedsTheControllerOnlyWhenFormed(GameTestHelper helper) {
		build(helper);
		IEnergyStorage loose = energyAt(helper, FRAMES[3]);
		helper.assertTrue(loose != null, "Frames should expose an energy capability");
		helper.assertTrue(loose.receiveEnergy(1000, false) == 0, "An unformed frame takes no FE");

		SurgicalFrameBlockEntity controller = buildAndFormKeepingBlocks(helper);
		helper.assertTrue(loose.receiveEnergy(5000, false) == SurgicalFrameBlockEntity.MAX_RECEIVE, "A formed frame takes FE at the bed's input rate");
		helper.assertTrue(controller.energy().getEnergyStored() == SurgicalFrameBlockEntity.MAX_RECEIVE, "FE into any frame lands in the controller");
		helper.assertTrue(energyAt(helper, FRAMES[1]).getEnergyStored() == SurgicalFrameBlockEntity.MAX_RECEIVE, "Every frame reports the shared buffer");
		helper.assertTrue(loose.extractEnergy(1000, false) == 0, "The bed doesn't give FE back out");

		// Breaking a non-controller frame keeps the FE in the controller; re-forming from another frame pools it there.
		helper.destroyBlock(FRAMES[3]);
		helper.setBlock(FRAMES[3], TechmagicModBlocks.SURGICAL_FRAME.get());
		helper.assertTrue(SurgeryBedStructure.tryForm(helper.getLevel(), helper.absolutePos(FRAMES[1])) == SurgeryBedStructure.FormResult.FORMED,
				"Should re-form");
		SurgicalFrameBlockEntity newController = helper.getBlockEntity(FRAMES[1]);
		helper.assertTrue(newController.energy().getEnergyStored() == SurgicalFrameBlockEntity.MAX_RECEIVE,
				"The old controller's FE should move to the new one, got " + newController.energy().getEnergyStored());
		helper.assertTrue(controller.energy().getEnergyStored() == 0, "...leaving none behind");
		helper.succeed();
	}

	/**
	 * Regression: forming used to switch frames on one by one, and a neighbour notified before the controller was set
	 * up would undo itself, leaving one side unbuilt. Which frame was clicked decided whether it happened.
	 */
	@GameTest(template = "nanite_shrine")
	public static void formsFullyFromEveryFrame(GameTestHelper helper) {
		for (BlockPos clicked : FRAMES) {
			build(helper);
			SurgeryBedStructure.FormResult result = SurgeryBedStructure.tryForm(helper.getLevel(), helper.absolutePos(clicked));
			helper.assertTrue(result == SurgeryBedStructure.FormResult.FORMED, "Forming from " + clicked + " gave " + result);
			for (BlockPos frame : FRAMES) {
				helper.assertTrue(formed(helper, frame), "Forming from " + clicked + " left " + frame + " unbuilt");
				SurgicalFrameBlockEntity be = helper.getBlockEntity(frame);
				helper.assertTrue(be.controller() != null && be.controller().getBlockPos().equals(helper.absolutePos(clicked)),
						"Forming from " + clicked + ": " + frame + " should point at the clicked frame");
			}
			helper.destroyBlock(clicked);
			for (BlockPos frame : FRAMES)
				if (!frame.equals(clicked)) {
					helper.assertFalse(formed(helper, frame), "Breaking " + clicked + " should unbuild " + frame);
					SurgicalFrameBlockEntity be = helper.getBlockEntity(frame);
					helper.assertTrue(be.controller() == null, "Unbuilt frames shouldn't feed a controller");
				}
		}
		helper.succeed();
	}

	/** An unbuilt frame that still remembers an old controller must not take FE for it. */
	@GameTest(template = "nanite_shrine")
	public static void unbuiltFrameNeverTakesEnergy(GameTestHelper helper) {
		SurgicalFrameBlockEntity controller = buildAndForm(helper);
		helper.setBlock(FRAMES[3], helper.getBlockState(FRAMES[3]).setValue(SurgicalFrameBlock.FORMED, false));
		helper.assertTrue(energyAt(helper, FRAMES[3]).receiveEnergy(1000, false) == 0, "An unbuilt frame must not accept FE");
		helper.assertTrue(controller.energy().getEnergyStored() == 0, "...nor pass it to the controller");
		helper.succeed();
	}
}
