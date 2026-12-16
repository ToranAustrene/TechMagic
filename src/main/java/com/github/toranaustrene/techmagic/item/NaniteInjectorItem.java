
package com.github.toranaustrene.techmagic.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import com.github.toranaustrene.techmagic.init.TechmagicModDataComponents;
import com.github.toranaustrene.techmagic.procedures.NaniteInjectorRightclickedProcedure;

import java.util.List;

public class NaniteInjectorItem extends Item {
	public static final int MAX_NANITES = 50;

	public NaniteInjectorItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.COMMON).component(TechmagicModDataComponents.NANITES.get(), 0));
	}

	public static int getNanites(ItemStack stack) {
		return stack.getOrDefault(TechmagicModDataComponents.NANITES.get(), 0);
	}

	public static void setNanites(ItemStack stack, int nanites) {
		stack.set(TechmagicModDataComponents.NANITES.get(), Mth.clamp(nanites, 0, MAX_NANITES));
	}

	/** How many more nanites this injector can hold. */
	public static int getSpace(ItemStack stack) {
		return MAX_NANITES - getNanites(stack);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack itemstack) {
		return UseAnim.SPEAR;
	}

	@Override
	public int getUseDuration(ItemStack itemstack, LivingEntity entity) {
		return 40;
	}

	@Override
	public void appendHoverText(ItemStack itemstack, Item.TooltipContext context, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(itemstack, context, list, flag);
		list.add(Component.translatable("item.techmagic.nanite_injector.nanites", getNanites(itemstack), MAX_NANITES).withStyle(ChatFormatting.AQUA));
		list.add(Component.literal("Use to inject nanites").withStyle(ChatFormatting.GRAY));
	}

	// Show the fill level as a bar under the item, where the durability bar would be.
	@Override
	public boolean isBarVisible(ItemStack stack) {
		return getNanites(stack) > 0;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13.0F * getNanites(stack) / MAX_NANITES);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0x40C0FF;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
		InteractionResultHolder<ItemStack> ar = super.use(world, entity, hand);
		ItemStack itemstack = ar.getObject();
		NaniteInjectorRightclickedProcedure.execute(entity, itemstack);
		return ar;
	}
}
