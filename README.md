# Mend IQ

Smart mending for Minecraft PvP. Mend IQ shows how many XP bottles to use on each armor piece, and now helps you while you throw them.

Client-side Fabric mod for Minecraft 1.21 to 26.4.1. Needs Fabric API. Press I to open the settings (Mod Menu works too). The keys are under Options > Controls > Key Binds > Mend IQ.

## Features

- Bottle estimate above every armor piece, based on its durability and the bottles you carry
- Green tick above pieces that don't need any more bottles
- **Auto stop**: hold right click with XP bottles and Mend IQ stops throwing once the armor you're wearing is mended. Bottles that are still in the air are counted, so you don't waste them. Release and click again to keep throwing.
- **Countdown sounds**: a click for every bottle that gets deeper as you get close, then a countdown on the last three
- **Break warning**: a worn piece flashes red and plays a sound when its durability drops below your limit (10% by default)
- **Need more**: shows how many bottles you're missing for a full mend
- **Target outline**: while your other pieces are off, the piece you're mending gets a gold outline
- Movable HUD, custom armor order, durability or XP priority colors, inventory estimates

All of the new options are on the **Smart mend** page of the settings.

Mend IQ never throws bottles for you. Auto stop only skips your own right click before anything is sent to the server.

## Building

The project uses [Stonecutter](https://stonecutter.kikugie.dev/) for one source tree across all versions. Gradle runs on JDK 25, and the 1.21.x builds also need JDK 21. Run `./gradlew chiseledBuild`; one JAR per Minecraft version ends up in `build/libs/all`. A single version builds with `./gradlew :1.21.11:build`.

## Credits

Based on [Disproven's Mend IQ](https://github.com/disprovengit/mend-iq), released under the MIT License. The bottle math, HUD and settings come from that project. Smart mend features by m4ssivee.

Available under the [MIT License](LICENSE).
