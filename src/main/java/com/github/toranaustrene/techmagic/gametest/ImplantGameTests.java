package com.github.toranaustrene.techmagic.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.implant.ImplantContainer;
import com.github.toranaustrene.techmagic.implant.ImplantEffects;
import com.github.toranaustrene.techmagic.implant.ImplantItem;
import com.github.toranaustrene.techmagic.implant.ImplantLootModifier;
import com.github.toranaustrene.techmagic.implant.ImplantSlot;
import com.github.toranaustrene.techmagic.implant.ImplantType;
import com.github.toranaustrene.techmagic.init.TechmagicModItems;
import com.github.toranaustrene.techmagic.world.inventory.MedicalScannerMenu;

/**
 * Game tests for cybernetic implants. Each test uses its own fake player (a fresh random profile), so implants and
 * attribute changes from one test can't leak into another. Implants go in through {@link ImplantContainer}, the same
 * path the Medical Scanner uses.
 */
@GameTestHolder(TechMagic.MODID)
@PrefixGameTestTemplate(false)
public class ImplantGameTests {
	private static Player freshPlayer(GameTestHelper helper) {
		Player player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "implant_test"));
		BlockPos pos = helper.absolutePos(BlockPos.ZERO);
		player.moveTo(pos.getX() + 0.5, pos.getY() + 3, pos.getZ() + 0.5);
		return player;
	}

	private static void install(Player player, ImplantSlot slot, Item implant) {
		new ImplantContainer(player).setItem(slot.ordinal(), new ItemStack(implant));
	}

	private static void remove(Player player, ImplantSlot slot) {
		new ImplantContainer(player).removeItem(slot.ordinal(), 1);
	}

	private static double value(Player player, Holder<Attribute> attribute) {
		return player.getAttributeValue(attribute);
	}

	private static void assertNear(GameTestHelper helper, double expected, double actual, String what) {
		helper.assertTrue(Math.abs(expected - actual) < 1e-6, what + ": expected " + expected + ", got " + actual);
	}

	@GameTest(template = "nanite_shrine")
	public static void strengthArmsStackPerArm(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		double base = value(player, Attributes.ATTACK_DAMAGE);
		install(player, ImplantSlot.LEFT_ARM, TechmagicModItems.HYDRAULIC_ARM.get());
		assertNear(helper, base + ImplantType.strengthDamage(), value(player, Attributes.ATTACK_DAMAGE), "One hydraulic arm");
		install(player, ImplantSlot.RIGHT_ARM, TechmagicModItems.HYDRAULIC_ARM.get());
		assertNear(helper, base + 2 * ImplantType.strengthDamage(), value(player, Attributes.ATTACK_DAMAGE), "Two hydraulic arms");
		remove(player, ImplantSlot.LEFT_ARM);
		assertNear(helper, base + ImplantType.strengthDamage(), value(player, Attributes.ATTACK_DAMAGE), "After removing one arm");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void attributeImplantsApply(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		double speed = value(player, Attributes.MOVEMENT_SPEED);
		double jump = value(player, Attributes.JUMP_STRENGTH);
		double safeFall = value(player, Attributes.SAFE_FALL_DISTANCE);
		double breakSpeed = value(player, Attributes.BLOCK_BREAK_SPEED);
		install(player, ImplantSlot.LEFT_LEG, TechmagicModItems.SERVO_LEG.get());
		install(player, ImplantSlot.RIGHT_LEG, TechmagicModItems.SPRING_LEG.get());
		install(player, ImplantSlot.LEFT_ARM, TechmagicModItems.EXCAVATOR_ARM.get());
		assertNear(helper, speed * (1 + ImplantType.speedBonus()), value(player, Attributes.MOVEMENT_SPEED), "Servo leg speed");
		assertNear(helper, jump + ImplantType.jumpBonus(), value(player, Attributes.JUMP_STRENGTH), "Spring leg jump");
		assertNear(helper, safeFall + ImplantType.safeFallBonus(), value(player, Attributes.SAFE_FALL_DISTANCE), "Spring leg safe fall");
		assertNear(helper, breakSpeed * (1 + ImplantType.miningSpeedBonus()), value(player, Attributes.BLOCK_BREAK_SPEED), "Excavator arm");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void syntheticHeartAddsHealthAndRemovalClampsIt(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		float base = player.getMaxHealth();
		install(player, ImplantSlot.HEART, TechmagicModItems.SYNTHETIC_HEART.get());
		assertNear(helper, base + ImplantType.heartHealth(), player.getMaxHealth(), "Max health with heart");
		player.setHealth(player.getMaxHealth());
		remove(player, ImplantSlot.HEART);
		assertNear(helper, base, player.getMaxHealth(), "Max health after removing heart");
		helper.assertTrue(player.getHealth() <= base, "Health should be clamped to the new max, was " + player.getHealth());
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void eyeGivesHiddenNightVisionThatComesBack(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		install(player, ImplantSlot.LEFT_EYE, TechmagicModItems.NIGHT_VISION_EYE.get());
		MobEffectInstance effect = player.getEffect(MobEffects.NIGHT_VISION);
		helper.assertTrue(effect != null, "Eye implant should give night vision");
		helper.assertTrue(effect.isInfiniteDuration(), "Night vision should be permanent");
		helper.assertFalse(effect.isVisible(), "Night vision should have no particles");
		helper.assertFalse(effect.showIcon(), "Night vision should have no HUD icon");
		// Milk (or death) clears effects; the regular refresh puts it back.
		player.removeAllEffects();
		ImplantEffects.refreshNightVision(player);
		helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "Night vision should come back after effects are cleared");
		remove(player, ImplantSlot.LEFT_EYE);
		helper.assertFalse(player.hasEffect(MobEffects.NIGHT_VISION), "Removing the eye should remove night vision");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void eyeRemovalLeavesPotionNightVision(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600));
		install(player, ImplantSlot.RIGHT_EYE, TechmagicModItems.NIGHT_VISION_EYE.get());
		remove(player, ImplantSlot.RIGHT_EYE);
		MobEffectInstance effect = player.getEffect(MobEffects.NIGHT_VISION);
		helper.assertTrue(effect != null && !effect.isInfiniteDuration(), "A night vision potion should survive removing the eye");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void temperedArmRaisesHarvestTier(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		BlockPos pos = helper.absolutePos(BlockPos.ZERO);
		BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
		BlockState diamondOre = Blocks.DIAMOND_ORE.defaultBlockState();

		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		helper.assertFalse(player.hasCorrectToolForDrops(obsidian, helper.getLevel(), pos), "Iron pickaxe can't harvest obsidian normally");
		install(player, ImplantSlot.LEFT_ARM, TechmagicModItems.TEMPERED_ARM.get());
		helper.assertTrue(player.hasCorrectToolForDrops(obsidian, helper.getLevel(), pos), "Tempered arm: iron pickaxe harvests like diamond");

		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		helper.assertFalse(player.hasCorrectToolForDrops(obsidian, helper.getLevel(), pos), "An axe is still the wrong tool for obsidian");

		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
		helper.assertFalse(player.hasCorrectToolForDrops(diamondOre, helper.getLevel(), pos), "One arm: wood only reaches stone tier");
		install(player, ImplantSlot.RIGHT_ARM, TechmagicModItems.TEMPERED_ARM.get());
		helper.assertTrue(player.hasCorrectToolForDrops(diamondOre, helper.getLevel(), pos), "Two arms: wood reaches iron tier");
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void stomachAddsNutrition(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		ItemStack bread = new ItemStack(Items.BREAD);
		int breadFood = bread.getFoodProperties(player).nutrition();

		player.getFoodData().setFoodLevel(0);
		player.getFoodData().eat(bread.getFoodProperties(player));
		ImplantEffects.applyStomachBonus(player, bread);
		helper.assertTrue(player.getFoodData().getFoodLevel() == breadFood, "Without a stomach implant, bread gives normal food");

		install(player, ImplantSlot.STOMACH, TechmagicModItems.BIOREACTOR_STOMACH.get());
		player.getFoodData().setFoodLevel(0);
		player.getFoodData().eat(bread.getFoodProperties(player));
		ImplantEffects.applyStomachBonus(player, bread);
		int expected = breadFood + Math.max(1, Math.round(breadFood * (float) ImplantType.stomachBonus()));
		helper.assertTrue(player.getFoodData().getFoodLevel() == expected,
				"With a stomach implant bread should give " + expected + ", got " + player.getFoodData().getFoodLevel());
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void scannerMenuOnlyAcceptsMatchingParts(GameTestHelper helper) {
		Player player = freshPlayer(helper);
		double base = value(player, Attributes.ATTACK_DAMAGE);
		MedicalScannerMenu menu = new MedicalScannerMenu(1, player.getInventory(), new ImplantContainer(player));
		helper.assertTrue(menu.stillValid(player), "Scanner menu should be valid for its owner");

		menu.setCarried(new ItemStack(TechmagicModItems.HYDRAULIC_ARM.get()));
		menu.clicked(ImplantSlot.LEFT_EYE.ordinal(), 0, ClickType.PICKUP, player);
		helper.assertTrue(ImplantEffects.implants(player).get(ImplantSlot.LEFT_EYE).isEmpty(), "An arm must not fit an eye slot");
		helper.assertTrue(menu.getCarried().getItem() instanceof ImplantItem, "The refused arm should stay on the cursor");

		menu.clicked(ImplantSlot.LEFT_ARM.ordinal(), 0, ClickType.PICKUP, player);
		helper.assertTrue(ImplantEffects.implants(player).get(ImplantSlot.LEFT_ARM).is(TechmagicModItems.HYDRAULIC_ARM.get()),
				"The arm should be installed in the arm slot");
		assertNear(helper, base + ImplantType.strengthDamage(), value(player, Attributes.ATTACK_DAMAGE), "Installing through the menu applies it");

		// Taking it back out returns it to the cursor and removes the effect.
		menu.clicked(ImplantSlot.LEFT_ARM.ordinal(), 0, ClickType.PICKUP, player);
		helper.assertTrue(menu.getCarried().is(TechmagicModItems.HYDRAULIC_ARM.get()), "Removed arm should be on the cursor");
		assertNear(helper, base, value(player, Attributes.ATTACK_DAMAGE), "Removing through the menu un-applies it");
		helper.succeed();
	}

	private static int countImplants(GameTestHelper helper, String table, int rolls) {
		LootTable loot = helper.getLevel().getServer().reloadableRegistries()
				.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(table)));
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(BlockPos.ZERO)))
				.create(LootContextParamSets.CHEST);
		int implants = 0;
		for (int i = 0; i < rolls; i++)
			for (ItemStack stack : loot.getRandomItems(params))
				if (stack.getItem() instanceof ImplantItem)
					implants++;
		return implants;
	}

	@GameTest(template = "nanite_shrine", timeoutTicks = 400)
	public static void implantsAppearInChestLoot(GameTestHelper helper) {
		// Default lootChance is 0.08, so about 160 of 2000 dungeon chests. Bounds are ~7 standard deviations wide.
		double chance = com.github.toranaustrene.techmagic.Config.IMPLANT_LOOT_CHANCE.get();
		int dungeon = countImplants(helper, "minecraft:chests/simple_dungeon", 2000);
		double expected = 2000 * chance;
		double spread = 7 * Math.sqrt(2000 * chance * (1 - chance)) + 1;
		helper.assertTrue(Math.abs(dungeon - expected) <= spread,
				"Expected about " + (int) expected + " implants from 2000 dungeon chests, got " + dungeon);
		// A chest that isn't on the list never gets them.
		int village = countImplants(helper, "minecraft:chests/village/village_weaponsmith", 400);
		helper.assertTrue(village == 0, "Village chests shouldn't get implants, got " + village);
		helper.succeed();
	}

	@GameTest(template = "nanite_shrine")
	public static void implantLootChanceIsRespected(GameTestHelper helper) {
		net.minecraft.util.RandomSource random = helper.getLevel().getRandom();
		java.util.Set<Item> seen = new java.util.HashSet<>();
		for (int i = 0; i < 500; i++) {
			helper.assertTrue(ImplantLootModifier.rollImplant(random, 0.0).isEmpty(), "Chance 0 must never give an implant");
			ItemStack stack = ImplantLootModifier.rollImplant(random, 1.0).orElse(ItemStack.EMPTY);
			helper.assertTrue(stack.getItem() instanceof ImplantItem, "Chance 1 must always give an implant, got " + stack);
			seen.add(stack.getItem());
		}
		helper.assertTrue(seen.size() == 8, "All 8 implants should be possible, saw " + seen.size());
		helper.succeed();
	}
}
