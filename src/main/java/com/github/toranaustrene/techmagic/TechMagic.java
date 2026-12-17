package com.github.toranaustrene.techmagic;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.github.toranaustrene.techmagic.block.entity.CreativePowerBlockEntity;
import com.github.toranaustrene.techmagic.block.entity.NaniteGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.implant.ImplantEvents;
import com.github.toranaustrene.techmagic.init.TechmagicModAttachments;
import com.github.toranaustrene.techmagic.init.TechmagicModBlockEntities;
import com.github.toranaustrene.techmagic.init.TechmagicModBlocks;
import com.github.toranaustrene.techmagic.init.TechmagicModDataComponents;
import com.github.toranaustrene.techmagic.init.TechmagicModItems;
import com.github.toranaustrene.techmagic.init.TechmagicModLootModifiers;
import com.github.toranaustrene.techmagic.init.TechmagicModMenus;
import com.github.toranaustrene.techmagic.init.TechmagicModStructurePlacements;
import com.github.toranaustrene.techmagic.init.TechmagicModTabs;
import com.github.toranaustrene.techmagic.network.NaniteGeneratorGuiSlotMessage;
import com.github.toranaustrene.techmagic.network.NaniteGeneratorToggleMessage;
import com.github.toranaustrene.techmagic.network.TechmagicModVariables;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(TechMagic.MODID)
public class TechMagic {
    public static final String MODID = "techmagic";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final String PROTOCOL_VERSION = "1";

    public TechMagic(IEventBus modEventBus, ModContainer modContainer) {
        TechmagicModBlocks.REGISTRY.register(modEventBus);
        TechmagicModDataComponents.REGISTRY.register(modEventBus);
        TechmagicModItems.REGISTRY.register(modEventBus);
        TechmagicModBlockEntities.REGISTRY.register(modEventBus);
        TechmagicModMenus.REGISTRY.register(modEventBus);
        TechmagicModTabs.REGISTRY.register(modEventBus);
        TechmagicModVariables.ATTACHMENT_TYPES.register(modEventBus);
        TechmagicModAttachments.REGISTRY.register(modEventBus);
        TechmagicModLootModifiers.REGISTRY.register(modEventBus);
        TechmagicModStructurePlacements.REGISTRY.register(modEventBus);

        modEventBus.addListener(this::registerPayloads);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(ImplantEvents::onConfigReload);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(NaniteGeneratorGuiSlotMessage.TYPE, NaniteGeneratorGuiSlotMessage.STREAM_CODEC, NaniteGeneratorGuiSlotMessage::handleData);
        registrar.playToServer(NaniteGeneratorToggleMessage.TYPE, NaniteGeneratorToggleMessage.STREAM_CODEC, NaniteGeneratorToggleMessage::handleData);
        registrar.playToClient(TechmagicModVariables.SavedDataSyncMessage.TYPE, TechmagicModVariables.SavedDataSyncMessage.STREAM_CODEC,
                TechmagicModVariables.SavedDataSyncMessage::handleData);
        registrar.playToClient(TechmagicModVariables.PlayerVariablesSyncMessage.TYPE, TechmagicModVariables.PlayerVariablesSyncMessage.STREAM_CODEC,
                TechmagicModVariables.PlayerVariablesSyncMessage::handleData);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TechmagicModBlockEntities.NANITE_GENERATOR.get(),
                (be, side) -> side == null ? new InvWrapper(be) : new SidedInvWrapper(be, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, TechmagicModBlockEntities.NANITE_GENERATOR.get(),
                (be, side) -> be.getEnergyStorage());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TechmagicModBlockEntities.CREATIVE_POWER.get(),
                (be, side) -> side == null ? new InvWrapper(be) : new SidedInvWrapper(be, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, TechmagicModBlockEntities.CREATIVE_POWER.get(),
                (be, side) -> be.getEnergyStorage());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TechmagicModBlockEntities.COMBUSTION_GENERATOR.get(),
                (be, side) -> side == null ? new InvWrapper(be) : new SidedInvWrapper(be, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, TechmagicModBlockEntities.COMBUSTION_GENERATOR.get(),
                (be, side) -> be.getEnergyStorage());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TechmagicModBlockEntities.ELECTRIC_FURNACE.get(),
                (be, side) -> side == null ? new InvWrapper(be) : new SidedInvWrapper(be, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, TechmagicModBlockEntities.ELECTRIC_FURNACE.get(),
                (be, side) -> be.getEnergyStorage());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, TechmagicModBlockEntities.SURGICAL_FRAME.get(),
                (be, side) -> be.energyHandler());
    }
}
