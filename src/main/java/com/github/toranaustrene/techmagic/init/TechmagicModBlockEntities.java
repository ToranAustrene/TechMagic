package com.github.toranaustrene.techmagic.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.block.entity.CombustionGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.CreativePowerBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.ElectricFurnaceBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.NaniteGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.SurgicalFrameBlockEntity;

public class TechmagicModBlockEntities {
	public static final DeferredRegister<BlockEntityType<?>> REGISTRY = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TechMagic.MODID);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NaniteGeneratorBlockEntity>> NANITE_GENERATOR = REGISTRY.register(
			"nanite_generator", () -> BlockEntityType.Builder.of(NaniteGeneratorBlockEntity::new, TechmagicModBlocks.NANITE_GENERATOR.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativePowerBlockEntity>> CREATIVE_POWER = REGISTRY.register(
			"creative_power", () -> BlockEntityType.Builder.of(CreativePowerBlockEntity::new, TechmagicModBlocks.CREATIVE_POWER.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CombustionGeneratorBlockEntity>> COMBUSTION_GENERATOR = REGISTRY.register(
			"combustion_generator", () -> BlockEntityType.Builder.of(CombustionGeneratorBlockEntity::new, TechmagicModBlocks.COMBUSTION_GENERATOR.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricFurnaceBlockEntity>> ELECTRIC_FURNACE = REGISTRY.register(
			"electric_furnace", () -> BlockEntityType.Builder.of(ElectricFurnaceBlockEntity::new, TechmagicModBlocks.ELECTRIC_FURNACE.get()).build(null));
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SurgicalFrameBlockEntity>> SURGICAL_FRAME = REGISTRY.register(
			"surgical_frame", () -> BlockEntityType.Builder.of(SurgicalFrameBlockEntity::new, TechmagicModBlocks.SURGICAL_FRAME.get()).build(null));
}
