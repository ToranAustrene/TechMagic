package com.github.toranaustrene.techmagic.implant;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import com.github.toranaustrene.techmagic.Config;
import com.github.toranaustrene.techmagic.TechMagic;

import java.util.Optional;

/**
 * Adds one random implant (from the {@code techmagic:implants} item tag) to chests matching the modifier's conditions,
 * with the chance set by {@code lootChance} in the config. Which chests is decided by the JSON conditions in
 * {@code data/techmagic/loot_modifiers/implants_in_chests.json}.
 */
public class ImplantLootModifier extends LootModifier {
	public static final MapCodec<ImplantLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, ImplantLootModifier::new));
	public static final TagKey<Item> IMPLANTS_TAG = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "implants"));

	public ImplantLootModifier(LootItemCondition[] conditions) {
		super(conditions);
	}

	@Override
	protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
		rollImplant(context.getRandom(), Config.IMPLANT_LOOT_CHANCE.get()).ifPresent(generatedLoot::add);
		return generatedLoot;
	}

	/** With probability {@code chance}, a random implant from the tag; otherwise nothing. */
	public static Optional<ItemStack> rollImplant(RandomSource random, double chance) {
		if (chance <= 0 || random.nextDouble() >= chance)
			return Optional.empty();
		return BuiltInRegistries.ITEM.getTag(IMPLANTS_TAG)
				.flatMap(tag -> tag.getRandomElement(random))
				.map(Holder::value)
				.map(ItemStack::new);
	}

	@Override
	public MapCodec<? extends IGlobalLootModifier> codec() {
		return CODEC;
	}
}
