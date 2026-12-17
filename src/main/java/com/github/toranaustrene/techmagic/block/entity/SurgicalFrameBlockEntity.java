package com.github.toranaustrene.techmagic.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.energy.IEnergyStorage;

import com.github.toranaustrene.techmagic.Config;
import com.github.toranaustrene.techmagic.block.SurgicalFrameBlock;
import com.github.toranaustrene.techmagic.energy.MachineEnergyStorage;
import com.github.toranaustrene.techmagic.implant.ImplantEffects;
import com.github.toranaustrene.techmagic.implant.ImplantItem;
import com.github.toranaustrene.techmagic.implant.ImplantSlot;
import com.github.toranaustrene.techmagic.implant.Implants;
import com.github.toranaustrene.techmagic.implant.SurgeryBedStructure;
import com.github.toranaustrene.techmagic.init.TechmagicModBlockEntities;

import javax.annotation.Nullable;

/**
 * Every Surgical Frame has one of these. In a formed Surgery Bed, all four point at the controller (the frame the
 * scanner was used on), which holds the operation plan: one staged implant per body slot, plus which installed
 * implants to take out. Operations run on FE: power can go into any of the four frames and is stored in the controller.
 */
public class SurgicalFrameBlockEntity extends BlockEntity implements Container {
	@Nullable
	private BlockPos controllerPos;
	/** Set only on the controller. */
	@Nullable
	private SurgeryBedStructure.Layout layout;
	private final NonNullList<ItemStack> staged = NonNullList.withSize(ImplantSlot.COUNT, ItemStack.EMPTY);
	/** Bit i set = remove the implant in body slot i (when nothing is staged for that slot). */
	private int removalMarks;

