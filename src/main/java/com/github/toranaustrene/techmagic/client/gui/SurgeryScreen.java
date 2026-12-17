package com.github.toranaustrene.techmagic.client.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.implant.ImplantSlot;
import com.github.toranaustrene.techmagic.world.inventory.SurgeryMenu;

import java.util.ArrayList;
import java.util.List;

public class SurgeryScreen extends AbstractContainerScreen<SurgeryMenu> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "textures/screens/surgery_bed.png");

	public SurgeryScreen(SurgeryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.imageWidth = 176;
		this.imageHeight = SurgeryMenu.IMAGE_HEIGHT;
		this.inventoryLabelY = this.imageHeight - 94;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderRemovalMarks(graphics);
		renderTooltip(graphics, mouseX, mouseY);
		int left = leftPos + SurgeryMenu.ENERGY_X;
		int top = topPos + SurgeryMenu.ENERGY_Y;
		if (mouseX >= left && mouseX < left + SurgeryMenu.ENERGY_W && mouseY >= top && mouseY < top + SurgeryMenu.ENERGY_H) {
			int cost = menu.getOperationCost();
			graphics.renderComponentTooltip(font, List.of(
					Component.translatable("gui.techmagic.energy", menu.getEnergy(), menu.getMaxEnergy()),
					Component.translatable("gui.techmagic.surgery_bed.cost", cost)
							.withStyle(cost > menu.getEnergy() ? ChatFormatting.RED : ChatFormatting.GRAY)),
					mouseX, mouseY);
		}
		if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
			ImplantSlot part = SurgeryMenu.bodySlotAt(hoveredSlot.index);
			if (part != null)
				graphics.renderTooltip(font, Component.translatable(part.translationKey()), mouseX, mouseY);
		}
	}

	/** A red cross over installed implants that will be taken out. */
	private void renderRemovalMarks(GuiGraphics graphics) {
		graphics.pose().pushPose();
		graphics.pose().translate(0, 0, 300);
		for (ImplantSlot part : ImplantSlot.VALUES) {
			Slot slot = menu.slots.get(SurgeryMenu.INSTALLED_START + part.ordinal());
			if (!slot.hasItem() || !menu.isMarkedForRemoval(part))
				continue;
			int x = leftPos + slot.x;
			int y = topPos + slot.y;
			graphics.fill(x, y, x + 16, y + 16, 0x80FF0000);
			for (int i = 0; i < 16; i++) {
				graphics.fill(x + i, y + i, x + i + 1, y + i + 1, 0xFFFF2020);
				graphics.fill(x + 15 - i, y + i, x + 16 - i, y + i + 1, 0xFFFF2020);
			}
		}
		graphics.pose().popPose();
	}

	@Override
	protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
		List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
		if (hoveredSlot != null && SurgeryMenu.isInstalledSlot(hoveredSlot.index)) {
			ImplantSlot part = SurgeryMenu.bodySlotAt(hoveredSlot.index);
			lines.add(Component.translatable(menu.isMarkedForRemoval(part) ? "gui.techmagic.surgery_bed.marked" : "gui.techmagic.surgery_bed.click_to_mark")
					.withStyle(ChatFormatting.RED));
		}
		return lines;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		// Clicking an installed implant toggles its removal mark instead of picking it up.
		if (button == 0 && hoveredSlot != null && SurgeryMenu.isInstalledSlot(hoveredSlot.index) && hoveredSlot.hasItem()) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, hoveredSlot.index - SurgeryMenu.INSTALLED_START);
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, SurgeryMenu.IMAGE_HEIGHT);
		renderEnergyBar(graphics);
	}

	/** Horizontal FE bar; a white tick marks what the staged operation will cost (the bar turns dark red if short). */
	private void renderEnergyBar(GuiGraphics graphics) {
		int left = leftPos + SurgeryMenu.ENERGY_X;
		int top = topPos + SurgeryMenu.ENERGY_Y;
		int w = SurgeryMenu.ENERGY_W;
		int h = SurgeryMenu.ENERGY_H;
		graphics.fill(left, top, left + w, top + h, 0xFF1A1A1A);
		int max = menu.getMaxEnergy();
		int stored = menu.getEnergy();
		int cost = menu.getOperationCost();
		boolean enough = stored >= cost;
		if (stored > 0) {
			int filled = Math.max(1, (int) ((long) stored * w / max));
			graphics.fillGradient(left, top, left + filled, top + h, enough ? 0xFFFF4040 : 0xFF802020, enough ? 0xFFA01010 : 0xFF501010);
		}
		if (cost > 0) {
			int x = left + Math.min(w - 1, (int) ((long) cost * w / max));
			graphics.fill(x, top - 1, x + 1, top + h + 1, 0xFFFFFFFF);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
		graphics.drawString(font, Component.translatable("gui.techmagic.surgery_bed.installed"), SurgeryMenu.INSTALLED_X, 19, 0x404040, false);
		graphics.drawString(font, Component.translatable("gui.techmagic.surgery_bed.staged"), SurgeryMenu.STAGED_X, 19, 0x404040, false);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
	}
}
