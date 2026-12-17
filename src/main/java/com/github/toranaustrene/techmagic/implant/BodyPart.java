package com.github.toranaustrene.techmagic.implant;

/** The kinds of body part an implant can replace. Each {@link ImplantSlot} is one of these. */
public enum BodyPart {
	EYE,
	ARM,
	LEG,
	HEART,
	STOMACH;

	public String translationKey() {
		return "implant.techmagic.part." + name().toLowerCase();
	}
}
