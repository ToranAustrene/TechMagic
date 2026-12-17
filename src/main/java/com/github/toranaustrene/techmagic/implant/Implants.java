package com.github.toranaustrene.techmagic.implant;

import net.neoforged.neoforge.common.util.INBTSerializable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * The implants installed in one player, stored as a player data attachment. Whole item stacks are kept so future
 * implants can carry their own data (charge, upgrades...) in item components.
 */
public class Implants implements INBTSerializable<CompoundTag> {
	private final NonNullList<ItemStack> stacks = NonNullList.withSize(ImplantSlot.COUNT, ItemStack.EMPTY);

	public ItemStack get(ImplantSlot slot) {
		return stacks.get(slot.ordinal());
	}

	public void set(ImplantSlot slot, ItemStack stack) {
		stacks.set(slot.ordinal(), stack);
	}

	/** The implant type in a slot, or null if it's empty (or holds something that isn't an implant). */
	public ImplantType typeIn(ImplantSlot slot) {
		return get(slot).getItem() instanceof ImplantItem implant ? implant.type() : null;
	}

	/** How many installed implants are of this type. */
	public int count(ImplantType type) {
		int count = 0;
		for (ImplantSlot slot : ImplantSlot.VALUES)
			if (typeIn(slot) == type)
				count++;
		return count;
	}

	public boolean has(ImplantType type) {
		return count(type) > 0;
	}

	@Override
	public CompoundTag serializeNBT(HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		for (ImplantSlot slot : ImplantSlot.VALUES) {
			ItemStack stack = get(slot);
			if (stack.isEmpty())
				continue;
			CompoundTag entry = new CompoundTag();
			entry.putString("slot", slot.id());
			entry.put("item", stack.save(registries));
			list.add(entry);
		}
		CompoundTag tag = new CompoundTag();
		tag.put("implants", list);
		return tag;
	}

	@Override
	public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
		stacks.replaceAll(stack -> ItemStack.EMPTY);
		for (Tag element : tag.getList("implants", Tag.TAG_COMPOUND)) {
			CompoundTag entry = (CompoundTag) element;
			ImplantSlot slot = ImplantSlot.byId(entry.getString("slot"));
			if (slot != null)
				set(slot, ItemStack.parse(registries, entry.getCompound("item")).orElse(ItemStack.EMPTY));
		}
	}
}
