package com.github.toranaustrene.techmagic.gametest;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.block.MachineBlock;
import com.github.toranaustrene.techmagic.block.entity.CombustionGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.ElectricFurnaceBlockEntity;
import com.github.toranaustrene.techmagic.init.TechmagicModBlocks;
import com.github.toranaustrene.techmagic.world.inventory.CombustionGeneratorMenu;
import com.github.toranaustrene.techmagic.world.inventory.ElectricFurnaceMenu;

/**
 * Game tests for the starter FE machines. They reuse the 3x3x3 shrine template as a test area and overwrite blocks
 * in its iron-bar layer; none of the chosen positions touch the shrine's Nanite Generator unless noted.
 */
@GameTestHolder(TechMagic.MODID)
@PrefixGameTestTemplate(false)
public class MachineGameTests {
	private static final BlockPos CORNER_A = new BlockPos(0, 1, 0);
	private static final BlockPos CORNER_A_NEIGHBOUR = new BlockPos(0, 1, 1);
	private static final BlockPos CORNER_B = new BlockPos(2, 1, 0);

	@GameTest(template = "nanite_shrine")
	public static void combustionGeneratorBurnsFuel(GameTestHelper helper) {
		helper.setBlock(CORNER_A, TechmagicModBlocks.COMBUSTION_GENERATOR.get());
		CombustionGeneratorBlockEntity generator = helper.getBlockEntity(CORNER_A);
		generator.setItem(CombustionGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(generator.getItem(CombustionGeneratorBlockEntity.FUEL_SLOT).isEmpty(), "Coal should have been consumed");
			helper.assertTrue(generator.getEnergyStorage().getEnergyStored() >= 15 * CombustionGeneratorBlockEntity.FE_PER_TICK,
					"Expected energy after 20 ticks, got " + generator.getEnergyStorage().getEnergyStored());
			helper.assertBlockProperty(CORNER_A, MachineBlock.LIT, true);
			helper.succeed();
		});
	}

	@GameTest(template = "nanite_shrine")
	public static void combustionGeneratorIgnoresNonFuel(GameTestHelper helper) {
		helper.setBlock(CORNER_A, TechmagicModBlocks.COMBUSTION_GENERATOR.get());
		CombustionGeneratorBlockEntity generator = helper.getBlockEntity(CORNER_A);
		helper.assertFalse(generator.canPlaceItem(CombustionGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.DIRT)), "Dirt is not fuel");
		helper.assertTrue(generator.canPlaceItem(CombustionGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL)), "Coal is fuel");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine", timeoutTicks = 400)
	public static void generatorPowersElectricFurnace(GameTestHelper helper) {
		helper.setBlock(CORNER_A, TechmagicModBlocks.COMBUSTION_GENERATOR.get());
		helper.setBlock(CORNER_A_NEIGHBOUR, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		CombustionGeneratorBlockEntity generator = helper.getBlockEntity(CORNER_A);
		ElectricFurnaceBlockEntity furnace = helper.getBlockEntity(CORNER_A_NEIGHBOUR);
		generator.setItem(CombustionGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
		furnace.setItem(ElectricFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.RAW_IRON, 2));
		helper.succeedWhen(() -> {
			ItemStack output = furnace.getItem(ElectricFurnaceBlockEntity.OUTPUT_SLOT);
			helper.assertTrue(output.is(Items.IRON_INGOT) && output.getCount() == 2, "Waiting for 2 iron ingots, have " + output);
			helper.assertTrue(furnace.getItem(ElectricFurnaceBlockEntity.INPUT_SLOT).isEmpty(), "Input should be used up");
		});
	}

	@GameTest(template = "nanite_shrine", timeoutTicks = 200)
	public static void electricFurnaceNeedsPower(GameTestHelper helper) {
		helper.setBlock(CORNER_B, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		ElectricFurnaceBlockEntity furnace = helper.getBlockEntity(CORNER_B);
		furnace.setItem(ElectricFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.RAW_IRON));
		helper.runAfterDelay(120, () -> {
			helper.assertTrue(furnace.getItem(ElectricFurnaceBlockEntity.OUTPUT_SLOT).isEmpty(), "Unpowered furnace should not smelt");
			helper.assertBlockProperty(CORNER_B, MachineBlock.LIT, false);
			helper.succeed();
		});
	}

	/**
	 * Builds the server-side menu exactly as {@code openMenu} does when a player right-clicks the machine, and fails the
	 * test if the server already considers it invalid (the server ignores every click on an invalid menu).
	 */
	private static <M extends AbstractContainerMenu> M openAsPlayer(GameTestHelper helper, BlockPos relativePos, ServerPlayer player, Class<M> menuClass) {
		BlockPos abs = helper.absolutePos(relativePos);
		player.moveTo(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 2.5);
		if (!(helper.getLevel().getBlockEntity(abs) instanceof MenuProvider provider))
			throw new GameTestAssertException("No menu provider at " + relativePos);
		AbstractContainerMenu menu = provider.createMenu(1, player.getInventory(), player);
		if (!menuClass.isInstance(menu))
			helper.fail("Expected " + menuClass.getSimpleName() + ", got " + menu, relativePos);
		helper.assertTrue(menu.stillValid(player), "Server considers the freshly opened menu invalid, so it will ignore clicks");
		return menuClass.cast(menu);
	}

	/** Puts a stack into a menu slot by "clicking" it with the stack on the cursor, as the server handles a real click. */
	private static void clickIn(AbstractContainerMenu menu, ServerPlayer player, int slot, ItemStack stack) {
		menu.setCarried(stack);
		menu.clicked(slot, 0, ClickType.PICKUP, player);
	}

	@GameTest(template = "nanite_shrine")
	public static void electricFurnaceAcceptsOreThroughGui(GameTestHelper helper) {
		helper.setBlock(CORNER_B, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
		ElectricFurnaceMenu menu = openAsPlayer(helper, CORNER_B, player, ElectricFurnaceMenu.class);
		clickIn(menu, player, ElectricFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.COPPER_ORE, 4));
		ElectricFurnaceBlockEntity furnace = helper.getBlockEntity(CORNER_B);
		ItemStack input = furnace.getItem(ElectricFurnaceBlockEntity.INPUT_SLOT);
		helper.assertTrue(input.is(Items.COPPER_ORE) && input.getCount() == 4, "Copper ore should be in the furnace input, found " + input);
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void combustionGeneratorRunsOnCoalFromGui(GameTestHelper helper) {
		helper.setBlock(CORNER_A, TechmagicModBlocks.COMBUSTION_GENERATOR.get());
		ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
		CombustionGeneratorMenu menu = openAsPlayer(helper, CORNER_A, player, CombustionGeneratorMenu.class);
		clickIn(menu, player, CombustionGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 2));
		CombustionGeneratorBlockEntity generator = helper.getBlockEntity(CORNER_A);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(generator.getEnergyStorage().getEnergyStored() > 0, "Generator should be making energy from GUI-inserted coal");
			helper.assertTrue(menu.getEnergy() > 0, "Menu should report the generator's energy");
			helper.succeed();
		});
	}

	@GameTest(template = "nanite_shrine")
	public static void electricFurnaceRefusesUnsmeltableItems(GameTestHelper helper) {
		helper.setBlock(CORNER_B, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		ElectricFurnaceBlockEntity furnace = helper.getBlockEntity(CORNER_B);
		// Hoppers and pipes go through canPlaceItem.
		helper.assertFalse(furnace.canPlaceItem(ElectricFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.CHARCOAL)), "Charcoal can't be smelted");
		helper.assertTrue(furnace.canPlaceItem(ElectricFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.COPPER_ORE)), "Copper ore can be smelted");
		// Players go through the menu slot: the charcoal should stay on the cursor.
		ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
		ElectricFurnaceMenu menu = openAsPlayer(helper, CORNER_B, player, ElectricFurnaceMenu.class);
		clickIn(menu, player, ElectricFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.CHARCOAL, 64));
		helper.assertTrue(furnace.getItem(ElectricFurnaceBlockEntity.INPUT_SLOT).isEmpty(), "Charcoal should be refused by the input slot");
		helper.assertTrue(menu.getCarried().is(Items.CHARCOAL) && menu.getCarried().getCount() == 64, "Charcoal should stay on the cursor");
		helper.succeed();
	}

	// Generator in the middle of the shrine's front row, with furnaces placed west, east and behind it (replacing the
	// shrine's Nanite Generator), giving three connected sides.
	private static final BlockPos SPLIT_GENERATOR = new BlockPos(1, 1, 0);
	private static final BlockPos SPLIT_FURNACE_WEST = new BlockPos(0, 1, 0);
	private static final BlockPos SPLIT_FURNACE_EAST = new BlockPos(2, 1, 0);
	private static final BlockPos SPLIT_FURNACE_BEHIND = new BlockPos(1, 1, 1);
	private static final int SPLIT_START_ENERGY = 10_000;

	private static CombustionGeneratorBlockEntity setUpSplit(GameTestHelper helper) {
		helper.setBlock(SPLIT_FURNACE_WEST, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		helper.setBlock(SPLIT_FURNACE_EAST, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		helper.setBlock(SPLIT_FURNACE_BEHIND, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		helper.setBlock(SPLIT_GENERATOR, TechmagicModBlocks.COMBUSTION_GENERATOR.get());
		CombustionGeneratorBlockEntity generator = helper.getBlockEntity(SPLIT_GENERATOR);
		generator.getEnergyStorage().generate(SPLIT_START_ENERGY);
		return generator;
	}

	private static int energyAt(GameTestHelper helper, BlockPos pos) {
		ElectricFurnaceBlockEntity furnace = helper.getBlockEntity(pos);
		return furnace.getEnergyStorage().getEnergyStored();
	}

	@GameTest(template = "nanite_shrine")
	public static void combustionGeneratorSplitsOutputEvenly(GameTestHelper helper) {
		CombustionGeneratorBlockEntity generator = setUpSplit(helper);
		helper.runAfterDelay(10, () -> {
			int west = energyAt(helper, SPLIT_FURNACE_WEST);
			int east = energyAt(helper, SPLIT_FURNACE_EAST);
			int behind = energyAt(helper, SPLIT_FURNACE_BEHIND);
			int sent = SPLIT_START_ENERGY - generator.getEnergyStorage().getEnergyStored();
			String summary = "west " + west + ", east " + east + ", behind " + behind + ", sent " + sent;
			helper.assertTrue(west + east + behind == sent, "Energy should only go to the three neighbours: " + summary);
			helper.assertTrue(sent > 0 && sent % CombustionGeneratorBlockEntity.MAX_OUTPUT == 0, "Should send the full output every tick: " + summary);
			int spread = Math.max(west, Math.max(east, behind)) - Math.min(west, Math.min(east, behind));
			helper.assertTrue(spread <= 1, "Output should be split evenly between all three sides: " + summary);
			helper.succeed();
		});
	}

	@GameTest(template = "nanite_shrine")
	public static void combustionGeneratorSkipsFullNeighbour(GameTestHelper helper) {
		CombustionGeneratorBlockEntity generator = setUpSplit(helper);
		ElectricFurnaceBlockEntity full = helper.getBlockEntity(SPLIT_FURNACE_WEST);
		full.getEnergyStorage().generate(ElectricFurnaceBlockEntity.CAPACITY);
		helper.runAfterDelay(10, () -> {
			int east = energyAt(helper, SPLIT_FURNACE_EAST);
			int behind = energyAt(helper, SPLIT_FURNACE_BEHIND);
			int sent = SPLIT_START_ENERGY - generator.getEnergyStorage().getEnergyStored();
			String summary = "east " + east + ", behind " + behind + ", sent " + sent;
			helper.assertTrue(energyAt(helper, SPLIT_FURNACE_WEST) == ElectricFurnaceBlockEntity.CAPACITY, "Full furnace should stay full");
			helper.assertTrue(east + behind == sent && sent % CombustionGeneratorBlockEntity.MAX_OUTPUT == 0,
					"The full furnace's share should go to the other two: " + summary);
			helper.assertTrue(east == behind && east > 0, "The remaining two sides should share evenly: " + summary);
			helper.succeed();
		});
	}

	/**
	 * Feeds the furnace half the energy it needs per tick, so it only works every other tick. It should stay lit the whole
	 * time instead of strobing, then go dark once the power stops.
	 */
	@GameTest(template = "nanite_shrine", timeoutTicks = 200)
	public static void electricFurnaceDoesNotStrobeOnLowPower(GameTestHelper helper) {
		helper.setBlock(CORNER_B, TechmagicModBlocks.ELECTRIC_FURNACE.get());
		ElectricFurnaceBlockEntity furnace = helper.getBlockEntity(CORNER_B);
		furnace.setItem(ElectricFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.RAW_IRON, 16));
		AtomicInteger tick = new AtomicInteger();
		AtomicInteger flips = new AtomicInteger();
		AtomicBoolean wasLit = new AtomicBoolean(false);
		helper.onEachTick(() -> {
			if (tick.incrementAndGet() <= 60)
				furnace.getEnergyStorage().receiveEnergy(ElectricFurnaceBlockEntity.FE_PER_TICK / 2, false);
			boolean lit = helper.getBlockState(CORNER_B).getValue(MachineBlock.LIT);
			if (lit != wasLit.getAndSet(lit))
				flips.incrementAndGet();
		});
		helper.runAtTickTime(60, () -> {
			helper.assertBlockProperty(CORNER_B, MachineBlock.LIT, true);
			helper.assertTrue(flips.get() == 1, "Furnace should light once and stay lit on low power, but LIT flipped " + flips.get() + " times");
		});
		helper.runAtTickTime(60 + ElectricFurnaceBlockEntity.LIT_GRACE_TICKS + 20, () -> {
			helper.assertBlockProperty(CORNER_B, MachineBlock.LIT, false);
			helper.assertTrue(flips.get() == 2, "Furnace should go dark once after the power stops, but LIT flipped " + flips.get() + " times");
			helper.succeed();
		});
	}
}
