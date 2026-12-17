package com.github.toranaustrene.techmagic.implant;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Exposes a player's implant slots as a {@link Container} so a menu can show and edit them. Every change re-applies
 * the implants' effects straight away.
 */
public class ImplantContainer implements Container {
	private final Player owner;

	public ImplantContainer(Player owner) {
		this.owner = owner;
	}

	private Implants implants() {
		return ImplantEffects.implants(owner);
	}

	@Override
	public int getContainerSize() {
		return ImplantSlot.COUNT;
	}

	@Override
	public boolean isEmpty() {
		for (ImplantSlot slot : ImplantSlot.VALUES)
			if (!implants().get(slot).isEmpty())
				return false;
		return true;
	}

	@Override
	public ItemStack getItem(int index) {
		return implants().get(ImplantSlot.VALUES[index]);
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		ItemStack stack = getItem(index);
		if (stack.isEmpty() || count <= 0)
			return ItemStack.EMPTY;
		ItemStack taken = stack.split(count);
		if (stack.isEmpty())
			implants().set(ImplantSlot.VALUES[index], ItemStack.EMPTY);
		setChanged();
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		ItemStack stack = getItem(index);
		implants().set(ImplantSlot.VALUES[index], ItemStack.EMPTY);
		return stack;
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		implants().set(ImplantSlot.VALUES[index], stack);
		setChanged();
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean canPlaceItem(int index, ItemStack stack) {
		return ImplantItem.fits(stack, ImplantSlot.VALUES[index]);
	}

	@Override
	public void setChanged() {
		ImplantEffects.apply(owner);
	}

	@Override
	public boolean stillValid(Player player) {
		return player == owner && owner.isAlive();
	}

	@Override
	public void clearContent() {
		for (ImplantSlot slot : ImplantSlot.VALUES)
			implants().set(slot, ItemStack.EMPTY);
		setChanged();
	}
}
