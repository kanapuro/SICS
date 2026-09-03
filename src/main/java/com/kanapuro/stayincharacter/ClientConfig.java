package com.kanapuro.stayincharacter;

import net.neoforged.neoforge.common.ModConfigSpec;

final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static final ModConfigSpec.BooleanValue SHOW_STATUSES = BUILDER
            .comment("Whether IC/OOC markers are visible on nameplates, in chat, and in the tab list.")
            .define("showStatuses", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {
    }
}
