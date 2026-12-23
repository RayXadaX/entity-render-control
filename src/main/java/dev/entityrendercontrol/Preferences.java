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

    Map<String, Map<String, Integer>> distances = new LinkedHashMap<>();

    Map<String, Integer> limits() {
        return distances.computeIfAbsent(active, key -> new LinkedHashMap<>());
    }

    void storeProfile(String name, boolean rename) {
        var types = new TreeSet<>(hidden());
        var ranges = new LinkedHashMap<>(limits());
        if (rename) {
            removeActive();
        }
        profiles.put(name, types);
        distances.put(name, ranges);
        active = name;
    }

    void removeActive() {
        profiles.remove(active);
        distances.remove(active);
        active = DEFAULT;
    }

    void setHidden(java.util.Collection<String> ids, boolean hide) {
        if (hide) hidden().addAll(ids);
        else hidden().removeAll(ids);
    }

    static boolean beyond(int blocks, double squaredDistance) {
        return squaredDistance > (double) blocks * blocks;
    }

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
            if (data.distances == null) data.distances = new LinkedHashMap<>();
            data.distances.keySet().retainAll(data.profiles.keySet());
            data.distances.values().removeIf(java.util.Objects::isNull);
            data.distances.values().forEach(map -> map.values().removeIf(n -> n == null || n <= 0));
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
