# Entity Render Control

A client-side Fabric mod for Minecraft Java Edition 26.3 that lets you hide individual entity types, save custom profiles, and toggle filters in-game. All entity types are visible by default.

## Installation

1. Create a Minecraft Java Edition **26.3** profile with **Fabric Loader 0.19.5** or later and **Java 25**.
2. Place **Fabric API for 26.3** and the Entity Render Control distribution JAR in the profile's `mods` folder. The project was built with Fabric API `0.166.0+26.3`.
3. Launch the Fabric profile. The server does not need the mod.

[Fabric's guide to Minecraft 26.3](https://www.fabricmc.net/2026/09/15/263.html)

## Controls

| Default key | Action |
| --- | --- |
| **F7** | Open the entity settings panel during gameplay. |
| **F8** | Suspend or resume the active profile's filters with a brief notification. |

Both bindings are configurable under **Options → Controls → Key Binds → Entity Render Control**. If Mod Menu is installed, you can also open the settings panel from the mod's entry.

Search by display name or registry ID, filter by category or mod namespace, and select a row to toggle that entity type. The list is sorted by display name and supports keyboard navigation. **Show all** and **Hide all** apply to every currently registered entity type, including entries outside the current search. **Reset** clears every hidden entry in the active profile, including IDs from uninstalled mods.

In **Profiles**, use **Save copy** with a new name to duplicate the current settings. Use the selector to switch profiles. Custom profiles can be renamed or deleted. The global toggle is shared across profiles and persists between sessions. The interface is available in English and Spanish.

Settings take effect immediately and are saved to `config/entity-render-control.json` in the Minecraft instance.

## Rendering and compatibility

The mod filters the world entity list before vanilla culling and render-state extraction, skipping models, shadows, labels, equipment, and entity layers. The render-time check uses an in-memory set of registered entity types. Entity simulation, collisions, sounds, and interactions continue normally.

Hiding the player type also hides first-person hands and held items. Inventory previews, block entities, particles, the HUD, and screen effects use separate rendering paths.

The mod has no direct OpenGL or Vulkan calls. Sodium, Nvidium, Voxy, Iris, Lithium, Entity Culling, ImmediatelyFast, Carpet, C2ME, and Mod Menu are optional. The Mod Menu integration compiles against 21.0.2. Compatibility with those optional mods has not been tested as a matrix. Renderers that bypass Minecraft's standard entity extraction may bypass the filter.

## Building from source

Set `JAVA_HOME` to a JDK 25 installation and run the Gradle Wrapper.

| Task | Windows | Linux or macOS |
| --- | --- | --- |
| Build and test | `.gradlew.bat build` | `./gradlew build` |
| Run tests | `.gradlew.bat test` | `./gradlew test` |
| Launch the development client | `.gradlew.bat runClient` | `./gradlew runClient` |

The project uses Gradle 9.6.0 and Fabric Loom 1.17.21. The installable JAR is generated in `build/libs/`. The separate `-sources.jar` is for developers.
