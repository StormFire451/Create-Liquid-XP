package dev.liquidxp;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue DRAIN_PER_TICK = BUILDER
            .comment("Max XP points the XP Drain Plate takes from EACH standing player per tick (20 ticks = 1 second).",
                    "1 XP point = 1 mB of Liquid XP.")
            .defineInRange("drainPerTick", 50, 1, 100000);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
