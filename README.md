# Underworld: A Guy's Business, 0.1.2 (step 1 toward 0.2.0)

Source recovered from underworld-0.1.1.jar. Variable names and formatting may differ from your original,
and original comments are gone. If you still have the original source, use that instead.

## Build
Cloud: push this folder to a GitHub repository, open the Actions tab, download the `underworld-jar` artifact.
Local: install JDK 17 or 21, then run `./gradlew build` (Windows: `gradlew.bat build`). Jar is in build/libs/.
Install: put the jar and Fabric API (1.20.1) in your mods folder. Remove the 0.1.1 jar.

## Status
Changed in 0.1.2
- The city is now built automatically in a Superflat world; `/uw start` is no longer needed.

Checked
- Simulation core compiles on Java 17, matches the 0.1.1 jar's save data over 20 seeds, and save/load is lossless.

NOT checked
- The Minecraft-facing code has not been compiled or run. No in-game testing at all.

Not done yet (everything else in the 0.2.0 brief)
- Smartphone, keybinds and all GUIs. Business actions STILL NEED /uw commands.
- City districts, detailed buildings, custom world type
- NPC skins (still Steve), pathfinding and routine upgrades
- Dialogue screen and animations
- Expanded business, interactive objects, missions, police
