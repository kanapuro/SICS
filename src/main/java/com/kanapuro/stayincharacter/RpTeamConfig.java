package com.kanapuro.stayincharacter;

import net.neoforged.neoforge.common.ModConfigSpec;

final class RpTeamConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static final ModConfigSpec.ConfigValue<String> ROLEPLAY_TEAM = BUILDER
            .comment("The internal vanilla /team name whose members may use IC/OOC status.")
            .define("roleplayTeam", "roleplay");

    static final ModConfigSpec SPEC = BUILDER.build();

    private RpTeamConfig() {
    }
}
