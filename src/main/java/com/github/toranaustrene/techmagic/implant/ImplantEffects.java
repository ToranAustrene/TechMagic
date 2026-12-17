package com.github.toranaustrene.techmagic.implant;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.state.BlockState;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.init.TechmagicModAttachments;

import java.util.List;

/** Applies what a player's installed implants do. Server side only. */
public final class ImplantEffects {
	/** Every attribute any implant touches; modifiers on these are re-synced whenever the implants change. */
	private static final List<Holder<Attribute>> IMPLANT_ATTRIBUTES = List.of(Attributes.ATTACK_DAMAGE, Attributes.BLOCK_BREAK_SPEED,
			Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH, Attributes.SAFE_FALL_DISTANCE, Attributes.MAX_HEALTH);

	/** Vanilla tool tiers from weakest to strongest, for the mining-level arm. Gold harvests like wood. */
	private static final List<Tiers> TIER_ORDER = List.of(Tiers.WOOD, Tiers.STONE, Tiers.IRON, Tiers.DIAMOND, Tiers.NETHERITE);

	private ImplantEffects() {
	}

	public static Implants implants(Player player) {
		return player.getData(TechmagicModAttachments.IMPLANTS);
	}

	/**
	 * Brings the player's attributes and night vision in line with their implants. Safe to call any time (it removes
	 * and re-adds its own modifiers), so it runs on login, respawn and whenever an implant is installed or removed.
	 */
	public static void apply(Player player) {
		if (player.level().isClientSide())
			return;
		Implants implants = implants(player);
		for (ImplantSlot slot : ImplantSlot.VALUES) {
			ResourceLocation id = modifierId(slot);
			for (Holder<Attribute> attribute : IMPLANT_ATTRIBUTES) {
				AttributeInstance instance = player.getAttribute(attribute);
				if (instance != null)
					instance.removeModifier(id);
			}
			ImplantType type = implants.typeIn(slot);
			if (type != null)
				addModifiers(player, id, type);
		}
		if (player.getHealth() > player.getMaxHealth())
			player.setHealth(player.getMaxHealth());
		refreshNightVision(player);
	}

	/** Each slot has its own modifier id, so the same implant in both arms (or legs) stacks. */
	private static ResourceLocation modifierId(ImplantSlot slot) {
		return ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "implant/" + slot.id());
	}

	private static void addModifiers(Player player, ResourceLocation id, ImplantType type) {
		switch (type) {
			case STRENGTH_ARM -> add(player, Attributes.ATTACK_DAMAGE, id, ImplantType.strengthDamage(), AttributeModifier.Operation.ADD_VALUE);
			case MINING_SPEED_ARM -> add(player, Attributes.BLOCK_BREAK_SPEED, id, ImplantType.miningSpeedBonus(),
					AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			case SPEED_LEG -> add(player, Attributes.MOVEMENT_SPEED, id, ImplantType.speedBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
			case JUMP_LEG -> {
				add(player, Attributes.JUMP_STRENGTH, id, ImplantType.jumpBonus(), AttributeModifier.Operation.ADD_VALUE);
				// Higher jumps shouldn't cost fall damage when landing from them.
				add(player, Attributes.SAFE_FALL_DISTANCE, id, ImplantType.safeFallBonus(), AttributeModifier.Operation.ADD_VALUE);
			}
			case SYNTHETIC_HEART -> add(player, Attributes.MAX_HEALTH, id, ImplantType.heartHealth(), AttributeModifier.Operation.ADD_VALUE);
			default -> {
				// Night vision, mining level and stomach work through effects/events, not attributes.
			}
		}
	}

	private static void add(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		// Permanent, so it's saved with the player: max health must already include the heart when health is loaded.
		if (instance != null)
			instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
	}

	/** True for the hidden, endless night vision an eye implant gives (as opposed to a potion's). */
	private static boolean isImplantNightVision(MobEffectInstance effect) {
		return effect != null && effect.isInfiniteDuration() && !effect.isVisible();
	}

	/**
	 * Gives or takes away the eye implant's night vision. Runs regularly, because milk or death clears effects. A night
	 * vision potion the player drank is left alone; the implant's takes over again when it runs out.
	 */
	public static void refreshNightVision(Player player) {
		MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
		if (implants(player).has(ImplantType.NIGHT_VISION_EYE)) {
			if (current == null)
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, true, false, false));
		} else if (isImplantNightVision(current)) {
			player.removeEffect(MobEffects.NIGHT_VISION);
		}
	}

	/**
	 * Whether mining-level arms let the player harvest a block their held tool normally can't: the tool must be the
	 * right kind for the block, and the block must be harvestable by a tool {@code bonus} tiers higher.
	 */
	public static boolean canHarvestWithBoost(Player player, BlockState state) {
		int bonus = implants(player).count(ImplantType.MINING_LEVEL_ARM) * ImplantType.miningLevelBonus();
		if (bonus <= 0)
			return false;
		ItemStack held = player.getMainHandItem();
		if (!(held.getItem() instanceof TieredItem tiered) || !(tiered.getTier() instanceof Tiers tier))
			return false;
		Tool tool = held.get(DataComponents.TOOL);
		if (tool == null || !isRightToolKind(tool, state))
			return false;
		int index = TIER_ORDER.indexOf(tier == Tiers.GOLD ? Tiers.WOOD : tier);
		if (index < 0)
			return false;
		Tiers boosted = TIER_ORDER.get(Math.min(TIER_ORDER.size() - 1, index + bonus));
		return !state.is(boosted.getIncorrectBlocksForDrops());
	}

	/** True if one of the tool's "mines and drops" rules covers the block (e.g. a pickaxe on stone-like blocks). */
	private static boolean isRightToolKind(Tool tool, BlockState state) {
		for (Tool.Rule rule : tool.rules())
			if (rule.correctForDrops().orElse(false) && state.is(rule.blocks()))
				return true;
		return false;
	}

	/** Adds the stomach implant's extra nutrition and saturation after the player has eaten {@code food}. */
	public static void applyStomachBonus(Player player, ItemStack food) {
		if (!implants(player).has(ImplantType.ENHANCED_STOMACH))
			return;
		FoodProperties properties = food.getFoodProperties(player);
		if (properties == null)
			return;
		float bonus = (float) ImplantType.stomachBonus();
		if (bonus <= 0)
			return;
		int extraNutrition = Math.max(1, Math.round(properties.nutrition() * bonus));
		float extraSaturation = properties.saturation() * bonus;
		FoodData foodData = player.getFoodData();
		// FoodData.eat(n, m) adds n food and n * m * 2 saturation; pick m to add exactly extraSaturation.
		foodData.eat(extraNutrition, extraSaturation / (2f * extraNutrition));
	}
}