	public static final int ENERGY_CAPACITY = 200_000;
	public static final int MAX_RECEIVE = 1_000;
	/** Only the controller's buffer is used; other frames hand theirs over when the bed is formed. */
	private final MachineEnergyStorage energy = new MachineEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, 0, this::setChanged);

	/** ContainerData indices for the operation menu. Vanilla syncs 16-bit values, so energy is split in two. */
	public static final int DATA_MARKS = 0;
	public static final int DATA_ENERGY_LOW = 1;
	public static final int DATA_ENERGY_HIGH = 2;
	public static final int DATA_COST_PER_IMPLANT = 3;
	public static final int DATA_COUNT = 4;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case DATA_MARKS -> removalMarks;
				case DATA_ENERGY_LOW -> energy.getEnergyStored() & 0xFFFF;
				case DATA_ENERGY_HIGH -> (energy.getEnergyStored() >>> 16) & 0xFFFF;
				case DATA_COST_PER_IMPLANT -> costPerImplant();
				default -> 0;
			};
		}

		@Override
		public void set(int index, int value) {
		}

		@Override
		public int getCount() {
			return DATA_COUNT;
		}
	};

	/**
	 * What cables and generators see on every frame: it feeds the controller's buffer while the bed is formed and
	 * accepts nothing otherwise.
	 */
	private final IEnergyStorage energyHandler = new IEnergyStorage() {
		@Override
		public int receiveEnergy(int maxReceive, boolean simulate) {
			SurgicalFrameBlockEntity controller = controller();
			return controller != null ? controller.energy.receiveEnergy(maxReceive, simulate) : 0;
		}

		@Override
		public int extractEnergy(int maxExtract, boolean simulate) {
			return 0;
		}

		@Override
		public int getEnergyStored() {
			SurgicalFrameBlockEntity controller = controller();
			return controller != null ? controller.energy.getEnergyStored() : 0;
		}

		@Override
		public int getMaxEnergyStored() {
			return controller() != null ? ENERGY_CAPACITY : 0;
		}

		@Override
		public boolean canExtract() {
			return false;
		}

		@Override
		public boolean canReceive() {
			return controller() != null;
		}
	};

	public SurgicalFrameBlockEntity(BlockPos pos, BlockState state) {
		super(TechmagicModBlockEntities.SURGICAL_FRAME.get(), pos, state);
	}

	public void link(BlockPos controllerPos, @Nullable SurgeryBedStructure.Layout layout) {
		this.controllerPos = controllerPos;
		this.layout = layout;
		setChanged();
	}

	public void unlink() {
		this.controllerPos = null;
		this.layout = null;
		this.removalMarks = 0;
		setChanged();
	}

	public boolean isController() {
		return layout != null && worldPosition.equals(controllerPos);
	}

	@Nullable
	public SurgeryBedStructure.Layout layout() {
		return layout;
	}

	/** The controller of the Surgery Bed this frame belongs to, or null if it isn't part of one. */
	@Nullable
	public SurgicalFrameBlockEntity controller() {
		// An unformed frame isn't part of a bed, even if it still remembers one.
		if (controllerPos == null || level == null || !getBlockState().getValue(SurgicalFrameBlock.FORMED))
			return null;
		return level.getBlockEntity(controllerPos) instanceof SurgicalFrameBlockEntity controller && controller.isController() ? controller : null;
	}

	public ContainerData data() {
		return data;
	}

	/** The energy capability exposed on every side of every frame. */
	public IEnergyStorage energyHandler() {
		return energyHandler;
	}

	public MachineEnergyStorage energy() {
		return energy;
	}

	/** Moves this frame's stored FE into the controller (when a bed is formed), keeping whatever doesn't fit. */
	public void giveEnergyTo(SurgicalFrameBlockEntity controller) {
		if (controller == this)
			return;
		energy.consume(controller.energy.generate(energy.getEnergyStored()));
	}

	public static int costPerImplant() {
		return Config.SURGERY_ENERGY_PER_IMPLANT.get();
	}

	public boolean isMarkedForRemoval(ImplantSlot slot) {
		return (removalMarks & (1 << slot.ordinal())) != 0;
	}

	public void toggleRemovalMark(ImplantSlot slot) {
		removalMarks ^= 1 << slot.ordinal();
		setChanged();
	}

	/** How many body slots an operation on this player would change. */
	public int plannedChanges(Player player) {
		Implants body = ImplantEffects.implants(player);
		int changes = 0;
		for (ImplantSlot slot : ImplantSlot.VALUES)
			if (ImplantItem.fits(getItem(slot.ordinal()), slot) || (isMarkedForRemoval(slot) && !body.get(slot).isEmpty()))
				changes++;
		return changes;
	}

	/** True if lying down would change anything for this player. */
	public boolean hasWorkFor(Player player) {
		return plannedChanges(player) > 0;
	}

	/** FE the operation on this player would use. */
	public int operationCost(Player player) {
		return plannedChanges(player) * costPerImplant();
	}

	public boolean canAfford(Player player) {
		return energy.getEnergyStored() >= operationCost(player);
	}

	/**
	 * Carries out the operation plan on the player: staged implants go in (swapping out whatever was there), marked
	 * slots without a staged implant are emptied. Anything taken out goes into the player's inventory, or is dropped if
	 * it's full. Uses {@link #operationCost} FE (callers check {@link #canAfford} first). The plan is cleared afterwards.
	 * Returns how many slots changed.
	 */
	public int operateOn(Player player) {
		energy.consume(operationCost(player));
		Implants body = ImplantEffects.implants(player);
		int changed = 0;
		for (ImplantSlot slot : ImplantSlot.VALUES) {
			ItemStack incoming = getItem(slot.ordinal());
			ItemStack outgoing = body.get(slot);
			if (ImplantItem.fits(incoming, slot)) {
				body.set(slot, incoming);
				staged.set(slot.ordinal(), ItemStack.EMPTY);
			} else if (isMarkedForRemoval(slot) && !outgoing.isEmpty()) {
				body.set(slot, ItemStack.EMPTY);
			} else {
				continue;
			}
			changed++;
			if (!outgoing.isEmpty() && !player.getInventory().add(outgoing))
				player.drop(outgoing, false);
		}
		removalMarks = 0;
		setChanged();
		ImplantEffects.apply(player);
		return changed;
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		controllerPos = NbtUtils.readBlockPos(tag, "controller").orElse(null);
		layout = null;
		if (tag.contains("bedHead")) {
			BlockPos head = NbtUtils.readBlockPos(tag, "bedHead").orElse(null);
			BlockPos foot = NbtUtils.readBlockPos(tag, "bedFoot").orElse(null);
			Direction facing = Direction.byName(tag.getString("bedFacing"));
			if (head != null && foot != null && facing != null)
				layout = new SurgeryBedStructure.Layout(head, foot, facing);
		}
		staged.replaceAll(stack -> ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, staged, registries);
		removalMarks = tag.getInt("removalMarks");
		if (tag.contains("energy"))
			energy.deserializeNBT(registries, tag.get("energy"));
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (controllerPos != null)
			tag.put("controller", NbtUtils.writeBlockPos(controllerPos));
		if (layout != null) {
			tag.put("bedHead", NbtUtils.writeBlockPos(layout.head()));
			tag.put("bedFoot", NbtUtils.writeBlockPos(layout.foot()));
			tag.putString("bedFacing", layout.facing().getName());
		}
		ContainerHelper.saveAllItems(tag, staged, registries);
		tag.putInt("removalMarks", removalMarks);
		tag.put("energy", energy.serializeNBT(registries));
	}

	// --- Container: the staged implants, one per body slot.

	@Override
	public int getContainerSize() {
		return ImplantSlot.COUNT;
	}

	@Override
	public boolean isEmpty() {
		return staged.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int index) {
		return staged.get(index);
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		ItemStack result = ContainerHelper.removeItem(staged, index, count);
		if (!result.isEmpty())
			setChanged();
		return result;
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		return ContainerHelper.takeItem(staged, index);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		staged.set(index, stack);
		setChanged();
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean canPlaceItem(int index, ItemStack stack) {
		return ImplantItem.fits(stack, ImplantSlot.VALUES[index]);
	}

	@Override
	public boolean stillValid(Player player) {
		return getBlockState().getValue(SurgicalFrameBlock.FORMED) && Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void clearContent() {
		staged.replaceAll(stack -> ItemStack.EMPTY);
		setChanged();
	}
}
