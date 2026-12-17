package com.github.toranaustrene.techmagic;

import net.neoforged.neoforge.common.ModConfigSpec;

/** TechMagic's common config (config/techmagic-common.toml). */
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public enum ShrineSpawnMode {
        /** Shrines generate on their own, scattered across the world. */
        FREE,
        /** Shrines generate as a building inside villages. */
        VILLAGE
    }

    static {
        BUILDER.comment("Nanite Shrine world generation. Changes apply to newly generated chunks the next time a world is loaded;",
                "set these before creating a world so its shrines stay consistent.").push("shrine");
    }

    public static final ModConfigSpec.EnumValue<ShrineSpawnMode> SHRINE_SPAWN_MODE = BUILDER
            .comment("Where Nanite Shrines generate.",
                    "VILLAGE: as a building inside villages (easy to find).",
                    "FREE: on their own, scattered across the surface (findable with /locate structure techmagic:nanite_shrine).")
            .defineEnum("spawnMode", ShrineSpawnMode.VILLAGE);

    public static final ModConfigSpec.DoubleValue SHRINE_SPAWN_RATE = BUILDER
            .comment("How common Nanite Shrines are, relative to villages. 0 disables them.",
                    "VILLAGE mode: roughly the fraction of villages that get a shrine (0.5 = about half; values above 1 count as 1).",
                    "FREE mode: how common shrines are compared with villages (0.5 = about half as common, 2 = twice as common).")
            .defineInRange("spawnRate", 0.5, 0.0, 10.0);

    static {
        BUILDER.pop();
        BUILDER.comment("Cybernetic implants. Strength changes apply to online players straight away, and to everyone else",
                "the next time they log in.").push("implants");
    }

    public static final ModConfigSpec.DoubleValue IMPLANT_LOOT_CHANCE = BUILDER
            .comment("Chance (0-1) that a dungeon, mineshaft, temple, stronghold or similar chest contains one random implant.",
                    "0 stops implants generating in chests. Only affects chests opened for the first time after the change.")
            .defineInRange("lootChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue HYDRAULIC_ARM_DAMAGE = BUILDER
            .comment("Attack damage each Hydraulic Arm adds (1 = half a heart).")
            .defineInRange("hydraulicArmDamage", 2.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue EXCAVATOR_ARM_SPEED = BUILDER
            .comment("Mining speed each Excavator Arm adds, as a fraction (0.25 = +25%).")
            .defineInRange("excavatorArmSpeed", 0.25, 0.0, 10.0);

    public static final ModConfigSpec.IntValue TEMPERED_ARM_TIERS = BUILDER
            .comment("Tool tiers each Tempered Arm adds when checking whether a block drops (wood/gold > stone > iron > diamond > netherite).")
            .defineInRange("temperedArmTiers", 1, 0, 4);

    public static final ModConfigSpec.DoubleValue SERVO_LEG_SPEED = BUILDER
            .comment("Movement speed each Servo Leg adds, as a fraction (0.1 = +10%).")
            .defineInRange("servoLegSpeed", 0.10, 0.0, 5.0);

    public static final ModConfigSpec.DoubleValue SPRING_LEG_JUMP = BUILDER
            .comment("Jump strength each Spring Leg adds (normal jump strength is 0.42; Jump Boost I is about +0.1).")
            .defineInRange("springLegJump", 0.10, 0.0, 2.0);

    public static final ModConfigSpec.DoubleValue SPRING_LEG_SAFE_FALL = BUILDER
            .comment("Blocks of extra safe fall distance each Spring Leg adds, so its higher jumps don't cause fall damage.")
            .defineInRange("springLegSafeFall", 1.0, 0.0, 64.0);

    public static final ModConfigSpec.DoubleValue SYNTHETIC_HEART_HEALTH = BUILDER
            .comment("Max health a Synthetic Heart adds (2 = one heart).")
            .defineInRange("syntheticHeartHealth", 10.0, 0.0, 1000.0);

    public static final ModConfigSpec.DoubleValue BIOREACTOR_STOMACH_BONUS = BUILDER
            .comment("Extra nutrition and saturation from food with a Bio-Reactor Stomach, as a fraction (0.5 = +50%).")
            .defineInRange("bioreactorStomachBonus", 0.5, 0.0, 10.0);

    public static final ModConfigSpec.IntValue SURGERY_ENERGY_PER_IMPLANT = BUILDER
            .comment("FE a Surgery Bed uses for each implant it installs, swaps or removes in one operation.",
                    "The bed stores up to 200000 FE, enough for a full 8-implant operation at the maximum.")
            .defineInRange("surgeryEnergyPerImplant", 20000, 0, 25000);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();
}
