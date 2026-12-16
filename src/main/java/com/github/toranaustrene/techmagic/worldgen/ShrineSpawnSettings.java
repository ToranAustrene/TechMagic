package com.github.toranaustrene.techmagic.worldgen;

import com.github.toranaustrene.techmagic.Config;
import com.github.toranaustrene.techmagic.Config.ShrineSpawnMode;

/**
 * The shrine spawn settings in effect for the running world. They're copied from the config once, when the server
 * starts, so changing the config mid-game can't shift the placement grid under already-generated chunks.
 */
public final class ShrineSpawnSettings {
	/** Vanilla village structure set spacing and separation (in chunks), the reference for "relative to villages". */
	public static final int VILLAGE_SPACING = 34;
	public static final int VILLAGE_SEPARATION = 8;
	/**
	 * Calibrated by experiment (400 test villages): a village's street slots try the houses pool about this many times
	 * in total, so a shrine share s gives a 1 - e^(-s * N) chance of the village getting its (single) shrine.
	 * Approximate; shrine weights are whole numbers, so the real rate is rounded a little.
	 */
	public static final double EFFECTIVE_HOUSE_PICKS_PER_VILLAGE = 105;
	/** The shrine gets at least this much weight, so the rate isn't rounded too coarsely. */
	private static final int MIN_SHRINE_WEIGHT = 4;
	/** Upper bound on how much the existing village weights are multiplied (keeps the pools small). */
	private static final int MAX_POOL_SCALE = 20;

	/**
	 * How to add the shrine to a village houses pool: multiply every existing weight by {@code poolScale} (which keeps
	 * vanilla's proportions identical) and add the shrine with {@code shrineWeight}.
	 */
	public record VillageWeights(int poolScale, int shrineWeight) {
	}

	private static volatile ShrineSpawnMode mode = ShrineSpawnMode.VILLAGE;
	private static volatile double rate = 0.5;

	private ShrineSpawnSettings() {
	}

	/** Copies the current config values. Called when a server starts, before any chunks generate. */
	public static void captureFromConfig() {
		mode = Config.SHRINE_SPAWN_MODE.get();
		rate = Config.SHRINE_SPAWN_RATE.get();
	}

	public static ShrineSpawnMode mode() {
		return mode;
	}

	public static double rate() {
		return rate;
	}

	/** True if shrines should generate on their own (FREE mode with a rate above 0). */
	public static boolean freeSpawningEnabled() {
		return mode == ShrineSpawnMode.FREE && rate > 0;
	}

	/** Free-mode grid spacing in chunks: villages' 34 scaled so the shrine density is {@code rate} times the village density. */
	public static int freeSpacing() {
		return spacingForRate(rate);
	}

	public static int freeSeparation() {
		return separationForSpacing(freeSpacing());
	}

	public static int spacingForRate(double rate) {
		if (rate <= 0)
			return 4096;
		return (int) Math.max(2, Math.min(4096, Math.round(VILLAGE_SPACING / Math.sqrt(rate))));
	}

	public static int separationForSpacing(int spacing) {
		// Keep villages' separation-to-spacing proportion; separation must stay below spacing.
		return (int) Math.max(1, Math.min(spacing - 1, Math.round(spacing * (double) VILLAGE_SEPARATION / VILLAGE_SPACING)));
	}

	/**
	 * Weights giving roughly {@code rate} chance of at least one shrine per village, for a houses pool whose existing
	 * weights add up to {@code poolWeight}. Shrines per village are roughly Poisson-distributed, so the target average is
	 * -ln(1 - rate). Returns a weight of 0 when the rate is 0.
	 */
	public static VillageWeights villageWeightsForRate(double rate, int poolWeight) {
		if (rate <= 0 || poolWeight <= 0)
			return new VillageWeights(1, 0);
		double averagePerVillage = -Math.log(1 - Math.min(rate, 0.99));
		double share = Math.min(averagePerVillage / EFFECTIVE_HOUSE_PICKS_PER_VILLAGE, 0.95);
		double weightPerPoolPoint = share / (1 - share);
		int scale = 1;
		while (scale < MAX_POOL_SCALE && Math.round(scale * poolWeight * weightPerPoolPoint) < MIN_SHRINE_WEIGHT)
			scale++;
		int weight = (int) Math.max(1, Math.round(scale * poolWeight * weightPerPoolPoint));
		return new VillageWeights(scale, weight);
	}

	/** The shrine's share of a village houses pool for a given rate (what {@link #villageWeightsForRate} aims for). */
	public static double targetVillageShare(double rate) {
		if (rate <= 0)
			return 0;
		return Math.min(-Math.log(1 - Math.min(rate, 0.99)) / EFFECTIVE_HOUSE_PICKS_PER_VILLAGE, 0.95);
	}
}
