package com.github.toranaustrene.techmagic.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import com.github.toranaustrene.techmagic.world.inventory.MachineMenu;

/** Draws a machine's background texture plus a vertical FE bar on the left with a hover tooltip. */
public abstract class MachineScreen<M extends MachineMenu> extends AbstractContainerScreen<M> {
	// Energy bar position in GUI-relative coordinates; the placeholder textures leave a slot for it here.
	protected static final int ENERGY_X = 10;
	protected static final int ENERGY_Y = 17;
	protected static final int ENERGY_W = 12;
	protected static final int ENERGY_H = 52;

	private final ResourceLocation texture;

	protected MachineScreen(M menu, Inventory inventory, Component title, ResourceLocation texture) {
		super(menu, inventory, title);
		this.texture = texture;
		this.imageWidth = 176;
		this.imageHeight = 166;
		this.inventoryLabelY = this.imageHeight - 94;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		int left = leftPos + ENERGY_X;
		int top = topPos + ENERGY_Y;
		if (mouseX >= left && mouseX < left + ENERGY_W && mouseY >= top && mouseY < top + ENERGY_H)
			graphics.renderTooltip(font, Component.translatable("gui.techmagic.energy", menu.getEnergy(), menu.getMaxEnergy()), mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166);
		renderEnergyBar(graphics);
		renderProgress(graphics);
	}

	private void renderEnergyBar(GuiGraphics graphics) {
		int left = leftPos + ENERGY_X;
		int top = topPos + ENERGY_Y;
		graphics.fill(left, top, left + ENERGY_W, top + ENERGY_H, 0xFF1A1A1A);
		int max = menu.getMaxEnergy();
		int stored = menu.getEnergy();
		if (max <= 0 || stored <= 0)
			return;
		int filled = Math.max(1, (int) ((long) stored * ENERGY_H / max));
		graphics.fillGradient(left, top + ENERGY_H - filled, left + ENERGY_W, top + ENERGY_H, 0xFFFF4040, 0xFFA01010);
	}

	/** Draws the machine's own progress indicator (flame, arrow...). */
	protected abstract void renderProgress(GuiGraphics graphics);
}
