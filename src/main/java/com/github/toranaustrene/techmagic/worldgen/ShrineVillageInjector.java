package com.github.toranaustrene.techmagic.worldgen;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import com.github.toranaustrene.techmagic.Config.ShrineSpawnMode;
import com.github.toranaustrene.techmagic.TechMagic;

/**
 * Applies the shrine spawn config when a server starts: snapshots the settings for {@link ConfiguredSpreadPlacement}
 * and, in VILLAGE mode, adds the village version of the shrine to every vanilla village's houses pool.
 * <p>
 * Each world load gets freshly loaded worldgen registries, so this runs once per world and never stacks up.
 */
@EventBusSubscriber(modid = TechMagic.MODID)
public final class ShrineVillageInjector {
	public static final ResourceLocation VILLAGE_SHRINE_TEMPLATE = ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "nanite_shrine_village");
	public static final List<ResourceLocation> VILLAGE_HOUSE_POOLS = List.of(
			ResourceLocation.withDefaultNamespace("village/plains/houses"),
			ResourceLocation.withDefaultNamespace("village/desert/houses"),
			ResourceLocation.withDefaultNamespace("village/savanna/houses"),
			ResourceLocation.withDefaultNamespace("village/snowy/houses"),
			ResourceLocation.withDefaultNamespace("village/taiga/houses"));

	private ShrineVillageInjector() {
	}

	/** Whether a pool element is the village shrine (a village only gets one; see JigsawPlacerMixin). */
	public static boolean isVillageShrine(StructurePoolElement element) {
		return element instanceof SinglePoolElement single
				&& single.template.left().filter(VILLAGE_SHRINE_TEMPLATE::equals).isPresent();
	}

	@SubscribeEvent
	public static void onServerAboutToStart(ServerAboutToStartEvent event) {
		ShrineSpawnSettings.captureFromConfig();
		TechMagic.LOGGER.info("Nanite Shrine spawning: mode {}, rate {}", ShrineSpawnSettings.mode(), ShrineSpawnSettings.rate());
		if (ShrineSpawnSettings.mode() == ShrineSpawnMode.VILLAGE && ShrineSpawnSettings.rate() > 0)
			addShrineToVillages(event.getServer().registryAccess(), ShrineSpawnSettings.rate());
	}

	static void addShrineToVillages(RegistryAccess registries, double rate) {
		Registry<StructureTemplatePool> pools = registries.registryOrThrow(Registries.TEMPLATE_POOL);
		for (ResourceLocation poolId : VILLAGE_HOUSE_POOLS) {
			StructureTemplatePool pool = pools.get(poolId);
			if (pool == null) {
				TechMagic.LOGGER.warn("Village pool {} not found; no Nanite Shrines in those villages", poolId);
				continue;
			}
			int poolWeight = pool.rawTemplates.stream().mapToInt(Pair::getSecond).sum();
			ShrineSpawnSettings.VillageWeights weights = ShrineSpawnSettings.villageWeightsForRate(rate, poolWeight);
			if (weights.shrineWeight() <= 0)
				continue;
			// Multiply every existing weight by the same factor (vanilla's mix of buildings stays identical) so the
			// shrine can get a small enough share. "templates" holds each element once per point of weight.
			ObjectArrayList<StructurePoolElement> original = new ObjectArrayList<>(pool.templates);
			for (int i = 1; i < weights.poolScale(); i++)
				pool.templates.addAll(original);
			StructurePoolElement shrine = StructurePoolElement.single(VILLAGE_SHRINE_TEMPLATE.toString()).apply(StructureTemplatePool.Projection.RIGID);
			for (int i = 0; i < weights.shrineWeight(); i++)
				pool.templates.add(shrine);
			// Keep the raw list in step too (it's what the pool reports and serialises).
			List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>();
			for (Pair<StructurePoolElement, Integer> entry : pool.rawTemplates)
				raw.add(Pair.of(entry.getFirst(), entry.getSecond() * weights.poolScale()));
			raw.add(Pair.of(shrine, weights.shrineWeight()));
			pool.rawTemplates = raw;
			TechMagic.LOGGER.debug("Added Nanite Shrine to {}: weight {} vs existing {} x{}", poolId, weights.shrineWeight(), poolWeight,
					weights.poolScale());
		}
	}
}
