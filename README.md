# Glass Client for Forge 1.8.9

A port of the Fabric "Glass Client" to **Minecraft 1.8.9 + Forge 11.15.1.2318**.
It is a rewrite, not a recompile: the original uses Mixins and modern Minecraft code that
does not exist in 1.8.9, so everything is rebuilt on Forge events.

## Build
Requirements: **JDK 8** (ForgeGradle 2.1 does not run on Java 9+), internet for the first build.

    ./gradlew setupDecompWorkspace   # first time only, takes a few minutes
    ./gradlew build                  # jar ends up in build/libs/

Put `GlassClient-1.8.9-1.0.0.jar` in `.minecraft/mods` with Forge 1.8.9 installed.
To test from the source: `./gradlew runClient`.

## Keys (change under Controls > Glass Client)
Right Shift menu, V toggle sprint, C zoom (hold, scroll adjusts), Left Alt freelook (hold), B fullbright.

## What is included
Features: Toggle Sprint, Zoom, Freelook, Fullbright, Nametag, Auto Reconnect, Leave Check.
Rendering: Entity Culling, Adv. Block Culling, Occlusion Culling (chests/signs/skulls...), Anti-Aliasing (FXAA),
Motion Blur (custom shader, works together with FXAA), Item Physics, 3D Skins, Block Outline colour/rainbow.
Performance: Frame Gen, Dynamic Render Distance, Smart Particles, Particle Limiter (count + distance), FPS Stabilizer,
Smart VSync, Power Saver, Memory Cleanup.
HUD: FPS, CPS, Keystrokes, Armor, Potions, Coordinates, Direction, Ping, Speed, Reach, Combo, Target, Inventory,
Clock, TPS, Memory. Drag them in "Edit HUD".
Menus: glass window with icons on every mod card, tab and nav item, (Mods, Video, Profiles, Themes, Settings, About) drawn with the Outfit font, a sectioned Video page
(General, Optimization, Particles, World: render distance, FOV, mipmaps, culling, FXAA, motion blur, FPS limits, power saver,
particle cap/distance, disable rain and snow...),
a custom title screen, 3 profiles, 6 themes. Opens with Right Shift or the "Glass" button on the pause screen.

## Not possible on 1.8.9
Vulkan (1.8.9 only has OpenGL), Smooth Chunk (the chunk fade-in option does not exist in 1.8.9),
Adaptive Sim Distance (1.8.9 has no simulation distance) and Chunk Optimizer (no equivalent hook).

## Notes
* Written without being able to compile here, so the first build may show a small error or two to fix.
* 3D Skins needs 64x64 skins. Old 64x32 skins (and the old Steve) keep the flat layers.
* Only one post shader can run at a time in 1.8.9. Anti-Aliasing and Motion Blur share one chain; if you use a
  vanilla "super secret settings" shader it will be replaced.
