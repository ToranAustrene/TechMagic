package com.github.toranaustrene.techmagic.gametest;

import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.JigsawBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.github.toranaustrene.techmagic.Config.ShrineSpawnMode;
import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.block.entity.NaniteGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.init.TechmagicModBlocks;
import com.github.toranaustrene.techmagic.worldgen.ConfiguredSpreadPlacement;
import com.github.toranaustrene.techmagic.worldgen.ShrineSpawnSettings;
import com.github.toranaustrene.techmagic.worldgen.ShrineVillageInjector;

/**
 * Game tests, run with {@code ./gradlew runGameTestServer} (or {@code /test runall} in a dev world).
 * They use the real worldgen templates and registries, so they catch broken shrine files or spawn wiring.
 * The test server uses the default config (VILLAGE mode, rate 0.5).
 */
@GameTestHolder(TechMagic.MODID)
@PrefixGameTestTemplate(false)
public class NaniteShrineGameTests {
	private static final ResourceLocation FREE_TEMPLATE = ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "nanite_shrine");

	@GameTest(template = "nanite_shrine")
	public static void shrineTemplateIsBuiltCorrectly(GameTestHelper helper) {
		AtomicInteger generators = new AtomicInteger();
		AtomicInteger bars = new AtomicInteger();
		AtomicInteger floor = new AtomicInteger();
		// forEveryBlockInStructure gives positions relative to the test; convert for direct level access.
		helper.forEveryBlockInStructure(relativePos -> {
			BlockPos pos = helper.absolutePos(relativePos);
			BlockState state = helper.getLevel().getBlockState(pos);
			if (state.is(TechmagicModBlocks.NANITE_GENERATOR.get())) {
				generators.incrementAndGet();
				if (!(helper.getLevel().getBlockEntity(pos) instanceof NaniteGeneratorBlockEntity generator))
					helper.fail("Shrine generator has no block entity", relativePos);
				else if (generator.isEnabled())
					helper.fail("Shrine generator should start switched off", relativePos);
			} else if (state.is(Blocks.IRON_BARS)) {
				bars.incrementAndGet();
			} else if (state.is(Blocks.STONE_BRICKS)) {
				floor.incrementAndGet();
			}
		});
		if (generators.get() != 1 || bars.get() != 17 || floor.get() != 9)
			helper.fail("Expected 1 generator / 17 iron bars / 9 stone bricks, found " + generators.get() + " / " + bars.get() + " / "
					+ floor.get());
		helper.succeed();
	}

	/**
	 * Places both shrine templates exactly the way world generation's jigsaw pieces do (stored block states are trusted,
	 * no neighbour shape updates) in every rotation, then checks each iron bar's connections.
	 */
	@GameTest(template = "nanite_shrine")
	public static void shrineBarsConnectWhenPlacedLikeWorldgen(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(0, 1, 0));
		for (ResourceLocation templateId : new ResourceLocation[] { FREE_TEMPLATE, ShrineVillageInjector.VILLAGE_SHRINE_TEMPLATE }) {
			StructureTemplate template = level.getStructureManager().get(templateId).orElse(null);
			if (template == null) {
				helper.fail("Missing structure template " + templateId);
				return;
			}
			for (Rotation rotation : Rotation.values()) {
				placeLikeWorldgen(level, template, origin, rotation);
				for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(2, 3, 2))) {
					BlockState state = level.getBlockState(pos);
					if (!state.is(Blocks.IRON_BARS))
						continue;
					// Only judge connections between blocks of the shrine itself, not to whatever is outside it.
					for (Direction direction : Direction.Plane.HORIZONTAL) {
						BlockPos neighbour = pos.relative(direction);
						if (!isInside(neighbour, origin))
							continue;
						BlockState expected = state.updateShape(direction, level.getBlockState(neighbour), level, pos, neighbour);
						if (!expected.equals(state))
							helper.fail(templateId + " rotation " + rotation + ": iron bars stored " + state + " but toward " + direction + " should be "
									+ expected, helper.relativePos(pos));
					}
				}
			}
		}
		helper.succeed();
	}

	/** The village shrine must join streets the same way vanilla village houses do. */
	@GameTest(template = "nanite_shrine")
	public static void villageShrineHasStreetEntrance(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		StructureTemplate template = level.getStructureManager().get(ShrineVillageInjector.VILLAGE_SHRINE_TEMPLATE).orElse(null);
		if (template == null) {
			helper.fail("Missing structure template " + ShrineVillageInjector.VILLAGE_SHRINE_TEMPLATE);
			return;
		}
		BlockPos origin = helper.absolutePos(new BlockPos(0, 1, 0));
		placeLikeWorldgen(level, template, origin, Rotation.NONE);
		BlockPos entrance = origin.offset(1, 0, 0);
		BlockState state = level.getBlockState(entrance);
		if (!state.is(Blocks.JIGSAW) || !(level.getBlockEntity(entrance) instanceof JigsawBlockEntity jigsaw)) {
			helper.fail("Expected the entrance jigsaw at the front of the floor, found " + state, helper.relativePos(entrance));
			return;
		}
		if (JigsawBlock.getFrontFacing(state) != Direction.NORTH)
			helper.fail("Entrance jigsaw should face out of the shrine (north), faces " + JigsawBlock.getFrontFacing(state), helper.relativePos(entrance));
		ResourceLocation buildingEntrance = ResourceLocation.withDefaultNamespace("building_entrance");
		if (!buildingEntrance.equals(jigsaw.getName()) || !buildingEntrance.equals(jigsaw.getTarget()))
			helper.fail("Entrance jigsaw should be named/target minecraft:building_entrance, is " + jigsaw.getName() + " / " + jigsaw.getTarget(),
					helper.relativePos(entrance));
		if (!"minecraft:stone_bricks".equals(jigsaw.getFinalState()))
			helper.fail("Entrance jigsaw should turn into stone bricks, final state is " + jigsaw.getFinalState(), helper.relativePos(entrance));
		helper.succeed();
	}

	/** With the default config (VILLAGE mode), the shrine must have been added to every village's houses pool. */
	@GameTest(template = "nanite_shrine")
	public static void defaultConfigAddsShrineToVillages(GameTestHelper helper) {
		if (ShrineSpawnSettings.mode() != ShrineSpawnMode.VILLAGE) {
			helper.fail("Test server should run with the default VILLAGE spawn mode, has " + ShrineSpawnSettings.mode());
			return;
		}
		var pools = helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
		String shrineId = ShrineVillageInjector.VILLAGE_SHRINE_TEMPLATE.toString();
		for (ResourceLocation poolId : ShrineVillageInjector.VILLAGE_HOUSE_POOLS) {
			StructureTemplatePool pool = pools.get(poolId);
			if (pool == null) {
				helper.fail("Missing village pool " + poolId);
				return;
			}
			long copies = pool.templates.stream().filter(element -> element.toString().contains(shrineId)).count();
			double share = (double) copies / pool.templates.size();
			double target = ShrineSpawnSettings.targetVillageShare(ShrineSpawnSettings.rate());
			// Weights are whole numbers, so allow some rounding.
			if (copies == 0 || Math.abs(share - target) > target * 0.15)
				helper.fail(poolId + ": shrine share " + share + " (" + copies + " of " + pool.templates.size() + "), expected about " + target);
		}
		helper.succeed();
	}

	/** The free-spawning structure set uses the config-driven placement, and its spacing math matches villages. */
	@GameTest(template = "nanite_shrine")
	public static void freeSpawnPlacementIsConfigDriven(GameTestHelper helper) {
		StructureSet set = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(FREE_TEMPLATE);
		if (set == null || !(set.placement() instanceof ConfiguredSpreadPlacement)) {
			helper.fail("techmagic:nanite_shrine structure set should use techmagic:configured_spread, has " + (set == null ? "no set" : set.placement()));
			return;
		}
		check(helper, ShrineSpawnSettings.spacingForRate(1.0) == 34 && ShrineSpawnSettings.separationForSpacing(34) == 8,
				"rate 1 should match villages (34/8)");
		check(helper, ShrineSpawnSettings.spacingForRate(0.5) == 48 && ShrineSpawnSettings.separationForSpacing(48) == 11,
				"rate 0.5 should give spacing 48 / separation 11, got " + ShrineSpawnSettings.spacingForRate(0.5));
		check(helper, ShrineSpawnSettings.spacingForRate(4.0) == 17, "rate 4 should give spacing 17");
		check(helper, !ShrineSpawnSettings.freeSpawningEnabled(), "free spawning must be off in VILLAGE mode");
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition)
			helper.fail(message);
	}

	private static void placeLikeWorldgen(ServerLevel level, StructureTemplate template, BlockPos origin, Rotation rotation) {
		for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(2, 3, 2)))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setRotationPivot(new BlockPos(1, 0, 1)).setKnownShape(true);
		template.placeInWorld(level, origin, origin, settings, level.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	private static boolean isInside(BlockPos pos, BlockPos origin) {
		return pos.getX() >= origin.getX() && pos.getX() <= origin.getX() + 2 && pos.getY() >= origin.getY() && pos.getY() <= origin.getY() + 3
				&& pos.getZ() >= origin.getZ() && pos.getZ() <= origin.getZ() + 2;
	}

	/**
	 * Assembles a few hundred villages of every type (layout only, no blocks placed) and checks that none gets more
	 * than one shrine, and that roughly the configured fraction of villages (0.5 by default) gets one.
	 */
	@GameTest(template = "nanite_shrine", timeoutTicks = 400)
	public static void villagesGetAtMostOneShrine(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
		var generator = level.getChunkSource().getGenerator();
		int villages = 0;
		int withShrine = 0;
		for (String type : new String[] {"plains", "desert", "savanna", "snowy", "taiga"}) {
			Structure village = structures.get(ResourceLocation.withDefaultNamespace("village_" + type));
			if (village == null)
				helper.fail("Missing structure minecraft:village_" + type);
			for (int i = 0; i < 80; i++) {
				StructureStart start = village.generate(level.registryAccess(), generator, generator.getBiomeSource(),
						level.getChunkSource().randomState(), level.getServer().getStructureManager(), 9_000L + i * 7_919L,
						new ChunkPos(i * 40, i * -23), 0, level, biome -> true);
				if (!start.isValid())
					continue;
				int shrines = 0;
				for (StructurePiece piece : start.getPieces()) {
					if (piece instanceof PoolElementStructurePiece poolPiece && ShrineVillageInjector.isVillageShrine(poolPiece.getElement()))
						shrines++;
				}
				if (shrines > 1)
					helper.fail("A " + type + " village got " + shrines + " shrines; it should get at most one");
				villages++;
				if (shrines == 1)
					withShrine++;
			}
		}
		if (villages < 200)
			helper.fail("Only " + villages + " test villages generated");
		double fraction = (double) withShrine / villages;
		TechMagic.LOGGER.info("Village shrine check: {} of {} villages had a shrine ({})", withShrine, villages, fraction);
		double expected = ShrineSpawnSettings.rate();
		if (Math.abs(fraction - expected) > 0.2)
			helper.fail(String.format("%.2f of villages got a shrine; config asks for about %.2f", fraction, expected));
		helper.succeed();
	}
}
