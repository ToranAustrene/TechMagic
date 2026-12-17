package com.github.toranaustrene.techmagic.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.github.toranaustrene.techmagic.init.TechmagicModBlockEntities;
import com.github.toranaustrene.techmagic.world.inventory.ElectricFurnaceMenu;

import javax.annotation.Nullable;

public class ElectricFurnaceBlockEntity extends MachineBlockEntity {
	public static final int INPUT_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;
	public static final int CAPACITY = 20_000;
	public static final int MAX_INPUT = 200;
	/** FE used per tick while smelting. A standard 200-tick recipe takes 100 ticks here, so 4,000 FE per item. */
	public static final int FE_PER_TICK = 40;
	/**
	 * How long the furnace stays lit after its last powered tick. On a supply below FE_PER_TICK it only runs every few
	 * ticks; without this grace period the LIT state (and light level) would flip every tick and the block would strobe.
	 */
	public static final int LIT_GRACE_TICKS = 20;

	private static final int[] SLOTS_TOP_AND_SIDES = { INPUT_SLOT };
	private static final int[] SLOTS_BOTTOM = { OUTPUT_SLOT };

	private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> recipeCheck = RecipeManager.createCheck(RecipeType.SMELTING);
	private int cookProgress;
	private int cookTotal;
	/** XP earned from smelting, paid out when a player takes items from the output slot. */
	private float storedExperience;
	/** Ticks left before the furnace goes dark; reset to LIT_GRACE_TICKS on every powered tick. */
	private int litGrace;

	public ElectricFurnaceBlockEntity(BlockPos pos, BlockState state) {
		// Accepts energy from any side; nothing can pull it back out.
		super(TechmagicModBlockEntities.ELECTRIC_FURNACE.get(), pos, state, 2, CAPACITY, MAX_INPUT, 0);
	}

	@Override
	public void serverTick() {
		RecipeHolder<SmeltingRecipe> recipe = findRecipe();
		ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.value().assemble(new SingleRecipeInput(items.get(INPUT_SLOT)), level.registryAccess());
		boolean canSmelt = !result.isEmpty() && canOutput(result);
		if (!canSmelt) {
			if (cookProgress != 0 || cookTotal != 0) {
				cookProgress = 0;
				cookTotal = 0;
				setChanged();
			}
			// Nothing to smelt (or the output is full): go dark straight away.
			litGrace = 0;
			setLit(false);
			return;
		}
		// Twice as fast as a vanilla furnace.
		cookTotal = Math.max(1, recipe.value().getCookingTime() / 2);
		// Without enough energy the furnace pauses, keeping its progress.
		boolean powered = energy.getEnergyStored() >= FE_PER_TICK;
		if (powered) {
			energy.consume(FE_PER_TICK);
			cookProgress++;
			if (cookProgress >= cookTotal) {
				cookProgress = 0;
				smelt(result, recipe.value().getExperience());
			}
			setChanged();
			litGrace = LIT_GRACE_TICKS;
		} else if (litGrace > 0) {
			litGrace--;
		}
		setLit(litGrace > 0);
	}

	/**
	 * Whether the stack has a smelting recipe. The input slot only accepts these, so non-smeltable items (like charcoal
	 * put in by mistake) bounce back instead of sitting in the furnace. Works on the client too, since recipes are synced.
	 */
	public static boolean isSmeltable(@Nullable Level level, ItemStack stack) {
		if (level == null || stack.isEmpty())
			return false;
		return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level).isPresent();
	}

	@Nullable
	private RecipeHolder<SmeltingRecipe> findRecipe() {
		ItemStack input = items.get(INPUT_SLOT);
		if (input.isEmpty() || level == null)
			return null;
		return recipeCheck.getRecipeFor(new SingleRecipeInput(input), level).orElse(null);
	}

	private boolean canOutput(ItemStack result) {
		ItemStack output = items.get(OUTPUT_SLOT);
		if (output.isEmpty())
			return true;
		if (!ItemStack.isSameItemSameComponents(output, result))
			return false;
		return output.getCount() + result.getCount() <= Math.min(output.getMaxStackSize(), getMaxStackSize());
	}

	private void smelt(ItemStack result, float experience) {
		ItemStack output = items.get(OUTPUT_SLOT);
		if (output.isEmpty())
			items.set(OUTPUT_SLOT, result.copy());
		else
			output.grow(result.getCount());
		items.get(INPUT_SLOT).shrink(1);
		storedExperience += experience;
	}

	/** Drops the XP collected so far at the player. Called when they take items out of the output slot. */
	public void awardExperience(Player player) {
		if (!(level instanceof ServerLevel serverLevel) || storedExperience <= 0)
			return;
		int whole = Mth.floor(storedExperience);
		float fraction = Mth.frac(storedExperience);
		if (fraction > 0 && Math.random() < fraction)
			whole++;
		storedExperience = 0;
		setChanged();
		ExperienceOrb.award(serverLevel, player.position(), whole);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		boolean inputChanged = index == INPUT_SLOT && !ItemStack.isSameItemSameComponents(items.get(INPUT_SLOT), stack);
		super.setItem(index, stack);
		if (inputChanged) {
			cookProgress = 0;
			setChanged();
		}
	}

	@Override
	protected int getProgress() {
		return cookProgress;
	}

	@Override
	protected int getMaxProgress() {
		return cookTotal;
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		cookProgress = tag.getInt("cookProgress");
		cookTotal = tag.getInt("cookTotal");
		storedExperience = tag.getFloat("storedExperience");
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putInt("cookProgress", cookProgress);
		tag.putInt("cookTotal", cookTotal);
		tag.putFloat("storedExperience", storedExperience);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.techmagic.electric_furnace");
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new ElectricFurnaceMenu(id, inventory, this, data);
	}

	@Override
	public boolean canPlaceItem(int index, ItemStack stack) {
		return index == INPUT_SLOT && isSmeltable(level, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? SLOTS_BOTTOM : SLOTS_TOP_AND_SIDES;
	}

	@Override
	public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
		return canPlaceItem(index, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
		return index == OUTPUT_SLOT;
	}
}
