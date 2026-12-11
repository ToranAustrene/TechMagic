package com.github.toranaustrene.techmagic.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.worldgen.ConfiguredSpreadPlacement;

public class TechmagicModStructurePlacements {
	public static final DeferredRegister<StructurePlacementType<?>> REGISTRY = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, TechMagic.MODID);

	public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<ConfiguredSpreadPlacement>> CONFIGURED_SPREAD = REGISTRY
			.register("configured_spread", () -> () -> ConfiguredSpreadPlacement.CODEC);
}
