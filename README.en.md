<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> Machinera (机电纪元)</h1>

[简体中文](README.md) · **English**

![Machinera project cover](assets/brand/cover.jpg)

> `main` tracks 4.x. The [v3.9.9 tag](https://github.com/Alexme9125/Machinera/tree/v3.9.9) preserves the source for 3.9.9. Before upgrading a 3.2.5 or 3.9.9 world, close the game or stop the server and copy the save. Keep the original untouched, and update all installed Era mods to 4.x together on the copy using the same Minecraft and loader versions. Machinera [backs up and migrates the world](tools/migration/README.md) on first open and stops loading if migration fails. Keep your 3.x mod files and configuration backup, as 4.x worlds cannot be downgraded.
> [4.0.0 changes and upgrade notes](docs/4.0.0.md#english-release-notes)

Machinera (`mhera`) is the core industrial mod of the Era tech mod ecosystem. Inspired by IndustrialCraft², it adds original mechanics across FE power grids, ore and chemical processing machines, item and fluid pipes, and nuclear reactors.

## Gallery

Click an image to view it at full size.

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/01-machine-wall.png"><img src="docs/gallery/01-machine-wall.png" alt="Machine wall" width="260"></a><br>
      Machine wall
    </td>
    <td align="center">
      <a href="docs/gallery/en/02-gui-macerator.png"><img src="docs/gallery/en/02-gui-macerator.png" alt="Macerator" width="260"></a><br>
      Macerator
    </td>
    <td align="center">
      <a href="docs/gallery/en/04-gui-chemical-reaction-pool.png"><img src="docs/gallery/en/04-gui-chemical-reaction-pool.png" alt="Chemical Reaction Pool" width="260"></a><br>
      Chemical Reaction Pool
    </td>
  </tr>
</table>

<details>
<summary>More screenshots</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/en/03-gui-electrolyzer.png"><img src="docs/gallery/en/03-gui-electrolyzer.png" alt="Electrolyzer" width="260"></a><br>
      Electrolyzer
    </td>
    <td align="center">
      <a href="docs/gallery/en/05-gui-nuclear-reactor.png"><img src="docs/gallery/en/05-gui-nuclear-reactor.png" alt="Nuclear Reactor" width="260"></a><br>
      Nuclear Reactor
    </td>
  </tr>
</table>

</details>

## Download and install

Pick the `4.1.0` build JAR for your Minecraft version and put it in your instance's `mods/` directory. In multiplayer, install the same JAR on both the client and the dedicated server.

| Minecraft | Mod loader | Java | Artifact |
| --- | --- | ---: | --- |
| 1.19.2 | Forge 43.5.0 | 17 | `mhera-forge-1.19.2-4.1.0.jar` |
| 1.20.1 | Forge 47.4.28 | 17 | `mhera-forge-1.20.1-4.1.0.jar` |
| 1.21.1 | NeoForge 21.1.265 | 21 | `mhera-neoforge-1.21.1-4.1.0.jar` |
| 26.1.2 | NeoForge 26.1.2.128 | 25 | `mhera-neoforge-26.1.2-4.1.0.jar` |
| 26.2 | NeoForge 26.2.0.95 | 25 | `mhera-neoforge-26.2-4.1.0.jar` |

See the [Player guide and wiring examples](docs/first-playable.en.md) for early progression and machine setup. Install Wikiera alongside Machinera to browse the in-game handbook and machine recipes. JEI, EMI, Jade, WTHIT, The One Probe, and Curios are supported as optional integrations; see [Optional integrations](spec/platform/optional-integrations.md) for details.

## Era mod ecosystem

Machinera (`mhera`) provides the FE power grid and industrial foundation for these companion mods.

| Companion mod | Gameplay and integration | Status |
| --- | --- | --- |
| [Monetera (`mnera`)](https://github.com/Alexme9125/Monetera) | Industrial minting, banking, village trade, and a dynamic economy | Basically playable |
| [Transitera (`trera`)](https://github.com/Alexme9125/Transitera) | Electric cargo boats, transport drones, and remote station scheduling | Basically playable |
| [Cultivera (`cvera`)](https://github.com/Alexme9125/Cultivera) | Crop cultivation, automated cooking, and brewing lines with optional Farmer's Delight support | In development |
| [Ecolera (`ecera`)](https://github.com/Alexme9125/Ecolera) | High-tier solar panels, wind and water turbines, 3×3×3 multiblock machines, clean fuel gases, and fusion power | Actively maintained |
| Kinetics Era | Integration with Create | Planned |
| [Advera (`avera`)](https://github.com/Alexme9125/Advera) | Monster mana fluid processing, mold-based gear replication, and optional adventure mod integration | Basically playable |
| [Computera (`cpera`)](https://github.com/MongolslingoNavy/computera-minecraft-mod) | Programmable computer clusters, terminal scripting, and container network logistics (currently NeoForge 26.1.2) | Basically playable |
| [Wikiera (`wikiera`)](https://github.com/Alexme9125/Wikiera) | Interactive in-game handbook shared across the Era ecosystem | Actively maintained |

"Basically playable" is an earlier stage than "Actively maintained", meaning balance or certain mechanics are still being adjusted. All Era ecosystem repositories across the `spectrum527`, `Alexme9125`, and `MongolslingoNavy` GitHub accounts are developed and maintained by the same team (Alex9125 / Era Ecosystem).

## License and notice

Machinera is independently developed and maintained by its community and has no commercial or official affiliation with the rights holders of IndustrialCraft².

- Source code is licensed under LGPL-3.0-only ([LICENSE](LICENSE) · [COPYING](COPYING)).
- Original game artwork and resources are licensed under CC BY-SA 4.0 ([LICENSE-ASSETS](LICENSE-ASSETS) · [Asset credits](assets/SOURCES.md)).
- The project icon and cover may be used only to identify this project ([Brand terms](docs/branding.md)).
- Attribution and rights notices are listed in [NOTICE.md](NOTICE.md), bundled in every release JAR.

## Contribute and build from source

This project remains open source and non-profit, and release builds are free to download. Pull requests are welcome, and contributors can also apply to collaborate on gameplay, multi-version maintenance, original artwork, documentation, or testing. When reporting a bug, include your Minecraft and loader versions, reproduction steps, and actual results.

[Report an issue](https://github.com/Alexme9125/Machinera/issues/new/choose) · [Open a pull request](https://github.com/Alexme9125/Machinera/compare) · [Apply to collaborate](https://github.com/Alexme9125/Machinera/issues/new?template=co-creation.yml)

All five targets (Forge 1.19.2, Forge 1.20.1, NeoForge 1.21.1, NeoForge 26.1.2, and NeoForge 26.2) are maintained in one Gradle build on `main`. Run the commands below from the repository root (use `gradlew.bat` on Windows).

```sh
# Format sources, run static checks, and execute unit tests
./gradlew spotlessApply check

# Build all five release JARs (including reobfuscated Forge 1.19.2 and 1.20.1 outputs)
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar

# Build NeoForge or Forge targets separately
./gradlew :neoforge:1.21.1:jar :neoforge:26.1.2:jar :neoforge:26.2:jar
./gradlew :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
```
