package com.github.toranaustrene.techmagic.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.implant.ImplantSlot;
import com.github.toranaustrene.techmagic.network.TechmagicModVariables;
import com.github.toranaustrene.techmagic.world.inventory.MedicalScannerMenu;

public class MedicalScannerScreen extends AbstractContainerScreen<MedicalScannerMenu> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "textures/screens/medical_scanner.png");

	public MedicalScannerScreen(MedicalScannerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.imageWidth = 176;
		this.imageHeight = 166;
		this.inventoryLabelY = this.imageHeight - 94;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		// Name empty body slots on hover so it's clear what goes where.
		if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
			ImplantSlot part = MedicalScannerMenu.implantSlotAt(hoveredSlot.index);
			if (part != null)
				graphics.renderTooltip(font, Component.translatable(part.translationKey()), mouseX, mouseY);
		}
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		// The body slots take the middle of the top area, so the nanite readout replaces the title on the left.
		int nanites = (int) minecraft.player.getData(TechmagicModVariables.PLAYER_VARIABLES).Nanites;
		graphics.drawString(font, Component.translatable("gui.techmagic.medical_scanner.nanites", nanites), 8, 6, 0x404040, false);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
	}
}
