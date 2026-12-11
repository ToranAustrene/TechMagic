
package com.github.toranaustrene.techmagic.network;

import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.procedures.NaniteGeneratorUpdateTickProcedure;

public record NaniteGeneratorGuiSlotMessage(int slotID, int x, int y, int z, int changeType, int meta) implements CustomPacketPayload {
	public static final Type<NaniteGeneratorGuiSlotMessage> TYPE = new Type<>(
			ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "nanite_generator_gui_slots"));

	public static final StreamCodec<FriendlyByteBuf, NaniteGeneratorGuiSlotMessage> STREAM_CODEC = StreamCodec.of(
			(buffer, message) -> {
				buffer.writeInt(message.slotID);
				buffer.writeInt(message.x);
				buffer.writeInt(message.y);
				buffer.writeInt(message.z);
				buffer.writeInt(message.changeType);
				buffer.writeInt(message.meta);
			},
			buffer -> new NaniteGeneratorGuiSlotMessage(buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt(),
					buffer.readInt()));

	@Override
	public Type<NaniteGeneratorGuiSlotMessage> type() {
		return TYPE;
	}

	public static void handleData(final NaniteGeneratorGuiSlotMessage message, final IPayloadContext context) {
		context.enqueueWork(() -> handleSlotAction(context.player(), message.slotID, message.changeType, message.meta, message.x, message.y, message.z))
				.exceptionally(e -> {
					context.connection().disconnect(net.minecraft.network.chat.Component.literal(e.getMessage()));
					return null;
				});
	}

	public static void handleSlotAction(Player entity, int slotID, int changeType, int meta, int x, int y, int z) {
		Level world = entity.level();
		// security measure to prevent arbitrary chunk generation
		if (!world.hasChunkAt(new BlockPos(x, y, z)))
			return;
		// Any change to the inputs or the injector slot can start or stop the generator.
		if (changeType == 0) {
			NaniteGeneratorUpdateTickProcedure.execute(world, x, y, z);
		}
	}
}
