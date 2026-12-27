package com.kanapuro.stayincharacter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

final class ClientConfig {
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("stayincharacter-client.properties");

    private static boolean showStatuses = true;

    private ClientConfig() {
    }

    static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(CONFIG_PATH)) {
            properties.load(input);
            showStatuses = Boolean.parseBoolean(properties.getProperty("showStatuses", "true"));
        } catch (IOException exception) {
            StayInCharacter.LOGGER.warn("Could not read client config {}", CONFIG_PATH, exception);
        }
    }

    static boolean showStatuses() {
        return showStatuses;
    }

    static void setShowStatuses(boolean visible) {
        showStatuses = visible;
        save();
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("showStatuses", Boolean.toString(showStatuses));

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (OutputStream output = Files.newOutputStream(CONFIG_PATH)) {
                properties.store(output, "Stay In Character client settings");
            }
        } catch (IOException exception) {
            StayInCharacter.LOGGER.warn("Could not save client config {}", CONFIG_PATH, exception);
        }
    }
}
