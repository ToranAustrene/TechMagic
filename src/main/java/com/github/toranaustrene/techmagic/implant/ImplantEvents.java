package com.github.toranaustrene.techmagic.implant;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import net.minecraft.server.MinecraftServer;

import net.minecraft.world.entity.player.Player;

import com.github.toranaustrene.techmagic.Config;
import com.github.toranaustrene.techmagic.TechMagic;

/** Hooks that keep implant effects applied and implement the ones that aren't attributes. */
@EventBusSubscriber(modid = TechMagic.MODID)
public final class ImplantEvents {
	private ImplantEvents() {
	}

	/**
	 * Mod-bus listener (registered in {@link TechMagic}): when the config file is edited or changed from the config
	 * screen, re-apply implants to everyone online so new strengths take effect without relogging.
	 */
	public static void onConfigReload(ModConfigEvent.Reloading event) {
		if (event.getConfig().getSpec() != Config.SPEC)
			return;
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		// Config reloads arrive on a file-watcher thread; player changes must happen on the server thread.
		if (server != null)
			server.execute(() -> server.getPlayerList().getPlayers().forEach(ImplantEffects::apply));
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		ImplantEffects.apply(event.getEntity());
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		Player player = event.getEntity();
		// Respawning creates a new player; the implants were copied over (copyOnDeath) but their effects weren't.
		ImplantEffects.apply(player);
		// The new player spawned with base max health, so top them up to include a synthetic heart.
		if (!event.isEndConquered())
			player.setHealth(player.getMaxHealth());
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		Player player = event.getEntity();
		if (!player.level().isClientSide() && player.tickCount % 20 == 0)
			ImplantEffects.refreshNightVision(player);
	}

	@SubscribeEvent
	public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
		if (!event.canHarvest() && ImplantEffects.canHarvestWithBoost(event.getEntity(), event.getTargetBlock()))
			event.setCanHarvest(true);
	}

	@SubscribeEvent
	public static void onFinishUsingItem(LivingEntityUseItemEvent.Finish event) {
		// getItem() is a copy of the stack from before it was eaten.
		if (event.getEntity() instanceof Player player && !player.level().isClientSide())
			ImplantEffects.applyStomachBonus(player, event.getItem());
	}
}
