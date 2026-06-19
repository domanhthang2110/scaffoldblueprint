package com.yukami.scaffoldblueprint.config;

import com.mojang.logging.LogUtils;
import dev.architectury.platform.Platform;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ScaffoldBlueprintConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Path CONFIG_PATH = Platform.getConfigFolder().resolve("scaffoldblueprint.properties");
    private static final String MAX_BLOCKS_KEY = "max_scaffolding_blocks";
    private static final String CONSUME_BLUEPRINT_KEY = "consume_blueprint_after_placing";
    private static final int DEFAULT_MAX_BLOCKS = 128;
    private static final int MIN_MAX_BLOCKS = 1;
    private static final int MAX_MAX_BLOCKS = 32768;

    private static int maxScaffoldingBlocks = DEFAULT_MAX_BLOCKS;
    private static boolean consumeBlueprintAfterPlacing = true;

    private ScaffoldBlueprintConfig() {
    }

    public static void load() {
        if (Files.notExists(CONFIG_PATH)) {
            writeDefaultConfig();
            return;
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
            properties.load(reader);
            String configuredValue = properties.getProperty(MAX_BLOCKS_KEY, Integer.toString(DEFAULT_MAX_BLOCKS));
            int parsedValue = Integer.parseInt(configuredValue.trim());
            maxScaffoldingBlocks = Math.clamp(parsedValue, MIN_MAX_BLOCKS, MAX_MAX_BLOCKS);
            consumeBlueprintAfterPlacing = Boolean.parseBoolean(
                    properties.getProperty(CONSUME_BLUEPRINT_KEY, "true").trim()
            );

            if (maxScaffoldingBlocks != parsedValue) {
                LOGGER.warn("{} must be between {} and {}; using {}",
                        MAX_BLOCKS_KEY, MIN_MAX_BLOCKS, MAX_MAX_BLOCKS, maxScaffoldingBlocks);
            }
        } catch (IOException | NumberFormatException exception) {
            maxScaffoldingBlocks = DEFAULT_MAX_BLOCKS;
            LOGGER.warn("Could not read {}; using the default limit of {}",
                    CONFIG_PATH, DEFAULT_MAX_BLOCKS, exception);
        }
    }

    public static int getMaxScaffoldingBlocks() {
        return maxScaffoldingBlocks;
    }

    public static boolean shouldConsumeBlueprintAfterPlacing() {
        return consumeBlueprintAfterPlacing;
    }

    private static void writeDefaultConfig() {
        String contents = """
                # Maximum connected scaffolding blocks one blueprint can copy or retract.
                # Valid range: 1-32768. Restart the game or server after changing this value.
                max_scaffolding_blocks=128

                # If true, successful placement consumes the saved design and leaves an empty blueprint.
                consume_blueprint_after_placing=true
                """;

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, contents, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            LOGGER.warn("Could not create default config at {}", CONFIG_PATH, exception);
        }
    }
}
