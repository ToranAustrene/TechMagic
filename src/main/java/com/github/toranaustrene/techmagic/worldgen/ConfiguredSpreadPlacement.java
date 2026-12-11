package com.github.toranaustrene.techmagic.worldgen;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import com.github.toranaustrene.techmagic.init.TechmagicModStructurePlacements;

/**
 * Random-spread placement whose spacing comes from the TechMagic config (via {@link ShrineSpawnSettings}) instead of
 * the JSON, and which only places anything in FREE spawn mode. It extends vanilla's random spread so that
 * {@code /locate} keeps working (vanilla's locate only understands random spread and concentric rings).
 * <p>
 * JSON: {@code {"type": "techmagic:configured_spread", "salt": 123}} (plus the usual optional placement fields).
 */
public class ConfiguredSpreadPlacement extends RandomSpreadStructurePlacement {
	public static final MapCodec<ConfiguredSpreadPlacement> CODEC = RecordCodecBuilder.mapCodec(
			instance -> placementCodec(instance).apply(instance, ConfiguredSpreadPlacement::new));

	public ConfiguredSpreadPlacement(Vec3i locateOffset, FrequencyReductionMethod frequencyReductionMethod, float frequency, int salt,
			Optional<ExclusionZone> exclusionZone) {
		// The spacing/separation passed up here are unused placeholders; the overrides below read the live settings.
		super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone, ShrineSpawnSettings.VILLAGE_SPACING,
				ShrineSpawnSettings.VILLAGE_SEPARATION, RandomSpreadType.LINEAR);
	}

	@Override
	public int spacing() {
		return ShrineSpawnSettings.freeSpacing();
	}

	@Override
	public int separation() {
		return ShrineSpawnSettings.freeSeparation();
	}

	/** Same algorithm as vanilla, but using the configured spacing and separation. */
	@Override
	public ChunkPos getPotentialStructureChunk(long seed, int regionX, int regionZ) {
		int spacing = spacing();
		int separation = separation();
		int cellX = Math.floorDiv(regionX, spacing);
		int cellZ = Math.floorDiv(regionZ, spacing);
		WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
		random.setLargeFeatureWithSalt(seed, cellX, cellZ, this.salt());
		int range = spacing - separation;
		int offsetX = spreadType().evaluate(random, range);
		int offsetZ = spreadType().evaluate(random, range);
		return new ChunkPos(cellX * spacing + offsetX, cellZ * spacing + offsetZ);
	}

	@Override
	protected boolean isPlacementChunk(ChunkGeneratorStructureState structureState, int x, int z) {
		return ShrineSpawnSettings.freeSpawningEnabled() && super.isPlacementChunk(structureState, x, z);
	}

	@Override
	public StructurePlacementType<?> type() {
		return TechmagicModStructurePlacements.CONFIGURED_SPREAD.get();
	}
}
