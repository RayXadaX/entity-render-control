package dev.entityrendercontrol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class Preferences {
    static final String DEFAULT = "Default";
    private static final Logger LOGGER = LoggerFactory.getLogger("Entity Render Control");
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();

    boolean enabled = true;
    String active = DEFAULT;
    Map<String, Set<String>> profiles = new LinkedHashMap<>(Map.of(DEFAULT, new TreeSet<>()));

    Set<String> hidden() {
        return profiles.get(active);
    }

    static Preferences load(Path path) {
        if (Files.notExists(path)) {
            return new Preferences();
        }
        try (var reader = Files.newBufferedReader(path)) {
            Preferences data = JSON.fromJson(reader, Preferences.class);
            if (data == null || data.profiles == null) {
                return new Preferences();
            }
            data.profiles.entrySet().removeIf(entry -> entry.getKey().isBlank() || entry.getValue() == null);
            data.profiles.putIfAbsent(DEFAULT, new TreeSet<>());
            if (!data.profiles.containsKey(data.active)) {
                data.active = DEFAULT;
            }
            return data;
        } catch (IOException | RuntimeException ex) {
            LOGGER.warn("Could not read {}", path, ex);
            return new Preferences();
        }
    }

    boolean save(Path path) {
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), "entity-render-control-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) {
                JSON.toJson(this, writer);
            }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException ex) {
            LOGGER.error("Could not save {}", path, ex);
            return false;
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ex) {
                    LOGGER.warn("Could not clean up {}", temporary, ex);
                }
            }
        }
    }
}
