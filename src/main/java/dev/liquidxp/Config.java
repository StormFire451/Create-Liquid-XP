package dev.liquidxp;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue DRAIN_PER_TICK = BUILDER
            .comment("Max XP points the XP Drain Plate takes from EACH standing player per tick (20 ticks = 1 second).",
                    "1 XP point = 1 mB of Liquid XP.")
            .defineInRange("drainPerTick", 50, 1, 100000);

    public static final ModConfigSpec.BooleanValue RESCALE_NUGGET_SOURCES = BUILDER
            .comment("Nuggets of Experience are worth 111 XP instead of Create's 3, so this cuts every source of nuggets",
                    "(Create processing recipes such as crushing, and every loot table) by 3/111. Each source then",
                    "gives the same XP on average as before, just as fewer, bigger nuggets. Applies on the next /reload.")
            .define("rescaleNuggetSources", true);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
