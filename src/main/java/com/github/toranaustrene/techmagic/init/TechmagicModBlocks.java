package com.github.toranaustrene.techmagic.init;

import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.block.CombustionGeneratorBlock;
import com.github.toranaustrene.techmagic.block.CreativePowerBlock;
import com.github.toranaustrene.techmagic.block.ElectricFurnaceBlock;
import com.github.toranaustrene.techmagic.block.NaniteGeneratorBlock;
import com.github.toranaustrene.techmagic.block.SurgicalFrameBlock;

public class TechmagicModBlocks {
	public static final DeferredRegister.Blocks REGISTRY = DeferredRegister.createBlocks(TechMagic.MODID);
	public static final DeferredBlock<Block> NANITE_GENERATOR = REGISTRY.register("nanite_generator", () -> new NaniteGeneratorBlock());
	public static final DeferredBlock<Block> CREATIVE_POWER = REGISTRY.register("creative_power", () -> new CreativePowerBlock());
	public static final DeferredBlock<Block> COMBUSTION_GENERATOR = REGISTRY.register("combustion_generator", () -> new CombustionGeneratorBlock());
	public static final DeferredBlock<Block> ELECTRIC_FURNACE = REGISTRY.register("electric_furnace", () -> new ElectricFurnaceBlock());
	public static final DeferredBlock<Block> SURGICAL_FRAME = REGISTRY.register("surgical_frame", () -> new SurgicalFrameBlock());
}
