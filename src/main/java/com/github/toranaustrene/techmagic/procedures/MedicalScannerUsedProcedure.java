package com.github.toranaustrene.techmagic.procedures;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import com.github.toranaustrene.techmagic.network.TechmagicModVariables;

/** Reports the player's nanite count in chat, the same way the Nanite Injector reports its results. */
public class MedicalScannerUsedProcedure {
	public static void execute(Entity entity) {
		if (!(entity instanceof Player player) || player.level().isClientSide())
			return;
		double nanites = player.getData(TechmagicModVariables.PLAYER_VARIABLES).Nanites;
		player.displayClientMessage(Component.literal("You have " + (int) nanites + " nanites"), false);
	}
}
