package com.github.toranaustrene.techmagic.world.inventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.github.toranaustrene.techmagic.block.entity.SurgicalFrameBlockEntity;
import com.github.toranaustrene.techmagic.implant.ImplantItem;
import static com.github.toranaustrene.techmagic.block.entity.SurgicalFrameBlockEntity.*;
import com.github.toranaustrene.techmagic.implant.ImplantSlot;
import com.github.toranaustrene.techmagic.init.TechmagicModMenus;

/**
 * The Surgery Bed's operation menu. Left: the viewing player's installed implants (read-only; clicking one toggles
 * "remove"). Right: the staged implants that go in when someone lies down. Both use the same compact body layout.
 *
 * Slot indices: 0-7 staged, 8-15 installed, 16+ player inventory.
 */
public class SurgeryMenu extends AbstractContainerMenu {
	public static final int IMAGE_HEIGHT = 196;
	/** Energy bar, below the two bodies. */
	public static final int ENERGY_X = 8, ENERGY_Y = 91, ENERGY_W = 160, ENERGY_H = 8;
	public static final int INSTALLED_X = 12;
	public static final int STAGED_X = 98;
	public static final int BODY_Y = 30;
	/** Compact body layout (item top-left offsets from a body's origin), indexed by {@link ImplantSlot#ordinal()}. */
	public static final int[][] BODY_OFFSETS = {
			{ 36, 0 }, // LEFT_EYE (viewer's right)
			{ 18, 0 }, // RIGHT_EYE
			{ 54, 20 }, // LEFT_ARM
			{ 0, 20 }, // RIGHT_ARM
			{ 45, 40 }, // LEFT_LEG
			{ 9, 40 }, // RIGHT_LEG
			{ 27, 20 }, // HEART
			{ 27, 40 }, // STOMACH
	};
	public static final int STAGED_START = 0;
	public static final int INSTALLED_START = ImplantSlot.COUNT;
	public static final int PLAYER_START = 2 * ImplantSlot.COUNT;

	private final Container staged;
	private final Container installed;
	private final ContainerData data;

	/** Client-side constructor; contents arrive from the server. */
	public SurgeryMenu(int id, Inventory inventory, RegistryFriendlyByteBuf extraData) {
		this(id, inventory, new SimpleContainer(ImplantSlot.COUNT), new SimpleContainer(ImplantSlot.COUNT), new SimpleContainerData(DATA_COUNT));
	}

	public SurgeryMenu(int id, Inventory inventory, Container staged, Container installed, ContainerData data) {
		super(TechmagicModMenus.SURGERY_BED.get(), id);
		checkContainerSize(staged, ImplantSlot.COUNT);
		checkContainerSize(installed, ImplantSlot.COUNT);
		checkContainerDataCount(data, DATA_COUNT);
		this.staged = staged;
		this.installed = installed;
		this.data = data;
		for (ImplantSlot part : ImplantSlot.VALUES) {
			int[] off = BODY_OFFSETS[part.ordinal()];
			addSlot(new Slot(staged, part.ordinal(), STAGED_X + off[0], BODY_Y + off[1]) {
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
		for (ImplantSlot part : ImplantSlot.VALUES) {
			int[] off = BODY_OFFSETS[part.ordinal()];
			addSlot(new Slot(installed, part.ordinal(), INSTALLED_X + off[0], BODY_Y + off[1]) {
				// Installed implants can only be changed by lying down; here they're just shown.
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}

				@Override
				public boolean mayPickup(Player player) {
					return false;
				}
			});
		}
		for (int row = 0; row < 3; ++row)
			for (int col = 0; col < 9; ++col)
				addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, IMAGE_HEIGHT - 82 + row * 18));
		for (int col = 0; col < 9; ++col)
			addSlot(new Slot(inventory, col, 8 + col * 18, IMAGE_HEIGHT - 24));
		addDataSlots(data);
	}

	public static boolean isInstalledSlot(int index) {
		return index >= INSTALLED_START && index < PLAYER_START;
	}

	public static ImplantSlot bodySlotAt(int index) {
		return index >= 0 && index < PLAYER_START ? ImplantSlot.VALUES[index % ImplantSlot.COUNT] : null;
	}

	public boolean isMarkedForRemoval(ImplantSlot slot) {
		return (data.get(DATA_MARKS) & (1 << slot.ordinal())) != 0;
	}

	public int getEnergy() {
		return (data.get(DATA_ENERGY_LOW) & 0xFFFF) | ((data.get(DATA_ENERGY_HIGH) & 0xFFFF) << 16);
	}

	public int getMaxEnergy() {
		return ENERGY_CAPACITY;
	}

	/** FE the operation would use on the player viewing this menu, from what's staged and marked right now. */
	public int getOperationCost() {
		int changes = 0;
		for (ImplantSlot slot : ImplantSlot.VALUES)
			if (!staged.getItem(slot.ordinal()).isEmpty() || (isMarkedForRemoval(slot) && !installed.getItem(slot.ordinal()).isEmpty()))
				changes++;
		return changes * (data.get(DATA_COST_PER_IMPLANT) & 0xFFFF);
	}

	/** Button ids 0-7 toggle the removal mark of that body slot (sent when an installed implant is clicked). */
	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id < 0 || id >= ImplantSlot.COUNT)
			return false;
		if (staged instanceof SurgicalFrameBlockEntity frame)
			frame.toggleRemovalMark(ImplantSlot.VALUES[id]);
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return staged.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (isInstalledSlot(index))
			return ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		int hotbarStart = PLAYER_START + 27;
		int end = hotbarStart + 9;
		if (index < INSTALLED_START) {
			if (!moveItemStackTo(stack, PLAYER_START, end, true))
				return ItemStack.EMPTY;
		} else if (!moveItemStackTo(stack, STAGED_START, INSTALLED_START, false)) {
			if (index < hotbarStart) {
				if (!moveItemStackTo(stack, hotbarStart, end, false))
					return ItemStack.EMPTY;
			} else if (!moveItemStackTo(stack, PLAYER_START, hotbarStart, false)) {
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
