package com.github.toranaustrene.techmagic;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

import com.github.toranaustrene.techmagic.client.gui.CombustionGeneratorScreen;
import com.github.toranaustrene.techmagic.client.gui.ElectricFurnaceScreen;
import com.github.toranaustrene.techmagic.client.gui.MedicalScannerScreen;
import com.github.toranaustrene.techmagic.client.gui.SurgeryScreen;
import com.github.toranaustrene.techmagic.client.gui.NaniteGeneratorGuiScreen;
import com.github.toranaustrene.techmagic.init.TechmagicModMenus;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = TechMagic.MODID, dist = Dist.CLIENT)
public class TechMagicClient {
    public TechMagicClient(IEventBus modEventBus, ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(TechMagicClient::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(TechmagicModMenus.NANITE_GENERATOR_GUI.get(), NaniteGeneratorGuiScreen::new);
        event.register(TechmagicModMenus.COMBUSTION_GENERATOR.get(), CombustionGeneratorScreen::new);
        event.register(TechmagicModMenus.ELECTRIC_FURNACE.get(), ElectricFurnaceScreen::new);
        event.register(TechmagicModMenus.MEDICAL_SCANNER.get(), MedicalScannerScreen::new);
        event.register(TechmagicModMenus.SURGERY_BED.get(), SurgeryScreen::new);
    }
}
