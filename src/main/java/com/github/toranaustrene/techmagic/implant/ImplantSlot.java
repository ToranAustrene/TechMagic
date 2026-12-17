package com.github.toranaustrene.techmagic.implant;

/** One replaceable body part on a player. Each slot holds at most one implant of the matching {@link BodyPart}. */
public enum ImplantSlot {
	LEFT_EYE(BodyPart.EYE),
	RIGHT_EYE(BodyPart.EYE),
	LEFT_ARM(BodyPart.ARM),
	RIGHT_ARM(BodyPart.ARM),
	LEFT_LEG(BodyPart.LEG),
	RIGHT_LEG(BodyPart.LEG),
	HEART(BodyPart.HEART),
	STOMACH(BodyPart.STOMACH);

	public static final ImplantSlot[] VALUES = values();
	public static final int COUNT = VALUES.length;

	private final BodyPart part;

	ImplantSlot(BodyPart part) {
		this.part = part;
	}

	public BodyPart part() {
		return part;
	}

	/** Stable name used for saving and for attribute modifier ids. */
	public String id() {
		return name().toLowerCase();
	}

	public String translationKey() {
		return "implant.techmagic.slot." + id();
	}

	public static ImplantSlot byId(String id) {
		for (ImplantSlot slot : VALUES)
			if (slot.id().equals(id))
				return slot;
		return null;
	}
}
