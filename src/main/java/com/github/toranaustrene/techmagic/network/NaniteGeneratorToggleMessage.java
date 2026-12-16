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
import com.github.toranaustrene.techmagic.block.entity.NaniteGeneratorBlockEntity;
import com.github.toranaustrene.techmagic.procedures.NaniteGeneratorUpdateTickProcedure;
import com.github.toranaustrene.techmagic.world.inventory.NaniteGeneratorGuiMenu;

/** Sent by the client when the on/off button in the Nanite Generator GUI is clicked. */
public record NaniteGeneratorToggleMessage(BlockPos pos) implements CustomPacketPayload {
	public static final Type<NaniteGeneratorToggleMessage> TYPE = new Type<>(
			ResourceLocation.fromNamespaceAndPath(TechMagic.MODID, "nanite_generator_toggle"));

	public static final StreamCodec<FriendlyByteBuf, NaniteGeneratorToggleMessage> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, NaniteGeneratorToggleMessage::pos,
			NaniteGeneratorToggleMessage::new);

	@Override
	public Type<NaniteGeneratorToggleMessage> type() {
		return TYPE;
	}

	public static void handleData(final NaniteGeneratorToggleMessage message, final IPayloadContext context) {
		context.enqueueWork(() -> {
			Player player = context.player();
			BlockPos pos = message.pos;
			// Only accept toggles for the generator whose menu this player actually has open.
			if (!(player.containerMenu instanceof NaniteGeneratorGuiMenu menu) || menu.x != pos.getX() || menu.y != pos.getY() || menu.z != pos.getZ())
				return;
			Level world = player.level();
			if (!world.hasChunkAt(pos))
				return;
			if (world.getBlockEntity(pos) instanceof NaniteGeneratorBlockEntity generator) {
				generator.setEnabled(!generator.isEnabled());
				NaniteGeneratorUpdateTickProcedure.execute(world, pos.getX(), pos.getY(), pos.getZ());
			}
		});
	}
}
