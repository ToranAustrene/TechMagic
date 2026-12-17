package com.github.toranaustrene.techmagic.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.world.inventory.CombustionGeneratorMenu;

public class CombustionGeneratorScreen extends MachineScreen<CombustionGeneratorMenu> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "textures/screens/combustion_generator.png");
	// Flame indicator above the fuel slot (GUI-relative).
	private static final int FLAME_X = 81;
	private static final int FLAME_Y = 36;
	private static final int FLAME_SIZE = 14;

	public CombustionGeneratorScreen(CombustionGeneratorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, TEXTURE);
	}

	@Override
	protected void renderProgress(GuiGraphics graphics) {
		if (!menu.isBurning() || menu.getMaxProgress() <= 0)
			return;
		// Placeholder flame: an orange block that shrinks from the top as the fuel burns down.
		int height = Math.max(1, menu.getProgress() * FLAME_SIZE / menu.getMaxProgress());
		int left = leftPos + FLAME_X;
		int bottom = topPos + FLAME_Y + FLAME_SIZE;
		graphics.fillGradient(left, bottom - height, left + FLAME_SIZE, bottom, 0xFFFFD040, 0xFFE05010);
	}
}
