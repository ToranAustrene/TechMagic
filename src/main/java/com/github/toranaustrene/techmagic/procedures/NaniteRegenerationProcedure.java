package com.github.toranaustrene.techmagic.procedures;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import com.github.toranaustrene.techmagic.network.TechmagicModVariables;

/**
 * Nanites double a player's natural (hunger-based) regeneration: every time vanilla regen heals the player,
 * the same amount is healed again, paid for with nanites instead of hunger.
 */
public class NaniteRegenerationProcedure {
	/** Nanites spent per 1 HP (half a heart) of bonus healing. */
	public static final double NANITES_PER_HP = 5.0;

	/**
	 * Called right after vanilla natural regeneration healed {@code naturalHeal} HP.
	 * Heals a matching bonus, capped by missing health and by the nanites the player can afford.
	 */
	public static void execute(Player player, float naturalHeal) {
		if (!(player instanceof ServerPlayer serverPlayer) || naturalHeal <= 0 || !player.isAlive())
			return;
		float missing = player.getMaxHealth() - player.getHealth();
		if (missing <= 0)
			return;
		TechmagicModVariables.PlayerVariables vars = player.getData(TechmagicModVariables.PLAYER_VARIABLES);
		float affordable = (float) (vars.Nanites / NANITES_PER_HP);
		float bonus = Math.min(naturalHeal, Math.min(missing, affordable));
		if (bonus <= 0)
			return;
		player.heal(bonus);
		vars.Nanites = Math.max(0, vars.Nanites - bonus * NANITES_PER_HP);
		vars.syncPlayerVariables(serverPlayer);
	}
}
