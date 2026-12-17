package com.github.toranaustrene.techmagic.gametest;

import java.util.List;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.init.TechmagicModItems;

/** Checks that every TechMagic recipe loads, and that hand-written layouts craft what they should. */
@GameTestHolder(TechMagic.MODID)
@PrefixGameTestTemplate(false)
public class RecipeGameTests {
	private static final List<String> RECIPES = List.of("medical_scanner", "nanite_injector_recipe", "combustion_generator", "electric_furnace",
			"surgical_frame");

	@GameTest(template = "nanite_shrine")
	public static void allRecipesLoad(GameTestHelper helper) {
		RecipeManager recipes = helper.getLevel().getRecipeManager();
		for (String id : RECIPES)
			helper.assertTrue(recipes.byKey(ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, id)).isPresent(), "Recipe didn't load: " + id);
		helper.succeed();
	}

	/** Iron ingots across the top, redstone in the middle, copper at the bottom of the centre column. */
	@GameTest(template = "nanite_shrine")
	public static void naniteInjectorCrafts(GameTestHelper helper) {
		Item i = Items.IRON_INGOT, r = Items.REDSTONE, c = Items.COPPER_INGOT, e = Items.AIR;
		CraftingInput input = CraftingInput.of(3, 3, List.of(new ItemStack(i), new ItemStack(i), new ItemStack(i), new ItemStack(e), new ItemStack(r),
				new ItemStack(e), new ItemStack(e), new ItemStack(c), new ItemStack(e)));
		ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(holder -> holder.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
		helper.assertTrue(result.is(TechmagicModItems.NANITE_INJECTOR.get()), "Expected a Nanite Injector, got " + result);
		helper.succeed();
	}
}
