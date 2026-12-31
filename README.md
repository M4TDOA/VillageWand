<p align="center"><img src="docs/img/icon.png" width="112" alt=""></p>
<h1 align="center">Village Wand</h1>
<p align="center">A Minecraft Java mod that builds villages for you, in the game. Houses, shops, paths, rivers, terrain and trees from one Creative tool.</p>
<p align="center"><a href="https://github.com/M4TDOA/VillageWand/releases/latest"><b>Download</b></a> &nbsp; <a href="https://m4tdoa.github.io/VillageWand/"><b>Website</b></a></p>

![A medieval village with a wall, built with one click](docs/img/village-medieval.webp)

## Features

- **Whole villages in one click.** A square, streets, houses, shops, farms and trees that follow the ground.
- **18 styles and 35 kinds of builds,** in 5 sizes and 5 levels of detail. Buildings are generated from a seed, with millions of variations.
- **Your own colors.** Choose the walls, roof, frame, trim, door, windows, base and fabric, or let them match the style.
- **Grid building.** Snap pieces together like toy bricks. They merge into one building, stack into floors and come apart again.
- **Paths and rivers.** Draw them by hand or click from point to point, then adjust width and curves while you watch.
- **Terrain brushes and 20 kinds of trees.** Raise hills, dig lakes, plant forests.
- **See it first.** The menu shows a live preview, and an outline in the world shows where it will stand.
- **Undo and redo** for the last 40 actions.
- **Vanilla blocks only.** Worlds stay intact if you remove the mod.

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
2. **Sneak + right-click** opens the menu. Pick a tool on the left, then a style. Everything else is optional.
3. Aim at the ground, up to 128 blocks away, and **right-click**.

| Tab | Right-click |
| --- | --- |
| Village | Builds a village around the block |
| House, Shop, Landmark | Places a building with its front door on the block |
| Path, River | Hold to draw a line, or click from point to point |
| Terrain | Applies the brush. Hold to keep going |
| Trees | Plants one tree, or a group |

### Grid building

In the House or Shop tab, select **Grid** and turn it on. Choose a piece size from 5 to 9 blocks, and pick on the small map how many squares one click fills. In the world, the grid shows around you and the squares you are about to change are boxed: orange to add, red to remove, blue to change.

- Click the ground to place the first piece. Click next to it, or its side, to join another.
- Click the top of a building to stack a floor, up to 10.
- Set **Click to** to **Remove a piece** or **Change the look** to edit a building later. It keeps working after you restart the world.

### Paths and rivers

Hold **right-click** and look along the way you want, or click one point after another. While the line is open you can keep changing it, and it is redrawn right away:

- **Up and Down** change the width. **Left and Right** change the curves of a path, or the depth of a river.
- Material, lamps, plants and the other settings in the menu apply to it too.
- Click the end of the line again to finish it. **Ctrl+Z** takes back the last part.

The arrow keys work for the other tools as well: size and details of buildings, radius and strength of brushes.

### Undo

With the wand in hand, press **Ctrl+Z** to undo and **Ctrl+Y** to redo. The menu buttons and `/villagewand undo` do the same.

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

To publish a version, set `VERSION`, describe it in `CHANGELOG.md`, then run the **release** workflow from the Actions tab.

`./lab.sh sheet` draws sample buildings without starting the game. `ci/selftest.sh fabric-26.4.1` builds a village in a real server and client and checks every block.

## Credits

Developed by [M4TDOA](https://github.com/M4TDOA) with [Claude](https://github.com/claude), an AI assistant by Anthropic, and released under the [MIT license](LICENSE). The website uses the Figtree typeface ([license](docs/fonts/OFL.txt)).

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
