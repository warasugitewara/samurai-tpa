package com.warasugitewara.samuraitpa;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TpaConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue REQUEST_TIMEOUT_SECONDS;
    public static final ModConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue PVP_RESTRICT_SECONDS;
    public static final ModConfigSpec.IntValue POISON_SECONDS;
    public static final ModConfigSpec.IntValue POISON_AMPLIFIER;
    public static final ModConfigSpec.IntValue DARKNESS_SECONDS;
    public static final ModConfigSpec.IntValue DARKNESS_AMPLIFIER;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("tpa");
        REQUEST_TIMEOUT_SECONDS = b.comment("Seconds until a TPA request expires.")
                .defineInRange("requestTimeoutSeconds", 60, 1, 3600);
        COOLDOWN_SECONDS = b.comment("Cooldown (seconds) applied to the requester after a successful teleport. 0 = disabled.")
                .defineInRange("cooldownSeconds", 60, 0, 86400);
        PVP_RESTRICT_SECONDS = b.comment("Seconds after taking damage from another player during which the player cannot send requests or be teleported. 0 = disabled.")
                .defineInRange("pvpRestrictSeconds", 10, 0, 3600);
        b.pop();

        b.comment("Effects given to the requester right after a successful teleport.").push("cost");
        POISON_SECONDS = b.comment("Poison duration in seconds. 0 = disabled.")
                .defineInRange("poisonSeconds", 3, 0, 3600);
        POISON_AMPLIFIER = b.comment("Poison amplifier (0 = Poison I).")
                .defineInRange("poisonAmplifier", 0, 0, 255);
        DARKNESS_SECONDS = b.comment("Darkness duration in seconds. 0 = disabled.")
                .defineInRange("darknessSeconds", 3, 0, 3600);
        DARKNESS_AMPLIFIER = b.comment("Darkness amplifier (0 = level I).")
                .defineInRange("darknessAmplifier", 0, 0, 255);
        b.pop();

        SPEC = b.build();
    }

    private TpaConfig() {
    }
}
