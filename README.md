# Legacy Crosshair Engine · Fabric 26.3

[Download legacy-crosshair-engine-1.0.0+26.3.jar](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases/download/v1.0.0-mc26.3/legacy-crosshair-engine-1.0.0%2B26.3.jar) · [Discord](https://discord.gg/1989xcpvp) · [Other releases](https://github.com/testmaster7/Legacy-Crosshair-Engine/releases)

A customizable crosshair mod for Minecraft.

K opens crosshair settings.

## Install

Use Minecraft Java 26.3, Java 25, Fabric Loader 0.20.1 or newer and [Fabric API for 26.3](https://modrinth.com/mod/fabric-api/versions?g=26.3&l=fabric). Place the matching JAR and Fabric API in the profile's mods folder. Keep one version per mod. Rebind overlapping shortcuts under Controls.

## Build

Run `python3 build.py` with JDK 25, Python 3.10+ and curl. The script checks dependency hashes and writes the client JAR to `build/`. The Linux launch check uses Xvfb and a separate test-only entrypoint.

26.3 port by testmaster7. [Original source](https://github.com/testmaster7/Legacy-Crosshair-Engine/tree/968cbdbb7025e21f93b129dd05237107873fb67f)
