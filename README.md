<p align="center"><img src="docs/img/icon.png" width="112" alt=""></p>
<h1 align="center">Village Wand</h1>
<p align="center">A Minecraft Java mod that builds villages for you, in the game. Houses, shops, paths, rivers, terrain and trees from one Creative tool.</p>
<p align="center"><a href="https://github.com/M4TDOA/VillageWand/releases/latest"><b>Download</b></a> &nbsp; <a href="https://m4tdoa.github.io/VillageWand/"><b>Website</b></a></p>

![A medieval village with a wall, built with one click](docs/img/village-medieval.webp)

## Features

- **Whole villages.** One click lays out a square, streets, houses, shops, farms, lamps and trees that follow the ground.
- **18 styles.** Plains, Taiga, Desert, Savanna, Snowy, Medieval, Nordic, Japanese, Mediterranean, Gothic, Swamp, Jungle, Modern, Elven, Steampunk, Nether, Castle and Pale garden.
- **35 kinds of builds.** 7 houses, 14 shops and 14 landmarks such as churches, windmills, watchtowers, wells and market stalls, each in 5 sizes.
- **Millions of variations.** Footprint, roof, walls, windows, porch, chimney and furniture are generated from a seed, so builds are not picked from a list of templates.
- **Details slider.** Five levels, from Simple to Lavish. Higher levels add pillars, framed windows, flower boxes, roof trim, weathered blocks, lanterns and fuller gardens.
- **Your own colors.** Choose the walls, roof, frame, trim, door, windows, base and fabric from up to 34 materials each, or let them match the style.
- **Grid building.** Snap pieces together like toy bricks. Touching pieces merge into one building: walls open up, roofs run into each other, and clicking the top adds a storey. Remove pieces the same way, and the ground goes back to how it was. Turn the grid off to place buildings freely.
- **Building animation.** Watch blocks go up layer by layer, with the game's own sounds and particles. Four speeds, including off.
- **Paths and rivers.** Click from point to point. Paths avoid buildings, climb hills and bridge water. Rivers carve their own bed and banks.
- **Terrain brushes.** Raise, lower, smooth, flatten, hills, mountains, terraces, valleys, lakes, islands, ground painting and plant clearing.
- **20 kinds of trees**, each one grown differently.
- **Live preview.** The menu draws what the next click will build. In the world, an outline shows where it will stand.
- **Undo and redo** for the last 40 actions.
- **Vanilla only.** Everything is made of Minecraft's own blocks, and the menu uses the game's own buttons, so resource packs apply to it. Worlds stay intact if you remove the mod.

| House | Village |
| --- | --- |
| ![House options with a live preview](docs/img/menu-house.webp) | ![Village options](docs/img/menu-village.webp) |
| **Grid building** | **Colors** |
| ![Pieces joined and stacked on the grid](docs/img/grid.webp) | ![Color choices for each part of a building](docs/img/menu-colors.webp) |
| **Japanese** | **Plains** |
| ![A Japanese village with cherry trees](docs/img/village-japanese.webp) | ![A plains village](docs/img/village-plains.webp) |

## Supported versions

| Minecraft | Fabric | NeoForge | Forge |
| --- | --- | --- | --- |
| **26.4.1** | Yes | Yes (NeoForge 26.4 is in beta) | |
| **1.21.1** | Yes | Yes | |
| **1.20.1** | Yes | | Yes |

The Fabric version needs [Fabric API](https://modrinth.com/mod/fabric-api). On a server, install the mod on the server and on each player's game.

## How to use it

1. In Creative mode, take the **Village Wand** from the Tools tab, or type `/villagewand give`.
2. **Sneak + right-click** opens the menu. Choose what to build and its style.
3. Aim at the ground, up to 128 blocks away, and **right-click**.

| Tab | Right-click |
| --- | --- |
| Village | Builds a village around the block |
| House, Shop, Landmark | Places a building with its front door on the block |
| Path, River | Sets the start, then connects to each next click |
| Terrain | Applies the brush. Hold to keep going |
| Trees | Plants one tree, or a group |

### Grid building

In the House or Shop tab, select **Grid** and turn it on. Choose a piece size from 5 to 9 blocks.

- Click the ground to place the first piece. Click next to it, or its side, to join another.
- Click the top of a building to stack a storey, up to 10.
- Set **Right-click** to **Remove a piece** or **Change the look** to edit a building later. It keeps working after you restart the world.

`/villagewand undo` and `/villagewand redo` do the same as the buttons in the menu.

## Limitations

- The wand works in Creative mode only.
- Undo history is kept until you leave the world. Undo does not bring back items that were inside containers, and does not remove villagers.
- Chests, barrels and other containers already in the world are never replaced. The exception is a grid building's own furniture: changing the building generates it again, so empty its chests first. Terrain brushes skip columns with something built on them.
- Large villages can pause the game for a moment while they are planned.
- Older versions use the closest block when one does not exist yet. For example, pale oak becomes birch before 1.21.4.
- The menu is in English.

## Building from source

| Folder | Contents |
| --- | --- |
| `core/` | Generators, terrain and preview. Plain Java, no Minecraft code |
| `mc/common/` | Tool, menu, undo and block placement |
| `mc/v*/` | The few calls that differ between Minecraft versions |
| `loader/` | Entry points for Fabric, NeoForge and Forge |
| `builds/` | One Gradle project for each version |
| `docs/` | Website |

With JDK 17, 21 and 25 and Gradle 9.9 or later:

```sh
gradle -p builds/fabric-26.4.1 build
```

`./lab.sh sheet` draws sample buildings without starting the game. `ci/selftest.sh fabric-26.4.1` builds a village in a real server and client and checks every block.

## Credits

Developed by [M4TDOA](https://github.com/M4TDOA) with [Claude](https://github.com/claude), an AI assistant by Anthropic, and released under the [MIT license](LICENSE). The website uses the Figtree typeface ([license](docs/fonts/OFL.txt)).

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
