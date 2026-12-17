package com.github.toranaustrene.techmagic.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.world.inventory.CombustionGeneratorMenu;
import com.github.toranaustrene.techmagic.world.inventory.ElectricFurnaceMenu;
import com.github.toranaustrene.techmagic.world.inventory.MedicalScannerMenu;
import com.github.toranaustrene.techmagic.world.inventory.NaniteGeneratorGuiMenu;
import com.github.toranaustrene.techmagic.world.inventory.SurgeryMenu;

public class TechmagicModMenus {
	public static final DeferredRegister<MenuType<?>> REGISTRY = DeferredRegister.create(Registries.MENU, TechMagic.MODID);
	public static final DeferredHolder<MenuType<?>, MenuType<NaniteGeneratorGuiMenu>> NANITE_GENERATOR_GUI = REGISTRY.register("nanite_generator_gui",
			() -> IMenuTypeExtension.create(NaniteGeneratorGuiMenu::new));
	public static final DeferredHolder<MenuType<?>, MenuType<CombustionGeneratorMenu>> COMBUSTION_GENERATOR = REGISTRY.register("combustion_generator",
			() -> IMenuTypeExtension.create(CombustionGeneratorMenu::new));
	public static final DeferredHolder<MenuType<?>, MenuType<ElectricFurnaceMenu>> ELECTRIC_FURNACE = REGISTRY.register("electric_furnace",
			() -> IMenuTypeExtension.create(ElectricFurnaceMenu::new));
	public static final DeferredHolder<MenuType<?>, MenuType<MedicalScannerMenu>> MEDICAL_SCANNER = REGISTRY.register("medical_scanner",
			() -> IMenuTypeExtension.create(MedicalScannerMenu::new));
	public static final DeferredHolder<MenuType<?>, MenuType<SurgeryMenu>> SURGERY_BED = REGISTRY.register("surgery_bed",
			() -> IMenuTypeExtension.create(SurgeryMenu::new));
}
