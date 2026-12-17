package com.github.toranaustrene.techmagic.implant;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.block.entity.SurgicalFrameBlockEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Lying down in a formed Surgery Bed runs the operation: the player is put in the bed (at any time of day, without
 * skipping the night), and after {@link #SURGERY_TICKS} the staged plan is carried out and they're stood back up.
 */
@EventBusSubscriber(modid = TechMagic.MODID)
public final class SurgeryManager {
	/** How long the operation takes. Under the 100 sleep ticks needed to count towards skipping the night. */
	public static final int SURGERY_TICKS = 60;

	private record Active(BlockPos controller, BlockPos bed, int ticksLeft) {
	}

	private static final Map<UUID, Active> ACTIVE = new HashMap<>();

	private SurgeryManager() {
	}

	public static boolean isInSurgery(Player player) {
		return ACTIVE.containsKey(player.getUUID());
	}

	/** Puts the player in the bed and starts the operation, or explains why not. Returns true if it started. */
	public static boolean tryStart(ServerPlayer player, BlockPos bedPos) {
		Level level = player.level();
		Optional<SurgeryBedStructure.Layout> found = SurgeryBedStructure.fromBed(level, bedPos);
		if (found.isEmpty() || !SurgeryBedStructure.isFormed(level, found.get()))
			return false;
		SurgeryBedStructure.Layout layout = found.get();
		SurgicalFrameBlockEntity controller = SurgeryBedStructure.controllerFor(level, layout);
		if (controller == null)
			return false;
		if (isInSurgery(player) || player.isSleeping())
			return false;
		if (level.getBlockState(layout.head()).getValue(BedBlock.OCCUPIED)) {
			player.displayClientMessage(Component.translatable("message.techmagic.surgery.occupied"), true);
			return false;
		}
		if (!controller.hasWorkFor(player)) {
			player.displayClientMessage(Component.translatable("message.techmagic.surgery.nothing_to_do"), true);
			return false;
		}
		if (!controller.canAfford(player)) {
			player.displayClientMessage(
					Component.translatable("message.techmagic.surgery.no_power", controller.operationCost(player), controller.energy().getEnergyStored()), true);
			return false;
		}
		player.startSleeping(layout.head());
		ACTIVE.put(player.getUUID(), new Active(controller.getBlockPos(), layout.head(), SURGERY_TICKS));
		player.displayClientMessage(Component.translatable("message.techmagic.surgery.starting"), true);
		level.playSound(null, layout.head(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6f, 1.6f);
		return true;
	}

	/** Advances the player's operation by one tick. Public so game tests can drive it (fake players don't tick). */
	public static void tick(ServerPlayer player) {
		Active active = ACTIVE.get(player.getUUID());
		if (active == null)
			return;
		Level level = player.level();
		SurgicalFrameBlockEntity controller = level.getBlockEntity(active.controller()) instanceof SurgicalFrameBlockEntity frame && frame.isController()
				? frame
				: null;
		boolean stillValid = controller != null && player.isSleeping() && player.getSleepingPos().filter(active.bed()::equals).isPresent()
				&& SurgeryBedStructure.isFormed(level, controller.layout());
		if (!stillValid) {
			ACTIVE.remove(player.getUUID());
			if (player.isSleeping())
				player.stopSleepInBed(true, true);
			player.displayClientMessage(Component.translatable("message.techmagic.surgery.cancelled"), true);
			return;
		}
		if (active.ticksLeft() > 1) {
			ACTIVE.put(player.getUUID(), new Active(active.controller(), active.bed(), active.ticksLeft() - 1));
			return;
		}
		ACTIVE.remove(player.getUUID());
		if (!controller.canAfford(player)) {
			// Someone staged more implants mid-operation and there isn't enough FE for them.
			player.stopSleepInBed(true, true);
			player.displayClientMessage(
					Component.translatable("message.techmagic.surgery.no_power", controller.operationCost(player), controller.energy().getEnergyStored()), true);
			return;
		}
		int changed = controller.operateOn(player);
		player.stopSleepInBed(true, true);
		player.displayClientMessage(Component.translatable("message.techmagic.surgery.complete", changed), true);
		level.playSound(null, active.bed(), SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.2f);
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (event.getEntity() instanceof ServerPlayer player)
			tick(player);
	}

	/** Vanilla wakes sleepers during the day; keep patients in bed until the operation is done. */
	@SubscribeEvent
	public static void onCanContinueSleeping(CanContinueSleepingEvent event) {
		if (event.getEntity() instanceof Player player && isInSurgery(player))
			event.setContinueSleeping(true);
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		ACTIVE.remove(event.getEntity().getUUID());
	}

	/** Right-clicking the bed of a formed Surgery Bed starts the operation instead of sleeping. Sneak to use it normally. */
	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		Level level = event.getLevel();
		if (player.isSecondaryUseActive())
			return;
		Optional<SurgeryBedStructure.Layout> layout = SurgeryBedStructure.fromBed(level, event.getPos());
		if (layout.isEmpty() || !SurgeryBedStructure.isFormed(level, layout.get()))
			return;
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.SUCCESS);
		if (player instanceof ServerPlayer serverPlayer)
			tryStart(serverPlayer, event.getPos());
	}
}
