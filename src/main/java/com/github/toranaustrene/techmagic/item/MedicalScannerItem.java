package com.github.toranaustrene.techmagic.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.github.toranaustrene.techmagic.procedures.MedicalScannerUsedProcedure;

import java.util.List;

/** Hand-held scanner: use it to see how many nanites you have. */
public class MedicalScannerItem extends Item {
	public MedicalScannerItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.COMMON));
	}

	@Override
	public void appendHoverText(ItemStack itemstack, Item.TooltipContext context, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(itemstack, context, list, flag);
		list.add(Component.literal("Use to scan your nanite levels").withStyle(ChatFormatting.GRAY));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
		ItemStack itemstack = entity.getItemInHand(hand);
		MedicalScannerUsedProcedure.execute(entity);
		return InteractionResultHolder.sidedSuccess(itemstack, world.isClientSide());
	}
}
