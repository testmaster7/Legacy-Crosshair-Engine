# Legacy Crosshair Engine

Made by testmaster7 · [Discord](https://discord.gg/1989xcpvp) · [Latest release](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/tag/v2026.12.17)

## Fabric downloads

Choose one JAR for your exact Minecraft version. Remove any older copy from your mods folder. Install the matching [Fabric API](https://modrinth.com/mod/fabric-api). Use Java 21 for 1.21.x or Java 25 for 26.x.

[Mod Menu](https://modrinth.com/mod/modmenu) is optional. Open **Mods → Legacy Crosshair Engine → Configure** to change settings. The interface follows Minecraft’s language setting for Spanish, French, German and Japanese, with English as the fallback.

| Minecraft | Download |
| --- | --- |
| 26.4 | [Download 26.4](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.4.jar) |
| 26.3 | [Download 26.3](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.3.jar) |
| 26.2 | [Download 26.2](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.2.jar) |
| 26.1.2 | [Download 26.1.2](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.1.2.jar) |
| 26.1.1 | [Download 26.1.1](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.1.1.jar) |
| 26.1 | [Download 26.1](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B26.1.jar) |
| 1.21.11 | [Download 1.21.11](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.11.jar) |
| 1.21.10 | [Download 1.21.10](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.10.jar) |
| 1.21.9 | [Download 1.21.9](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.9.jar) |
| 1.21.8 | [Download 1.21.8](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.8.jar) |
| 1.21.7 | [Download 1.21.7](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.7.jar) |
| 1.21.6 | [Download 1.21.6](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.6.jar) |
| 1.21.5 | [Download 1.21.5](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.5.jar) |
| 1.21.4 | [Download 1.21.4](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.4.jar) |
| 1.21.3 | [Download 1.21.3](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.3.jar) |
| 1.21.2 | [Download 1.21.2](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.2.jar) |
| 1.21.1 | [Download 1.21.1](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.1.jar) |
| 1.21 | [Download 1.21](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v2026.12.17/legacy-crosshair-engine-1.1.4%2B1.21.jar) |

Press **K** in a world to open Legacy Crosshair Engine. Customize your crosshair, save up to seven named profiles and choose which combat information appears on your HUD.

## Building from source

The Gradle project targets 1.21.11. The release builds use the target list in `ports/targets.json`. With a JDK 25 toolchain, Python 3.10+ and curl on the path, run `python ports/rebuild.py 1.21.11` from the repository root. Replace the version with any listed target. The script verifies downloaded dependencies and writes the JAR under `ports/build/<version>/`. Port variants share identical files. The older Fabric mappings use intermediary names in injection selectors.
