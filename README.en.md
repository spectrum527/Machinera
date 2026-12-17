<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> Machinera (机电纪元)</h1>

[简体中文](README.md) · **English**

![Machinera project cover](assets/brand/cover.jpg)

> `main` tracks 4.x. [Legacy](https://github.com/spectrum527/Machinera/tree/Legacy) retains 3.9.9. To upgrade a 3.2.5 or 3.9.9 world, close the game or stop the server and make a copy of the world. Keep the original intact and update all installed Era mods to 4.0.0 on the copy. Keep the same Minecraft and loader versions. Machinera [backs up and migrates the world](tools/migration/README.md) on first open and blocks loading if either step fails. Keep the original mods and configuration. Migration is one-way.
> [4.0.0 changes and upgrade notes](docs/4.0.0.md#english-release-notes)

**Machinera (`mhera`)** is the core electromechanical industrial mod of the **Era tech mod ecosystem**. It is an independent open-source Minecraft mod inspired by IC2 that features extensive original mechanics, covering FE power networks, processing machines, pipe logistics, and nuclear technology.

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

The following filenames refer to local 4.0.0 builds. Pick the JAR for your Minecraft version and put it in the instance's `mods/` directory. In multiplayer, install the same JAR on the client and the dedicated server.

| Minecraft | Mod loader | Java | Download |
| --- | --- | ---: | --- |
| 1.19.2 | Forge 43.5.0 | 17 | `mhera-forge-1.19.2-4.0.0.jar` |
| 1.20.1 | Forge 47.4.28 | 17 | `mhera-forge-1.20.1-4.0.0.jar` |
| 1.21.1 | NeoForge 21.1.265 | 21 | `mhera-neoforge-1.21.1-4.0.0.jar` |
| 26.1.2 | NeoForge 26.1.2.128 | 25 | `mhera-neoforge-26.1.2-4.0.0.jar` |
| 26.2 | NeoForge 26.2.0.95 | 25 | `mhera-neoforge-26.2-4.0.0.jar` |

Gameplay starts with finding rubber trees, building your first coal-fired generator, and wiring up basic machines. See the [Player guide and wiring examples](docs/first-playable.en.md) for a complete walkthrough. Installing **Wikiera** alongside Machinera also unlocks the interactive in-game handbook with recipes and illustrations.

Lead-acid batteries store 8 million FE at the Energy Crystal tier. Lithium iron phosphate and ternary lithium batteries store 80 million and 160 million FE respectively at the Lapotron Crystal tier. Use two of each lithium battery to upgrade an EV Storage Unit to a UHV Storage Unit, which can also be crafted into a UHV Charge Pad. Both UHV devices hold 640 million FE and exchange up to 32,768 FE/t with the grid in each direction. They charge and discharge ternary lithium batteries directly at up to 131,072 FE/t, filling an empty cell in about 61 seconds when enough energy is stored.

Pipes carrying the same medium connect across materials when their diameters match. Ordinary faces accept and deliver cargo. Fit an extraction nozzle for active pickup or an injection nozzle for an output-only face. Use dyes, restrictive pipes, redstone diversion pipes and pipe sorters to route items.

Use the gear button beside a machine GUI to configure automation on each face. Hoppers and pipes can supply ingredients and compatible batteries, then collect finished items from output or working slots. See [Pipe nozzles and machine access](spec/logistics/nozzles-and-side-access.md).

The One Probe, JEI / EMI, Jade / WTHIT, and Curios are optional. Information mods display a machine's stored FE and tank fluid levels. Curios adds a back slot so you can wear a battery pack or electric jetpack on your back and charge it by standing on a powered charge pad. See [Integration behavior and tests](spec/platform/optional-integrations.md).

## Era Mod Ecosystem

Machinera (`mhera`) provides the industrial and FE power systems for these add-on mods:

| Add-on mod | Gameplay and integration | Current progress |
| --- | --- | --- |
| [Monetera (`mnera`)](https://github.com/Alexme9125/Monetera) | Original business management and strategy gameplay, including industrial minting, banking, and a dynamic economy | Basically playable |
| [Transitera (`trera`)](https://github.com/spectrum527/Transitera) | Original entity-based logistics, including automated cargo ships and electric cargo drones | Basically playable |
| Agro-Culinary Era (farming and kitchen) | Central-kitchen production lines for prepared dishes, with Farmer's Delight integration | In development |
| [Ecolera (`ecera`)](https://github.com/Alexme9125/Ecolera) | Advanced solar gameplay inspired by the classic IndustrialCraft² add-on, plus original advanced clean-energy systems | Actively maintained |
| Kinetics Era (rotational power) | Integration with the Create mod | Planned |
| [Advera (`avera`)](https://github.com/spectrum527/Advera) | Integrates industry into progression through adventure mods | Basically playable |
| [Computera (`cpera`)](https://github.com/MongolslingoNavy/computera-minecraft-mod) | Programmable computer clusters, scripted automation, and network logistics (currently NeoForge 26.1.2 only) | Basically playable |
| [Wikiera (`wikiera`)](https://github.com/spectrum527/Wikiera) | An in-game encyclopedia for Machinera and all existing add-ons | Actively maintained |

**Note:** “Basically playable” indicates an earlier stage than “actively maintained”: balancing or some mechanics are still incomplete, and gameplay may not yet be smooth. All Era Ecosystem repositories hosted across the `spectrum527`, `Alexme9125`, and `MongolslingoNavy` GitHub accounts are authored and maintained by the same maintainer team (Alex9125 / Era Ecosystem).

## License and notice

Machinera is independently developed and maintained by its community and has **no commercial or official affiliation with the rights holders of IndustrialCraft²**.

- **Source code**: Licensed under **LGPL-3.0-only** ([LICENSE](LICENSE) · [COPYING](COPYING)).
- **Original game artwork and resources**: Licensed under **CC BY-SA 4.0** ([LICENSE-ASSETS](LICENSE-ASSETS) · [Asset credits](assets/SOURCES.md)).
- **Project icon and cover**: Permitted solely to identify this project ([Brand terms](docs/branding.md)).
- **Rights and attribution notice**: See [NOTICE.md](NOTICE.md) (bundled in every release JAR).

## Contribute and build from source

The maintainers are committed to keeping the project **open source and non-profit**. Official builds are free to download. Pull requests are welcome. If you would like to contribute gameplay, multi-version maintenance, original artwork, documentation, or testing, you can apply to collaborate. When reporting a bug, include your Minecraft and loader versions, the steps to reproduce it, and what happened.

[Report an issue](https://github.com/spectrum527/Machinera/issues/new/choose) · [Open a pull request](https://github.com/spectrum527/Machinera/compare) · [Apply to collaborate](https://github.com/spectrum527/Machinera/issues/new?template=co-creation.yml)

All five targets (Forge 1.19.2, Forge 1.20.1, NeoForge 1.21.1, NeoForge 26.1.2, and NeoForge 26.2) are maintained in a single unified Gradle build on the `main` branch. Run the following commands from the repository root (on Windows, use `gradlew.bat`):

```sh
# Format, run static gates, and execute unit tests
./gradlew spotlessApply check

# Build all five release JARs (three NeoForge targets + reobfuscated Forge 1.19.2 & 1.20.1)
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar

# Or build NeoForge targets / Forge targets separately
./gradlew :neoforge:1.21.1:jar :neoforge:26.1.2:jar :neoforge:26.2:jar
./gradlew :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
```
