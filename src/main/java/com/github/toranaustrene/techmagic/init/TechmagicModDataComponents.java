package com.github.toranaustrene.techmagic.init;

import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;

public class TechmagicModDataComponents {
	public static final DeferredRegister.DataComponents REGISTRY = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TechMagic.MODID);

	/** Number of nanites stored in an item (used by the Nanite Injector). Saved with the item and synced to clients. */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> NANITES = REGISTRY.registerComponentType("nanites",
			builder -> builder.persistent(Codec.intRange(0, Integer.MAX_VALUE)).networkSynchronized(ByteBufCodecs.VAR_INT));
}
