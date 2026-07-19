package com.knifeswx.swxcoreprotect.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class ModConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue MAX_DAYS_HISTORY;
    public static final ForgeConfigSpec.IntValue MAX_RESULTS_PER_PAGE;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CONTAINER_TRACKING;
    public static final ForgeConfigSpec.BooleanValue ENABLE_BLOCK_TRACKING;
    public static final ForgeConfigSpec.EnumValue<StorageType> STORAGE_TYPE;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DEBUG_LOGGING;

    public enum StorageType {
        JSON("JSON - slow but simple, for small servers"),
        SQLITE("SQLite - fast database, recommended for active servers");

        private final String description;

        StorageType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    static {
        BUILDER.push("SWXCoreProtect Mini");

        MAX_DAYS_HISTORY = BUILDER
                .comment("Max days to keep history")
                .defineInRange("max_days_history", 30, 1, 365);

        MAX_RESULTS_PER_PAGE = BUILDER
                .comment("Max results per page")
                .defineInRange("max_results_per_page", 10, 5, 50);

        ENABLE_BLOCK_TRACKING = BUILDER
                .comment("Enable block tracking")
                .define("enable_block_tracking", true);

        ENABLE_CONTAINER_TRACKING = BUILDER
                .comment("Enable container tracking")
                .define("enable_container_tracking", true);

        STORAGE_TYPE = BUILDER
                .comment("Data storage type:",
                        "JSON - slow but simple, for small servers (<1000 actions/day)",
                        "SQLITE - fast database with indexing and caching, recommended",
                        "Default: SQLITE (10-100x faster than JSON at scale)")
                .defineEnum("storage_type", StorageType.SQLITE);

        ENABLE_DEBUG_LOGGING = BUILDER
                .comment("Enable verbose debug logging",
                        "Shows detailed info about SQLite, batch ops, and containers",
                        "Enable only when troubleshooting",
                        "Default: false")
                .define("enable_debug_logging", false);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}
