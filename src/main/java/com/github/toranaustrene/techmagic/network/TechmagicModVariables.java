package com.github.toranaustrene.techmagic.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;

import com.github.toranaustrene.techmagic.TechMagic;

public class TechmagicModVariables {
	public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
			TechMagic.MODID);

	// Replaces the old Forge "player_variables" capability. copyOnDeath() keeps the value across respawns, like the old Clone handler did.
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerVariables>> PLAYER_VARIABLES = ATTACHMENT_TYPES.register(
			"player_variables", () -> AttachmentType.serializable(PlayerVariables::new).copyOnDeath().build());

	@EventBusSubscriber(modid = TechMagic.MODID)
	public static class EventBusVariableHandlers {
		@SubscribeEvent
		public static void onPlayerLoggedInSyncPlayerVariables(PlayerEvent.PlayerLoggedInEvent event) {
			if (event.getEntity() instanceof ServerPlayer player)
				player.getData(PLAYER_VARIABLES).syncPlayerVariables(player);
		}

		@SubscribeEvent
		public static void onPlayerRespawnedSyncPlayerVariables(PlayerEvent.PlayerRespawnEvent event) {
			if (event.getEntity() instanceof ServerPlayer player)
				player.getData(PLAYER_VARIABLES).syncPlayerVariables(player);
		}

		@SubscribeEvent
		public static void onPlayerChangedDimensionSyncPlayerVariables(PlayerEvent.PlayerChangedDimensionEvent event) {
			if (event.getEntity() instanceof ServerPlayer player)
				player.getData(PLAYER_VARIABLES).syncPlayerVariables(player);
		}

		@SubscribeEvent
		public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
			if (event.getEntity() instanceof ServerPlayer player) {
				MapVariables mapdata = MapVariables.get(player.level());
				WorldVariables worlddata = WorldVariables.get(player.level());
				PacketDistributor.sendToPlayer(player, new SavedDataSyncMessage(0, mapdata.save(new CompoundTag(), player.registryAccess())));
				PacketDistributor.sendToPlayer(player, new SavedDataSyncMessage(1, worlddata.save(new CompoundTag(), player.registryAccess())));
			}
		}

		@SubscribeEvent
		public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
			if (event.getEntity() instanceof ServerPlayer player) {
				WorldVariables worlddata = WorldVariables.get(player.level());
				PacketDistributor.sendToPlayer(player, new SavedDataSyncMessage(1, worlddata.save(new CompoundTag(), player.registryAccess())));
			}
		}
	}

	public static class WorldVariables extends SavedData {
		public static final String DATA_NAME = "techmagic_worldvars";

		public static WorldVariables load(CompoundTag tag, HolderLookup.Provider registries) {
			WorldVariables data = new WorldVariables();
			data.read(tag);
			return data;
		}

		public void read(CompoundTag nbt) {
		}

		@Override
		public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
			return nbt;
		}

		public void syncData(LevelAccessor world) {
			this.setDirty();
			if (world instanceof ServerLevel level)
				PacketDistributor.sendToPlayersInDimension(level, new SavedDataSyncMessage(1, this.save(new CompoundTag(), level.registryAccess())));
		}

		static WorldVariables clientSide = new WorldVariables();

		public static WorldVariables get(LevelAccessor world) {
			if (world instanceof ServerLevel level) {
				return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(WorldVariables::new, WorldVariables::load, null), DATA_NAME);
			} else {
				return clientSide;
			}
		}
	}

	public static class MapVariables extends SavedData {
		public static final String DATA_NAME = "techmagic_mapvars";

		public static MapVariables load(CompoundTag tag, HolderLookup.Provider registries) {
			MapVariables data = new MapVariables();
			data.read(tag);
			return data;
		}

		public void read(CompoundTag nbt) {
		}

		@Override
		public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
			return nbt;
		}

		public void syncData(LevelAccessor world) {
			this.setDirty();
			if (world instanceof Level level && !level.isClientSide())
				PacketDistributor.sendToAllPlayers(new SavedDataSyncMessage(0, this.save(new CompoundTag(), level.registryAccess())));
		}

		static MapVariables clientSide = new MapVariables();

		public static MapVariables get(LevelAccessor world) {
			if (world instanceof ServerLevelAccessor serverLevelAcc) {
				return serverLevelAcc.getLevel().getServer().getLevel(Level.OVERWORLD).getDataStorage()
						.computeIfAbsent(new SavedData.Factory<>(MapVariables::new, MapVariables::load, null), DATA_NAME);
			} else {
				return clientSide;
			}
		}
	}

	public record SavedDataSyncMessage(int dataType, CompoundTag data) implements CustomPacketPayload {
		public static final Type<SavedDataSyncMessage> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "saved_data_sync"));
		public static final StreamCodec<FriendlyByteBuf, SavedDataSyncMessage> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SavedDataSyncMessage::dataType,
				ByteBufCodecs.COMPOUND_TAG, SavedDataSyncMessage::data,
				SavedDataSyncMessage::new);

		@Override
		public Type<SavedDataSyncMessage> type() {
			return TYPE;
		}

		public static void handleData(final SavedDataSyncMessage message, final IPayloadContext context) {
			context.enqueueWork(() -> {
				if (message.dataType == 0) {
					MapVariables data = new MapVariables();
					data.read(message.data);
					MapVariables.clientSide = data;
				} else {
					WorldVariables data = new WorldVariables();
					data.read(message.data);
					WorldVariables.clientSide = data;
				}
			});
		}
	}

	public static class PlayerVariables implements INBTSerializable<CompoundTag> {
		public double Nanites = 0;

		public void syncPlayerVariables(Entity entity) {
			if (entity instanceof ServerPlayer serverPlayer)
				PacketDistributor.sendToPlayer(serverPlayer, new PlayerVariablesSyncMessage(this.serializeNBT(serverPlayer.registryAccess())));
		}

		@Override
		public CompoundTag serializeNBT(HolderLookup.Provider registries) {
			CompoundTag nbt = new CompoundTag();
			nbt.putDouble("Nanites", Nanites);
			return nbt;
		}

		@Override
		public void deserializeNBT(HolderLookup.Provider registries, CompoundTag nbt) {
			Nanites = nbt.getDouble("Nanites");
		}
	}

	public record PlayerVariablesSyncMessage(CompoundTag data) implements CustomPacketPayload {
		public static final Type<PlayerVariablesSyncMessage> TYPE = new Type<>(
				ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "player_variables_sync"));
		public static final StreamCodec<FriendlyByteBuf, PlayerVariablesSyncMessage> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.COMPOUND_TAG, PlayerVariablesSyncMessage::data,
				PlayerVariablesSyncMessage::new);

		@Override
		public Type<PlayerVariablesSyncMessage> type() {
			return TYPE;
		}

		public static void handleData(final PlayerVariablesSyncMessage message, final IPayloadContext context) {
			context.enqueueWork(() -> {
				Player player = context.player();
				player.getData(PLAYER_VARIABLES).deserializeNBT(player.registryAccess(), message.data);
			});
		}
	}
}
