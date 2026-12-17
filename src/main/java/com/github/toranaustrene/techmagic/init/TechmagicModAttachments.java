package com.github.toranaustrene.techmagic.init;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.github.toranaustrene.techmagic.TechMagic;
import com.github.toranaustrene.techmagic.implant.Implants;

public class TechmagicModAttachments {
	public static final DeferredRegister<AttachmentType<?>> REGISTRY = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, TechMagic.MODID);

	/** A player's installed implants. They are part of the body, so they stay through death. */
	public static final DeferredHolder<AttachmentType<?>, AttachmentType<Implants>> IMPLANTS = REGISTRY.register("implants",
			() -> AttachmentType.serializable(Implants::new).copyOnDeath().build());
}
