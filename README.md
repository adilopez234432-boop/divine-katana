# Divine Katana (Fabric 1.21.1)

A starter Minecraft Java mod project with a custom Divine Katana item and three transformation modes.

## Features
- Custom cyan, violet, and gold pixel-art katana item.
- Angel, Demon, and Archangel modes.
- Flight while a mode is active.
- Particle wings: Angel = pale/white wing on the left; Demon = dark soul wing on the right; Archangel = both.
- Defensive / supportive mode abilities (no attack implementation).
- Crafting recipe using a Nether Star, Amethyst Shard, Iron Ingot, and Blaze Rod.

## Controls
- `Z`: Angel Mode
- `X`: Demon Mode
- `V`: Archangel Mode
- `C`: Mode ability (supportive pulse)
- `H`: Turn mode off

The mod must be installed on the server as well as the client for multiplayer. In single-player, install Fabric Loader and Fabric API in the same 1.21.1 profile.

## Build
Requirements: Java 21 and Gradle 8.x.

From this folder run:
```bash
gradle build
```
The mod jar will be in `build/libs/`.

## Notes
This is a starter source project targeting Minecraft 1.21.1 / Fabric. The wings are particle formations rather than a custom 3D player model layer. Keybinds send the `/divine` commands to the integrated/dedicated server. If you use a different Minecraft version, the dependency and API versions may need updating.
