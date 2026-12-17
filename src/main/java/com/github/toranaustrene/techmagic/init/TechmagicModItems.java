package com.github.toranaustrene.techmagic.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.item.MedicalScannerItem;
import com.github.toranaustrene.techmagic.item.NaniteInjectorItem;

public class TechmagicModItems {
	public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(TechMagic.MODID);
	public static final DeferredItem<BlockItem> NANITE_GENERATOR = REGISTRY.registerSimpleBlockItem(TechmagicModBlocks.NANITE_GENERATOR);
	public static final DeferredItem<Item> NANITE_INJECTOR = REGISTRY.register("nanite_injector", () -> new NaniteInjectorItem());
	public static final DeferredItem<Item> MEDICAL_SCANNER = REGISTRY.register("medical_scanner", () -> new MedicalScannerItem());
	public static final DeferredItem<BlockItem> CREATIVE_POWER = REGISTRY.registerSimpleBlockItem(TechmagicModBlocks.CREATIVE_POWER);
	public static final DeferredItem<BlockItem> COMBUSTION_GENERATOR = REGISTRY.registerSimpleBlockItem(TechmagicModBlocks.COMBUSTION_GENERATOR);
	public static final DeferredItem<BlockItem> ELECTRIC_FURNACE = REGISTRY.registerSimpleBlockItem(TechmagicModBlocks.ELECTRIC_FURNACE);
}
