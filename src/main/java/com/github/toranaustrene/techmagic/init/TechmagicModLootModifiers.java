package com.github.toranaustrene.techmagic.init;

import com.mojang.serialization.MapCodec;

import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.implant.ImplantLootModifier;

public class TechmagicModLootModifiers {
	public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> REGISTRY = DeferredRegister
			.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, TechMagic.MODID);

	public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ImplantLootModifier>> IMPLANT_LOOT = REGISTRY
			.register("implant_loot", () -> ImplantLootModifier.CODEC);
}
