package dev.entityrendercontrol;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PreferencesTest {
    @TempDir Path directory;

    @Test
    void startsEnabledWithAllTypesVisible() {
        var preferences = Preferences.load(directory.resolve("missing.json"));
        assertTrue(preferences.enabled);
        assertTrue(preferences.hidden().isEmpty());
        assertEquals(Preferences.DEFAULT, preferences.active);
    }

    @Test
    void preservesInactiveProfilesAndUnknownTypesWhenDisabled() {
        Path path = directory.resolve("config/entity-render-control.json");
        var preferences = new Preferences();
        preferences.hidden().add("minecraft:zombie");
        preferences.profiles.put("Granja", new TreeSet<>(Set.of("removed_mod:example")));
        preferences.active = "Granja";
        preferences.enabled = false;
        assertTrue(preferences.save(path));

        var restored = Preferences.load(path);
        assertFalse(restored.enabled);
        assertEquals("Granja", restored.active);
        assertEquals(Set.of("removed_mod:example"), restored.hidden());
        assertEquals(Set.of("minecraft:zombie"), restored.profiles.get(Preferences.DEFAULT));

        restored.enabled = true;
        assertTrue(restored.save(path));
        var enabled = Preferences.load(path);
        assertTrue(enabled.enabled);
        assertEquals(restored.profiles, enabled.profiles);
    }

    @Test
    void fallsBackToDefaultIfActiveProfileWasRemoved() throws Exception {
        Path path = directory.resolve("settings.json");
        Files.writeString(path, """
                {"enabled":true,"active":"missing","profiles":{"broken":null,"valid":["minecraft:item"]}}
                """);
        var preferences = Preferences.load(path);
        assertEquals(Preferences.DEFAULT, preferences.active);
        assertTrue(preferences.hidden().isEmpty());
        assertFalse(preferences.profiles.containsKey("broken"));
        assertEquals(Set.of("minecraft:item"), preferences.profiles.get("valid"));
    }

    @Test
    void onlyChangesMatchingTypes() {
        var prefs = new Preferences();
        prefs.hidden().add("cow");
        prefs.setHidden(Set.of("zombie", "husk"), true);
        assertEquals(Set.of("cow", "zombie", "husk"), prefs.hidden());
        prefs.setHidden(Set.of("husk"), false);
        assertEquals(Set.of("cow", "zombie"), prefs.hidden());
    }

    @Test
    void oldProfilesSupportIndependentLimits() throws Exception {
        Path path = directory.resolve("old.json");
        Files.writeString(path, """
                {"profiles":{"Default":["minecraft:item"]}}
                """);
        var prefs = Preferences.load(path);
        assertTrue(prefs.limits().isEmpty());
        prefs.limits().put("cow", 32);
        prefs.storeProfile("copy", false);
        assertEquals(32, prefs.limits().get("cow"));
        prefs.limits().put("cow", 16);
        prefs.storeProfile("farm", true);
        assertTrue(prefs.save(path));
        var restored = Preferences.load(path);
        assertEquals(16, restored.limits().get("cow"));
        assertFalse(restored.distances.containsKey("copy"));
        restored.removeActive();
        assertFalse(restored.distances.containsKey("farm"));
        assertEquals(32, restored.limits().get("cow"));
        assertTrue(restored.hidden().contains("minecraft:item"));
    }

    @Test
    void includesExactRangeBoundary() {
        assertFalse(Preferences.beyond(16, 255));
        assertFalse(Preferences.beyond(16, 256));
        assertTrue(Preferences.beyond(16, 256.01));
    }
}
