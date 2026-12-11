
package com.github.toranaustrene.techmagic.client.gui;

import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import com.github.toranaustrene.techmagic.block.entity.NaniteGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.network.NaniteGeneratorToggleMessage;
import com.github.toranaustrene.techmagic.world.inventory.NaniteGeneratorGuiMenu;

import java.util.HashMap;

import com.mojang.blaze3d.systems.RenderSystem;

public class NaniteGeneratorGuiScreen extends AbstractContainerScreen<NaniteGeneratorGuiMenu> {
	private final static HashMap<String, Object> guistate = NaniteGeneratorGuiMenu.guistate;
	private final Level world;
	private final int x, y, z;
	private final Player entity;

	public NaniteGeneratorGuiScreen(NaniteGeneratorGuiMenu container, Inventory inventory, Component text) {
		super(container, inventory, text);
		this.world = container.world;
		this.x = container.x;
		this.y = container.y;
		this.z = container.z;
		this.entity = container.entity;
		this.imageWidth = 176;
		this.imageHeight = 166;
	}

	private static final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("techmagic", "textures/screens/nanite_generator_gui.png");

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
		// Screen#render already draws the background in 1.20.2+
		super.render(guiGraphics, mouseX, mouseY, partialTicks);
		this.renderTooltip(guiGraphics, mouseX, mouseY);
		if (isOverEnergyBar(mouseX, mouseY)) {
			IEnergyStorage energy = getEnergyStorage();
			int stored = energy == null ? 0 : energy.getEnergyStored();
			int capacity = energy == null ? 0 : energy.getMaxEnergyStored();
			guiGraphics.renderTooltip(this.font, Component.translatable("gui.techmagic.nanite_generator.energy", stored, capacity), mouseX, mouseY);
		}
	}

	// Energy bar along the top of the GUI, left of the on/off button (GUI-relative coordinates).
	private static final int ENERGY_BAR_X = 8;
	private static final int ENERGY_BAR_Y = 13;
	private static final int ENERGY_BAR_WIDTH = 100;
	private static final int ENERGY_BAR_HEIGHT = 10;

	@Override
	protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int gx, int gy) {
		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		guiGraphics.blit(texture, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
		RenderSystem.disableBlend();
		renderEnergyBar(guiGraphics);
	}

	private void renderEnergyBar(GuiGraphics guiGraphics) {
		int left = this.leftPos + ENERGY_BAR_X;
		int top = this.topPos + ENERGY_BAR_Y;
		// 1px border, dark background
		guiGraphics.fill(left - 1, top - 1, left + ENERGY_BAR_WIDTH + 1, top + ENERGY_BAR_HEIGHT + 1, 0xFF373737);
		guiGraphics.fill(left, top, left + ENERGY_BAR_WIDTH, top + ENERGY_BAR_HEIGHT, 0xFF1A1A1A);
		IEnergyStorage energy = getEnergyStorage();
		if (energy != null && energy.getMaxEnergyStored() > 0) {
			int filled = (int) ((long) energy.getEnergyStored() * ENERGY_BAR_WIDTH / energy.getMaxEnergyStored());
			if (filled == 0 && energy.getEnergyStored() > 0)
				filled = 1;
			guiGraphics.fillGradient(left, top, left + filled, top + ENERGY_BAR_HEIGHT, 0xFFFF4040, 0xFFA01010);
		}
	}

	private boolean isOverEnergyBar(int mouseX, int mouseY) {
		int left = this.leftPos + ENERGY_BAR_X;
		int top = this.topPos + ENERGY_BAR_Y;
		return mouseX >= left && mouseX < left + ENERGY_BAR_WIDTH && mouseY >= top && mouseY < top + ENERGY_BAR_HEIGHT;
	}

	/** Reads the client copy of the block entity, which the server keeps in sync whenever its energy changes. */
	private IEnergyStorage getEnergyStorage() {
		return world.getBlockEntity(new BlockPos(x, y, z)) instanceof NaniteGeneratorBlockEntity generator ? generator.getEnergyStorage() : null;
	}

	private Button toggleButton;

	@Override
	protected void init() {
		super.init();
		this.toggleButton = this.addRenderableWidget(Button.builder(toggleLabel(), button -> {
			PacketDistributor.sendToServer(new NaniteGeneratorToggleMessage(new BlockPos(x, y, z)));
		}).bounds(this.leftPos + 112, this.topPos + 8, 56, 20).build());
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		// The enabled flag is synced to the client block entity by the server, so just mirror it.
		this.toggleButton.setMessage(toggleLabel());
	}

	private boolean isGeneratorEnabled() {
		return !(world.getBlockEntity(new BlockPos(x, y, z)) instanceof NaniteGeneratorBlockEntity generator) || generator.isEnabled();
	}

	private Component toggleLabel() {
		return Component.translatable(isGeneratorEnabled() ? "gui.techmagic.nanite_generator.on" : "gui.techmagic.nanite_generator.off");
	}

	@Override
	public boolean keyPressed(int key, int b, int c) {
		if (key == 256) {
			this.minecraft.player.closeContainer();
			return true;
		}
		return super.keyPressed(key, b, c);
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
	}
}
