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
    }

    static final ModConfigSpec SPEC = BUILDER.build();
}
