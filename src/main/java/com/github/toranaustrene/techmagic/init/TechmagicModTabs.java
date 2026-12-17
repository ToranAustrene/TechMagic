package com.github.toranaustrene.techmagic.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.github.toranaustrene.techmagic.TechMagic;

public class TechmagicModTabs {
	public static final DeferredRegister<CreativeModeTab> REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TechMagic.MODID);
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB_TECH_MAGIC = REGISTRY.register("tabtech_magic",
			() -> CreativeModeTab.builder()
					.title(Component.translatable("itemGroup.tabtech_magic"))
					.icon(() -> new ItemStack(Items.RAW_COPPER))
					.withSearchBar()
					.displayItems((parameters, output) -> {
						output.accept(TechmagicModItems.NANITE_GENERATOR.get());
						output.accept(TechmagicModItems.NANITE_INJECTOR.get());
						output.accept(TechmagicModItems.MEDICAL_SCANNER.get());
						output.accept(TechmagicModItems.CREATIVE_POWER.get());
						output.accept(TechmagicModItems.COMBUSTION_GENERATOR.get());
						output.accept(TechmagicModItems.ELECTRIC_FURNACE.get());
						output.accept(TechmagicModItems.SURGICAL_FRAME.get());
							output.accept(TechmagicModItems.NIGHT_VISION_EYE.get());
							output.accept(TechmagicModItems.HYDRAULIC_ARM.get());
							output.accept(TechmagicModItems.EXCAVATOR_ARM.get());
							output.accept(TechmagicModItems.TEMPERED_ARM.get());
							output.accept(TechmagicModItems.SERVO_LEG.get());
							output.accept(TechmagicModItems.SPRING_LEG.get());
							output.accept(TechmagicModItems.SYNTHETIC_HEART.get());
							output.accept(TechmagicModItems.BIOREACTOR_STOMACH.get());
					}).build());
}
