package com.github.toranaustrene.techmagic.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.world.inventory.ElectricFurnaceMenu;

public class ElectricFurnaceScreen extends MachineScreen<ElectricFurnaceMenu> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "textures/screens/electric_furnace.png");
	// Progress arrow between the input and output slots (GUI-relative).
	private static final int ARROW_X = 79;
	private static final int ARROW_Y = 35;
	private static final int ARROW_W = 24;
	private static final int ARROW_H = 16;

	public ElectricFurnaceScreen(ElectricFurnaceMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, TEXTURE);
	}

	@Override
	protected void renderProgress(GuiGraphics graphics) {
		if (menu.getMaxProgress() <= 0 || menu.getProgress() <= 0)
			return;
		// Placeholder arrow: fills left to right over the empty arrow drawn in the texture.
		int width = menu.getProgress() * ARROW_W / menu.getMaxProgress();
		int left = leftPos + ARROW_X;
		int top = topPos + ARROW_Y;
		graphics.fill(left, top + 5, left + width, top + ARROW_H - 5, 0xFFFFFFFF);
	}
}
