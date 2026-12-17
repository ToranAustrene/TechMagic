package com.github.toranaustrene.techmagic.implant;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A cybernetic implant. Installed into a matching body slot with the Medical Scanner. */
public class ImplantItem extends Item {
	private final ImplantType type;

	public ImplantItem(ImplantType type) {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
		this.type = type;
	}

	public ImplantType type() {
		return type;
	}

	/** Whether this stack can go into the given body slot. */
	public static boolean fits(ItemStack stack, ImplantSlot slot) {
		return stack.getItem() instanceof ImplantItem implant && implant.type.part() == slot.part();
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable(getDescriptionId() + ".desc", type.tooltipArgs()).withStyle(ChatFormatting.AQUA));
		tooltip.add(Component.translatable("implant.techmagic.replaces", Component.translatable(type.part().translationKey()))
				.withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("implant.techmagic.install_hint").withStyle(ChatFormatting.DARK_GRAY));
	}
}
