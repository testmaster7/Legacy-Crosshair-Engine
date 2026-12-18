# Legacy Crosshair Engine 1.1.3

## Fabric downloads

Install one JAR for your Minecraft version with Fabric API. Remove the older copy first. Mod Menu is optional. Minecraft’s language setting selects English, Spanish, French, German or Japanese. English is the fallback.

[26.4](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.4.jar) | [26.3](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.3.jar) | [26.2](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.2.jar) | [26.1.2](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.1.2.jar) | [26.1.1](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.1.1.jar) | [26.1](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.1.jar) | [1.21.11](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.11.jar) | [1.21.10](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.10.jar) | [1.21.9](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.9.jar) | [1.21.8](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.8.jar) | [1.21.7](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.7.jar) | [1.21.6](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.6.jar) | [1.21.5](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.5.jar) | [1.21.4](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.4.jar) | [1.21.3](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.3.jar) | [1.21.2](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.2.jar) | [1.21.1](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.1.jar) | [1.21](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.jar)

**Made by testmaster7** · [Discord](https://discord.gg/1989xcpvp) · [Fabric API](https://modrinth.com/mod/fabric-api/versions?l=fabric)

Press **K** in a world to open Legacy Crosshair Engine. Customize your crosshair, save up to seven named profiles and choose which combat information appears on your HUD.

## Changes in 1.1.3

Custom crosshairs now replace only the center sprite. Minecraft still renders the attack indicator and runs crosshair callbacks. Press **K** for settings. Use Exordium Fork with Exordium Crosshair off.

## Changes in 1.1.2

- Removed the Piercing and Multishot color override. Your held item no longer changes the crosshair color.
- Player highlighting uses the color selected under **Combat → Enemy**. Use the picker or paste a six-digit hex value, press Enter and click Apply.
- Moved the arrow stack counter to **Combat → Arrows**. The separate Indicator page has been removed.

## Also new since 1.0.0

- A Small preset, a red center guide in Draw and seven renameable profile slots. Existing drawings and the original five slots carry over.
- A thin pearl cooldown ring that fills clockwise and disappears when ready. Choose vanilla adaptive or a custom color.
- A movable arrow effect tracker with purple text and a transparent background. Enable it under **Combat → Arrows**, choose **Move tracker**, drag the sample and click Apply.
- A transparent settings screen with adjustable text, headings, outlines, background and accent colors, plus a new shark icon.

Arrow timers are estimates based on matching hits and local arrow data. They can differ from the server after milk, lag or modified effects. Check your server's rules before enabling the tracker.


Install **one JAR** matching your Minecraft Java version. Remove any older Legacy Crosshair Engine JAR from your mods folder first. Use Fabric Loader 0.20.1 or newer and the matching Fabric API. Use Java 21 for 1.21.x and Java 25 for 26.x.

|---|---|---|

Build checks covered compilation and Fabric pre-launch mixin application for every listed version. Full in-game testing across these versions is pending.

## Building from source

The Gradle project targets 1.21.11. The release builds use the target list in `ports/targets.json`. With a JDK 25 toolchain, Python 3.10+ and curl on the path, run `python ports/rebuild.py 1.21.11` from the repository root. Replace the version with any listed target. The script verifies downloaded dependencies and writes the JAR under `ports/build/<version>/`. Port variants share identical files. The older Fabric mappings use intermediary names in injection selectors.
