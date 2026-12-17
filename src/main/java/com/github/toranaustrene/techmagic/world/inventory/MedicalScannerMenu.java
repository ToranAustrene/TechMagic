package com.github.toranaustrene.techmagic.world.inventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.github.toranaustrene.techmagic.implant.ImplantItem;
import com.github.toranaustrene.techmagic.implant.ImplantSlot;
import com.github.toranaustrene.techmagic.init.TechmagicModMenus;

/**
 * The Medical Scanner's implant screen: one slot per body part, laid out like a body facing you (so the player's
 * right side is on the left of the screen), above the player's inventory.
 */
public class MedicalScannerMenu extends AbstractContainerMenu {
	/** Top-left corner of each implant slot's item, indexed by {@link ImplantSlot#ordinal()}. */
	public static final int[][] SLOT_POSITIONS = {
			{ 89, 8 }, // LEFT_EYE
			{ 71, 8 }, // RIGHT_EYE
			{ 116, 30 }, // LEFT_ARM
			{ 44, 30 }, // RIGHT_ARM
			{ 98, 52 }, // LEFT_LEG
			{ 62, 52 }, // RIGHT_LEG
			{ 80, 28 }, // HEART
			{ 80, 48 }, // STOMACH
	};

	private final Container implants;

	/** Client-side constructor; slot contents arrive from the server. */
	public MedicalScannerMenu(int id, Inventory inventory, RegistryFriendlyByteBuf extraData) {
		this(id, inventory, new SimpleContainer(ImplantSlot.COUNT));
	}

	public MedicalScannerMenu(int id, Inventory inventory, Container implants) {
		super(TechmagicModMenus.MEDICAL_SCANNER.get(), id);
		checkContainerSize(implants, ImplantSlot.COUNT);
		this.implants = implants;
		for (ImplantSlot part : ImplantSlot.VALUES) {
			int[] pos = SLOT_POSITIONS[part.ordinal()];
			addSlot(new Slot(implants, part.ordinal(), pos[0], pos[1]) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return ImplantItem.fits(stack, part);
				}

				@Override
				public int getMaxStackSize() {
					return 1;
				}
			});
		}
		for (int row = 0; row < 3; ++row)
			for (int col = 0; col < 9; ++col)
				addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
		for (int col = 0; col < 9; ++col)
			addSlot(new Slot(inventory, col, 8 + col * 18, 142));
	}

	/** The body slot a menu slot index belongs to, or null for the player's inventory. */
	public static ImplantSlot implantSlotAt(int index) {
		return index >= 0 && index < ImplantSlot.COUNT ? ImplantSlot.VALUES[index] : null;
	}

	@Override
	public boolean stillValid(Player player) {
		return implants.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		int playerStart = ImplantSlot.COUNT;
		int hotbarStart = playerStart + 27;
		int end = hotbarStart + 9;
		if (index < playerStart) {
			// Body -> inventory
			if (!moveItemStackTo(stack, playerStart, end, true))
				return ItemStack.EMPTY;
		} else if (!moveItemStackTo(stack, 0, playerStart, false)) {
			// Not an implant with a free matching slot: swap between main inventory and hotbar.
			if (index < hotbarStart) {
				if (!moveItemStackTo(stack, hotbarStart, end, false))
					return ItemStack.EMPTY;
			} else if (!moveItemStackTo(stack, playerStart, hotbarStart, false)) {
				return ItemStack.EMPTY;
			}
		}
		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			slot.setChanged();
		if (stack.getCount() == original.getCount())
			return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return original;
	}
}
