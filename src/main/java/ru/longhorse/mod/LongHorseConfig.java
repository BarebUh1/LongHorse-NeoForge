package ru.longhorse.mod;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common server configuration for Long Horse's world interaction.
 * The destructive finisher is disabled by default to protect existing builds.
 */
public final class LongHorseConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DESTRUCTIVE_SLAM;

    public static final ModConfigSpec SPEC;

    static {
        BUILDER.push("combat");
        DESTRUCTIVE_SLAM = BUILDER
                .comment("Allow Long Horse's heavy ground slams to break nearby blocks. Also requires mobGriefing.")
                .define("destructiveSlam", false);
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private LongHorseConfig() {}
}
