# Entity Render Control

Control which entities Minecraft renders and how far away they remain visible. Set a different range for each entity type, save profiles for different worlds or farms, and suspend all filters with **F8**. This Fabric mod runs entirely on the client.

[Download 1.1.0 for Minecraft 26.4.1](https://github.com/RayXadaX/entity-render-control/releases/download/v1.1.0/entity-render-control-1.1.0%2B26.4.1.jar) · [Minecraft 26.3 release](https://github.com/RayXadaX/entity-render-control/releases/tag/v1.0.0) · [Changelog](CHANGELOG.md)

## Installation

1. Create a Minecraft Java Edition **26.4.1** profile with **Fabric Loader 0.20.1** or later and **Java 25**.
2. Remove any older Entity Render Control JAR from this instance. Place **Fabric API 0.170.1 or later for 26.4.1** and the Entity Render Control distribution JAR in the profile's `mods` folder. The project was built with Fabric API `0.170.1+26.4.1`.
3. Launch the Fabric profile. The server does not need the mod.

Existing 1.0.0 profiles load with their hidden types intact. Distance limits start at ∞, so Minecraft's usual rendering limits still apply.

## Controls

| Default key | Action |
| --- | --- |
| **F7** | Open the entity settings panel during gameplay. |
| **F8** | Suspend or resume the active profile's filters with a brief notification. |

Both bindings are configurable under **Options → Controls → Key Binds → Entity Render Control**. If Mod Menu is installed, you can also open the settings panel from the mod's entry.

### Filter a group

For example, search for `zombie`, check the matching types, then click **Hide listed**. Clear the search and select **Hidden** to review everything the profile hides.

Search by name or registry ID and combine category, mod and visibility filters. **Show listed** and **Hide listed** affect only matching rows. The visibility selector reflects the profile's manual settings even when F8 suspends filtering. **Reset profile** clears all hidden types and distances in the current profile, including IDs from uninstalled mods.

### Counts and distance limits

Each row shows loaded / blocked counts. The footer totals cover the entire client world. Counts refresh every ten ticks while the panel is open and measure the mod's rules before vanilla culling.

Click the blue distance field to cycle forward, right-click to cycle backward, or use the left and right arrow keys on a selected row. Choose 8–512 blocks in preset steps or ∞ for no additional limit. Distance is measured from the camera. Clicking elsewhere on the row toggles visibility without losing the limit. Manual hiding takes precedence. F8 suspends both rules.

### Profiles

In **Profiles**, use **Save copy** with a new name to duplicate the current settings. Use the selector to switch profiles. Custom profiles can be renamed or deleted. The global toggle is shared across profiles and persists between sessions. The interface is available in English and Spanish.

Settings take effect immediately and are saved to `config/entity-render-control.json` in the Minecraft instance.

## Rendering and compatibility

The mod filters the world entity list before vanilla culling and render-state extraction, skipping models, shadows, labels, equipment, and entity layers. The render-time check uses an in-memory map keyed by entity type. Entity simulation, collisions, sounds, and interactions continue normally.

Hiding the player type also hides first-person hands and held items. Inventory previews, block entities, particles, the HUD, and screen effects use separate rendering paths.

The mod has no direct OpenGL or Vulkan calls. Sodium, Nvidium, Voxy, Iris, Lithium, Entity Culling, ImmediatelyFast, Carpet, C2ME, and Mod Menu are optional. The Mod Menu integration compiles against 22.0.0-rc.3. Compatibility with those optional mods has not been tested as a matrix. Renderers that bypass Minecraft's standard entity extraction may bypass the filter.

## Building from source

Set `JAVA_HOME` to a JDK 25 installation and run the Gradle Wrapper.

| Task | Windows | Linux or macOS |
| --- | --- | --- |
| Build and test | `.\gradlew.bat build` | `./gradlew build` |
| Run tests | `.\gradlew.bat test` | `./gradlew test` |
| Launch the development client | `.\gradlew.bat runClient` | `./gradlew runClient` |

The project uses Gradle 9.9.4 and Fabric Loom 1.20.2. The installable JAR is generated in `build/libs/`. The separate `-sources.jar` is for developers.
