package com.github.toranaustrene.techmagic.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import com.github.toranaustrene.techmagic.block.SurgicalFrameBlock;
import com.github.toranaustrene.techmagic.implant.ImplantContainer;
import com.github.toranaustrene.techmagic.implant.SurgeryBedStructure;
import com.github.toranaustrene.techmagic.network.TechmagicModVariables;
import com.github.toranaustrene.techmagic.world.inventory.MedicalScannerMenu;

import java.util.List;

/**
 * Hand-held scanner: use it to see your nanites and implants. Used on a Surgical Frame beside a bed, it forms the
 * Surgery Bed that actually installs and removes implants.
 */
public class MedicalScannerItem extends Item {
	public MedicalScannerItem() {
		super(new Item.Properties().stacksTo(1).rarity(Rarity.COMMON));
	}

	@Override
	public void appendHoverText(ItemStack itemstack, Item.TooltipContext context, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(itemstack, context, list, flag);
		list.add(Component.translatable("item.techmagic.medical_scanner.desc").withStyle(ChatFormatting.GRAY));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		if (!(level.getBlockState(context.getClickedPos()).getBlock() instanceof SurgicalFrameBlock))
			return InteractionResult.PASS;
		// Normally the frame handles the click itself (see SurgicalFrameBlock#useItemOn); this covers sneak-clicks.
		if (!level.isClientSide())
			SurgeryBedStructure.formAndReport(level, context.getClickedPos(), context.getPlayer());
		return InteractionResult.sidedSuccess(level.isClientSide());
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
		ItemStack itemstack = entity.getItemInHand(hand);
		if (entity instanceof ServerPlayer player) {
			// Make sure the nanite readout in the screen is current.
			player.getData(TechmagicModVariables.PLAYER_VARIABLES).syncPlayerVariables(player);
			player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new MedicalScannerMenu(id, inventory, new ImplantContainer(p)),
					Component.translatable("gui.techmagic.medical_scanner")));
		}
		return InteractionResultHolder.sidedSuccess(itemstack, world.isClientSide());
	}
}
