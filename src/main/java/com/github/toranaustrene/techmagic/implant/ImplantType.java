package com.github.toranaustrene.techmagic.implant;

import com.github.toranaustrene.techmagic.Config;

/**
 * What an implant does, and which body part it replaces. Strengths come from the "implants" section of the config and
 * are per implant: two arms with the same implant give twice the bonus. The effects are applied in {@link ImplantEffects}.
 */
public enum ImplantType {
	/** Permanent night vision (no particles or HUD icon). One eye is enough. */
	NIGHT_VISION_EYE(BodyPart.EYE),
	/** Adds attack damage. */
	STRENGTH_ARM(BodyPart.ARM),
	/** Adds block breaking speed, as a fraction. */
	MINING_SPEED_ARM(BodyPart.ARM),
	/** Held tools harvest as if they were this many tiers higher (wood/gold -> stone -> iron -> diamond -> netherite). */
	MINING_LEVEL_ARM(BodyPart.ARM),
	/** Adds movement speed, as a fraction. */
	SPEED_LEG(BodyPart.LEG),
	/** Adds jump strength and safe fall distance. */
	JUMP_LEG(BodyPart.LEG),
	/** Adds max health. */
	SYNTHETIC_HEART(BodyPart.HEART),
	/** Food gives this fraction more nutrition and saturation. */
	ENHANCED_STOMACH(BodyPart.STOMACH);

	private final BodyPart part;

	ImplantType(BodyPart part) {
		this.part = part;
	}

	public BodyPart part() {
		return part;
	}

	public static double strengthDamage() {
		return Config.HYDRAULIC_ARM_DAMAGE.get();
	}

	public static double miningSpeedBonus() {
		return Config.EXCAVATOR_ARM_SPEED.get();
	}

	public static int miningLevelBonus() {
		return Config.TEMPERED_ARM_TIERS.get();
	}

	public static double speedBonus() {
		return Config.SERVO_LEG_SPEED.get();
	}

	public static double jumpBonus() {
		return Config.SPRING_LEG_JUMP.get();
	}

	public static double safeFallBonus() {
		return Config.SPRING_LEG_SAFE_FALL.get();
	}

	public static double heartHealth() {
		return Config.SYNTHETIC_HEART_HEALTH.get();
	}

	public static double stomachBonus() {
		return Config.BIOREACTOR_STOMACH_BONUS.get();
	}

	/** Values for this implant's tooltip line ({@code item.techmagic.<id>.desc}), formatted for display. */
	public Object[] tooltipArgs() {
		return switch (this) {
			case NIGHT_VISION_EYE -> new Object[0];
			case STRENGTH_ARM -> new Object[] { number(strengthDamage()) };
			case MINING_SPEED_ARM -> new Object[] { percent(miningSpeedBonus()) };
			case MINING_LEVEL_ARM -> new Object[] { miningLevelBonus() };
			case SPEED_LEG -> new Object[] { percent(speedBonus()) };
			case JUMP_LEG -> new Object[] { number(jumpBonus()), number(safeFallBonus()) };
			case SYNTHETIC_HEART -> new Object[] { number(heartHealth() / 2) };
			case ENHANCED_STOMACH -> new Object[] { percent(stomachBonus()) };
		};
	}

	/** 2.0 -> "2", 2.5 -> "2.5". */
	private static String number(double value) {
		return value == Math.rint(value) ? Long.toString((long) value) : String.valueOf(Math.round(value * 100) / 100.0);
	}

	private static String percent(double fraction) {
		return number(fraction * 100);
	}
}
