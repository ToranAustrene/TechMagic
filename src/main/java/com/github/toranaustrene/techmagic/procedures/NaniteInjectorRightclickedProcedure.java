package com.github.toranaustrene.techmagic.procedures;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.item.NaniteInjectorItem;
import com.github.toranaustrene.techmagic.network.TechmagicModVariables;

/** Empties the injector's stored nanites into the player. */
public class NaniteInjectorRightclickedProcedure {
	public static boolean execute(Entity entity, ItemStack itemstack) {
		if (entity == null || entity.level().isClientSide())
			return false;
		int stored = NaniteInjectorItem.getNanites(itemstack);
		if (stored <= 0) {
			if (entity instanceof Player _player)
				_player.displayClientMessage(Component.literal("Injector is empty"), true);
			return false;
		}
		TechmagicModVariables.PlayerVariables vars = entity.getData(TechmagicModVariables.PLAYER_VARIABLES);
		vars.Nanites = vars.Nanites + stored;
		vars.syncPlayerVariables(entity);
		NaniteInjectorItem.setNanites(itemstack, 0);
		TechMagic.LOGGER.debug("Injector used: {} nanites injected", stored);
		if (entity instanceof Player _player) {
			_player.displayClientMessage(Component.literal("Injected " + stored + " nanites. You now have " + (int) vars.Nanites), false);
			_player.getCooldowns().addCooldown(itemstack.getItem(), 40);
		}
		return true;
	}
}
