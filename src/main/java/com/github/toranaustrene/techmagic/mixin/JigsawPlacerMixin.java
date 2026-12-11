package com.github.toranaustrene.techmagic.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import com.github.toranaustrene.techmagic.worldgen.ShrineVillageInjector;

/**
 * Keeps villages to one Nanite Shrine each. A Placer assembles a single structure (one village), and every street
 * slot picks from the pool's shuffled templates; once a shrine piece has been placed, it is dropped from those picks
 * so the slot gets an ordinary building instead.
 * <p>
 * Only pools that actually contain the shrine are checked, so other jigsaw structures (vanilla or modded) cost
 * nothing extra. The hook is optional: if another mod replaces this code, the game still loads and villages can
 * just occasionally get a second shrine.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class JigsawPlacerMixin {
	@Shadow
	@Final
	private List<? super PoolElementStructurePiece> pieces;

	/** Set once this structure has a shrine; it never goes back, so the piece list is only scanned until then. */
	@Unique
	private boolean techmagic$shrinePlaced;

	@WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getShuffledTemplates(Lnet/minecraft/util/RandomSource;)Ljava/util/List;"),
			require = 0, expect = 2)
	private List<StructurePoolElement> techmagic$onlyOneShrine(StructureTemplatePool pool, RandomSource random,
			Operation<List<StructurePoolElement>> original) {
		List<StructurePoolElement> templates = original.call(pool, random);
		if (!techmagic$offersShrine(templates) || !techmagic$hasShrine())
			return templates;
		return templates.stream().filter(element -> !ShrineVillageInjector.isVillageShrine(element)).toList();
	}

	@Unique
	private static boolean techmagic$offersShrine(List<StructurePoolElement> templates) {
		for (StructurePoolElement element : templates) {
			if (ShrineVillageInjector.isVillageShrine(element))
				return true;
		}
		return false;
	}

	@Unique
	private boolean techmagic$hasShrine() {
		if (this.techmagic$shrinePlaced)
			return true;
		for (Object piece : this.pieces) {
			if (piece instanceof PoolElementStructurePiece poolPiece && ShrineVillageInjector.isVillageShrine(poolPiece.getElement())) {
				this.techmagic$shrinePlaced = true;
				return true;
			}
		}
		return false;
	}
}
