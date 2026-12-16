package com.github.toranaustrene.techmagic.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

import com.github.toranaustrene.techmagic.procedures.NaniteRegenerationProcedure;

/**
 * The only {@code player.heal(...)} calls in {@link FoodData#tick(Player)} are vanilla natural regeneration
 * (the saturated fast regen and the normal food >= 18 regen). Wrapping them lets nanites add a matching bonus heal.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
	private void techmagic$naniteRegeneration(Player player, float amount, Operation<Void> original) {
		original.call(player, amount);
		NaniteRegenerationProcedure.execute(player, amount);
	}
}
