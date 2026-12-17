package com.github.toranaustrene.techmagic.init;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.implant.ImplantItem;
import com.github.toranaustrene.techmagic.implant.ImplantType;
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
	public static final DeferredItem<BlockItem> SURGICAL_FRAME = REGISTRY.registerSimpleBlockItem(TechmagicModBlocks.SURGICAL_FRAME);

	// Cybernetic implants
	public static final DeferredItem<Item> NIGHT_VISION_EYE = REGISTRY.register("night_vision_eye", () -> new ImplantItem(ImplantType.NIGHT_VISION_EYE));
	public static final DeferredItem<Item> HYDRAULIC_ARM = REGISTRY.register("hydraulic_arm", () -> new ImplantItem(ImplantType.STRENGTH_ARM));
	public static final DeferredItem<Item> EXCAVATOR_ARM = REGISTRY.register("excavator_arm", () -> new ImplantItem(ImplantType.MINING_SPEED_ARM));
	public static final DeferredItem<Item> TEMPERED_ARM = REGISTRY.register("tempered_arm", () -> new ImplantItem(ImplantType.MINING_LEVEL_ARM));
	public static final DeferredItem<Item> SERVO_LEG = REGISTRY.register("servo_leg", () -> new ImplantItem(ImplantType.SPEED_LEG));
	public static final DeferredItem<Item> SPRING_LEG = REGISTRY.register("spring_leg", () -> new ImplantItem(ImplantType.JUMP_LEG));
	public static final DeferredItem<Item> SYNTHETIC_HEART = REGISTRY.register("synthetic_heart", () -> new ImplantItem(ImplantType.SYNTHETIC_HEART));
	public static final DeferredItem<Item> BIOREACTOR_STOMACH = REGISTRY.register("bioreactor_stomach", () -> new ImplantItem(ImplantType.ENHANCED_STOMACH));
}
